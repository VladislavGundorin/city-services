package ru.course.cityservices.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

data class UserSession(val userId: Long, val username: String, val displayName: String)
data class Service(val id: Long, val title: String, val description: String, val category: String)
enum class SyncState { PENDING, FAILED, SYNCED }
data class Notice(val id: Long, val requestLocalId: Long, val text: String, val createdAt: Instant, val isRead: Boolean)

interface AuthRepository { suspend fun login(username: String, password: String): Result<UserSession> }
interface SessionRepository {
    val sessions: StateFlow<UserSession?>
    suspend fun restore(): UserSession?
    suspend fun save(session: UserSession)
    suspend fun clear()
    val current: UserSession?
}
interface ServicesRepository { suspend fun getServices(): List<Service> }
interface RequestsRepository {
    fun observeForUser(userId: Long): Flow<List<ServiceRequest>>
    suspend fun create(userId: Long, serviceId: Long, comment: String, address: String): ServiceRequest
    suspend fun refresh(userId: Long)
}
interface NotificationsRepository {
    fun observeForUser(userId: Long): Flow<List<Notice>>
    suspend fun markRead(id: Long, userId: Long)
}
interface Analytics { fun track(event: String, params: Map<String, String> = emptyMap()) }
