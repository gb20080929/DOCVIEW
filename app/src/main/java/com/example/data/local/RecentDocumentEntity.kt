package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_documents")
data class RecentDocumentEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val extension: String,
    val categoryName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isEncrypted: Boolean = false,
    val isStarred: Boolean = false,
    val lastOpenedAt: Long = System.currentTimeMillis(),
    val lastPage: Int = 0,
    val totalPages: Int = 0,
)
