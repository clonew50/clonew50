package com.clonew50.ytdl.ui.downloadcard

import com.clonew50.ytdl.database.models.ResultItem

interface GUISync {
    fun updateTitleAuthor(t: String, a: String)
    fun updateUI(res: ResultItem?)
}