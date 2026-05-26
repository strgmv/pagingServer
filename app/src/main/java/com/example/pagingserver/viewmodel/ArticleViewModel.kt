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
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val count = repository.getTotalCount()
            _totalCount.value = count

            val response = repository.getArticles(page = 1, size = 5)
            _previewArticles.value = response.articles
        }
    }

    fun clearDatabase() {
        viewModelScope.launch {
            repository.clearAll()
            refresh()
        }
    }
}