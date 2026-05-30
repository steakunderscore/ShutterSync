package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "card_profiles")
data class CardProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val volumeId: String,          // Unique ID of the SD Card or SAF tree URL
    val label: String,             // Custom label (e.g., "Sony A7R V - Card A")
    val destinationType: String,   // "S3", "DROPBOX", "GOOGLE_PHOTOS"
    val destinationBucketOrPath: String, // Bucket name, folder path, or album ID
    val isAutoSyncEnabled: Boolean = true,
    val lastSyncTime: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
