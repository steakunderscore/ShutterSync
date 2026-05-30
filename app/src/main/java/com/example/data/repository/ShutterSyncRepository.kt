package com.example.data.repository

import com.example.data.local.ShutterSyncDao
import com.example.data.model.CardProfile
import com.example.data.model.CloudConfig
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow

class ShutterSyncRepository(private val dao: ShutterSyncDao) {

    // Card Profiles
    val allCardProfiles: Flow<List<CardProfile>> = dao.getAllCardProfiles()

    suspend fun getCardProfileByVolume(volumeId: String): CardProfile? {
        return dao.getCardProfileByVolume(volumeId)
    }

    suspend fun saveCardProfile(profile: CardProfile) {
        dao.insertCardProfile(profile)
    }

    suspend fun updateCardProfile(profile: CardProfile) {
        dao.updateCardProfile(profile)
    }

    suspend fun deleteCardProfile(profile: CardProfile) {
        dao.deleteCardProfile(profile)
    }

    // Sync Logs
    val allSyncLogs: Flow<List<SyncLog>> = dao.getAllSyncLogs()
    val completedCount: Flow<Int> = dao.getCompletedLogsCount()

    suspend fun addSyncLog(log: SyncLog): Long {
        return dao.insertSyncLog(log)
    }

    suspend fun updateSyncLog(log: SyncLog) {
        dao.updateSyncLog(log)
    }

    suspend fun clearLogs() {
        dao.clearAllSyncLogs()
    }

    // Cloud Configurations
    val cloudConfig: Flow<CloudConfig?> = dao.getCloudConfigFlow()

    suspend fun getCloudConfigValue(): CloudConfig {
        return dao.getCloudConfigValue() ?: CloudConfig()
    }

    suspend fun saveCloudConfig(config: CloudConfig) {
        dao.saveCloudConfig(config)
    }
}
