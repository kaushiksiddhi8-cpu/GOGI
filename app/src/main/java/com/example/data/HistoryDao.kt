package com.example.data

import kotlinx.coroutines.flow.Flow

interface HistoryDao {
    suspend fun insert(entity: HistoryEntity)
    fun getAllHistory(): Flow<List<HistoryEntity>>
    suspend fun deleteById(id: String)
    suspend fun clearAll()
}
