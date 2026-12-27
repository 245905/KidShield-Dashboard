package com.dominik.control.kidshield.dashboard.data.repository

import android.util.Log
import com.dominik.control.kidshield.dashboard.data.local.dao.UsageStatsDao
import com.dominik.control.kidshield.dashboard.data.model.domain.UploadStatusType
import com.dominik.control.kidshield.dashboard.data.model.domain.UsageStatsEntity
import com.dominik.control.kidshield.dashboard.data.remote.datasource.UsageStatsRemoteDataSource
import com.dominik.control.kidshield.dashboard.di.IoDispatcher
import com.dominik.control.kidshield.dashboard.utils.toDayBounds
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat

interface UsageStatsRepository {
    suspend fun uploadData(data: List<UsageStatsEntity>): Result<Unit>
    suspend fun downloadDataByDate(date: String): Result<List<UsageStatsEntity>>
    suspend fun getAllUsageStats(): List<UsageStatsEntity>
    suspend fun getAllUsageStatsByDate(date: Date): List<UsageStatsEntity>
    suspend fun insertUsageStats(data: List<UsageStatsEntity>): List<Long>
    suspend fun deleteUsageStats(data: List<UsageStatsEntity>): Int
    suspend fun deleteUsageStatsByDate(date: Date): Int
    suspend fun replaceUsageStats(data: List<UsageStatsEntity>, date: Date): List<Long>
    suspend fun getPendingUsageStats(): List<UsageStatsEntity>
    suspend fun updateUploadedUsageStats(data: List<UsageStatsEntity>): Int
    suspend fun updateUploadingUsageStats(data: List<UsageStatsEntity>): Int
    suspend fun updatePendingUsageStats(data: List<UsageStatsEntity>): Int
    suspend fun updateLocalUsageStats(date: Date): Boolean
}

class UsageStatsRepositoryImpl @Inject constructor(
    private val remote: UsageStatsRemoteDataSource,
    private val dao: UsageStatsDao,              // Room
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : UsageStatsRepository {

    override suspend fun uploadData(data: List<UsageStatsEntity>): Result<Unit> =
        withContext(ioDispatcher) {
            runCatching {
                remote.uploadData(data)
            }
        }

    override suspend fun downloadDataByDate(date: String): Result<List<UsageStatsEntity>> =
        withContext(ioDispatcher) {
            runCatching {
                remote.downloadDataByDate(date)
            }
        }

    override suspend fun getAllUsageStats(): List<UsageStatsEntity> {
        return dao.getAllUsageStats()
    }

    override suspend fun getAllUsageStatsByDate(date: Date): List<UsageStatsEntity> {
        val (start, end) = date.toDayBounds()
        return dao.getUsageStatsByDateRange(start, end)
    }

    override suspend fun insertUsageStats(data: List<UsageStatsEntity>): List<Long> {
        return dao.insertUsageStats(data)
    }

    override suspend fun deleteUsageStats(data: List<UsageStatsEntity>): Int {
        return dao.deleteUsageStats(data)
    }

    override suspend fun deleteUsageStatsByDate(date: Date): Int {
        val (start, end) = date.toDayBounds()
        return dao.deleteByDateRange(start, end)
    }

    override suspend fun replaceUsageStats(data: List<UsageStatsEntity>, date: Date): List<Long> {
        dao.deleteByDate(date)
        return dao.insertUsageStats(data)
    }

    override suspend fun getPendingUsageStats(): List<UsageStatsEntity> {
        return dao.getUsageStatsByStatus(UploadStatusType.PENDING)
    }

    override suspend fun updateUploadedUsageStats(data: List<UsageStatsEntity>): Int {
        val uploaded = data.map { it.copy(status = UploadStatusType.UPLOADED) }
        return dao.updateUsageStats(uploaded)
    }

    override suspend fun updateUploadingUsageStats(data: List<UsageStatsEntity>): Int {
        val uploading = data.map { it.copy(status = UploadStatusType.UPLOADED) }
        return dao.updateUsageStats(uploading)
    }

    override suspend fun updatePendingUsageStats(data: List<UsageStatsEntity>): Int {
        val pending = data.map { it.copy(status = UploadStatusType.PENDING) }
        return dao.updateUsageStats(pending)
    }

    override suspend fun updateLocalUsageStats(date: Date): Boolean {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val data = downloadDataByDate(formatter.format(date))

        if (data.isFailure) return false
        deleteUsageStatsByDate(date)
        data.getOrNull()?.let { insertUsageStats(it) }

        return true
    }
}
