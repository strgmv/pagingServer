package com.example.pagingserver.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagingserver.network.LocalServerManager
import com.example.pagingserver.settings.SettingsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServerViewModel @Inject constructor(
    private val serverManager: LocalServerManager,
    private val settingsManager: SettingsManager
) : ViewModel() {

    val port: StateFlow<Int> = settingsManager.serverPort
        .stateIn(viewModelScope, SharingStarted.Lazily, 8080)

    val isRunning: Boolean
        get() = serverManager.isRunning

    fun startServer() {
        viewModelScope.launch {
            serverManager.start(port.value)
        }
    }

    fun stopServer() {
        viewModelScope.launch {
            serverManager.stop()
        }
    }

    fun setPort(port: Int) {
        viewModelScope.launch {
            if (isRunning) {
                serverManager.stop()
            }
            settingsManager.setServerPort(port)
        }
    }
}