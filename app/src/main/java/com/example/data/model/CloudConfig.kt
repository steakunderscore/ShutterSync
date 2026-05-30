package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cloud_configs")
data class CloudConfig(
    @PrimaryKey val id: Int = 1, // Single active configuration state
    
    // AWS S3
    val s3AccessKey: String = "",
    val s3SecretKey: String = "",
    val s3Bucket: String = "",
    val s3Region: String = "us-east-1",
    val s3PathPrefix: String = "raws/",
    
    // Dropbox
    val dropboxToken: String = "",
    val dropboxFolderPath: String = "/ShutterSync",
    
    // Google Photos
    val googlePhotosAlbum: String = "ShutterSync Raw Library",
    val isGooglePhotosAuthenticated: Boolean = false,
    
    // Settings
    val wifiOnly: Boolean = true,
    val verifySha256: Boolean = true,
    val deleteFromCardOnSuccess: Boolean = false,
    val onlySyncNewPhotos: Boolean = true
)
