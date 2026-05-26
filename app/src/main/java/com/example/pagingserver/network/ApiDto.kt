package com.example.pagingserver.network

import com.example.pagingserver.database.ArticleEntity
import io.ktor.http.*
import kotlinx.serialization.Serializable

@Serializable
data class ArticleDto(
    val id: Long,
    val headline: String,
    val body: String
)

@Serializable
data class PaginatedResponseDto(
    val articles: List<ArticleDto>,
    val totalCount: Int,
    val page: Int,
    val size: Int,
    val hasNextPage: Boolean
)

@Serializable
data class ErrorResponseDto(
    val error: String,
    val message: String
)

@Serializable
enum class SimulatedErrorCode {
    ERROR_500,  // Internal Server Error
    ERROR_502,  // Bad Gateway
    ERROR_503,  // Service Unavailable
    ERROR_504   // Gateway Timeout
}

val SimulatedErrorCode.httpStatusCode: HttpStatusCode
    get() = when (this) {
        SimulatedErrorCode.ERROR_500 -> HttpStatusCode.InternalServerError
        SimulatedErrorCode.ERROR_502 -> HttpStatusCode.BadGateway
        SimulatedErrorCode.ERROR_503 -> HttpStatusCode.ServiceUnavailable
        SimulatedErrorCode.ERROR_504 -> HttpStatusCode.GatewayTimeout
    }

@Serializable
enum class ErrorTriggerMode {
    ALWAYS,           // ошибка на каждый запрос
    SPECIFIC_PAGE     // ошибка только при определённых page/size
}

@Serializable
data class SimulatedErrorConfig(
    val enabled: Boolean = false,
    val errorCode: SimulatedErrorCode = SimulatedErrorCode.ERROR_500,
    val triggerMode: ErrorTriggerMode = ErrorTriggerMode.ALWAYS,
    val triggerPage: Int = 3,
    val triggerSize: Int = 10
) {
    fun shouldTrigger(page: Int, size: Int): Boolean {
        if (!enabled) return false
        return when (triggerMode) {
            ErrorTriggerMode.ALWAYS -> true
            ErrorTriggerMode.SPECIFIC_PAGE -> page == triggerPage && size == triggerSize
        }
    }
}

@Serializable
data class ResponseDelayConfig(
    val enabled: Boolean = false,
    val delayMs: Long = 0L
)

fun ArticleEntity.toDto(): ArticleDto = ArticleDto(
    id = id,
    headline = headline,
    body = body
)
