package com.xiaoai.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                XiaoAiApp()
            }
        }
    }
}

private fun loadPrefs(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE)
    return mapOf(
        "provider" to (prefs.getString("provider", null) ?: AiProvider.OLLAMA.name),
        "baseUrl" to (prefs.getString("baseUrl", null) ?: AiProvider.OLLAMA.defaultBaseUrl),
        "apiKey" to (prefs.getString("apiKey", null) ?: ""),
        "model" to (prefs.getString("model", null) ?: AiProvider.OLLAMA.defaultModel),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XiaoAiApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = remember { loadPrefs(context) }

    var provider by remember { mutableStateOf(AiProvider.valueOf(saved.getValue("provider"))) }
    var baseUrl by remember { mutableStateOf(saved.getValue("baseUrl")) }
    var apiKey by remember { mutableStateOf(saved.getValue("apiKey")) }
    var model by remember { mutableStateOf(saved.getValue("model")) }

    var showSettings by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "assistant",
                "Hi, I'm XiaoAI 👋\n\nI run open-source models. Pick a provider and model below, " +
                    "make sure the server is running, then say hello.\n\n" +
                    "• Local (recommended): install Ollama on your PC, run `ollama pull llama3.2:3b`, " +
                    "then set the server address to your PC's IP, e.g. http://192.168.1.10:11434.\n" +
                    "• Hosted: choose OpenRouter or Hugging Face Router and add a free API key in Settings.\n" +
                    "• In an emulator, 10.0.2.2 reaches your computer.",
            ),
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    fun persist() {
        context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE).edit()
            .putString("provider", provider.name)
            .putString("baseUrl", baseUrl)
            .putString("apiKey", apiKey)
            .putString("model", model)
            .apply()
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || isLoading) return
        messages.add(ChatMessage("user", text))
        input = ""
        isLoading = true
        val history = messages.toList()
        scope.launch {
            val reply = try {
                withContext(Dispatchers.IO) {
                    AiClient.sendChat(provider, baseUrl, apiKey, model, history)
                }
            } catch (e: Exception) {
                "⚠️ ${e.message}"
            }
            messages.add(ChatMessage("assistant", reply))
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("XiaoAI") },
                actions = {
                    IconButton(onClick = { messages.clear() }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear chat")
                    }
                    IconButton(onClick = { showModelPicker = true }) {
                        Icon(Icons.Filled.ModelTraining, contentDescription = "Pick open-source model")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Text(
                            text = "${provider.label}  •  $model",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages) { message ->
                    val isUser = message.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                            modifier = Modifier.width(if (isUser) 300.dp else 320.dp),
                        ) {
                            Text(
                                text = message.content,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                if (isLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("XiaoAI is thinking…")
                        }
                    }
                }
            }

            if (showSettings) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Server settings", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiProvider.entries.forEach { p ->
                                FilterChip(
                                    selected = provider == p,
                                    onClick = {
                                        provider = p
                                        baseUrl = p.defaultBaseUrl
                                        model = p.defaultModel
                                    },
                                    label = { Text(p.label) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("Server address") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API key (hosted providers only, optional locally)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text("Model id") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        TextButton(onClick = { persist(); showSettings = false }) {
                            Text("Done")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Message XiaoAI…") },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { persist(); send() },
                    enabled = input.isNotBlank() && !isLoading,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    Spacer(Modifier.width(4.dp))
                    Text("Send")
                }
            }
        }
    }

    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            title = { Text("Open-source models") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tap a model to use it with the current provider.")
                    Spacer(Modifier.height(4.dp))
                    OPEN_SOURCE_MODELS.forEach { aiModel ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(
                                selected = model == aiModel.idFor(provider),
                                onClick = {
                                    model = aiModel.idFor(provider)
                                    persist()
                                    showModelPicker = false
                                },
                            )
                            Column {
                                Text(aiModel.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${aiModel.idFor(provider)}  •  ${aiModel.approxSize}",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) { Text("Close") }
            },
        )
    }
}
