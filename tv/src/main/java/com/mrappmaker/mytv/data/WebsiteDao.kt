package com.mrappmaker.mytv.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WebsiteDao {
    @Query("SELECT * FROM website_entries ORDER BY id DESC")
    fun getAll(): Flow<List<WebsiteEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WebsiteEntry)

    @Delete
    suspend fun delete(entry: WebsiteEntry)
}
