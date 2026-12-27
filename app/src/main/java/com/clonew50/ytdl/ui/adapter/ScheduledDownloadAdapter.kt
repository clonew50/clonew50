package com.clonew50.ytdl.ui.adapter

import android.annotation.SuppressLint
import android.app.Activity
import android.content.SharedPreferences
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.paging.PagingDataAdapter
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.clonew50.ytdl.R
import com.clonew50.ytdl.util.AnimationUtil
import com.clonew50.ytdl.database.enums.DownloadType
import com.clonew50.ytdl.database.models.DownloadItemSimple
import com.clonew50.ytdl.util.DragSelectTouchListener
import com.clonew50.ytdl.util.Extensions.loadThumbnail
import com.clonew50.ytdl.util.Extensions.popup
import com.clonew50.ytdl.util.FileUtil
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ScheduledDownloadAdapter(onItemClickListener: OnItemClickListener, activity: Activity) : PagingDataAdapter<DownloadItemSimple, ScheduledDownloadAdapter.ViewHolder>(
    DIFF_CALLBACK
), DragSelectTouchListener.Selectable {
    private val onItemClickListener: OnItemClickListener
    private val activity: Activity
    val checkedItems: MutableSet<Long> = mutableSetOf()
    var inverted: Boolean
    private val sharedPreferences: SharedPreferences

    init {
        this.onItemClickListener = onItemClickListener
        this.activity = activity
        this.inverted = false
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(activity)
    }

    class ViewHolder(itemView: View, onItemClickListener: OnItemClickListener?) : RecyclerView.ViewHolder(itemView) {
        val mainView: LinearLayout
        init {
            mainView = itemView.findViewById(R.id.scheduled_download_card_view)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val cardView = LayoutInflater.from(parent.context)
            .inflate(R.layout.scheduled_download_card, parent, false)
        return ViewHolder(cardView, onItemClickListener)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {

        val item = getItem(position)
        val mainView = holder.mainView
        val card = mainView.findViewById<MaterialCardView>(R.id.download_card_view)

        // w50: tags are what the swipe callback reads. Clear them for a placeholder row so a
        // stale id from the recycled holder can never be used after paging removes the item
        if (item == null) {
            card.tag = null
            holder.itemView.tag = null
            return
        }
        card.tag = item.id.toString()
        holder.itemView.tag = item.id.toString()

        // w50: listener attachment is id-tagged inside AnimationUtil, so calling it once per
        // holder is enough and avoids re-walking the subtree on every page bind
        val pressTag = R.id.press_initialized
        if (holder.itemView.getTag(pressTag) == null) {
            AnimationUtil.applyPressAnimations(holder.itemView)
            holder.itemView.setTag(pressTag, true)
        }
        card.popup()

        //Scheduled Time
        val time = mainView.findViewById<TextView>(R.id.scheduled_time)
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = item.downloadStartTime
        time.text = SimpleDateFormat(DateFormat.getBestDateTimePattern(Locale.getDefault(), "ddMMMyyyy - HHmm"), Locale.getDefault()).format(calendar.time)

        val thumbnail = card.findViewById<ImageView>(R.id.downloads_image_view)

        // THUMBNAIL ----------------------------------
        // w50: bind straight from here. Picasso cancels the old request when the view is rebound,
        // while a posted lambda could run after the holder was recycled and load the wrong image
        val hideThumb = sharedPreferences.getStringSet("hide_thumbnails", emptySet())?.contains("queue") == true
        thumbnail.loadThumbnail(hideThumb, item.thumb)

        val duration = card.findViewById<TextView>(R.id.duration)
        duration.text = item.duration
        duration.isVisible = item.duration != "-1"

        // TITLE  ----------------------------------
        val itemTitle = card.findViewById<TextView>(R.id.title)
        var title = item.title.ifEmpty { item.playlistTitle.ifEmpty { item.url } }
        if (title.length > 100) {
            title = title.take(40) + "..."
        }
        itemTitle.text = title

        //DOWNLOAD TYPE -----------------------------
        val type = card.findViewById<TextView>(R.id.download_type)
        when(item.type){
            DownloadType.audio -> {
                type.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    R.drawable.ic_music_formatcard, 0,0,0
                )
                type.text = activity.getString(R.string.audio)
            }
            DownloadType.video -> {
                type.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    R.drawable.ic_video_formatcard, 0,0,0
                )
                type.text = activity.getString(R.string.video)
            }
            else -> {
                type.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    R.drawable.ic_terminal_formatcard, 0,0,0
                )
                type.text = activity.getString(R.string.command)
            }
        }

        // w50: an old scheduled row (or a partial DB migration) can hold a null format;
        // the previous item.format.* reads crashed the binder thread
        val format = runCatching { item.format }.getOrNull()
        val formatNote = card.findViewById<TextView>(R.id.format_note)
        val formatNoteText = format?.format_note.orEmpty()
        if (formatNoteText == "?" || formatNoteText.isEmpty()) {
            formatNote.visibility = View.GONE
        } else {
            formatNote.visibility = View.VISIBLE
            formatNote.text = formatNoteText.uppercase()
        }

        val codec = card.findViewById<TextView>(R.id.codec)
        val encoding = format?.encoding.orEmpty()
        val vcodec = format?.vcodec.orEmpty()
        val acodec = format?.acodec.orEmpty()
        val codecText =
            if (encoding.isNotEmpty() && encoding != "none") {
                encoding.uppercase()
            }else if (vcodec.isNotEmpty() && vcodec != "none"){
                vcodec.uppercase()
            } else {
                acodec.uppercase()
            }
        if (codecText == "" || codecText == "none"){
            codec.visibility = View.GONE
        }else{
            codec.visibility = View.VISIBLE
            codec.text = codecText
        }

        val fileSize = card.findViewById<TextView>(R.id.file_size)
        val filesize = runCatching { format?.filesize ?: -1L }.getOrElse { -1L }
        val fileSizeReadable = FileUtil.convertFileSize(filesize)
        if (fileSizeReadable == "?") fileSize.visibility = View.GONE
        else fileSize.text = fileSizeReadable

        // ACTION BUTTON ----------------------------------
        val actionButton = card.findViewById<MaterialButton>(R.id.action_button)
        if (actionButton.hasOnClickListeners()) actionButton.setOnClickListener(null)

        actionButton.setIconResource(R.drawable.ic_downloads)
        actionButton.contentDescription = activity.getString(R.string.download)

        actionButton.setOnClickListener {
            onItemClickListener.onActionButtonClick(item.id)
        }
        if ((checkedItems.contains(item.id) && !inverted) || (!checkedItems.contains(item.id) && inverted)) {
            card.isChecked = true
            card.strokeWidth = 5
        } else {
            card.isChecked = false
            card.strokeWidth = 0
        }
        // w50: read the live adapter position at click time instead of the bind-time
        // position, which is stale after inserts/removals at the top of the list
        card.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
            if (checkedItems.size > 0 || inverted) {
                checkCard(card, item.id, pos)
            } else {
                onItemClickListener.onCardClick(item.id, pos)
            }
        }

        card.setOnLongClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos == RecyclerView.NO_POSITION) return@setOnLongClickListener true
            checkCard(card, item.id, pos)
            true
        }

    }

    @SuppressLint("NotifyDataSetChanged")
    fun clearCheckedItems() {
        inverted = false
        checkedItems.clear()
        notifyDataSetChanged()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun checkAll() {
        checkedItems.clear()
        inverted = true
        notifyDataSetChanged()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun checkMultipleItems(list: List<Long>){
        checkedItems.clear()
        inverted = false
        checkedItems.addAll(list)
        notifyDataSetChanged()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun invertSelected() {
        inverted = !inverted
        notifyDataSetChanged()
    }

    fun getSelectedObjectsCount(totalSize: Int) : Int{
        return if (inverted){
            totalSize - checkedItems.size
        }else{
            checkedItems.size
        }
    }



    private fun checkCard(card: MaterialCardView, itemID: Long, position: Int) {
        if (card.isChecked) {
            card.strokeWidth = 0
            if (inverted) checkedItems.add(itemID)
            else checkedItems.remove(itemID)
        } else {
            card.strokeWidth = 5
            if (inverted) checkedItems.remove(itemID)
            else checkedItems.add(itemID)
        }

        card.isChecked = !card.isChecked
        onItemClickListener.onCardSelect(card.isChecked, position)
    }

    override fun isItemSelected(position: Int): Boolean {
        val item = (if (position in 0 until itemCount) peek(position) else null) ?: return false
        return checkedItems.contains(item.id) != inverted
    }

    override fun setItemSelected(position: Int, selected: Boolean) {
        val item = (if (position in 0 until itemCount) peek(position) else null) ?: return
        if (isItemSelected(position) == selected) return
        if (selected != inverted) checkedItems.add(item.id) else checkedItems.remove(item.id)
        // the payload skips the change animation so cards don't flash while dragging
        notifyItemChanged(position, "selection")
        onItemClickListener.onCardSelect(selected, position)
    }

    interface OnItemClickListener {
        fun onActionButtonClick(itemID: Long)
        fun onCardClick(itemID: Long, position: Int)
        fun onCardSelect(isChecked: Boolean, position: Int)
    }

    companion object {
        private val DIFF_CALLBACK: DiffUtil.ItemCallback<DownloadItemSimple> = object : DiffUtil.ItemCallback<DownloadItemSimple>() {
            override fun areItemsTheSame(oldItem: DownloadItemSimple, newItem: DownloadItemSimple): Boolean {
                val ranged = arrayListOf(oldItem.id, newItem.id)
                return ranged[0] == ranged[1]
            }

            override fun areContentsTheSame(oldItem: DownloadItemSimple, newItem: DownloadItemSimple): Boolean {
                return oldItem.id == newItem.id &&
                        oldItem.title == newItem.title &&
                        oldItem.author == newItem.author &&
                        oldItem.thumb == newItem.thumb &&
                        oldItem.downloadStartTime == newItem.downloadStartTime
            }
        }
    }
}