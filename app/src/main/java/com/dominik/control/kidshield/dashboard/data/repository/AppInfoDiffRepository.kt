package com.dominik.control.kidshield.dashboard.data.repository

import com.dominik.control.kidshield.dashboard.data.local.dao.AppInfoDiffDao
import com.dominik.control.kidshield.dashboard.data.model.domain.AppInfoDiffEntity
import com.dominik.control.kidshield.dashboard.data.remote.datasource.AppInfoDiffRemoteDataSource
import com.dominik.control.kidshield.dashboard.di.IoDispatcher
import jakarta.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface AppInfoDiffRepository {
    suspend fun downloadData(): Result<List<AppInfoDiffEntity>>
    suspend fun getAllAppInfoDiffs(): List<AppInfoDiffEntity>
    suspend fun insertAppInfoDiffs(data: List<AppInfoDiffEntity>): List<Long>
    suspend fun deleteAppInfoDiffs(data: List<AppInfoDiffEntity>): Int
    suspend fun deleteAllAppInfoDiffs()
    suspend fun getAppInfoDiffByReferenceNumber(referenceNumber: Long): AppInfoDiffEntity

    suspend fun updateLocalAppInfoDiffs(): Boolean
}

class AppInfoDiffRepositoryImpl @Inject constructor(
    private val remote: AppInfoDiffRemoteDataSource,
    private val dao: AppInfoDiffDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AppInfoDiffRepository {

    override suspend fun downloadData(): Result<List<AppInfoDiffEntity>> =
        withContext(ioDispatcher) {
            runCatching {
                remote.downloadData()
            }
        }

    override suspend fun getAllAppInfoDiffs(): List<AppInfoDiffEntity> {
        return dao.getAllAppInfoDiffs()
    }

    override suspend fun insertAppInfoDiffs(data: List<AppInfoDiffEntity>): List<Long> {
        return dao.insertAppInfoDiffs(data)
    }

    override suspend fun deleteAppInfoDiffs(data: List<AppInfoDiffEntity>): Int {
        return dao.deleteAppInfoDiffs(data)
    }

    override suspend fun deleteAllAppInfoDiffs() {
        return dao.deleteAll()
    }

    override suspend fun getAppInfoDiffByReferenceNumber(referenceNumber: Long): AppInfoDiffEntity {
        return dao.getAppInfoDiffByReferenceNumber(referenceNumber)
    }

    override suspend fun updateLocalAppInfoDiffs(): Boolean {
        val data = downloadData()
        if (data.isFailure) return false
        deleteAllAppInfoDiffs()
        data.getOrNull()?.let { insertAppInfoDiffs(it) }
        return true
    }
}
