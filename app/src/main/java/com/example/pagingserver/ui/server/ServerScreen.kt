package com.example.pagingserver.ui.server

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.pagingserver.viewmodel.ServerViewModel

@Composable
fun ServerScreen(
    viewModel: ServerViewModel = hiltViewModel()
) {
    val port by viewModel.port.collectAsState(initial = 8080)
    val isRunning by remember { derivedStateOf { viewModel.isRunning } }

    var portText by remember { mutableStateOf(port.toString()) }

    LaunchedEffect(port) {
        portText = port.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Status card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Статус",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val (color, statusText) = if (isRunning) {
                        MaterialTheme.colorScheme.primary to "Запущен"
                    } else {
                        MaterialTheme.colorScheme.error to "Остановлен"
                    }

                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Text(statusText, style = MaterialTheme.typography.bodyLarge)
                }
                if (isRunning) {
                    Text(
                        text = "http://127.0.0.1:$port/articles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Port card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Порт",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter { c -> c.isDigit() } },
                    label = { Text("Порт сервера") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        portText.toIntOrNull()?.takeIf { it in 1024..65535 }
                            ?.let { viewModel.setPort(it) }
                    },
                    enabled = portText.toIntOrNull() in 1024..65535 && !isRunning,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Применить")
                }
            }
        }

        // Control button
        val label = if (isRunning) "Остановить сервер" else "Запустить сервер"
        val buttonColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

        Button(
            onClick = {
                if (isRunning) viewModel.stopServer()
                else viewModel.startServer(port)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
        ) {
            Text(label)
        }
    }
}