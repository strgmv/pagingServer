package com.example.pagingserver.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagingserver.data.ArticleRepository
import com.example.pagingserver.database.ArticleEntity
import com.example.pagingserver.data.PanoramaModelManagerGpt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GenerationViewModel @Inject constructor(
    private val repository: ArticleRepository,
    private val panoramaManager: PanoramaModelManagerGpt
) : ViewModel() {

    data class GenerationState(
        val isGenerating: Boolean = false,
        val progress: Int = 0,
        val total: Int = 0,
        val error: String? = null
    )

    private val _state = MutableStateFlow(GenerationState())
    val state: StateFlow<GenerationState> = _state.asStateFlow()

    fun generate(
        count: Int,
        headlineLength: Int,
        bodyLength: Int,
        temperature: Float
    ) {
        viewModelScope.launch {
            _state.value = GenerationState(isGenerating = true, total = count, progress = 0)

            try {
                val articles = mutableListOf<ArticleEntity>()

                repeat(count) { index ->
                    val headline = panoramaManager.generateHeadline(
                        headlineLength,
                        temperature
                    )
                    val body = panoramaManager.generateBody(
                        bodyLength,
                        temperature
                    )

                    articles.add(ArticleEntity(
                        headline = headline,
                        body = body
                    ))

                    _state.value = _state.value.copy(progress = index + 1)
                }

                repository.insertAll(articles)
                _state.value = GenerationState()
            } catch (e: Exception) {
                e.printStackTrace()
                _state.value = GenerationState(error = e.message ?: "Unknown error")
            }
        }
    }
}