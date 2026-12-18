package com.clonew50.ytdl.database.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.clonew50.ytdl.database.enums.DownloadType

@Entity(tableName = "logs")
data class LogItem(
    @PrimaryKey(autoGenerate = true)
    var id: Long,
    var title: String,
    var content: String,
    var format: Format,
    var downloadType: DownloadType,
    var downloadTime: Long,
)
