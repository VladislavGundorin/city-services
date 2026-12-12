package ru.course.cityservices.core

import android.content.Context
import android.util.Log
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.course.cityservices.data.*
import ru.course.cityservices.analytic.AnalyticsTracker
import ru.course.cityservices.domain.*
import ru.course.cityservices.network.FakeApi
import ru.course.cityservices.storage.AppDatabase
import ru.course.cityservices.storage.SessionStore

class AppContainer(context: Context) {
    private val api = FakeApi()
    private val db = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "city-services.db")
        .addMigrations(AppDatabase.MIGRATION_1_2).build()
    val session: SessionRepository = DataStoreSessionRepository(SessionStore(context.applicationContext))
    val auth: AuthRepository = ApiAuthRepository(api)
    val services: ServicesRepository = ApiServicesRepository(api)
    val requests: RequestsRepository = RoomRequestsRepository(api, db)
    val notifications: NotificationsRepository = RoomNotificationsRepository(db.notificationDao())
    val analytics: Analytics = AnalyticsTracker()
    val actions = AppActions(auth, session, services, requests, notifications, analytics)
    val sync = SyncCoordinator(actions)
}

class AppActions(
    private val auth: AuthRepository,
    val session: SessionRepository,
    private val services: ServicesRepository,
    val requests: RequestsRepository,
    val notifications: NotificationsRepository,
    private val analytics: Analytics,
) {
    suspend fun login(username: String, password: String): Result<UserSession> = auth.login(username, password).onSuccess {
        session.save(it)
        analytics.track("login_success")
    }
    suspend fun logout() { session.clear(); analytics.track("logout") }
    suspend fun catalog(): List<Service> = services.getServices()
    suspend fun create(serviceId: Long, comment: String, address: String): Result<ServiceRequest> = runCatching {
        val errors = RequestValidator.validate(comment, address)
        if (errors.isNotEmpty()) error(errors.joinToString("\n"))
        val user = session.current ?: error("Войдите в приложение")
        requests.create(user.userId, serviceId, comment, address).also { analytics.track("request_created") }
    }
    suspend fun refresh() { session.current?.let { requests.refresh(it.userId) } }
}

class SyncCoordinator(private val actions: AppActions) {
    private var job: Job? = null
    fun start(scope: CoroutineScope) {
        if (job?.isActive == true) return
        job = scope.launch {
            while (isActive) {
                try { actions.refresh() } catch (_: Exception) { /* Следующая попытка по таймеру */ }
                delay(30_000)
            }
        }
    }
    fun stop() { job?.cancel(); job = null }
}
