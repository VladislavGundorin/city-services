package ru.course.cityservices.domain

enum class RequestStatus(val title: String) {
    CREATED(title = "Создана"),

    ACCEPTED(title = "Принята"),

    IN_PROGRESS(title = "В работе"),

    DONE(title = "Выполнена"),
    ;

    fun next(): RequestStatus? = when (this) {
        CREATED -> ACCEPTED
        ACCEPTED -> IN_PROGRESS
        IN_PROGRESS -> DONE
        DONE -> null
    }

    companion object {

        fun fromTitle(title: String): RequestStatus? =
            entries.firstOrNull { entry -> entry.title == title }
    }
}

data class ServiceRequest(
    val localId: Long,
    val serverId: Long?,
    val userId: Long,
    val serviceId: Long,
    val status: RequestStatus,
    val syncState: SyncState,
    val comment: String,
    val address: String,
    val createdAt: kotlin.time.Instant,
)

object StatusRules {

    fun allowedTransitions(from: RequestStatus): List<RequestStatus> =
        listOfNotNull(element = from.next())

    fun isTerminal(status: RequestStatus): Boolean = status == RequestStatus.DONE

    fun isForwardTransition(from: RequestStatus, to: RequestStatus): Boolean = to.ordinal > from.ordinal
}
