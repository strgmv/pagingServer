package com.example.pagingserver.network

import com.example.pagingserver.data.ArticleRepository
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.cio.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay

class LocalServerManager(
    private val repository: ArticleRepository
) {

    private var server: EmbeddedServer<*, *>? = null
    private val mutex = Mutex()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _currentPort = MutableStateFlow(8080)
    val currentPort: StateFlow<Int> = _currentPort

    private val _errorConfig = MutableStateFlow(SimulatedErrorConfig())
    val errorConfig = _errorConfig.asStateFlow()

    private val _delayConfig = MutableStateFlow(ResponseDelayConfig())
    val delayConfig = _delayConfig.asStateFlow()

    fun updateErrorConfig(config: SimulatedErrorConfig) {
        _errorConfig.value = config
    }

    fun updateDelayConfig(config: ResponseDelayConfig) {
        _delayConfig.value = config
    }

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
                        // --- 1. Parse and validate query parameters ---
                        val pageRaw = call.request.queryParameters["page"]
                        val sizeRaw = call.request.queryParameters["size"]

                        // Check if parameters are valid integers when provided
                        val page = pageRaw?.toIntOrNull()
                        val size = sizeRaw?.toIntOrNull()

                        // If page or size provided but not valid integers -> 400
                        if (pageRaw != null && page == null) {
                            call.respond(
                                HttpStatusCode.BadRequest,
                                ErrorResponseDto("invalid_parameter", "Parameter 'page' must be a valid integer")
                            )
                            return@get
                        }
                        if (sizeRaw != null && size == null) {
                            call.respond(
                                HttpStatusCode.BadRequest,
                                ErrorResponseDto("invalid_parameter", "Parameter 'size' must be a valid integer")
                            )
                            return@get
                        }

                        // Use defaults if not provided
                        val finalPage = page ?: 1
                        val finalSize = size ?: 10

                        // Validate ranges -> 400
                        if (finalPage < 1) {
                            call.respond(
                                HttpStatusCode.BadRequest,
                                ErrorResponseDto("invalid_page", "Parameter 'page' must be >= 1")
                            )
                            return@get
                        }
                        if (finalSize < 1 || finalSize > 100) {
                            call.respond(
                                HttpStatusCode.BadRequest,
                                ErrorResponseDto("invalid_size", "Parameter 'size' must be between 1 and 100")
                            )
                            return@get
                        }

                        // --- 2. Check simulated error ---
                        val config = _errorConfig.value
                        if (config.shouldTrigger(finalPage, finalSize)) {
                            // For 504, simulate a long delay before responding
                            if (config.errorCode == SimulatedErrorCode.ERROR_504) {
                                delay(30_000)
                            }
                            call.respond(
                                config.errorCode.httpStatusCode,
                                ErrorResponseDto(
                                    error = config.errorCode.name.lowercase(),
                                    message = "Simulated ${config.errorCode.httpStatusCode.value} error"
                                )
                            )
                            return@get
                        }

                        // --- 2.5. Apply response delay if enabled ---
                        val delayConfig = _delayConfig.value
                        if (delayConfig.enabled && delayConfig.delayMs > 0) {
                            delay(delayConfig.delayMs)
                        }

                        // --- 3. Fetch articles ---
                        try {
                            val response = repository.getArticles(
                                page = finalPage,
                                size = finalSize
                            )

                            // --- 4. Return 404 if page is empty ---
                            if (response.articles.isEmpty()) {
                                call.respond(
                                    HttpStatusCode.NotFound,
                                    ErrorResponseDto("page_not_found", "Page $finalPage contains no articles")
                                )
                                return@get
                            }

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
                                ErrorResponseDto(
                                    error = "internal_error",
                                    message = e.message ?: "Unknown error"
                                )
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
