package ru.course.cityservices.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: RequestEntity): Long

    @Query(value = "SELECT * FROM requests WHERE userId = :userId ORDER BY createdAt DESC")
    fun forUser(userId: Long): Flow<List<RequestEntity>>

    @Query("SELECT * FROM requests WHERE userId = :userId AND syncState != 'SYNCED'")
    suspend fun pendingForUser(userId: Long): List<RequestEntity>

    @Query("SELECT * FROM requests WHERE userId = :userId AND clientId = :clientId LIMIT 1")
    suspend fun byClientId(userId: Long, clientId: String): RequestEntity?

    @Query("SELECT * FROM requests WHERE userId = :userId AND serverId = :serverId LIMIT 1")
    suspend fun byServerId(userId: Long, serverId: Long): RequestEntity?

    @Query(value = "DELETE FROM requests")
    suspend fun clear()
}
