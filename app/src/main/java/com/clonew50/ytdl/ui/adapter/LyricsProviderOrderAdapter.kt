package com.clonew50.ytdl.ui.adapter

import android.view.LayoutInflater
import com.clonew50.ytdl.util.AnimationUtil
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.clonew50.ytdl.database.enums.LyricsProvider
import com.clonew50.ytdl.databinding.NavOptionsItemBinding

/** Rows of the lyrics providers setting: tick to switch a provider on or off, drag to reorder. */
class LyricsProviderOrderAdapter(
    val items: MutableList<LyricsProvider.Entry>
) : RecyclerView.Adapter<LyricsProviderOrderAdapter.Holder>() {

    class Holder(val binding: NavOptionsItemBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(NavOptionsItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {

        AnimationUtil.applyPressAnimations(holder.itemView)
        val item = items[position]
        holder.binding.apply {
            home.isVisible = false
            title.text = item.provider.label
            checkbox.isChecked = item.enabled
            root.setOnClickListener {
                //one provider always stays on, with none there would be nothing to find lyrics with
                if (item.enabled && items.count { it.enabled } == 1) return@setOnClickListener
                item.enabled = !item.enabled
                checkbox.isChecked = item.enabled
            }
        }
    }

    fun move(from: Int, to: Int) {
        items.add(to, items.removeAt(from))
        notifyItemMoved(from, to)
    }
}
