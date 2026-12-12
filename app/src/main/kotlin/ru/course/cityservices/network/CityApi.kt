package ru.course.cityservices.network

import ru.course.cityservices.model.RequestDto
import ru.course.cityservices.model.ServiceDto

interface CityApi {

    suspend fun login(username: String, password: String): AuthResponse

    suspend fun getServices(): List<ServiceDto>

    suspend fun getRequests(userId: Long): List<RequestDto>

    suspend fun createRequest(
        userId: Long,
        serviceId: Long,
        comment: String,
        address: String,
        clientId: String,
    ): RequestDto
}

data class AuthResponse(
    val success: Boolean,
    val userId: Long,
    val displayName: String,
    val error: String? = null
)
