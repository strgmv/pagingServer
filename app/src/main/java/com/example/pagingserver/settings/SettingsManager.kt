package com.example.pagingserver.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.pagingserver.network.ErrorTriggerMode
import com.example.pagingserver.network.ResponseDelayConfig
import com.example.pagingserver.network.SimulatedErrorCode
import com.example.pagingserver.network.SimulatedErrorConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {

    companion object {
        private val SERVER_PORT = intPreferencesKey("server_port")

        // Error simulation keys
        private val ERROR_ENABLED = booleanPreferencesKey("error_enabled")
        private val ERROR_CODE = stringPreferencesKey("error_code")
        private val ERROR_TRIGGER_MODE = stringPreferencesKey("error_trigger_mode")
        private val ERROR_TRIGGER_PAGE = intPreferencesKey("error_trigger_page")
        private val ERROR_TRIGGER_SIZE = intPreferencesKey("error_trigger_size")

        // Response delay keys
        private val DELAY_ENABLED = booleanPreferencesKey("delay_enabled")
        private val DELAY_MS = intPreferencesKey("delay_ms")
    }

    val serverPort: Flow<Int> = context.dataStore.data
        .catch { exception ->
            emit(emptyPreferences())
        }
        .map { preferences ->
            preferences[SERVER_PORT] ?: 8080
        }

    suspend fun getCurrentServerPort(): Int {
        val preferences = context.dataStore.data.catch { emit(emptyPreferences()) }.first()
        return preferences[SERVER_PORT] ?: 8080
    }

    suspend fun setServerPort(port: Int) {
        context.dataStore.edit { preferences ->
            preferences[SERVER_PORT] = port
        }
    }

    // --- Error Simulation Settings ---

    val errorConfig: Flow<SimulatedErrorConfig> = context.dataStore.data
        .catch { exception ->
            emit(emptyPreferences())
        }
        .map { preferences ->
            SimulatedErrorConfig(
                enabled = preferences[ERROR_ENABLED] ?: false,
                errorCode = (preferences[ERROR_CODE] ?: SimulatedErrorCode.ERROR_500.name)
                    .let { SimulatedErrorCode.entries.find { e -> e.name == it } ?: SimulatedErrorCode.ERROR_500 },
                triggerMode = (preferences[ERROR_TRIGGER_MODE] ?: ErrorTriggerMode.ALWAYS.name)
                    .let { ErrorTriggerMode.entries.find { e -> e.name == it } ?: ErrorTriggerMode.ALWAYS },
                triggerPage = preferences[ERROR_TRIGGER_PAGE] ?: 3,
                triggerSize = preferences[ERROR_TRIGGER_SIZE] ?: 10
            )
        }

    suspend fun getCurrentErrorConfig(): SimulatedErrorConfig {
        return context.dataStore.data.catch { emit(emptyPreferences()) }
            .first()
            .let { preferences ->
                SimulatedErrorConfig(
                    enabled = preferences[ERROR_ENABLED] ?: false,
                    errorCode = (preferences[ERROR_CODE] ?: SimulatedErrorCode.ERROR_500.name)
                        .let { SimulatedErrorCode.entries.find { e -> e.name == it } ?: SimulatedErrorCode.ERROR_500 },
                    triggerMode = (preferences[ERROR_TRIGGER_MODE] ?: ErrorTriggerMode.ALWAYS.name)
                        .let { ErrorTriggerMode.entries.find { e -> e.name == it } ?: ErrorTriggerMode.ALWAYS },
                    triggerPage = preferences[ERROR_TRIGGER_PAGE] ?: 3,
                    triggerSize = preferences[ERROR_TRIGGER_SIZE] ?: 10
                )
            }
    }

    suspend fun setErrorConfig(config: SimulatedErrorConfig) {
        context.dataStore.edit { preferences ->
            preferences[ERROR_ENABLED] = config.enabled
            preferences[ERROR_CODE] = config.errorCode.name
            preferences[ERROR_TRIGGER_MODE] = config.triggerMode.name
            preferences[ERROR_TRIGGER_PAGE] = config.triggerPage
            preferences[ERROR_TRIGGER_SIZE] = config.triggerSize
        }
    }

    // --- Response Delay Settings ---

    val delayConfig: Flow<ResponseDelayConfig> = context.dataStore.data
        .catch { exception ->
            emit(emptyPreferences())
        }
        .map { preferences ->
            ResponseDelayConfig(
                enabled = preferences[DELAY_ENABLED] ?: false,
                delayMs = (preferences[DELAY_MS] ?: 0).toLong()
            )
        }

    suspend fun getCurrentDelayConfig(): ResponseDelayConfig {
        return context.dataStore.data.catch { emit(emptyPreferences()) }
            .first()
            .let { preferences ->
                ResponseDelayConfig(
                    enabled = preferences[DELAY_ENABLED] ?: false,
                    delayMs = (preferences[DELAY_MS] ?: 0).toLong()
                )
            }
    }

    suspend fun setDelayConfig(config: ResponseDelayConfig) {
        context.dataStore.edit { preferences ->
            preferences[DELAY_ENABLED] = config.enabled
            preferences[DELAY_MS] = config.delayMs.toInt()
        }
    }
}
