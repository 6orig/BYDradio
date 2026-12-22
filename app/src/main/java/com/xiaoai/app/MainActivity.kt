package com.xiaoai.app

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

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

private data class Prefs(
    val themeMode: ThemeMode,
    val provider: AiProvider,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
)

private fun loadPrefs(context: Context): Prefs {
    val prefs = context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE)
    return Prefs(
        themeMode = runCatching { ThemeMode.valueOf(prefs.getString("themeMode", null) ?: "SYSTEM") }
            .getOrDefault(ThemeMode.SYSTEM),
        provider = runCatching { AiProvider.valueOf(prefs.getString("provider", null) ?: AiProvider.OLLAMA.name) }
            .getOrDefault(AiProvider.OLLAMA),
        baseUrl = prefs.getString("baseUrl", null) ?: AiProvider.OLLAMA.defaultBaseUrl,
        apiKey = prefs.getString("apiKey", null) ?: "",
        model = prefs.getString("model", null) ?: AiProvider.OLLAMA.defaultModel,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XiaoAiApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = remember { loadPrefs(context) }
    val systemDark = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    var themeMode by remember { mutableStateOf(saved.themeMode) }
    var provider by remember { mutableStateOf(saved.provider) }
    var baseUrl by remember { mutableStateOf(saved.baseUrl) }
    var apiKey by remember { mutableStateOf(saved.apiKey) }
    var model by remember { mutableStateOf(saved.model) }

    var selected by remember { mutableStateOf<AiEntry?>(null) }
    var query by remember { mutableStateOf("") }
    val brain = remember { LocalBrain() }
    val chats = remember { mutableStateMapOf<String, SnapshotStateList<ChatMessage>>() }

    fun persist() {
        context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE).edit()
            .putString("themeMode", themeMode.name)
            .putString("provider", provider.name)
            .putString("baseUrl", baseUrl)
            .putString("apiKey", apiKey)
            .putString("model", model)
            .apply()
    }

    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }

    MaterialTheme(colorScheme = colorScheme) {
        if (selected == null) {
            HomeScreen(
                query = query,
                onQueryChange = { query = it },
                onOpen = { selected = it },
                themeMode = themeMode,
                onThemeChange = { themeMode = it; persist() },
            )
        } else {
            ChatScreen(
                entry = selected!!,
                brain = brain,
                chats = chats,
                provider = provider,
                baseUrl = baseUrl,
                apiKey = apiKey,
                model = model,
                onProviderChange = { provider = it },
                onBaseUrlChange = { baseUrl = it },
                onApiKeyChange = { apiKey = it },
                onModelChange = { model = it },
                onPersist = { persist() },
                onBack = { selected = null },
                scope = scope,
            )
        }
    }
}

// ------------------------------------------------------------------ home
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpen: (AiEntry) -> Unit,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
) {
    val filtered = AI_CATALOG.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true) || it.tagline.contains(query, ignoreCase = true)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("XiaoAI") },
                actions = {
                    IconButton(onClick = {
                        onThemeChange(
                            when (themeMode) {
                                ThemeMode.SYSTEM -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.SYSTEM
                            },
                        )
                    }) {
                        Icon(
                            imageVector = when (themeMode) {
                                ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                ThemeMode.DARK -> Icons.Filled.DarkMode
                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                            },
                            contentDescription = "Theme: $themeMode (tap to change)",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            HeroHeader()
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search 12 AIs…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
            )
            Spacer(Modifier.height(12.dp))
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No AI matches \"$query\". Try \"math\", \"code\" or \"quiz\".")
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(filtered, key = { _, entry -> entry.id }) { _, entry ->
                        AiCard(entry = entry, onClick = { onOpen(entry) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroHeader() {
    val transition = rememberInfiniteTransition(label = "blob")
    val float1 by transition.animateFloat(
        initialValue = -12f, targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Reverse),
        label = "blob1",
    )
    val float2 by transition.animateFloat(
        initialValue = 10f, targetValue = -10f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Reverse),
        label = "blob2",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.tertiary,
                    ),
                ),
            ),
    ) {
        // Blurred ambient glows (motion-blur style ambience).
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(28.dp) else Modifier
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-30).dp, y = float1.dp)
                .size(150.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
                .then(blurModifier),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 30.dp, y = float2.dp)
                .size(130.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f))
                .then(blurModifier),
        )
        Column(modifier = Modifier.align(Alignment.CenterStart).padding(20.dp)) {
            Text(
                text = "Meet XiaoAI 🤖",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
                text = "12 AIs. 11 work offline, right now. Pick one —",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
            Text(
                text = "no server, no signup, no waiting.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun AiCard(entry: AiEntry, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(text = entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = entry.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (entry.isServer) "🔌 Needs a server" else "⚡ Works offline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// ----------------------------------------------------------------- chat
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreen(
    entry: AiEntry,
    brain: LocalBrain,
    chats: MutableMap<String, SnapshotStateList<ChatMessage>>,
    provider: AiProvider,
    baseUrl: String,
    apiKey: String,
    model: String,
    onProviderChange: (AiProvider) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onPersist: () -> Unit,
    onBack: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val history = remember(entry.id) {
        val welcome = if (entry.isServer) {
            "🔌 I'm the Local LLM — I talk to a real open-source model on your server ($model). Make sure it's running, then chat away!"
        } else {
            "👋 Hi! I'm ${entry.name}. ${entry.tagline}.\n\nI work fully offline — try one of the suggestions below, or just type."
        }
        chats.getOrPut(entry.id) {
            mutableStateListOf(ChatMessage("assistant", welcome))
        }
    }
    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.scrollToItem(history.lastIndex)
    }

    fun sendText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || isLoading) return
        history.add(ChatMessage("user", clean))
        input = ""
        isLoading = true
        val snapshot = history.toList()
        scope.launch {
            val reply = if (entry.isServer) {
                try {
                    withContext(Dispatchers.IO) {
                        AiClient.sendChat(provider, baseUrl, apiKey, model, snapshot)
                    }
                } catch (e: Exception) {
                    "⚠️ ${e.message}"
                }
            } else {
                delay(Random.nextLong(350, 700)) // brief "thinking" feel; work itself is instant
                brain.respond(entry.id, clean)
            }
            history.add(ChatMessage("assistant", reply))
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(entry.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(entry.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (entry.isServer) "$provider • $model" else "Offline • instant",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (entry.isServer) {
                        IconButton(onClick = { showModelPicker = true }) {
                            Icon(Icons.Filled.ModelTraining, contentDescription = "Pick model")
                        }
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Server settings")
                        }
                    }
                    IconButton(onClick = { history.clear() }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear chat")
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
                items(entry.suggestions) { suggestion ->
                    FilterChip(
                        selected = false,
                        onClick = { sendText(suggestion) },
                        label = { Text(suggestion) },
                    )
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
                itemsIndexed(history, key = { index, _ -> index }) { _, message ->
                    val isUser = message.role == "user"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(300),
                                slideInHorizontallySpec = tween(300),
                            ),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Card(
                            shape = if (isUser) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                                    else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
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
                        AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TypingDots()
                                Spacer(Modifier.width(8.dp))
                                Text("${entry.name} is thinking…")
                            }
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
                    placeholder = { Text("Message ${entry.name}…") },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onPersist(); sendText(input) },
                    enabled = input.isNotBlank() && !isLoading,
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    Spacer(Modifier.width(4.dp))
                    Text("Send")
                }
            }
        }
    }

    if (showSettings) {
        ServerSettingsDialog(
            provider = provider,
            baseUrl = baseUrl,
            apiKey = apiKey,
            model = model,
            onProviderChange = onProviderChange,
            onBaseUrlChange = onBaseUrlChange,
            onApiKeyChange = onApiKeyChange,
            onModelChange = onModelChange,
            onPersist = onPersist,
            onDismiss = { showSettings = false },
            scope = scope,
        )
    }
    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            title = { Text("Open-source models") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OPEN_SOURCE_MODELS.forEach { aiModel ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            RadioButton(
                                selected = model == aiModel.idFor(provider),
                                onClick = {
                                    onModelChange(aiModel.idFor(provider))
                                    onPersist()
                                    showModelPicker = false
                                },
                            )
                            Column {
                                Text(aiModel.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${aiModel.idFor(provider)} • ${aiModel.approxSize}",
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

@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1200, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "typing-phase",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { index ->
            val p = (phase + index / 3f) % 1f
            val alpha = 0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(p * Math.PI.toFloat()))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSettingsDialog(
    provider: AiProvider,
    baseUrl: String,
    apiKey: String,
    model: String,
    onProviderChange: (AiProvider) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onPersist: () -> Unit,
    onDismiss: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Server settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiProvider.entries.forEach { p ->
                        FilterChip(
                            selected = provider == p,
                            onClick = {
                                onProviderChange(p)
                                onBaseUrlChange(p.defaultBaseUrl)
                                onModelChange(p.defaultModel)
                                testResult = null
                            },
                            label = { Text(p.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { onBaseUrlChange(it) },
                    label = { Text("Server address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { onApiKeyChange(it) },
                    label = { Text("API key (hosted only)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { onModelChange(it) },
                    label = { Text("Model id") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                if (testResult != null) {
                    Text(testResult!!, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    enabled = !testing,
                    onClick = {
                        testing = true
                        testResult = null
                        scope.launch {
                            testResult = try {
                                withContext(Dispatchers.IO) {
                                    AiClient.testConnection(provider, baseUrl, apiKey)
                                }
                            } catch (e: Exception) {
                                "❌ ${e.message}"
                            }
                            testing = false
                        }
                    },
                ) { Text(if (testing) "Testing…" else "Test connection") }
                TextButton(onClick = { onPersist(); onDismiss() }) { Text("Done") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
