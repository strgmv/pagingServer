package com.example.pagingserver.data

import com.example.pagingserver.database.ArticleDao
import com.example.pagingserver.database.ArticleEntity
import kotlinx.coroutines.flow.Flow

class ArticleRepository(private val dao: ArticleDao) {

    data class PaginatedResponse(
        val articles: List<ArticleEntity>,
        val totalCount: Int,
        val page: Int,
        val size: Int,
        val hasNextPage: Boolean
    )

    suspend fun getArticles(page: Int, size: Int): PaginatedResponse {
        require(page >= 1) { "Page must be >= 1" }
        require(size >= 1) { "Size must be >= 1" }

        val offset = (page - 1) * size
        val articles = dao.getArticles(offset, size)
        val totalCount = dao.getTotalCount()

        return PaginatedResponse(
            articles = articles,
            totalCount = totalCount,
            page = page,
            size = size,
            hasNextPage = offset + articles.size < totalCount
        )
    }

    suspend fun insertAll(articles: List<ArticleEntity>) {
        dao.insertAll(articles)
    }

    suspend fun clearAll() {
        dao.clearAll()
        dao.resetIdSequence()
    }

    suspend fun getTotalCount(): Int {
        return dao.getTotalCount()
    }

    suspend fun getAllArticles(): List<ArticleEntity> {
        return dao.getAllArticles()
    }

    fun getAllArticlesFlow(): Flow<List<ArticleEntity>> {
        return dao.getAllArticlesFlow()
    }
}