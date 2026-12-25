package com.example.data.repository

import com.example.data.local.RecentDocumentDao
import com.example.data.local.RecentDocumentEntity
import com.example.data.model.DocumentMeta
import kotlinx.coroutines.flow.Flow

class RecentDocsRepository(private val dao: RecentDocumentDao) {
    val recentDocuments: Flow<List<RecentDocumentEntity>> = dao.observeAll()

    suspend fun recordOpen(meta: DocumentMeta, totalPages: Int = 0) {
        val existing = dao.getByUri(meta.uriString)
        dao.upsert(
            RecentDocumentEntity(
                uriString = meta.uriString,
                displayName = meta.displayName,
                extension = meta.extension,
                categoryName = meta.category.name,
                mimeType = meta.mimeType,
                sizeBytes = meta.sizeBytes,
                isEncrypted = meta.wasEncrypted || (existing?.isEncrypted == true),
                isStarred = existing?.isStarred ?: false,
                lastOpenedAt = System.currentTimeMillis(),
                lastPage = existing?.lastPage ?: 0,
                totalPages = if (totalPages > 0) totalPages else (existing?.totalPages ?: 0),
            )
        )
    }

    suspend fun toggleStar(uriString: String, currentlyStarred: Boolean) {
        dao.setStarred(uriString, !currentlyStarred)
    }

    suspend fun updateProgress(uriString: String, page: Int, totalPages: Int) {
        dao.updateProgress(uriString, page, totalPages)
    }

    suspend fun markEncrypted(uriString: String, encrypted: Boolean) {
        dao.setEncrypted(uriString, encrypted)
    }

    suspend fun remove(uriString: String) {
        dao.deleteByUri(uriString)
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }
}
