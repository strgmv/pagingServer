package com.example.pagingserver.di

import android.content.Context
import com.example.pagingserver.data.ArticleRepository
import com.example.pagingserver.data.PanoramaModelManagerGpt
import com.example.pagingserver.database.AppDatabase
import com.example.pagingserver.database.ArticleDao
import com.example.pagingserver.network.LocalServerManager
import com.example.pagingserver.settings.SettingsManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }

    @Provides
    @Singleton
    fun provideArticleDao(database: AppDatabase): ArticleDao {
        return database.articleDao()
    }

    @Provides
    @Singleton
    fun provideSettingsManager(@ApplicationContext context: Context): SettingsManager {
        return SettingsManager(context)
    }

    @Provides
    @Singleton
    fun providePanoramaManager(@ApplicationContext context: Context): PanoramaModelManagerGpt {
        return PanoramaModelManagerGpt(context)
    }

    @Provides
    @Singleton
    fun provideArticleRepository(dao: ArticleDao): ArticleRepository {
        return ArticleRepository(dao)
    }

    @Provides
    @Singleton
    fun provideServerManager(repository: ArticleRepository): LocalServerManager {
        return LocalServerManager(repository)
    }
}