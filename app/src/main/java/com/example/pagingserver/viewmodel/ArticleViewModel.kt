package com.example.pagingserver.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagingserver.data.ArticleRepository
import com.example.pagingserver.database.ArticleEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ArticleViewModel @Inject constructor(
    private val repository: ArticleRepository
) : ViewModel() {

    private val _totalCount = MutableStateFlow(0)
    val totalCount: StateFlow<Int> = _totalCount.asStateFlow()

    private val _previewArticles = MutableStateFlow<List<ArticleEntity>>(emptyList())
    val previewArticles: StateFlow<List<ArticleEntity>> = _previewArticles.asStateFlow()

    init {
        observeArticles()
    }

    private fun observeArticles() {
        viewModelScope.launch {
            repository.getAllArticlesFlow().collect { articles ->
                _totalCount.value = articles.size
                _previewArticles.value = articles
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val allArticles = repository.getAllArticles()
            _totalCount.value = allArticles.size
            _previewArticles.value = allArticles
        }
    }

    fun clearDatabase() {
        viewModelScope.launch {
            repository.clearAll()
            // No need to manually refresh - Flow will emit empty list automatically
        }
    }
}