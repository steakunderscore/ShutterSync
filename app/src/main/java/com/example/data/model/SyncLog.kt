package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fileName: String,
    val fileSize: Long,
    val fileType: String,            // ARW, CR3, JPG, NEF, DNG, etc.
    val status: String,              // "PENDING", "SYNCING", "COMPLETED", "FAILED"
    val destination: String,         // "S3", "DROPBOX", "GOOGLE_PHOTOS"
    val speedMbps: Float = 0f,
    val sha256: String = "",         // Verification checksum of whole file
    val hash100b: String = "",       // Verification checksum of first 100B
    val fileModifiedTime: Long = 0L,  // File modification date stamp
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis() // Synced at timestamp
)
