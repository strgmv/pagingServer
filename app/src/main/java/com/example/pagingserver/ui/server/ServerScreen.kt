package com.example.pagingserver.ui.server

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.pagingserver.network.ErrorTriggerMode
import com.example.pagingserver.network.SimulatedErrorCode
import com.example.pagingserver.network.ResponseDelayConfig
import com.example.pagingserver.network.SimulatedErrorConfig
import com.example.pagingserver.viewmodel.ServerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerScreen(
    viewModel: ServerViewModel = hiltViewModel()
) {
    val port by viewModel.port.collectAsState(initial = 8080)
    val isRunning by viewModel.isRunning.collectAsState()
    val errorConfig by viewModel.errorConfig.collectAsState(initial = SimulatedErrorConfig())
    val delayConfig by viewModel.delayConfig.collectAsState(initial = ResponseDelayConfig())

    // Local state for all text inputs to avoid losing focus on every keystroke
    var portText by remember { mutableStateOf(port.toString()) }
    var delayMsText by remember { mutableStateOf("") }
    var triggerPageText by remember { mutableStateOf("") }
    var triggerSizeText by remember { mutableStateOf("") }

    // Sync from config when config changes externally
    LaunchedEffect(port) { portText = port.toString() }
    LaunchedEffect(delayConfig.delayMs) { delayMsText = delayConfig.delayMs.toString() }
    LaunchedEffect(errorConfig.triggerPage) { triggerPageText = errorConfig.triggerPage.toString() }
    LaunchedEffect(errorConfig.triggerSize) { triggerSizeText = errorConfig.triggerSize.toString() }

    // Focus requesters for saving on focus lost
    val delayFocusRequester = remember { FocusRequester() }
    val pageFocusRequester = remember { FocusRequester() }
    val sizeFocusRequester = remember { FocusRequester() }

    var delayFocused by remember { mutableStateOf(false) }
    var pageFocused by remember { mutableStateOf(false) }
    var sizeFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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

        // Response Delay card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Задержка ответа",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Включить",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(
                        checked = delayConfig.enabled,
                        onCheckedChange = { viewModel.setDelayEnabled(it) }
                    )
                }

                if (delayConfig.enabled) {
                    OutlinedTextField(
                        value = delayMsText,
                        onValueChange = { delayMsText = it },
                        label = { Text("Задержка (мс)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(delayFocusRequester)
                            .onFocusChanged { focusState ->
                                val wasFocused = delayFocused
                                delayFocused = focusState.isFocused
                                // Save when focus is lost
                                if (!focusState.isFocused && wasFocused) {
                                    delayMsText.toLongOrNull()?.takeIf { n -> n >= 0 }
                                        ?.let { viewModel.setDelayMs(it) }
                                }
                            },
                    )
                }
            }
        }

        // Error Simulation card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Имитация ошибок",
                    style = MaterialTheme.typography.titleMedium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Включить",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(
                        checked = errorConfig.enabled,
                        onCheckedChange = { viewModel.setErrorEnabled(it) }
                    )
                }

                // Error code selector
                if (errorConfig.enabled) {
                    val errorCodes = SimulatedErrorCode.entries
                    val selectedCode = errorConfig.errorCode

                    var dropdownExpanded by remember { mutableStateOf(false) }

                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        var selectedLabel by remember {
                            mutableStateOf(
                                when (selectedCode) {
                                    SimulatedErrorCode.ERROR_500 -> "500 — Internal Server Error"
                                    SimulatedErrorCode.ERROR_502 -> "502 — Bad Gateway"
                                    SimulatedErrorCode.ERROR_503 -> "503 — Service Unavailable"
                                    SimulatedErrorCode.ERROR_504 -> "504 — Gateway Timeout"
                                }
                            )
                        }

                        LaunchedEffect(selectedCode) {
                            selectedLabel = when (selectedCode) {
                                SimulatedErrorCode.ERROR_500 -> "500 — Internal Server Error"
                                SimulatedErrorCode.ERROR_502 -> "502 — Bad Gateway"
                                SimulatedErrorCode.ERROR_503 -> "503 — Service Unavailable"
                                SimulatedErrorCode.ERROR_504 -> "504 — Gateway Timeout"
                            }
                        }

                        OutlinedTextField(
                            value = selectedLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Код ошибки") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )

                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            errorCodes.forEach { code ->
                                val label = when (code) {
                                    SimulatedErrorCode.ERROR_500 -> "500 — Internal Server Error"
                                    SimulatedErrorCode.ERROR_502 -> "502 — Bad Gateway"
                                    SimulatedErrorCode.ERROR_503 -> "503 — Service Unavailable"
                                    SimulatedErrorCode.ERROR_504 -> "504 — Gateway Timeout"
                                }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        viewModel.setErrorCode(code)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Trigger mode selector
                    val triggerModes = ErrorTriggerMode.entries
                    val selectedMode = errorConfig.triggerMode

                    var modeSelectedLabel by remember {
                        mutableStateOf(
                            when (selectedMode) {
                                ErrorTriggerMode.ALWAYS -> "Всегда"
                                ErrorTriggerMode.SPECIFIC_PAGE -> "При page = ${errorConfig.triggerPage}, size = ${errorConfig.triggerSize}"
                            }
                        )
                    }

                    LaunchedEffect(selectedMode, errorConfig.triggerPage, errorConfig.triggerSize) {
                        modeSelectedLabel = when (selectedMode) {
                            ErrorTriggerMode.ALWAYS -> "Всегда"
                            ErrorTriggerMode.SPECIFIC_PAGE -> "При page = ${errorConfig.triggerPage}, size = ${errorConfig.triggerSize}"
                        }
                    }

                    var modeDropdownExpanded by remember { mutableStateOf(false) }

                    ExposedDropdownMenuBox(
                        expanded = modeDropdownExpanded,
                        onExpandedChange = { modeDropdownExpanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = modeSelectedLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Режим срабатывания") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modeDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )

                        ExposedDropdownMenu(
                            expanded = modeDropdownExpanded,
                            onDismissRequest = { modeDropdownExpanded = false }
                        ) {
                            triggerModes.forEach { mode ->
                                val label = when (mode) {
                                    ErrorTriggerMode.ALWAYS -> "Всегда"
                                    ErrorTriggerMode.SPECIFIC_PAGE -> "При page = X, size = Y"
                                }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        viewModel.setTriggerMode(mode)
                                        modeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Trigger page/size inputs (only for SPECIFIC_PAGE mode)
                    if (errorConfig.triggerMode == ErrorTriggerMode.SPECIFIC_PAGE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = triggerPageText,
                                onValueChange = { triggerPageText = it },
                                label = { Text("Page") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(pageFocusRequester)
                                    .onFocusChanged { focusState ->
                                        val wasFocused = pageFocused
                                        pageFocused = focusState.isFocused
                                        if (!focusState.isFocused && wasFocused) {
                                            triggerPageText.toIntOrNull()?.takeIf { n -> n >= 1 }
                                                ?.let { viewModel.setTriggerPage(it) }
                                        }
                                    },
                            )
                            OutlinedTextField(
                                value = triggerSizeText,
                                onValueChange = { triggerSizeText = it },
                                label = { Text("Size") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(sizeFocusRequester)
                                    .onFocusChanged { focusState ->
                                        val wasFocused = sizeFocused
                                        sizeFocused = focusState.isFocused
                                        if (!focusState.isFocused && wasFocused) {
                                            triggerSizeText.toIntOrNull()?.takeIf { n -> n in 1..100 }
                                                ?.let { viewModel.setTriggerSize(it) }
                                        }
                                    },
                            )
                        }
                    }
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