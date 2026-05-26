package com.example.pagingserver.ui.generation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

    var countText by remember { mutableStateOf("10") }
    var headlineLengthText by remember { mutableStateOf("15") }
    var bodyLengthText by remember { mutableStateOf("200") }
    var temperatureText by remember { mutableStateOf("1.0") }
    var temperature by remember { mutableFloatStateOf(1.0f) }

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
                    valueRange = 0.1f..2.0f,
                    steps = 18
                )
                Text(
                    text = "0.1 → связный текст  |  1.0 → стандарт  |  2.0 → хаотичный",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = temperatureText,
                    onValueChange = {
                        temperatureText = it
                        it.toFloatOrNull()?.takeIf { v -> v in 0.1f..2.0f }
                            ?.let { v -> temperature = v }
                    },
                    label = { Text("Точное значение") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Progress
        if (state.isGenerating) {
            LinearProgressIndicator(
                progress = { if (state.total > 0) state.progress / state.total.toFloat() else 0f },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "${state.progress}/${state.total}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        // Error
        state.error?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = error,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        // Generate button
        Button(
            onClick = {
                val c = countText.toIntOrNull()?.coerceIn(1, 1000) ?: 10
                val hl = headlineLengthText.toIntOrNull()?.coerceIn(1, 100) ?: 15
                val bl = bodyLengthText.toIntOrNull()?.coerceIn(1, 1000) ?: 200
                val t = temperatureText.toFloatOrNull()?.coerceIn(0.1f, 2.0f) ?: temperature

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