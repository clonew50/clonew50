package com.clonew50.ytdl.ui.adapter

import android.content.ComponentName
import com.clonew50.ytdl.util.AnimationUtil
import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.clonew50.ytdl.databinding.AppIconItemBinding
import com.clonew50.ytdl.ui.more.settings.SettingHost
import com.clonew50.ytdl.util.ThemeUtil

class IconsSheetAdapter(val host: SettingHost) : RecyclerView.Adapter<IconsSheetAdapter.IconsSheetViewHolder>() {

    class IconsSheetViewHolder(
        val binding: AppIconItemBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): IconsSheetViewHolder {
        val binding = AppIconItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return IconsSheetViewHolder(binding)
    }

    override fun getItemCount() = ThemeUtil.availableIcons.size

    override fun onBindViewHolder(holder: IconsSheetViewHolder, position: Int) {

        AnimationUtil.applyPressAnimations(holder.itemView)
        val appIcon = ThemeUtil.availableIcons[position]
        holder.binding.apply {
            iconIV.setImageResource(appIcon.iconResource)
            iconName.text = root.context.getString(appIcon.nameResource)
            root.setOnClickListener {
                val preferences = androidx.preference.PreferenceManager.getDefaultSharedPreferences(host.getHostContext())
                preferences.edit().putString("ytdlnis_icon", appIcon.activityAlias).apply()
                val theme = preferences.getString("ytdlnis_theme", "System")!!
                val activity = host.getHostContext()
                ThemeUtil.updateAppIcon(activity, theme, appIcon.activityAlias)
                activity.startActivity(
                    Intent().setComponent(ComponentName(activity.packageName, "com.clonew50.ytdl.${appIcon.activityAlias}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            }
        }
    }
}