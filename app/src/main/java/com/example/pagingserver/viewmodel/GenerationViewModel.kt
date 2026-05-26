package com.example.pagingserver.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagingserver.data.ArticleRepository
import com.example.pagingserver.database.ArticleEntity
import com.example.pagingserver.data.PanoramaModelManagerGpt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
         val error: String? = null,
         val generatedCount: Int? = null
     )

    private val _state = MutableStateFlow(GenerationState())
    val state: StateFlow<GenerationState> = _state.asStateFlow()

    private var generationJob: Job? = null

    fun generate(
        count: Int,
        headlineLength: Int,
        bodyLength: Int,
        temperature: Float
    ) {
        // Cancel any running generation
        generationJob?.cancel()

        // Set generating state directly (called from Main thread via button click).
        // Since we don't block this thread, Compose can immediately recompose and
        // show the progress dialog.
        _state.value = GenerationState(isGenerating = true, total = count, progress = 0)

        // Launch heavy work on Default dispatcher (non-blocking)
        generationJob = CoroutineScope(Dispatchers.Default).launch {
            val articles = mutableListOf<ArticleEntity>()
            try {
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
                    // Update progress on Main thread (triggers Compose recomposition)
                    withContext(Dispatchers.Main) {
                        _state.value = _state.value.copy(progress = index + 1)
                    }
                }

                // Insert on background, then update state on Main
                repository.insertAll(articles)
                withContext(Dispatchers.Main) {
                    _state.value = GenerationState(generatedCount = articles.size)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    _state.value = GenerationState(error = e.message ?: "Unknown error")
                }
            }
        }
    }

    fun resetState() {
        _state.value = GenerationState()
    }
}
