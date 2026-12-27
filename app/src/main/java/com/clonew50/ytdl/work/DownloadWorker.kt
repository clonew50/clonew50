package com.clonew50.ytdl.work

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.widget.Toast
import androidx.preference.PreferenceManager
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.afollestad.materialdialogs.utils.MDUtil.getStringArray
import com.clonew50.ytdl.App
import com.clonew50.ytdl.MainActivity
import com.clonew50.ytdl.R
import com.clonew50.ytdl.core.RuntimeManager
import com.clonew50.ytdl.database.DBManager
import com.clonew50.ytdl.database.enums.DownloadType
import com.clonew50.ytdl.database.models.HistoryItem
import com.clonew50.ytdl.database.models.LogItem
import com.clonew50.ytdl.database.repository.DownloadRepository
import com.clonew50.ytdl.database.repository.LogRepository
import com.clonew50.ytdl.database.repository.ResultRepository
import com.clonew50.ytdl.util.LocaleUtil
import com.clonew50.ytdl.util.AlarmScheduler
import com.clonew50.ytdl.util.Extensions.fixYtdlpPath
import com.clonew50.ytdl.util.Extensions.getMediaDuration
import com.clonew50.ytdl.util.Extensions.toStringDuration
import com.clonew50.ytdl.util.FileUtil
import com.clonew50.ytdl.util.DownloadStallUtil
import com.clonew50.ytdl.util.NotificationUtil
import com.clonew50.ytdl.util.WorkerEventBus
import com.clonew50.ytdl.util.extractors.ytdlp.YTDLPUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import kotlin.collections.addAll
import kotlin.random.Random

class DownloadWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : YTDLPCoroutineWorker(context, workerParams) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val workNotif = NotificationUtil(App.Companion.instance).createDefaultWorkerNotification()

        return ForegroundInfo(
            1000000000,
            workNotif,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }



    @OptIn(ExperimentalStdlibApi::class)
    @SuppressLint("RestrictedApi")
    override suspend fun runWork(): Result {
        val workManager = WorkManager.Companion.getInstance(context)
        if (workManager.isRunning("download") || isStopped) return Result.Failure()

        setForegroundSafely()

        val parentContext = currentCoroutineContext()
        val workerScope = CoroutineScope(
            parentContext + Dispatchers.IO + SupervisorJob(parentContext[Job.Key])
        )

        val notificationUtil = NotificationUtil(App.Companion.instance)
        val dbManager = DBManager.Companion.getInstance(context)
        val dao = dbManager.downloadDao
        val historyDao = dbManager.historyDao
        val commandTemplateDao = dbManager.commandTemplateDao
        val logRepo = LogRepository(dbManager.logDao)
        val resultRepo = ResultRepository(dbManager.resultDao, commandTemplateDao, context)
        val ytdlpUtil = YTDLPUtil(context, commandTemplateDao)
        val handler = Handler(Looper.getMainLooper())
        val alarmScheduler = AlarmScheduler(context)
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val time = System.currentTimeMillis() + 6000
        val priorityItemIDs = (inputData.getLongArray("priority_item_ids") ?: longArrayOf()).toMutableList()
        val continueAfterPriorityIds = inputData.getBoolean("continue_after_priority_ids", true)
        val queuedItems = if (priorityItemIDs.isEmpty()) {
            dao.getQueuedScheduledDownloadsUntil(time)
        }else {
            dao.getQueuedScheduledDownloadsUntilWithPriority(time, priorityItemIDs)
        }

        // this is needed for observe sources call, so it wont create result items
        // [removed]
        //val createResultItem = inputData.getBoolean("createResultItem", true)

        val confTmp = Configuration(context.resources.configuration)
        confTmp.setLocale(LocaleUtil.currentLocale())
        val metrics = DisplayMetrics()
        val resources = Resources(context.assets, metrics, confTmp)

        val openQueueIntent = Intent(context, MainActivity::class.java)
        openQueueIntent.setAction(Intent.ACTION_VIEW)
        openQueueIntent.putExtra("destination", "Queue")
        val openDownloadQueue = PendingIntent.getActivity(
            context,
            1000000000,
            openQueueIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val downloadDelay = sharedPreferences.getString("download_delay", "0-0")!!
        val minDelay = downloadDelay.split("-")[0].toFloat()
        val maxDelay = downloadDelay.split("-")[1].toFloat()
        val hasDownloadDelay = minDelay > 0 || maxDelay > 0

        queuedItems.collectLatest { items ->
            if (this@DownloadWorker.isStopped) return@collectLatest

            runningYTDLInstances.clear()
            val activeDownloads = dao.getActiveDownloadsList()
            activeDownloads.forEach {
                runningYTDLInstances.add(it.id)
            }

            val running = ArrayList(runningYTDLInstances)
            val useScheduler = sharedPreferences.getBoolean("use_scheduler", false)
            if (items.isEmpty() && running.isEmpty()) {
                WorkManager.Companion.getInstance(context).cancelWorkById(this@DownloadWorker.id)
                return@collectLatest
            }

            if (useScheduler){
                if (items.none{it.downloadStartTime > 0L} && running.isEmpty() && !alarmScheduler.isDuringTheScheduledTime()) {
                    WorkManager.Companion.getInstance(context).cancelWorkById(this@DownloadWorker.id)
                    return@collectLatest
                }
            }

            // a priority item cancelled/removed before it started would stay first forever and block every other download.
            // Priority items sort first in the LIMIT 10 query, so one missing from a short or mixed result is no longer queued
            if (items.size < 10 || items.any { it.id !in priorityItemIDs }) {
                priorityItemIDs.retainAll { id -> items.any { it.id == id } }
            }

            if (priorityItemIDs.isEmpty() && !continueAfterPriorityIds) {
                WorkManager.Companion.getInstance(context).cancelWorkById(this@DownloadWorker.id)
                return@collectLatest
            }

            var concurrentDownloads = sharedPreferences.getInt("concurrent_downloads", 1) - running.size
            if (hasDownloadDelay) {
                concurrentDownloads = 1 - running.size
            }
            // w50: when more downloads are running than the configured concurrency, the
            // difference goes negative and List.take() throws IllegalArgumentException
            concurrentDownloads = concurrentDownloads.coerceAtLeast(0)

            val eligibleDownloads = if (priorityItemIDs.isNotEmpty()) {
                val tmp = priorityItemIDs.take(concurrentDownloads)
                items.filter { it.id !in running && tmp.contains(it.id) }
            }else{
                items.take(concurrentDownloads).filter {  it.id !in running }
            }

            eligibleDownloads.forEach{downloadItem ->
                priorityItemIDs.remove(downloadItem.id)

                val notification = notificationUtil.createDownloadServiceNotification(openDownloadQueue, downloadItem.title.ifEmpty { downloadItem.url })
                notificationUtil.notify(downloadItem.id.toInt(), notification)

                workerScope.launch {
                    val processDownloadBlock : suspend () -> Unit = {

                        downloadItem.status = DownloadRepository.Status.Active.toString()
                        dao.update(downloadItem)

                        if (hasDownloadDelay) {
                            val delaySec = if (minDelay >= maxDelay) minDelay else Random.Default.nextFloat() * (maxDelay - minDelay) + minDelay
                            if (delaySec > 0) {

                                workerScope.launch {
                                    delay(1000L)
                                    WorkerEventBus.post(
                                        WorkerProgress(
                                            0,
                                            context.getString(R.string.waiting_download_delay, "%.2f".format(delaySec)),
                                            downloadItem.id,
                                            downloadItem.logID
                                        )
                                    )
                                }

                                delay((delaySec * 1000).toLong())
                            }
                        }

                        val request = ytdlpUtil.buildYTDLRequest(downloadItem)

                        // DISABLED BECAUSE YT_DLP CONSIDERS DOWNLOAD FAILURE IF -U PART FAILS, ytdlnis #1043
    //                    val updateYTDLP = sharedPreferences.getBoolean("update_ytdlp_while_downloading", false)
    //                    if (updateYTDLP) {
    //                        request.addOption("-U")
    //                    }

                        downloadItem.status = DownloadRepository.Status.Active.toString()
                        CoroutineScope(Dispatchers.IO).launch {
                            delay(1500)
                            //update item if its incomplete
                            resultRepo.updateDownloadItem(downloadItem)?.apply {
                                val status = dao.checkStatus(this.id)
                                if (status == DownloadRepository.Status.Active) {
                                    dao.updateWithoutUpsert(this)
                                }
                            }
                        }

                        val cacheDir = FileUtil.getCacheDownloadsPath(context)
                        val tempFileDir = File(cacheDir, downloadItem.id.toString())
                        tempFileDir.delete()
                        tempFileDir.mkdirs()

                        val downloadLocation = downloadItem.downloadPath
                        val keepCache = sharedPreferences.getBoolean("keep_cache", false)
                        val logDownloads = sharedPreferences.getBoolean(
                            "log_downloads",
                            false
                        ) && !downloadItem.incognito

                        val targetDir = File(FileUtil.formatPath(downloadItem.downloadPath))
                        val cacheDownloads = sharedPreferences.getBoolean("cache_downloads", true)
                        val writtenPath = downloadItem.type == DownloadType.command && downloadItem.format.format_note.contains("-P ")
                        val writeDirectly = writtenPath || (!cacheDownloads && targetDir.canWrite())


                        val commandString = ytdlpUtil.parseYTDLRequestString(request)
                        val initialLogDetails = "Downloading:\n" +
                                "Title: ${downloadItem.title}\n" +
                                "URL: ${downloadItem.url}\n" +
                                "Type: ${downloadItem.type}\n" +
                                "Command:\n$commandString \n\n"
                        // Bounded log buffer: high quality downloads (4K/8K merge, long ffmpeg output)
                        // can print hundreds of thousands of progress lines. Keeping all of them plus
                        // one coroutine per line was an OOM + main-thread jank source.
                        val logString = StringBuilder(initialLogDetails)
                        val logLock = Any()
                        var logTruncated = false
                        fun appendLog(line: String) {
                            val clean = line.replace("\r", " ").trimEnd()
                            if (clean.isEmpty()) return
                            // drop progress chatter so the live log stays tiny: without this a 4K
                            // download fills the 200k buffer with %-lines in minutes and every
                            // 2s persist pushes a 200KB blob through SQLite
                            if (isProgressNoise(clean)) return
                            synchronized(logLock) {
                                if (logString.length + clean.length + 1 > MAX_DOWNLOAD_LOG_CHARS) {
                                    if (!logTruncated) {
                                        logString.append("\n... output truncated ...\n")
                                        logTruncated = true
                                    }
                                } else {
                                    logString.append(clean).append('\n')
                                }
                            }
                        }
                        val logItem = LogItem(
                            0,
                            downloadItem.title.ifBlank { downloadItem.playlistTitle.ifEmpty { downloadItem.url } },
                            logString.toString(),
                            downloadItem.format,
                            downloadItem.type,
                            System.currentTimeMillis(),
                        )


                        runBlocking {
                            if (logDownloads) logItem.id = logRepo.insert(logItem)
                            downloadItem.logID = logItem.id
                            dao.update(downloadItem)
                        }

                        // w50: yt-dlp can hang forever without printing anything (issue #1441). If nothing
                        // comes out for stall_watchdog_minutes the process is killed so the download errors
                        // and can be retried instead of blocking the queue forever. Declared outside the
                        // runCatching block because both onSuccess and onFailure need to reach them
                        val lastOutputTime = java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis())
                        val stalled = java.util.concurrent.atomic.AtomicBoolean(false)
                        val watchdog = workerScope.launch {
                            // EditTextPreference persists strings, parse defensively
                            val limitMinutes = sharedPreferences.getString("stall_watchdog_minutes", null)?.toIntOrNull()
                                ?: DownloadStallUtil.DEFAULT_STALL_MINUTES
                            val limitMs = DownloadStallUtil.stallLimitMs(limitMinutes)
                            if (limitMs <= 0L) return@launch
                            while (isActive) {
                                delay(DownloadStallUtil.WATCHDOG_POLL_MS)
                                if (DownloadStallUtil.isStalled(System.currentTimeMillis(), lastOutputTime.get(), limitMs)) {
                                    stalled.set(true)
                                    runCatching {
                                        RuntimeManager.getInstance().destroyProcessById(downloadItem.id.toString())
                                    }
                                    return@launch
                                }
                            }
                        }

                        // progress callbacks used to fire for every '\r' update, each launching a new
                        // coroutine + DB write. Throttle UI notifications and live-log persistence.
                        var lastUiPostAt = 0L
                        var lastLogPersistAt = 0L
                        runCatching {
                            RuntimeManager.getInstance().destroyProcessById(downloadItem.id.toString())

                            RuntimeManager.getInstance().execute(
                                request = request,
                                processId = downloadItem.id.toString(),
                                redirectErrorStream = true,
                                usingCacheDir = true
                            ) { progress, _, line ->
                                lastOutputTime.set(System.currentTimeMillis())
                                appendLog(line)

                                val now = System.currentTimeMillis()
                                // aria2c progress lines also start with '[' - they must not bypass
                                // the throttle or UI/notifications update per line again
                                val importantLine = !isProgressNoise(line) &&
                                    line.startsWith("[") && !line.startsWith("[download]")
                                if (importantLine || now - lastUiPostAt >= PROGRESS_UI_INTERVAL_MS) {
                                    lastUiPostAt = now
                                    WorkerEventBus.post(
                                        WorkerProgress(
                                            progress.toInt(),
                                            line,
                                            downloadItem.id,
                                            downloadItem.logID
                                        )
                                    )
                                    val title: String = downloadItem.title.ifEmpty { downloadItem.url }
                                    notificationUtil.updateDownloadNotification(
                                        downloadItem.id.toInt(),
                                        line, progress.toInt(), 0, title,
                                        NotificationUtil.Companion.DOWNLOAD_SERVICE_CHANNEL_ID
                                    )
                                }

                                if (logDownloads && now - lastLogPersistAt >= LIVE_LOG_PERSIST_INTERVAL_MS) {
                                    lastLogPersistAt = now
                                    val snapshot = synchronized(logLock) { logString.toString() }
                                    workerScope.launch {
                                        logRepo.updateContent(snapshot, logItem.id)
                                    }
                                }
                            }
                        }.onSuccess {
                            watchdog.cancel()
                            notificationUtil.clearNotificationThrottleState(downloadItem.id.toInt())
                            resultRepo.updateDownloadItem(downloadItem)?.apply {
                                dao.updateWithoutUpsert(this)
                            }
                            //val wasQuickDownloaded = resultDao.getCountInt() == 0
                            runBlocking {
                                var finalPaths = mutableListOf<String>()

                                //after move paths
                                WorkerEventBus.post(
                                    WorkerProgress(
                                        100,
                                        "Scanning Files",
                                        downloadItem.id,
                                        downloadItem.logID
                                    )
                                )
                                val outputSequence = it.out.split("\n")

                                if (writeDirectly) {
                                    val fromAfterMove = outputSequence.asSequence()
                                        .filter { o -> o.startsWith("'/storage") }
                                    val fromSplitChapters = outputSequence.asSequence()
                                        .filter { o -> o.startsWith("[SplitChapters]") && o.contains("Destination: ") }
                                        .map { o -> o.substringAfter("Destination: ") }

                                    val moveFilesRegex = Regex("""^\[MoveFiles]\s+Moving file ".*" to "(.*)"\s*$""")
                                    val fromMoveFiles = outputSequence.asSequence()
                                        .mapNotNull { moveFilesRegex.find(it)?.groupValues?.get(1) }

                                    finalPaths = (fromAfterMove + fromSplitChapters + fromMoveFiles)
                                        .map { o -> o.trim().removeSurrounding("'").removeSurrounding("\"") }
                                        .map { o -> o.fixYtdlpPath() }
                                        .filter { o -> o.isNotBlank() }
                                        .distinct()
                                        .toMutableList()
                                }

                                //move files manually if external provider
                                var moveError: Exception? = null
                                try {
                                    val otherPaths = withContext(Dispatchers.IO) {
                                        FileUtil.moveFile(
                                            tempFileDir.absoluteFile,
                                            context,
                                            downloadLocation,
                                            keepCache
                                        ) { p ->
                                            WorkerEventBus.post(
                                                WorkerProgress(
                                                    p,
                                                    "Moving file to ${
                                                        FileUtil.formatPath(downloadLocation)
                                                    }",
                                                    downloadItem.id,
                                                    downloadItem.logID
                                                )
                                            )
                                        }
                                    }.filter { p -> !p.matches("\\.(description)|(txt)\$".toRegex()) }
                                        .toMutableList()

                                    if (otherPaths.isNotEmpty()) {
                                        WorkerEventBus.post(
                                            WorkerProgress(
                                                100,
                                                "Moved file to ${
                                                    FileUtil.formatPath(
                                                        downloadLocation
                                                    )
                                                }",
                                                downloadItem.id,
                                                downloadItem.logID
                                            )
                                        )
                                    }

                                    finalPaths.addAll(otherPaths)

                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    moveError = e
                                    if (e.message?.isNotBlank() == true) {
                                        handler.postDelayed({
                                            Toast.makeText(
                                                context,
                                                e.message,
                                                Toast.LENGTH_SHORT
                                            )
                                                .show()
                                        }, 1000)
                                    }

                                }

                                val nonMediaExtensions = mutableListOf<String>().apply {
                                    addAll(context.getStringArray(R.array.thumbnail_containers_values))
                                    addAll(
                                        context.getStringArray(R.array.sub_formats_values)
                                            .filter { it.isNotBlank() })
                                    add("description")
                                    add("txt")
                                }
                                finalPaths = finalPaths.filter { path ->
                                    !nonMediaExtensions.any {
                                        path.endsWith(it)
                                    }
                                }.distinct().toMutableList()
                                finalPaths.sortBy { p -> File(p).lastModified() }

                                // media still sitting in the cache with nothing at the destination means the move failed
                                // (missing folder, lost permission). Keep it as errored instead of reporting a finished download with no file
                                val moveFailed = finalPaths.isEmpty() && tempFileDir.walk().any { f ->
                                    f.isFile && f.length() > 0 &&
                                        !f.name.matches("(^config.*.\\.txt\$)|(rList)|(.*.part-Frag.*)|(.*.live_chat)|(.*.ytdl)".toRegex()) &&
                                        nonMediaExtensions.none { ext -> f.name.endsWith(ext) }
                                }
                                if (moveFailed) {
                                    val message = "Could not move the downloaded file to ${FileUtil.formatPath(downloadLocation)}. It was kept in the app cache.\n${moveError?.message ?: ""}".trim()
                                    Log.e(TAG, message, moveError)
                                    appendLog(message)
                                    val moveFailLog = synchronized(logLock) { logString.toString() }
                                    if (logDownloads) {
                                        logRepo.updateContent(moveFailLog, logItem.id)
                                    } else {
                                        logItem.content = moveFailLog
                                        downloadItem.logID = logRepo.insert(logItem)
                                    }
                                    FileUtil.deleteConfigFiles(request)
                                    downloadItem.status = DownloadRepository.Status.Error.toString()
                                    dao.update(downloadItem)
                                    withContext(Dispatchers.Main) {
                                        notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())
                                    }
                                    notificationUtil.createDownloadErrored(
                                        downloadItem.id,
                                        downloadItem.title.ifEmpty { downloadItem.url },
                                        message,
                                        downloadItem.logID,
                                        resources
                                    )
                                    WorkerEventBus.post(WorkerProgress(100, message, downloadItem.id, downloadItem.logID))
                                    return@runBlocking
                                }

                                FileUtil.scanMedia(finalPaths, context)

                                FileUtil.deleteConfigFiles(request)

                                //put download in history
                                if (!downloadItem.incognito) {
                                    if (request.hasOption("--download-archive") && finalPaths.isEmpty()) {
                                        handler.postDelayed({
                                            Toast.makeText(
                                                context,
                                                resources.getString(R.string.download_already_exists),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }, 100)
                                    } else {
                                        if (finalPaths.isNotEmpty()) {
                                            val unixTime = System.currentTimeMillis() / 1000
                                            finalPaths.first().apply {
                                                val file = File(this)
                                                var duration = downloadItem.duration
                                                val d = file.getMediaDuration(context)
                                                if (d > 0) duration = d.toStringDuration(Locale.US)

                                                downloadItem.format.filesize = file.length()
                                                downloadItem.format.container = file.extension
                                                downloadItem.duration = duration
                                            }

                                            val historyItem = HistoryItem(
                                                0,
                                                downloadItem.url,
                                                downloadItem.title,
                                                downloadItem.author,
                                                downloadItem.duration,
                                                downloadItem.thumb,
                                                downloadItem.type,
                                                unixTime,
                                                finalPaths,
                                                downloadItem.website,
                                                downloadItem.format,
                                                downloadItem.format.filesize,
                                                downloadItem.id,
                                                commandString
                                            )
                                            historyDao.insert(historyItem)
                                        }
                                    }
                                }

                                withContext(Dispatchers.Main) {
                                    notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())
                                    notificationUtil.createDownloadFinished(
                                        downloadItem.id,
                                        downloadItem.title,
                                        downloadItem.type,
                                        if (finalPaths.isEmpty()) null else finalPaths,
                                        resources
                                    )
                                }

                                //                            if (wasQuickDownloaded && createResultItem){
                                //                                runCatching {
                                //                                    eventBus.post(WorkerProgress(100, "Creating Result Items", downloadItem.id))
                                //                                    runBlocking {
                                //                                        infoUtil.getFromYTDL(downloadItem.url).forEach { res ->
                                //                                            if (res != null) {
                                //                                                resultDao.insert(res)
                                //                                            }
                                //                                        }
                                //                                    }
                                //                                }
                                //                            }

                                dao.delete(downloadItem.id)

                                if (logDownloads) {
                                    logRepo.updateContent(initialLogDetails + it.out, logItem.id)
                                }
                            }

                        }.onFailure {
                            watchdog.cancel()
                            notificationUtil.clearNotificationThrottleState(downloadItem.id.toInt())
                            FileUtil.deleteConfigFiles(request)
                            withContext(Dispatchers.Main) {
                                notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())
                            }
                            if (this@DownloadWorker.isStopped) return@onFailure
                            // w50: the stall watchdog kills the process, which arrives here as a cancellation.
                            // Turn it into a real error so the download is marked failed and can be retried
                            val effectiveError = if (stalled.get()) {
                                RuntimeException(context.getString(R.string.download_stalled))
                            } else it
                            if (effectiveError is RuntimeManager.CanceledException) return@onFailure
                            if (effectiveError.message?.contains("JSONDecodeError") == true) {
                                val cachePath = FileUtil.getInfoJsonPath(context)
                                val infoJsonName = MessageDigest.getInstance("MD5")
                                    .digest(downloadItem.url.toByteArray()).toHexString()
                                FileUtil.deleteFile("${cachePath}/${infoJsonName}.info.json")
                            }

                            appendLog(effectiveError.message ?: effectiveError.stackTraceToString())
                            val failureLog = synchronized(logLock) { logString.toString() }
                            if (logDownloads) {
                                logRepo.updateContent(failureLog, logItem.id)
                            } else {
                                logItem.content = failureLog
                                val logID = logRepo.insert(logItem)
                                downloadItem.logID = logID
                            }


                            tempFileDir.delete()

                            Log.e(TAG, context.getString(R.string.failed_download), effectiveError)
                            notificationUtil.cancelDownloadNotification(downloadItem.id.toInt())

                            downloadItem.status = DownloadRepository.Status.Error.toString()
                            runBlocking {
                                dao.update(downloadItem)
                            }

                            notificationUtil.createDownloadErrored(
                                downloadItem.id,
                                downloadItem.title.ifEmpty { downloadItem.url },
                                effectiveError.message,
                                downloadItem.logID,
                                resources
                            )

                            WorkerEventBus.post(
                                WorkerProgress(
                                    100,
                                    effectiveError.toString(),
                                    downloadItem.id,
                                    downloadItem.logID
                                )
                            )
                        }
                    }

                    try {
                        if (hasDownloadDelay) {
                            downloadLock.withLock {
                                processDownloadBlock()
                            }
                        } else {
                            processDownloadBlock()
                        }
                    } finally {
                        // finished, failed, cancelled or paused: drop the cached progress
                        WorkerEventBus.clear(downloadItem.id)
                    }
                }

            }

            if (eligibleDownloads.isNotEmpty()){
                eligibleDownloads.forEach {
                    it.status = DownloadRepository.Status.Active.toString()
                    priorityItemIDs.remove(it.id)
                }
                dao.updateMultiple(eligibleDownloads)
            }
        }

        return Result.success()
    }



    companion object {
        val runningYTDLInstances: MutableList<Long> = mutableListOf()
        const val TAG = "DownloadWorker"
        private const val MAX_DOWNLOAD_LOG_CHARS = 200_000
        private const val PROGRESS_UI_INTERVAL_MS = 150L
        private const val LIVE_LOG_PERSIST_INTERVAL_MS = 2000L
        // yt-dlp "[download]  12.3% ..." (keep 100% + letter lines), aria2c ") CN:" and
        // ffmpeg "size=/frame=" lines are pure progress noise
        private val finishingProgressRegex = Regex("\\[download]\\h+(100%|[a-zA-Z])")
        private fun isProgressNoise(line: String): Boolean {
            if (line.startsWith("[download]") && !finishingProgressRegex.containsMatchIn(line)) return true
            if (line.contains(") CN:")) return true
            if (line.startsWith("size=") || line.startsWith("frame=")) return true
            return false
        }
        private val downloadLock = Mutex()
    }

    class WorkerProgress(
        val progress: Int,
        val output: String,
        val downloadItemID: Long,
        val logItemID: Long?
    )

}