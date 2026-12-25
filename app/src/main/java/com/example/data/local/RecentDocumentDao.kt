package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentDocumentDao {
    @Query("SELECT * FROM recent_documents ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<RecentDocumentEntity>>

    @Query("SELECT * FROM recent_documents WHERE uriString = :uriString LIMIT 1")
    suspend fun getByUri(uriString: String): RecentDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentDocumentEntity)

    @Query("UPDATE recent_documents SET isStarred = :starred WHERE uriString = :uriString")
    suspend fun setStarred(uriString: String, starred: Boolean)

    @Query("UPDATE recent_documents SET lastPage = :page, totalPages = :totalPages WHERE uriString = :uriString")
    suspend fun updateProgress(uriString: String, page: Int, totalPages: Int)

    @Query("UPDATE recent_documents SET isEncrypted = :encrypted WHERE uriString = :uriString")
    suspend fun setEncrypted(uriString: String, encrypted: Boolean)

    @Query("DELETE FROM recent_documents WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)

    @Query("DELETE FROM recent_documents")
    suspend fun deleteAll()
}
