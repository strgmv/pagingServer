package com.example.pagingserver.network

import com.example.pagingserver.data.ArticleRepository
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class LocalServerManager(
    private val repository: ArticleRepository
) {

    private var server: EmbeddedServer<*, *>? = null
    private val mutex = Mutex()

    val isRunning: Boolean
        get() = server != null

    suspend fun start(port: Int) {
        mutex.withLock {
            if (isRunning) return

            server = io.ktor.server.netty.embeddedServer(
                factory = Netty,
                port = port,
                module = {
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
                }
            )
        }
    }

    suspend fun stop() {
        mutex.withLock {
            server?.stop()
            server = null
        }
    }
}