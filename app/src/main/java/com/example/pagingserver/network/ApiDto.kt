package com.example.pagingserver.network

import com.example.pagingserver.database.ArticleEntity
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

fun ArticleEntity.toDto(): ArticleDto = ArticleDto(
    id = id,
    headline = headline,
    body = body
)