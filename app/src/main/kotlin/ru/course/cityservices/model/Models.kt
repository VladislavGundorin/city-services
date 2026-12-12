package ru.course.cityservices.model

import kotlin.time.Instant

data class ServiceDto(
    val id: Long,
    val title: String,
    val description: String,
    val category: String
)

data class RequestDto(
    val id: Long,
    val clientId: String? = null,
    val userId: Long,
    val serviceId: Long,
    val status: String,
    val comment: String,
    val address: String,
    val createdAt: Instant,
)

data class NotificationItem(
    val id: Long,
    val requestId: Long,
    val text: String,
    val createdAt: Instant,
    var isRead: Boolean = false,
)
