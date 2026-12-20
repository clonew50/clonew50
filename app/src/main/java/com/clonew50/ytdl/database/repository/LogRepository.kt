package com.clonew50.ytdl.database.repository

import com.clonew50.ytdl.database.dao.LogDao
import com.clonew50.ytdl.database.models.LogItem
import kotlinx.coroutines.flow.Flow

class LogRepository(private val logDao: LogDao) {
    val items : Flow<List<LogItem>> = logDao.getAllLogsFlow()

    fun getAll() : List<LogItem> {
        return logDao.getAllLogs()
    }

    fun getLogFlowByID(id: Long) : Flow<LogItem?> {
        return logDao.getLogFlowByID(id)
    }

    fun getLogByID(id: Long) : LogItem? {
        return logDao.getByID(id)
    }


    suspend fun insert(item: LogItem) : Long{
        return logDao.insert(item)
    }

    suspend fun delete(item: LogItem){
        logDao.delete(item.id)
    }


    suspend fun deleteAll(){
        logDao.deleteAll()
    }

    fun getItem(id: Long) : LogItem? {
        return logDao.getByID(id)
    }

    suspend fun update(line: String, id: Long, resetLog: Boolean = false){
        kotlin.runCatching {
            logDao.updateLog(line, id, resetLog)
        }
    }

    /**
     * Writes the log content as-is. The live download log is already assembled (and noise-filtered)
     * in the worker, so routing it through LogDao.updateLog's dedup/regex pass only burned CPU and
     * re-read the whole blob from SQLite on every persist.
     */
    suspend fun updateContent(content: String, id: Long){
        kotlin.runCatching {
            logDao.updateLogContent(content, id)
        }
    }

}