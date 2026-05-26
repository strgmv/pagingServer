package com.example.pagingserver.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pagingserver.network.LocalServerManager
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
}