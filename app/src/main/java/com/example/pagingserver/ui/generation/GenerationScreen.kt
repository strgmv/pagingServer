package com.example.pagingserver.ui.generation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.pagingserver.viewmodel.GenerationViewModel

@Composable
fun GenerationScreen(
    viewModel: GenerationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    var countText by rememberSaveable { mutableStateOf("10") }
    var headlineLengthText by rememberSaveable { mutableStateOf("15") }
    var bodyLengthText by rememberSaveable { mutableStateOf("500") }
    var temperatureText by rememberSaveable { mutableStateOf("0.8") }
    var temperature by rememberSaveable { mutableFloatStateOf(0.8f) }

    // Progress dialog (non-dismissable)
    if (state.isGenerating) {
        AlertDialog(
            onDismissRequest = { }, // Non-dismissable
            title = { Text("Генерация статей") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Создано ${state.progress} из ${state.total}")
                    LinearProgressIndicator(
                        progress = { 
                            if (state.total > 0) state.progress / state.total.toFloat() else 0f 
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {}, // No buttons - non-dismissable
            modifier = Modifier.fillMaxWidth(0.9f)
        )
    }

    // Success dialog
    state.generatedCount?.let { count ->
        AlertDialog(
            onDismissRequest = {
                // Reset state by setting generatedCount to null via state reset
                viewModel.resetState()
            },
            title = { Text("Генерация завершена") },
            text = { Text("Успешно сгенерировано $count статей.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetState()
                }) {
                    Text("OK")
                }
            }
        )
    }

    // Error dialog
    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = {
                viewModel.resetState()
            },
            title = { Text("Ошибка генерации") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetState()
                }) {
                    Text("OK")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Count
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Количество статей", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = countText,
                    onValueChange = { countText = it.filter { c -> c.isDigit() } },
                    label = { Text("Кол-во") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Headline length
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Длина заголовка (токены)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = headlineLengthText,
                    onValueChange = { headlineLengthText = it.filter { c -> c.isDigit() } },
                    label = { Text("Длина заголовка") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Body length
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Длина тела (токены)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = bodyLengthText,
                    onValueChange = { bodyLengthText = it.filter { c -> c.isDigit() } },
                    label = { Text("Длина тела") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Temperature
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Temperature: $temperature",
                    style = MaterialTheme.typography.titleMedium
                )
                Slider(
                    value = temperature,
                    onValueChange = { temperature = it },
                    valueRange = 0.3f..1.5f,
                    steps = 11
                )
                Text(
                    text = "0.3 → связный текст  |  0.8 → рекомендуется  |  1.5 → хаотичный",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = temperatureText,
                    onValueChange = {
                        temperatureText = it
                        it.toFloatOrNull()?.takeIf { v -> v in 0.3f..1.5f }
                            ?.let { v -> temperature = v }
                    },
                    label = { Text("Точное значение") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Generate button
        Button(
            onClick = {
                val c = countText.toIntOrNull()?.coerceIn(1, 1000) ?: 10
                val hl = headlineLengthText.toIntOrNull()?.coerceIn(1, 100) ?: 15
                val bl = bodyLengthText.toIntOrNull()?.coerceIn(1, 1000) ?: 200
                val t = temperatureText.toFloatOrNull()?.coerceIn(0.3f, 1.5f) ?: temperature

                countText = c.toString()
                headlineLengthText = hl.toString()
                bodyLengthText = bl.toString()
                temperatureText = t.toString()

                viewModel.generate(c, hl, bl, t)
            },
            enabled = !state.isGenerating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Сгенерировать")
        }
    }
}