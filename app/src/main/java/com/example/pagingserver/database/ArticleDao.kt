package com.example.pagingserver.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ArticleDao {

    @Query("SELECT * FROM articles LIMIT :size OFFSET :offset")
    suspend fun getArticles(offset: Int, size: Int): List<ArticleEntity>

    @Query("SELECT COUNT(*) FROM articles")
    suspend fun getTotalCount(): Int

    @Insert
    suspend fun insertAll(articles: List<ArticleEntity>)

    @Query("DELETE FROM articles")
    suspend fun clearAll()
}