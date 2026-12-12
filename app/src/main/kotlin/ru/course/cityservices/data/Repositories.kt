package ru.course.cityservices.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.course.cityservices.domain.*
import ru.course.cityservices.network.CityApi
import ru.course.cityservices.storage.*
import java.util.UUID
import kotlin.time.Clock

class ApiAuthRepository(private val api: CityApi) : AuthRepository {
    override suspend fun login(username: String, password: String): Result<UserSession> = runCatching {
        val response = api.login(username, password)
        if (!response.success) error(response.error ?: "Ошибка входа")
        UserSession(response.userId, username, response.displayName)
    }
}

class DataStoreSessionRepository(private val store: SessionStore) : SessionRepository {
    private val _sessions = MutableStateFlow<UserSession?>(null)
    override val sessions = _sessions.asStateFlow()
    override val current get() = _sessions.value
    override suspend fun restore(): UserSession? = store.load()?.let {
        UserSession(it.userId, it.username, it.displayName).also { user -> _sessions.value = user }
    }
    override suspend fun save(session: UserSession) {
        store.save(session.username, session.userId, session.displayName)
        _sessions.value = session
    }
    override suspend fun clear() { store.clear(); _sessions.value = null }
}

class ApiServicesRepository(private val api: CityApi) : ServicesRepository {
    private var cached: List<Service> = emptyList()
    override suspend fun getServices(): List<Service> = try {
        api.getServices().map { Service(it.id, it.title, it.description, it.category) }.also { cached = it }
    } catch (error: java.io.IOException) {
        if (cached.isEmpty()) throw error else cached
    }
}

class RoomNotificationsRepository(private val dao: NotificationDao) : NotificationsRepository {
    override fun observeForUser(userId: Long): Flow<List<Notice>> = dao.forUser(userId).map { rows ->
        rows.map { Notice(it.id, it.requestLocalId, "Статус заявки: ${it.fromStatus} → ${it.toStatus}", it.createdAt, it.isRead) }
    }
    override suspend fun markRead(id: Long, userId: Long) = dao.markRead(id, userId)
}

class RoomRequestsRepository(private val api: CityApi, private val db: AppDatabase) : RequestsRepository {
    private val dao get() = db.requestDao()
    private val mutex = Mutex()
    override fun observeForUser(userId: Long): Flow<List<ServiceRequest>> = dao.forUser(userId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(userId: Long, serviceId: Long, comment: String, address: String): ServiceRequest = mutex.withLock {
        val row = RequestEntity(userId = userId, clientId = UUID.randomUUID().toString(), serverId = null,
            serviceId = serviceId, status = RequestStatus.CREATED.title, syncState = SyncState.PENDING.name,
            comment = comment, address = address, createdAt = Clock.System.now())
        val id = dao.insert(row)
        send(row.copy(localId = id))
        return (dao.byClientId(userId, row.clientId!!) ?: row.copy(localId = id)).toDomain()
    }

    private suspend fun send(row: RequestEntity) {
        try {
            val response = api.createRequest(row.userId, row.serviceId, row.comment, row.address, row.clientId ?: return)
            dao.insert(row.copy(serverId = response.id, status = response.status, syncState = SyncState.SYNCED.name))
        } catch (_: java.io.IOException) {
            dao.insert(row.copy(syncState = SyncState.FAILED.name))
        }
    }

    override suspend fun refresh(userId: Long) = mutex.withLock {
        val server = api.getRequests(userId)
        db.withTransaction {
            for (remote in server) {
                val previous = remote.clientId?.let { dao.byClientId(userId, it) } ?: dao.byServerId(userId, remote.id)
                if (previous == null) {
                    dao.insert(RequestEntity(userId = userId, clientId = remote.clientId, serverId = remote.id,
                        serviceId = remote.serviceId, status = remote.status, syncState = SyncState.SYNCED.name,
                        comment = remote.comment, address = remote.address, createdAt = remote.createdAt))
                } else {
                    val localStatus = RequestStatus.fromTitle(previous.status)
                        ?: error("Неизвестный локальный статус: ${previous.status}")
                    val serverStatus = RequestStatus.fromTitle(remote.status)
                        ?: error("Неизвестный статус сервера: ${remote.status}")
                    val advanced = StatusRules.isForwardTransition(localStatus, serverStatus)
                    dao.insert(previous.copy(serverId = remote.id,
                        status = if (advanced) remote.status else previous.status,
                        syncState = SyncState.SYNCED.name))
                    if (advanced && previous.serverId != null) {
                        db.notificationDao().insert(NotificationEntity(userId = userId, requestLocalId = previous.localId,
                            fromStatus = previous.status, toStatus = remote.status, createdAt = Clock.System.now()))
                    }
                }
            }
        }
        dao.pendingForUser(userId).forEach { send(it) }
    }
}

private fun RequestEntity.toDomain() = ServiceRequest(localId, serverId, userId, serviceId,
    RequestStatus.fromTitle(status) ?: error("Неизвестный статус: $status"),
    SyncState.valueOf(syncState), comment, address, createdAt)
