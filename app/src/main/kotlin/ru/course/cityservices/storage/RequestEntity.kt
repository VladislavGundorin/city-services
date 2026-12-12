package ru.course.cityservices.storage

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

@Entity(tableName = "requests", indices = [Index(value = ["userId", "clientId"], unique = true), Index(value = ["userId", "serverId"], unique = true)])
data class RequestEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val userId: Long,
    val clientId: String?,
    val serverId: Long?,
    val serviceId: Long,
    val status: String,
    val syncState: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
)
