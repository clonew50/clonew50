package com.clonew50.ytdl.database.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.preference.PreferenceManager
import com.clonew50.ytdl.R
import com.clonew50.ytdl.database.DBManager
import com.clonew50.ytdl.database.enums.DownloadType
import com.clonew50.ytdl.database.models.DownloadItem
import com.clonew50.ytdl.database.models.Format
import com.clonew50.ytdl.database.models.ResultItem
import com.clonew50.ytdl.database.repository.DownloadRepository
import com.clonew50.ytdl.ui.downloadcard.FormatSelectionBottomSheetDialog.FormatCategory
import com.clonew50.ytdl.ui.downloadcard.FormatSelectionBottomSheetDialog.FormatSorting
import com.clonew50.ytdl.ui.downloadcard.FormatTuple
import com.clonew50.ytdl.ui.downloadcard.MultipleItemFormatTuple
import com.clonew50.ytdl.util.Extensions.isYoutubeURL
import com.clonew50.ytdl.util.FileUtil
import com.clonew50.ytdl.util.FormatUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File

class DownloadCardViewModel(application: Application) : AndroidViewModel(application) {
    var resultItem: ResultItem? = null
        private set

    var downloadItem: DownloadItem? = null
        private set

    fun setDownloadItem(item: DownloadItem?) {
        downloadItem = item
    }

    fun setResultItem(item: ResultItem?) {
        resultItem = item
    }
}