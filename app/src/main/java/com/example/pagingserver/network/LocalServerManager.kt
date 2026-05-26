package com.example.pagingserver.network

import com.example.pagingserver.data.ArticleRepository
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.cio.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class LocalServerManager(
    private val repository: ArticleRepository
) {

    private var server: EmbeddedServer<*, *>? = null
    private val mutex = Mutex()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _currentPort = MutableStateFlow(8080)
    val currentPort: StateFlow<Int> = _currentPort

    suspend fun start(port: Int) {
        mutex.withLock {
            if (_isRunning.value) return

            _currentPort.value = port
            _isRunning.value = true

            server = embeddedServer(
                CIO,
                port = port,
                host = "0.0.0.0"
            ) {
                install(ContentNegotiation) {
                    json()
                }

                routing {
                    get("/articles") {
                        val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
                        val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

                        val clampedPage = page.coerceAtLeast(1)
                        val clampedSize = size.coerceIn(1, 100)

                        try {
                            val response = repository.getArticles(
                                page = clampedPage,
                                size = clampedSize
                            )

                            call.respond(
                                HttpStatusCode.OK,
                                PaginatedResponseDto(
                                    articles = response.articles.map { it.toDto() },
                                    totalCount = response.totalCount,
                                    page = response.page,
                                    size = response.size,
                                    hasNextPage = response.hasNextPage
                                )
                            )
                        } catch (e: Exception) {
                            call.respond(
                                HttpStatusCode.InternalServerError,
                                mapOf("error" to (e.message ?: "Unknown error"))
                            )
                        }
                    }
                }
            }.also { it.start() }
        }
    }

    suspend fun stop() {
        mutex.withLock {
            server?.stop()
            server = null
            _isRunning.value = false
        }
    }
}