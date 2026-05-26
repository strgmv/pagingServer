package com.example.pagingserver.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {

    @Query("SELECT * FROM articles ORDER BY id DESC")
    fun getAllArticlesFlow(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles ORDER BY id DESC")
    suspend fun getAllArticles(): List<ArticleEntity>

    @Query("SELECT * FROM articles LIMIT :size OFFSET :offset")
    suspend fun getArticles(offset: Int, size: Int): List<ArticleEntity>

    @Query("SELECT COUNT(*) FROM articles")
    suspend fun getTotalCount(): Int

    @Insert
    suspend fun insertAll(articles: List<ArticleEntity>)

    @Query("DELETE FROM articles")
    suspend fun clearAll()

    @Query("DELETE FROM sqlite_sequence WHERE name = 'articles'")
    suspend fun resetIdSequence()
}