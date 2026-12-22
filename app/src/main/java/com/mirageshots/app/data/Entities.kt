package com.mirageshots.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val iconName: String,
    val accentHex: Long,
    val isSmartFolder: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(tableName = "screenshots")
data class ScreenshotEntity(
    @PrimaryKey val id: String,
    val uriString: String,
    val displayName: String,
    val folderId: String,
    val capturedAtMillis: Long,
    val width: Int,
    val height: Int,
    val aiDescription: String,
    val ocrText: String,
    val ocrLinesJson: String,
    val objectsJson: String,
    val relationshipsJson: String,
    val categoryConfidence: Float,
    val inferenceTimeMs: Long,
    val backendLabel: String,
    val isStarred: Boolean = false
)
