package com.example.pagingserver.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagingserver.network.ErrorTriggerMode
import com.example.pagingserver.network.LocalServerManager
import com.example.pagingserver.network.ResponseDelayConfig
import com.example.pagingserver.network.SimulatedErrorCode
import com.example.pagingserver.network.SimulatedErrorConfig
import com.example.pagingserver.service.ServerService
import com.example.pagingserver.settings.SettingsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val serverManager: LocalServerManager,
    private val settingsManager: SettingsManager
) : ViewModel() {

    val port: Flow<Int> = settingsManager.serverPort

    val isRunning: StateFlow<Boolean> = serverManager.isRunning

    val errorConfig: Flow<SimulatedErrorConfig> = settingsManager.errorConfig

    val delayConfig: Flow<ResponseDelayConfig> = settingsManager.delayConfig

    fun startServer(port: Int? = null) {
        val intent = ServerService.newStartIntent(context, port)
        context.startForegroundService(intent)
    }

    fun stopServer() {
        val intent = ServerService.newStopIntent(context)
        context.startService(intent)
    }

    fun setPort(port: Int) {
        viewModelScope.launch {
            settingsManager.setServerPort(port)
        }
    }

    fun setErrorConfig(config: SimulatedErrorConfig) {
        viewModelScope.launch {
            settingsManager.setErrorConfig(config)
            serverManager.updateErrorConfig(config)
        }
    }

    fun setErrorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentErrorConfig()
            setErrorConfig(current.copy(enabled = enabled))
        }
    }

    fun setErrorCode(errorCode: SimulatedErrorCode) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentErrorConfig()
            setErrorConfig(current.copy(errorCode = errorCode))
        }
    }

    fun setTriggerMode(triggerMode: ErrorTriggerMode) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentErrorConfig()
            setErrorConfig(current.copy(triggerMode = triggerMode))
        }
    }

    fun setTriggerPage(page: Int) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentErrorConfig()
            setErrorConfig(current.copy(triggerPage = page))
        }
    }

    fun setTriggerSize(size: Int) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentErrorConfig()
            setErrorConfig(current.copy(triggerSize = size))
        }
    }

    // --- Delay ---

    fun setDelayConfig(config: ResponseDelayConfig) {
        viewModelScope.launch {
            settingsManager.setDelayConfig(config)
            serverManager.updateDelayConfig(config)
        }
    }

    fun setDelayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentDelayConfig()
            setDelayConfig(current.copy(enabled = enabled))
        }
    }

    fun setDelayMs(delayMs: Long) {
        viewModelScope.launch {
            val current = settingsManager.getCurrentDelayConfig()
            setDelayConfig(current.copy(delayMs = delayMs))
        }
    }
}
