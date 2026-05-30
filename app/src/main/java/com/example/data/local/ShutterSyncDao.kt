package com.example.data.local

import androidx.room.*
import com.example.data.model.CardProfile
import com.example.data.model.CloudConfig
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow

@Dao
interface ShutterSyncDao {

    // Card Profiles
    @Query("SELECT * FROM card_profiles ORDER BY createdAt DESC")
    fun getAllCardProfiles(): Flow<List<CardProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardProfile(profile: CardProfile): Long

    @Update
    suspend fun updateCardProfile(profile: CardProfile)

    @Delete
    suspend fun deleteCardProfile(profile: CardProfile)

    @Query("SELECT * FROM card_profiles WHERE volumeId = :volumeId LIMIT 1")
    suspend fun getCardProfileByVolume(volumeId: String): CardProfile?

    // Sync Logs
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC")
    fun getAllSyncLogs(): Flow<List<SyncLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncLog(log: SyncLog): Long

    @Update
    suspend fun updateSyncLog(log: SyncLog)

    @Query("DELETE FROM sync_logs")
    suspend fun clearAllSyncLogs()

    @Query("SELECT COUNT(*) FROM sync_logs WHERE status = 'COMPLETED'")
    fun getCompletedLogsCount(): Flow<Int>

    // Cloud Configurations (id = 1)
    @Query("SELECT * FROM cloud_configs WHERE id = 1 LIMIT 1")
    fun getCloudConfigFlow(): Flow<CloudConfig?>

    @Query("SELECT * FROM cloud_configs WHERE id = 1 LIMIT 1")
    suspend fun getCloudConfigValue(): CloudConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCloudConfig(config: CloudConfig): Long
}
