package com.clonew50.ytdl.database.models

import com.clonew50.ytdl.core.packages.PackageBase

data class PackageItem(
    val title: String,
    val plugin: PackageBase
) {
    fun getInstance(): PackageBase = plugin.getInstance()
}