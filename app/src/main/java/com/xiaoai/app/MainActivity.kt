package com.xiaoai.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardVoice
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// ----------------------------------------------------------------- settings

class UserSettings(
    var themeMode: ThemeMode = ThemeMode.SYSTEM,
    var useDynamicColor: Boolean = true,
    var fontSizeSp: Float = 16f,
    var haptics: Boolean = true,
    var thinkingDelayMs: Long = 450L,
    var temperature: Float = 0.7f,
    var maxTokens: Int = 0,
    var systemPrompt: String = "",
    var streamEnabled: Boolean = true,
    var provider: AiProvider = AiProvider.OLLAMA,
    var baseUrl: String = AiProvider.OLLAMA.defaultBaseUrl,
    var model: String = AiProvider.OLLAMA.defaultModel,
    val favorites: MutableSet<String> = mutableSetOf(),
    val recents: MutableList<String> = mutableListOf(),
    val apiKeys: MutableMap<String, String> = mutableMapOf(),
) {
    fun apiKeyFor(provider: AiProvider): String = apiKeys[provider.name].orEmpty()

    fun save(context: Context) {
        context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE).edit()
            .putString("themeMode", themeMode.name)
            .putBoolean("useDynamicColor", useDynamicColor)
            .putFloat("fontSizeSp", fontSizeSp)
            .putBoolean("haptics", haptics)
            .putLong("thinkingDelayMs", thinkingDelayMs)
            .putFloat("temperature", temperature)
            .putInt("maxTokens", maxTokens)
            .putString("systemPrompt", systemPrompt)
            .putBoolean("streamEnabled", streamEnabled)
            .putString("provider", provider.name)
            .putString("baseUrl", baseUrl)
            .putString("model", model)
            .putStringSet("favorites", favorites)
            .putString("recents", recents.joinToString("\u001f"))
            .putString("apiKeys", JSONObject(apiKeys as Map<*, *>).toString())
            .apply()
    }

    companion object {
        fun load(context: Context): UserSettings {
            val prefs = context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE)
            val settings = UserSettings(
                themeMode = runCatching { ThemeMode.valueOf(prefs.getString("themeMode", null) ?: "SYSTEM") }
                    .getOrDefault(ThemeMode.SYSTEM),
                useDynamicColor = prefs.getBoolean("useDynamicColor", true),
                fontSizeSp = prefs.getFloat("fontSizeSp", 16f),
                haptics = prefs.getBoolean("haptics", true),
                thinkingDelayMs = prefs.getLong("thinkingDelayMs", 450L),
                temperature = prefs.getFloat("temperature", 0.7f),
                maxTokens = prefs.getInt("maxTokens", 0),
                systemPrompt = prefs.getString("systemPrompt", null) ?: "",
                streamEnabled = prefs.getBoolean("streamEnabled", true),
                provider = runCatching { AiProvider.valueOf(prefs.getString("provider", null) ?: AiProvider.OLLAMA.name) }
                    .getOrDefault(AiProvider.OLLAMA),
                baseUrl = prefs.getString("baseUrl", null) ?: AiProvider.OLLAMA.defaultBaseUrl,
                model = prefs.getString("model", null) ?: AiProvider.OLLAMA.defaultModel,
                favorites = prefs.getStringSet("favorites", emptySet())?.toMutableSet() ?: mutableSetOf(),
                recents = (prefs.getString("recents", null) ?: "")
                    .split("\u001f").filter { it.isNotBlank() }.toMutableList(),
            )
            runCatching {
                val obj = JSONObject(prefs.getString("apiKeys", null) ?: "{}")
                obj.keys().forEach { settings.apiKeys[it] = obj.optString(it) }
            }
            return settings
        }
    }
}

fun loadChats(context: Context): Map<String, List<ChatMessage>> {
    return try {
        val root = JSONObject(context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE)
            .getString("chats_v2", null) ?: "{}")
        root.keys().asSequence().associateWith { id ->
            val array = root.optJSONArray(id) ?: JSONArray()
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                ChatMessage(obj.optString("role"), obj.optString("content"))
            }
        }
    } catch (e: Exception) {
        emptyMap()
    }
}

fun saveChats(context: Context, chats: Map<String, SnapshotStateList<ChatMessage>>) {
    try {
        val root = JSONObject()
        chats.forEach { (id, messages) ->
            val array = JSONArray()
            messages.forEach { m ->
                array.put(JSONObject().put("role", m.role).put("content", m.content))
            }
            root.put(id, array)
        }
        context.getSharedPreferences("xiaoai", Context.MODE_PRIVATE)
            .edit().putString("chats_v2", root.toString()).apply()
    } catch (e: Exception) {
        // Chat persistence is best-effort; the chat itself still works.
    }
}

// -------------------------------------------------------------------- root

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

private enum class Screen { HOME, CHAT, SETTINGS }
private enum class HomeMode { ALL, OFFLINE, ONLINE, FAVORITES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun XiaoAiApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { UserSettings.load(context) }
    val brain = remember { LocalBrain() }
    val chats = remember {
        mutableStateMapOf<String, SnapshotStateList<ChatMessage>>().apply {
            loadChats(context).forEach { (id, msgs) -> put(id, msgs.toMutableStateList()) }
        }
    }
    var screen by remember { mutableStateOf(Screen.HOME) }
    var selected by remember { mutableStateOf<AiEntry?>(null) }

    fun saveChatsNow() = saveChats(context, chats)

    val systemDark = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (settings.useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }

    MaterialTheme(colorScheme = colorScheme) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                settings = settings,
                onOpen = { entry ->
                    settings.recents.remove(entry.id)
                    settings.recents.add(0, entry.id)
                    settings.recents.subList(minOf(6, settings.recents.size), settings.recents.size).clear()
                    settings.save(context)
                    selected = entry
                    screen = Screen.CHAT
                },
                onOpenProvider = { provider ->
                    settings.provider = provider
                    settings.baseUrl = provider.defaultBaseUrl
                    settings.model = provider.defaultModel
                    settings.save(context)
                    val serverEntry = AI_CATALOG.first { it.isServer }
                    settings.recents.remove(serverEntry.id)
                    settings.recents.add(0, serverEntry.id)
                    settings.save(context)
                    selected = serverEntry
                    screen = Screen.CHAT
                },
                onSettings = { screen = Screen.SETTINGS },
            )
            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                onBack = { screen = Screen.HOME },
                onClearChats = {
                    chats.clear()
                    saveChats(context, chats)
                },
            )
            Screen.CHAT -> {
                val entry = selected!!
                ChatScreen(
                    entry = entry,
                    brain = brain,
                    chats = chats,
                    settings = settings,
                    onBack = { screen = Screen.HOME },
                    onChatsChanged = { saveChatsNow() },
                    scope = scope,
                )
            }
        }
    }
}

// -------------------------------------------------------------------- home

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    settings: UserSettings,
    onOpen: (AiEntry) -> Unit,
    onOpenProvider: (AiProvider) -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(HomeMode.ALL) }
    val serverEntry = AI_CATALOG.first { it.isServer }

    val gridEntries = AI_CATALOG.filter { entry ->
        val inMode = when (mode) {
            HomeMode.ALL -> true
            HomeMode.OFFLINE -> !entry.isServer
            HomeMode.ONLINE -> false // provider cards shown instead
            HomeMode.FAVORITES -> settings.favorites.contains(entry.id)
        }
        val inQuery = query.isBlank() ||
            entry.name.contains(query, ignoreCase = true) ||
            entry.tagline.contains(query, ignoreCase = true)
        inMode && inQuery
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("XiaoAI") },
                actions = {
                    IconButton(onClick = {
                        settings.themeMode = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> ThemeMode.DARK
                            ThemeMode.DARK -> ThemeMode.LIGHT
                            ThemeMode.LIGHT -> ThemeMode.SYSTEM
                        }
                        settings.save(context)
                    }) {
                        Icon(
                            imageVector = when (settings.themeMode) {
                                ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                ThemeMode.DARK -> Icons.Filled.DarkMode
                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                            },
                            contentDescription = "Theme: ${settings.themeMode} (tap to change)",
                        )
                    }
                    IconButton(onClick = onSettings) {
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
                .padding(horizontal = 16.dp),
        ) {
            HeroHeader()
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                HomeMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = {
                            Text(
                                when (m) {
                                    HomeMode.ALL -> "All"
                                    HomeMode.OFFLINE -> "Offline"
                                    HomeMode.ONLINE -> "Online"
                                    HomeMode.FAVORITES -> "★ Favorites"
                                },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (mode != HomeMode.ONLINE) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search AIs…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                )
                Spacer(Modifier.height(12.dp))
            }
            if (settings.recents.isNotEmpty() && mode != HomeMode.ONLINE) {
                Text("Recent", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(settings.recents) { id ->
                        AI_CATALOG.firstOrNull { it.id == id }?.let { entry ->
                            FilterChip(
                                selected = false,
                                onClick = { onOpen(entry) },
                                label = { Text(entry.name) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            if (mode == HomeMode.ONLINE) {
                Text(
                    "Online mode — real open-source models",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Qwen, DeepSeek, Llama, Mistral, Gemma, Phi… hosted APIs or your own local server. Free models exist on OpenRouter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(AiProvider.entries) { provider ->
                        ProviderCard(provider = provider, onClick = { onOpenProvider(provider) })
                    }
                    item {
                        TextButton(
                            onClick = { onOpen(serverEntry) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Or continue with my saved provider settings →") }
                    }
                }
            } else if (gridEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (mode == HomeMode.FAVORITES) "No favorites yet — tap ★ on any AI card."
                        else "No AI matches \"$query\". Try \"math\", \"code\" or \"quiz\".",
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(gridEntries, key = { _, entry -> entry.id }) { _, entry ->
                        AiCard(
                            entry = entry,
                            isFavorite = settings.favorites.contains(entry.id),
                            onToggleFavorite = {
                                if (settings.favorites.contains(entry.id)) {
                                    settings.favorites.remove(entry.id)
                                } else {
                                    settings.favorites.add(entry.id)
                                }
                                settings.save(context)
                            },
                            onClick = { onOpen(entry) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderCard(provider: AiProvider, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(provider.iconForProvider(), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(provider.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    "${provider.modelsAvailable().size} models",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(provider.blurb, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (provider.needsKey) "🔑 Needs a free API key (see settings)" else "🖥️ Local server — no key",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

private fun AiProvider.iconForProvider() = when (this) {
    AiProvider.OLLAMA -> Icons.Filled.Science
    AiProvider.LM_STUDIO -> Icons.Filled.Code
    AiProvider.OPENROUTER -> Icons.Filled.Psychology
    AiProvider.GROQ -> Icons.Filled.Bolt
    AiProvider.HUGGINGFACE -> Icons.Filled.Star
    AiProvider.TOGETHER -> Icons.Filled.Lan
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
                text = "14 AIs work offline. Online mode adds Qwen,",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
            Text(
                text = "DeepSeek, Llama & 30+ open models.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun AiCard(
    entry: AiEntry,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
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
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(text = entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = entry.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (entry.isServer) "🌐 Online mode" else "⚡ Works offline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

// -------------------------------------------------------------------- chat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreen(
    entry: AiEntry,
    brain: LocalBrain,
    chats: MutableMap<String, SnapshotStateList<ChatMessage>>,
    settings: UserSettings,
    onBack: () -> Unit,
    onChatsChanged: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val cancelled = remember { AtomicBoolean(false) }
    val history = remember(entry.id) {
        chats.getOrPut(entry.id) {
            val welcome = if (entry.isServer) {
                "🌐 Online mode — I'm ready to talk to ${settings.model} via ${settings.provider.label}. " +
                    "Tap ⚙️ to change provider, model, temperature or system prompt, or Test connection first."
            } else {
                "👋 Hi! I'm ${entry.name}. ${entry.tagline}.\n\nI work fully offline — try one of the suggestions below, or just type."
            }
            mutableStateListOf(ChatMessage("assistant", welcome))
        }
    }
    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Text-to-speech (assistant messages)
    val tts = remember {
        TextToSpeech(context) { /* ready callback not needed for simple speak */ }
    }
    DisposableEffect(Unit) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    // Voice input (system speech recognizer)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) input = spoken
    }

    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.scrollToItem(history.lastIndex)
    }

    fun vibrate() {
        if (!settings.haptics) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                vibrator?.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)?.vibrate(20)
            }
        } catch (e: Exception) { /* no vibrator */ }
    }

    fun runGeneration(userText: String, addUserMessage: Boolean) {
        if (isLoading) return
        if (addUserMessage) history.add(ChatMessage("user", userText))
        input = ""
        isLoading = true
        cancelled.set(false)
        vibrate()
        val snapshot = history.toList()
        val assistantIndex = if (entry.isServer && settings.streamEnabled) {
            history.add(ChatMessage("assistant", ""))
            history.lastIndex
        } else -1

        scope.launch {
            if (!entry.isServer) {
                delay(settings.thinkingDelayMs)
                if (cancelled.get()) { isLoading = false; return@launch }
                val reply = brain.respond(entry.id, userText)
                history.add(ChatMessage("assistant", reply))
            } else {
                val request = OnlineRequest(
                    provider = settings.provider,
                    baseUrl = settings.baseUrl,
                    apiKey = settings.apiKeyFor(settings.provider),
                    model = settings.model,
                    history = snapshot,
                    temperature = settings.temperature,
                    maxTokens = settings.maxTokens,
                    systemPrompt = settings.systemPrompt,
                )
                try {
                    if (settings.streamEnabled) {
                        AiClient.streamChat(
                            request,
                            onToken = { delta ->
                                if (assistantIndex >= 0 && assistantIndex < history.size) {
                                    history[assistantIndex] =
                                        ChatMessage("assistant", history[assistantIndex].content + delta)
                                }
                            },
                            isCancelled = { cancelled.get() },
                        )
                    } else {
                        val reply = withContext(Dispatchers.IO) { AiClient.sendChat(request) }
                        history.add(ChatMessage("assistant", reply))
                    }
                } catch (e: StreamCancelledException) {
                    if (assistantIndex >= 0 && history.getOrNull(assistantIndex)?.content?.isNotBlank() == true) {
                        history[assistantIndex] =
                            ChatMessage("assistant", history[assistantIndex].content + "\n\n— stopped —")
                    } else if (assistantIndex >= 0) {
                        history.removeAt(assistantIndex)
                    }
                } catch (e: Exception) {
                    if (assistantIndex >= 0) history.removeAt(assistantIndex)
                    history.add(ChatMessage("assistant", "⚠️ ${e.message}"))
                }
            }
            isLoading = false
            onChatsChanged()
        }
    }

    fun regenerate() {
        if (isLoading) return
        val lastAssistant = history.indexOfLast { it.role == "assistant" }
        if (lastAssistant <= 0) return
        val userMessage = history.getOrNull(lastAssistant - 1)
        if (userMessage?.role != "user") return
        history.removeAt(lastAssistant)
        runGeneration(userMessage.content, addUserMessage = false)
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
                                text = if (entry.isServer) "${settings.provider.label} • ${settings.model}" else "Offline • instant",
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
                            Icon(Icons.Filled.Settings, contentDescription = "Online settings")
                        }
                    }
                    IconButton(onClick = {
                        val transcript = buildString {
                            append("${entry.name} chat\n\n")
                            history.forEach {
                                append(if (it.role == "user") "You: " else "${entry.name}: ")
                                append(it.content)
                                append("\n\n")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "${entry.name} chat")
                            putExtra(Intent.EXTRA_TEXT, transcript)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share chat"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Export chat")
                    }
                    IconButton(onClick = { history.clear(); onChatsChanged() }) {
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
                        onClick = { runGeneration(suggestion, addUserMessage = true) },
                        label = { Text(suggestion) },
                    )
                }
                if (entry.isServer) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { regenerate() },
                            label = { Text("↻ Regenerate last") },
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
                itemsIndexed(history, key = { index, _ -> index }) { _, message ->
                    val isUser = message.role == "user"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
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
                            Column {
                                Text(
                                    text = message.content,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = settings.fontSizeSp.sp),
                                )
                                if (!isUser && message.content.isNotBlank()) {
                                    Row(modifier = Modifier.padding(end = 6.dp, bottom = 4.dp)) {
                                        IconButton(
                                            onClick = { clipboardManager.setText(AnnotatedString(message.content)) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { tts.speak(message.content, TextToSpeech.QUEUE_FLUSH, null, "xiaoai") },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Filled.VolumeUp, contentDescription = "Read aloud", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (isLoading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TypingDots()
                            Spacer(Modifier.width(8.dp))
                            Text("${entry.name} is thinking…")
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
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message…")
                    }
                    runCatching { voiceLauncher.launch(intent) }
                }) {
                    Icon(Icons.Filled.KeyboardVoice, contentDescription = "Voice input")
                }
                Spacer(Modifier.width(4.dp))
                if (isLoading) {
                    Button(onClick = { cancelled.set(true) }) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop")
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                } else {
                    Button(
                        onClick = { runGeneration(input, addUserMessage = true) },
                        enabled = input.isNotBlank(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        Spacer(Modifier.width(4.dp))
                        Text("Send")
                    }
                }
            }
        }
    }

    if (showSettings) {
        ServerSettingsDialog(
            settings = settings,
            onDismiss = { showSettings = false },
            scope = scope,
        )
    }
    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            title = { Text("Open-source models — ${settings.provider.label}") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    settings.provider.modelsAvailable().forEach { aiModel ->
                        val id = aiModel.idFor(settings.provider)!!
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            RadioButton(
                                selected = settings.model == id,
                                onClick = {
                                    settings.model = id
                                    settings.save(context)
                                    showModelPicker = false
                                },
                            )
                            Column {
                                Text(aiModel.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "$id • ${aiModel.capabilities.joinToString(", ")} • ~${aiModel.contextTokens / 1000}k ctx",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                    if (settings.provider.modelsAvailable().isEmpty()) {
                        Text("No catalog models for this provider — type a model id in Settings.")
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
            val alpha = 0.35f + 0.65f * abs(sin(p * Math.PI.toFloat()))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha)),
            )
        }
    }
}

// --------------------------------------------------------- online settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSettingsDialog(
    settings: UserSettings,
    onDismiss: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val context = LocalContext.current
    var providerLocal by remember { mutableStateOf(settings.provider) }
    var baseUrlLocal by remember { mutableStateOf(settings.baseUrl) }
    var apiKeyLocal by remember { mutableStateOf(settings.apiKeyFor(settings.provider)) }
    var modelLocal by remember { mutableStateOf(settings.model) }
    var temperatureLocal by remember { mutableStateOf(settings.temperature) }
    var maxTokensLocal by remember { mutableStateOf(settings.maxTokens) }
    var systemPromptLocal by remember { mutableStateOf(settings.systemPrompt) }
    var streamLocal by remember { mutableStateOf(settings.streamEnabled) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var fetching by remember { mutableStateOf(false) }
    var fetchedModels by remember { mutableStateOf<List<String>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Online settings") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiProvider.entries.forEach { p ->
                        FilterChip(
                            selected = providerLocal == p,
                            onClick = {
                                providerLocal = p
                                baseUrlLocal = p.defaultBaseUrl
                                modelLocal = p.defaultModel
                                apiKeyLocal = settings.apiKeyFor(p)
                                testResult = null
                                fetchedModels = null
                            },
                            label = { Text(p.label) },
                        )
                    }
                }
                Text(providerLocal.blurb, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = baseUrlLocal,
                    onValueChange = { baseUrlLocal = it },
                    label = { Text("Server address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = apiKeyLocal,
                    onValueChange = { apiKeyLocal = it },
                    label = { Text("API key ${if (providerLocal.needsKey) "(required)" else "(optional)"}") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = modelLocal,
                    onValueChange = { modelLocal = it },
                    label = { Text("Model id") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row {
                    TextButton(
                        enabled = !testing,
                        onClick = {
                            testing = true
                            testResult = null
                            scope.launch {
                                testResult = try {
                                    withContext(Dispatchers.IO) {
                                        AiClient.testConnection(providerLocal, baseUrlLocal, apiKeyLocal)
                                    }
                                } catch (e: Exception) {
                                    "❌ ${e.message}"
                                }
                                testing = false
                            }
                        },
                    ) { Text(if (testing) "Testing…" else "Test connection") }
                    TextButton(
                        enabled = !fetching,
                        onClick = {
                            fetching = true
                            fetchedModels = null
                            scope.launch {
                                fetchedModels = try {
                                    withContext(Dispatchers.IO) {
                                        AiClient.fetchModels(providerLocal, baseUrlLocal, apiKeyLocal)
                                    }
                                } catch (e: Exception) {
                                    listOf("❌ ${e.message}")
                                }
                                fetching = false
                            }
                        },
                    ) { Text(if (fetching) "Fetching…" else "Fetch live models") }
                }
                fetchedModels?.let { models ->
                    Text("Live models (${models.size}):", style = MaterialTheme.typography.labelLarge)
                    models.take(30).forEach { id ->
                        TextButton(
                            onClick = { modelLocal = id },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(id, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Stream responses", modifier = Modifier.weight(1f))
                    Switch(checked = streamLocal, onCheckedChange = { streamLocal = it })
                }
                Column {
                    Text("Temperature: ${"%.1f".format(temperatureLocal)}")
                    Slider(
                        value = temperatureLocal,
                        onValueChange = { temperatureLocal = it },
                        valueRange = 0f..2f,
                        steps = 19,
                    )
                }
                Column {
                    Text("Max tokens: ${if (maxTokensLocal == 0) "unlimited" else maxTokensLocal}")
                    Slider(
                        value = maxTokensLocal.toFloat(),
                        onValueChange = { maxTokensLocal = it.toInt() },
                        valueRange = 0f..4096f,
                        steps = 31,
                    )
                }
                OutlinedTextField(
                    value = systemPromptLocal,
                    onValueChange = { systemPromptLocal = it },
                    label = { Text("System prompt (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
                if (testResult != null) {
                    Text(testResult!!, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    settings.provider = providerLocal
                    settings.baseUrl = baseUrlLocal
                    settings.model = modelLocal
                    settings.apiKeys[providerLocal.name] = apiKeyLocal
                    settings.temperature = temperatureLocal
                    settings.maxTokens = maxTokensLocal
                    settings.systemPrompt = systemPromptLocal
                    settings.streamEnabled = streamLocal
                    settings.save(context)
                    onDismiss()
                },
            ) { Text("Done") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// --------------------------------------------------------------- settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onClearChats: () -> Unit,
) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { settings.themeMode = mode; settings.save(context) },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Material You dynamic colour", modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.useDynamicColor,
                    onCheckedChange = { settings.useDynamicColor = it; settings.save(context) },
                )
            }
            Column {
                Text("Chat text size: ${settings.fontSizeSp.toInt()}sp")
                Slider(
                    value = settings.fontSizeSp,
                    onValueChange = { settings.fontSizeSp = it; settings.save(context) },
                    valueRange = 14f..22f,
                    steps = 7,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Haptic feedback on send", modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.haptics,
                    onCheckedChange = { settings.haptics = it; settings.save(context) },
                )
            }
            Column {
                Text("Offline AI thinking delay: ${settings.thinkingDelayMs} ms")
                Slider(
                    value = settings.thinkingDelayMs.toFloat(),
                    onValueChange = { settings.thinkingDelayMs = it.toLong(); settings.save(context) },
                    valueRange = 0f..1200f,
                    steps = 11,
                )
            }
            Text("Online mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Stream responses token by token", modifier = Modifier.weight(1f))
                Switch(
                    checked = settings.streamEnabled,
                    onCheckedChange = { settings.streamEnabled = it; settings.save(context) },
                )
            }
            Column {
                Text("Temperature: ${"%.1f".format(settings.temperature)}")
                Slider(
                    value = settings.temperature,
                    onValueChange = { settings.temperature = it; settings.save(context) },
                    valueRange = 0f..2f,
                    steps = 19,
                )
            }
            Text("Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(onClick = onClearChats) { Text("Clear all chat history") }
            Button(onClick = {
                settings.favorites.clear()
                settings.save(context)
            }) { Text("Clear all favorites") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About XiaoAI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "15 AIs: 14 fully offline (math, code, translation, units, jokes, stories, quiz, health, facts, ideas, passwords, random, words, core) plus Online mode with 6 providers and 35+ open-source models — Qwen, DeepSeek, Llama, Mistral, Gemma, Phi and more.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Features: Material You dynamic colour, dark mode, streaming chat, voice input, text-to-speech, chat export, favorites, recents, search, per-provider API keys, live model fetching, temperature / max-tokens / system-prompt controls, stop & regenerate, haptics, chat history persistence.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
