package com.xiaoai.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Dictionary
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Translate
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** One entry in the AI picker. The 11 non-server AIs work fully offline. */
data class AiEntry(
    val id: String,
    val name: String,
    val tagline: String,
    val icon: ImageVector,
    val suggestions: List<String>,
    val isServer: Boolean = false,
)

val AI_CATALOG: List<AiEntry> = listOf(
    AiEntry(
        "core", "XiaoAI Core", "General assistant — knowledge, time, capitals, chat",
        Icons.Filled.Psychology,
        listOf("Hello!", "What can you do?", "Capital of Japan?", "What time is it?", "Tell me a joke"),
    ),
    AiEntry(
        "math", "MathAI", "Calculator — expressions, powers, trig, sqrt, logs",
        Icons.Filled.Calculate,
        listOf("What is 15 * (4 + 6)?", "sqrt(144) + 2^10", "sin(pi/2) * 100", "What is 1440 / 12?"),
    ),
    AiEntry(
        "code", "CodeAI", "Code snippets, debugging tips & explanations",
        Icons.Filled.Code,
        listOf("Python hello world", "JavaScript fetch example", "Kotlin coroutine example", "SQL find top 10", "Git commands"),
    ),
    AiEntry(
        "translate", "TranslateAI", "Offline English ⇄ Arabic / Spanish / French dictionary",
        Icons.Filled.Translate,
        listOf("Translate hello to Arabic", "Translate مرحبا to English", "What is thank you in French?", "water in Spanish"),
    ),
    AiEntry(
        "unit", "UnitAI", "Convert length, weight, temperature, data & time",
        Icons.Filled.Straighten,
        listOf("5 km to miles", "100 kg to lb", "32 Fahrenheit to Celsius", "2 GB to MB", "90 minutes to hours"),
    ),
    AiEntry(
        "jokes", "JokeAI", "Jokes, dad jokes & riddles — no repeats until the list runs out",
        Icons.Filled.EmojiEmotions,
        listOf("Tell me a joke", "Another one!", "Give me a riddle", "A dad joke please"),
    ),
    AiEntry(
        "story", "StoryAI", "Instant short stories in any genre",
        Icons.Filled.AutoStories,
        listOf("Write a fantasy story", "A sci-fi story please", "Mystery story", "Funny story about a cat"),
    ),
    AiEntry(
        "quiz", "QuizAI", "Trivia quiz with score tracking — say 'start' to play",
        Icons.Filled.Quiz,
        listOf("Start quiz", "A", "B", "C", "D"),
    ),
    AiEntry(
        "health", "HealthAI", "BMI, water intake, sleep & calorie estimates",
        Icons.Filled.MonitorWeight,
        listOf("BMI 70kg 175cm", "How much water for 70kg?", "Sleep at 11pm, wake at 7am", "Calories 25 year old man 70kg 175cm"),
    ),
    AiEntry(
        "facts", "FactAI", "Science, space, history, animal & tech facts",
        Icons.Filled.Science,
        listOf("Random fact", "Fact about space", "Animal fact", "History fact", "Technology fact"),
    ),
    AiEntry(
        "ideas", "IdeaAI", "Startup, app & name ideas on demand",
        Icons.Filled.Lightbulb,
        listOf("Give me 3 startup ideas", "App name ideas for fitness", "Business idea please", "3 more ideas"),
    ),
    AiEntry(
        "password", "PasswordAI", "Strong passwords & passphrases, generated on-device",
        Icons.Filled.Key,
        listOf("Generate a password", "Password 20 characters", "A passphrase please", "Generate 5 passwords"),
    ),
    AiEntry(
        "random", "RandomAI", "Dice, coin flips, random numbers & pickers",
        Icons.Filled.Casino,
        listOf("Roll a die", "Flip a coin", "Random number 1 to 100", "Pick from pizza, sushi, pasta"),
    ),
    AiEntry(
        "word", "WordAI", "Word of the day, synonyms, antonyms & definitions",
        Icons.Filled.Dictionary,
        listOf("Word of the day", "Synonyms for happy", "What does serendipity mean?", "Antonyms for big"),
    ),
    AiEntry(
        "server", "Local LLM", "Ollama / LM Studio / OpenRouter / Hugging Face — real model chat",
        Icons.Filled.Lan, listOf("Hello!", "Write a haiku about the moon", "Explain quantum computing simply"),
        isServer = true,
    ),
)

/** Stateful offline brain: every local AI actually computes / looks up / generates. */
class LocalBrain {

    private var quizIndex = 0
    private var quizScore = 0
    private var quizActive = false
    private var jokeBag: MutableList<String> = mutableListOf()
    private var riddleBag: MutableList<String> = mutableListOf()
    private var storyCount = 0

    fun respond(entryId: String, input: String): String {
        val text = input.trim()
        if (text.isEmpty()) return "Ask me something — try one of the suggestion chips below. 🙂"
        return when (entryId) {
            "math" -> answerMath(text)
            "code" -> answerCode(text)
            "translate" -> answerTranslate(text)
            "unit" -> answerUnit(text)
            "jokes" -> answerJokes(text)
            "story" -> answerStory(text)
            "quiz" -> answerQuiz(text)
            "health" -> answerHealth(text)
            "facts" -> answerFacts(text)
            "ideas" -> answerIdeas(text)
            "password" -> answerPassword(text)
            "random" -> answerRandom(text)
            "word" -> answerWord(text)
            else -> answerCore(text)
        }
    }

    // ---------------------------------------------------------------- math
    private fun answerMath(text: String): String {
        val cleaned = text.lowercase()
            .replace("what is", "").replace("calculate", "").replace("solve", "")
            .replace("please", "").trim()
            .replace("×", "*").replace("÷", "/").replace("−", "-").replace("pi", "pi")
        return try {
            val result = ExpressionParser(cleaned).parse()
            "🧮 **$cleaned = ${formatNumber(result)}**"
        } catch (e: Exception) {
            "I couldn't evaluate \"$cleaned\". Try things like `15 * (4 + 6)`, `sqrt(144)`, `2^10`, `sin(pi/2)` or `log(1000)`. " +
                "Supported: + − * / % ^ ( ) and functions sin, cos, tan, sqrt, log, ln, abs."
        }
    }

    private fun formatNumber(v: Double): String =
        if (v == v.toInt().toDouble() && kotlin.math.abs(v) < 1e15) v.toInt().toString()
        else String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')

    /** Recursive-descent expression evaluator. No eval, no unsafe code. */
    private class ExpressionParser(private val s: String) {
        private var pos = 0

        fun parse(): Double {
            val v = expression()
            skipWs()
            if (pos != s.length) throw IllegalArgumentException("Unexpected character '${s[pos]}'")
            return v
        }

        private fun skipWs() { while (pos < s.length && s[pos].isWhitespace()) pos++ }
        private fun peek(): Char? { skipWs(); return if (pos < s.length) s[pos] else null }
        private fun consume(c: Char): Boolean { if (peek() == c) { pos++; return true }; return false }

        private fun expression(): Double {
            var v = term()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; v += term() }
                    '-' -> { pos++; v -= term() }
                    else -> return v
                }
            }
        }

        private fun term(): Double {
            var v = factor()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; v *= factor() }
                    '/' -> { pos++; val d = factor(); if (d == 0.0) throw IllegalArgumentException("Division by zero"); v /= d }
                    '%' -> { pos++; v %= factor() }
                    else -> return v
                }
            }
        }

        private fun factor(): Double {
            var base = unary()
            while (peek() == '^') { pos++; base = base.pow(unary()) }
            while (peek() == '!') {
                pos++
                if (base < 0 || base != base.toInt().toDouble()) {
                    throw IllegalArgumentException("Factorial needs a non-negative integer")
                }
                if (base > 170) throw IllegalArgumentException("Factorial too large")
                var result = 1.0
                var i = 2.0
                while (i <= base) { result *= i; i++ }
                base = result
            }
            return base
        }

        private fun unary(): Double =
            when (peek()) {
                '-' -> { pos++; -unary() }
                '+' -> { pos++; unary() }
                else -> primary()
            }

        private fun primary(): Double {
            val c = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
            return when {
                c == '(' -> {
                    pos++
                    val v = expression()
                    if (!consume(')')) throw IllegalArgumentException("Missing closing parenthesis")
                    v
                }
                c in '0'..'9' || c == '.' -> number()
                c in 'a'..'z' || c in 'A'..'Z' -> identifier()
                else -> throw IllegalArgumentException("Unexpected character '$c'")
            }
        }

        private fun number(): Double {
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            return s.substring(start, pos).toDouble()
        }

        private fun identifier(): Double {
            val start = pos
            while (pos < s.length && s[pos].isLetter()) pos++
            val name = s.substring(start, pos).lowercase()
            return when (name) {
                "pi" -> PI
                "e" -> E
                "sqrt", "sin", "cos", "tan", "log", "ln", "abs" -> {
                    if (!consume('(')) throw IllegalArgumentException("Function $name needs parentheses")
                    val arg = expression()
                    if (!consume(')')) throw IllegalArgumentException("Missing closing parenthesis")
                    when (name) {
                        "sqrt" -> if (arg < 0) throw IllegalArgumentException("sqrt of a negative number") else sqrt(arg)
                        "sin" -> sin(arg)
                        "cos" -> cos(arg)
                        "tan" -> tan(arg)
                        "log" -> if (arg <= 0) throw IllegalArgumentException("log needs a positive number") else log10(arg)
                        "ln" -> if (arg <= 0) throw IllegalArgumentException("ln needs a positive number") else ln(arg)
                        else -> abs(arg)
                    }
                }
                else -> throw IllegalArgumentException("Unknown name '$name'")
            }
        }
    }

    // ---------------------------------------------------------------- code
    private fun answerCode(text: String): String {
        val t = text.lowercase()
        return when {
            "fibonacci" in t || "fib" in t -> """Fibonacci in Python:

```python
def fib(n):
    a, b = 0, 1
    for _ in range(n):
        yield a
        a, b = b, a + b

print(list(fib(10)))  # [0, 1, 1, 2, 3, 5, 8, 13, 21, 34]
```

It uses a generator, so it streams values without building a big list first. Try asking for "Python hello world" for a starter."""
            "kotlin" in t || "coroutine" in t -> """Kotlin coroutine example (fetching with a timeout):

```kotlin
suspend fun fetchGreeting(): String {
    return withContext(Dispatchers.IO) {
        // do your network / disk work here
        "Hello from a coroutine!"
    }
}

// call it from a viewModelScope / lifecycleScope:
scope.launch {
    val msg = fetchGreeting()
    println(msg)
}
```

Coroutines are lightweight threads — one coroutine costs far less than one thread, so you can have thousands of them."""
            "sql" in t -> """SQL — top 10 rows with a filter, sorted:

```sql
SELECT name, score
FROM players
WHERE active = true
ORDER BY score DESC
LIMIT 10;
```

Swap `score DESC` for `score ASC` for the lowest first. Add `GROUP BY` + `COUNT(*)` when you want counts per group."""
            "regex" in t -> """Common regex patterns:

- Email: `^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$`
- Any word: `\\w+`
- Digits only: `^\\d+$`
- Starts with "hello": `^hello\\b`
- Find all `#hashtags`: `#\\w+`

In most languages use `re.findall(pattern, text)` (Python) or `Pattern.compile(...).matcher(text)` (Java/Kotlin)."""
            "git" in t -> """Essential Git commands:

```bash
git status                 # what's changed?
git add .                  # stage everything
git commit -m "message"    # save a snapshot
git push                   # upload to GitHub
git pull                   # download latest
git checkout -b new-branch # start a branch
git log --oneline -10      # last 10 commits
```

Golden rule: commit often, with messages that say *why*, not just *what*."""
            "fetch" in t || "javascript" in t || "js" in t -> """JavaScript fetch example (async/await):

```javascript
async function loadUsers() {
  const response = await fetch("https://jsonplaceholder.typicode.com/users");
  if (!response.ok) throw new Error("Request failed: " + response.status);
  const users = await response.json();
  console.log(users.map(u => u.name));
}

loadUsers().catch(console.error);
```

`await` pauses until the promise settles — no nested callbacks needed."""
            "python" in t || "hello" in t -> """Python hello world:

```python
print("Hello, world!")

name = input("What's your name? ")
print(f"Hello, {name}!")
```

Python's `print` and f-strings are the fastest way to get something running. Want a loop, a function, or Fibonacci next?"""
            "loop" in t -> """Loops — the same idea in 3 languages:

```python
for i in range(5):          # Python
    print(i)
```

```javascript
for (let i = 0; i < 5; i++) {  // JavaScript
  console.log(i);
}
```

```kotlin
for (i in 0 until 5) {      // Kotlin
    println(i)
}
```

`range(5)` / `0 until 5` gives 0,1,2,3,4. Use `0..5` (inclusive) if you want the 5 too."""
            else -> """I can give ready-to-run examples. Try:

- "Python hello world"
- "JavaScript fetch example"
- "Kotlin coroutine example"
- "SQL find top 10"
- "Regex for email"
- "Git commands"
- "Fibonacci"
- "Loop example"

Tell me a language + what you're trying to build and I'll write the snippet."""
        }
    }

    // ----------------------------------------------------------- translate
    private data class Word(val en: String, val ar: String, val es: String, val fr: String)

    private val dictionary = listOf(
        Word("hello", "مرحبا", "hola", "bonjour"),
        Word("goodbye", "وداعا", "adiós", "au revoir"),
        Word("thank you", "شكرا", "gracias", "merci"),
        Word("please", "من فضلك", "por favor", "s'il vous plaît"),
        Word("yes", "نعم", "sí", "oui"),
        Word("no", "لا", "no", "non"),
        Word("water", "ماء", "agua", "eau"),
        Word("food", "طعام", "comida", "nourriture"),
        Word("house", "بيت", "casa", "maison"),
        Word("friend", "صديق", "amigo", "ami"),
        Word("family", "عائلة", "familia", "famille"),
        Word("love", "حب", "amor", "amour"),
        Word("money", "مال", "dinero", "argent"),
        Word("work", "عمل", "trabajo", "travail"),
        Word("school", "مدرسة", "escuela", "école"),
        Word("book", "كتاب", "libro", "livre"),
        Word("car", "سيارة", "coche", "voiture"),
        Word("phone", "هاتف", "teléfono", "téléphone"),
        Word("sun", "شمس", "sol", "soleil"),
        Word("moon", "قمر", "luna", "lune"),
        Word("good morning", "صباح الخير", "buenos días", "bonjour"),
        Word("good night", "تصبح على خير", "buenas noches", "bonne nuit"),
        Word("how are you", "كيف حالك؟", "¿cómo estás?", "comment allez-vous ?"),
        Word("i love you", "أحبك", "te quiero", "je t'aime"),
        Word("welcome", "أهلا وسهلا", "bienvenido", "bienvenue"),
        Word("happy", "سعيد", "feliz", "heureux"),
        Word("sad", "حزين", "triste", "triste"),
        Word("big", "كبير", "grande", "grand"),
        Word("small", "صغير", "pequeño", "petit"),
        Word("hot", "ساخن", "caliente", "chaud"),
        Word("cold", "بارد", "frío", "froid"),
        Word("cat", "قطة", "gato", "chat"),
        Word("dog", "كلب", "perro", "chien"),
        Word("bird", "طائر", "pájaro", "oiseau"),
        Word("apple", "تفاحة", "manzana", "pomme"),
        Word("bread", "خبز", "pan", "pain"),
        Word("coffee", "قهوة", "café", "café"),
        Word("doctor", "طبيب", "médico", "médecin"),
        Word("morning", "صباحا", "mañana", "matin"),
        Word("night", "ليل", "noche", "nuit"),
    )

    private fun answerTranslate(text: String): String {
        val t = text.trim()
        // Arabic input -> English
        if (t.any { it in '\u0600'..'\u06FF' }) {
            dictionary.firstOrNull { it.ar == t || it.ar in t }?.let {
                return "🌐 «${it.ar}» = **${it.en}**"
            }
            return "I couldn't find «$t» in my offline dictionary yet. Try common words like مرحبا, شكرا, ماء, بيت — or ask in English, e.g. \"Translate hello to Arabic\"."
        }
        val lower = t.lowercase()
        val target = when {
            "arabic" in lower -> "ar"; "spanish" in lower || "spanol" in lower -> "es"
            "french" in lower -> "fr"; "english" in lower -> "en"; else -> null
        }
        val phrase = lower
            .replace(Regex("^.*\\b(translate|what is|what does)\\b"), "")
            .replace(Regex("\\bto (arabic|spanish|french|english)\\b"), "")
            .replace(Regex("\\bin (arabic|spanish|french|english)\\b"), "")
            .trim()
        val entry = dictionary.firstOrNull { it.en == phrase } ?: dictionary.firstOrNull { it.en in phrase }
        if (entry != null) {
            val out = when (target) {
                "ar" -> "🌐 **${entry.en}** → العربية: ${entry.ar}"
                "es" -> "🌐 **${entry.en}** → Español: ${entry.es}"
                "fr" -> "🌐 **${entry.en}** → Français: ${entry.fr}"
                else -> "🌐 **${entry.en}**\n• العربية: ${entry.ar}\n• Español: ${entry.es}\n• Français: ${entry.fr}"
            }
            return out
        }
        // Direct lookup when user just types a word like "water in Spanish"
        dictionary.firstOrNull { lower.contains(it.en) }?.let { entry ->
            return when (target) {
                "ar" -> "🌐 **${entry.en}** → العربية: ${entry.ar}"
                "es" -> "🌐 **${entry.en}** → Español: ${entry.es}"
                "fr" -> "🌐 **${entry.en}** → Français: ${entry.fr}"
                else -> "🌐 **${entry.en}**\n• العربية: ${entry.ar}\n• Español: ${entry.es}\n• Français: ${entry.fr}"
            }
        }
        return "I couldn't find \"$t\" in my offline dictionary. It covers ${dictionary.size} common words/phrases in English, Arabic, Spanish and French — try \"Translate hello to Arabic\" or type an Arabic word like مرحبا."
    }

    // ----------------------------------------------------------------- unit
    private fun answerUnit(text: String): String {
        val m = Regex("""(-?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in|=)\s*([a-zA-Z°]+)""").find(text.lowercase())
            ?: return "Try: `5 km to miles`, `100 kg to lb`, `32 Fahrenheit to Celsius`, `2 GB to MB`, `90 minutes to hours`."
        val value = m.groupValues[1].toDouble()
        val from = m.groupValues[2].replace("°", "")
        val to = m.groupValues[3].replace("°", "")

        fun length(unit: String): Double? = when (unit) {
            "mm" -> 0.001; "cm" -> 0.01; "m", "meter", "meters", "metre", "metres" -> 1.0
            "km", "kilometer", "kilometers", "kilometre", "kilometres" -> 1000.0
            "in", "inch", "inches" -> 0.0254; "ft", "foot", "feet" -> 0.3048
            "yd", "yard", "yards" -> 0.9144; "mi", "mile", "miles" -> 1609.344
            "nmi", "nauticalmile", "nauticalmiles" -> 1852.0
            else -> null
        }
        fun weight(unit: String): Double? = when (unit) {
            "g", "gram", "grams" -> 0.001; "kg", "kilo", "kilos", "kilogram", "kilograms" -> 1.0
            "lb", "lbs", "pound", "pounds" -> 0.45359237; "oz", "ounce", "ounces" -> 0.028349523125
            "ton", "tons", "tonne", "tonnes" -> 1000.0; "mg" -> 0.000001
            else -> null
        }
        fun data(unit: String): Double? = when (unit) {
            "bit", "bits" -> 0.125; "byte", "bytes", "b" -> 1.0
            "kb" -> 1000.0; "mb" -> 1_000_000.0; "gb" -> 1_000_000_000.0; "tb" -> 1_000_000_000_000.0
            "kib" -> 1024.0; "mib" -> 1048576.0; "gib" -> 1073741824.0
            else -> null
        }
        fun time(unit: String): Double? = when (unit) {
            "s", "sec", "second", "seconds" -> 1.0; "min", "minute", "minutes" -> 60.0
            "h", "hr", "hour", "hours" -> 3600.0; "day", "days" -> 86400.0
            "week", "weeks" -> 604800.0; "month", "months" -> 2592000.0; "year", "years" -> 31536000.0
            else -> null
        }
        fun tempConvert(v: Double, fromU: String, toU: String): Double? {
            fun toCelsius(x: Double, u: String): Double? = when (u) {
                "c", "celsius", "centigrade" -> x
                "f", "fahrenheit" -> (x - 32) * 5.0 / 9.0
                "k", "kelvin" -> x - 273.15
                else -> null
            }
            fun fromCelsius(x: Double, u: String): Double? = when (u) {
                "c", "celsius", "centigrade" -> x
                "f", "fahrenheit" -> x * 9.0 / 5.0 + 32
                "k", "kelvin" -> x + 273.15
                else -> null
            }
            val c = toCelsius(value, fromU) ?: return null
            return fromCelsius(c, toU)
        }
        tempConvert(value, from, to)?.let { return "📏 **$value $from = ${formatNumber(it)} $to**" }

        val fromF = length(from)
        val toF = length(to)
        if (fromF != null && toF != null) return "📏 **$value $from = ${formatNumber(value * fromF / toF)} $to**"
        val wf = weight(from); val wt = weight(to)
        if (wf != null && wt != null) return "⚖️ **$value $from = ${formatNumber(value * wf / wt)} $to**"
        val df = data(from); val dt = data(to)
        if (df != null && dt != null) return "💾 **$value $from = ${formatNumber(value * df / dt)} $to**"
        val tf = time(from); val tt = time(to)
        if (tf != null && tt != null) return "⏱️ **$value $from = ${formatNumber(value * tf / tt)} $to**"
        return "I don't know those units yet. Length: mm, cm, m, km, in, ft, yd, mi • Weight: g, kg, lb, oz, ton • Temperature: C, F, K • Data: byte, KB, MB, GB • Time: s, min, h, day, week."
    }

    // --------------------------------------------------------------- jokes
    private val jokes = listOf(
        "Why don't scientists trust atoms? Because they make up everything.",
        "I told my computer I needed a break, and now it won't stop sending me Kit Kat ads.",
        "Why did the scarecrow win an award? He was outstanding in his field.",
        "What do you call a fish without eyes? A fsh.",
        "Why don't skeletons fight each other? They don't have the guts.",
        "I would tell you a chemistry joke, but all the good ones argon.",
        "Why did the math book look so sad? It had too many problems.",
        "What do you call cheese that isn't yours? Nacho cheese.",
        "Why did the coffee file a police report? It got mugged.",
        "How does a penguin build its house? Igloos it together.",
        "What did the ocean say to the beach? Nothing, it just waved.",
        "Why did the bicycle fall over? It was two-tired.",
        "I told my suitcase there would be no vacation this year. Now I'm dealing with emotional baggage.",
        "Why don't programmers like nature? It has too many bugs.",
        "What do you call a can opener that doesn't work? A can't opener.",
        "Why did the IT guy fall off the ladder? He needed a break.",
        "What is a pirate's favorite letter? Arrr — it's always arrr.",
        "Why was the computer cold? It left its Windows open.",
        "How do you make a tissue dance? Put some boogie in it.",
        "Why did the stadium get hot? Too many fans.",
        "What do you call a sleeping bull? A bulldozer.",
        "I asked the librarian if the library had books on paranoia. She whispered, \"They're watching you.\"",
        "Why don't seagulls fly over the bay? Because then they'd be bagels.",
        "What did one wall say to the other? I'll meet you at the corner.",
    )
    private val riddles = listOf(
        "I speak without a mouth and hear without ears. I have no body, but I come alive with the wind. What am I? — An echo.",
        "The more of me you take, the more you leave behind. What am I? — Footsteps.",
        "I have cities but no houses, forests but no trees, rivers but no water. What am I? — A map.",
        "What has keys but can't open a single lock? — A piano.",
        "The more there is, the less you see. What is it? — Darkness.",
        "I can fill a room without taking up space. What am I? — Light.",
    )

    private fun answerJokes(text: String): String {
        val lower = text.lowercase()
        if ("riddle" in lower) {
            if (riddleBag.isEmpty()) riddleBag = riddles.shuffled().toMutableList()
            return "🤔 **Riddle:** ${riddleBag.removeAt(0)}"
        }
        if (jokeBag.isEmpty()) jokeBag = jokes.shuffled().toMutableList()
        return "😄 ${jokeBag.removeAt(0)}"
    }

    // --------------------------------------------------------------- story
    private fun answerStory(text: String): String {
        val lower = text.lowercase()
        val genre = when {
            "sci" in lower || "space" in lower || "robot" in lower || "alien" in lower -> "sci-fi"
            "mystery" in lower || "murder" in lower || "detective" in lower -> "mystery"
            "horror" in lower || "ghost" in lower || "scary" in lower -> "horror"
            "funny" in lower || "comedy" in lower || "cat" in lower -> "comedy"
            "fantasy" in lower || "dragon" in lower || "magic" in lower -> "fantasy"
            else -> "adventure"
        }
        val rnd = Random(text.hashCode() xor (storyCount++ * 7919))
        val heroes = listOf("Lina", "Omar", "Mira", "Jude", "Sara", "Kareem", "Nova", "Adam")
        val hero = heroes[rnd.nextInt(heroes.size)]
        return when (genre) {
            "sci-fi" -> """🚀 **The Last Signal**

$hero woke to an alarm that hadn't sounded in forty years. On the wall, the old radio — silent since the colony ships vanished — crackled to life.

"Hello?" came a voice. "Is anyone still out there?"

It wasn't a recording. It was *live*, and the signal was coming from behind them.

$hero grabbed the emergency beacon and pressed send. Somewhere across the dark, something answered back — and this time, it was friendly.

*The End* — want another genre? Try "fantasy story" or "mystery story"."""
            "mystery" -> """🔎 **The Window That Wasn't There**

Three nights after the museum theft, $hero noticed the same thing: the east window, which everyone swore was bolted shut, was open by exactly one finger's width.

The guard log said no one entered. The cameras showed no one entered. But on the windowsill, next to a single red thread, sat a key that didn't belong to anyone in the building.

$hero didn't call the police. They called the person who'd taught them to lock windows in the first place — and asked why the key had *their* fingerprints.

*The End* — try "horror story" for something darker."""
            "horror" -> """👻 **The House on the Hill**

The house on the hill had one rule, written on the door in handwriting $hero recognized: *DO NOT ANSWER WHEN IT KNOCKS.*

It knocked at 3:03 AM. It knocked again at 3:04. On the third knock, $hero remembered the second rule, scrawled underneath in a different hand:

*IT KNOWS YOU'RE AWAKE.*

So $hero did the only sensible thing. They got up, made tea, and waited for it to get bored.

*The End* — try "comedy story" if that was too scary."""
            "comedy" -> """😂 **The Cat That Ruled the House**

$hero came home to find the cat sitting on the kitchen counter, wearing $hero's reading glasses, judging them.

"Fine," $hero said. "You win. The couch is yours, the sunbeam is yours, and the snacks are yours."

That night, the cat curled up on the couch, the sunbeam warmed them both, and $hero finally understood: they had never lived alone. They had just been *renting* from a very smug tenant.

*The End* — ask for a "fantasy story" next!"""
            "fantasy" -> """🐉 **The Dragon's Homework**

In a kingdom where dragons only learned to breathe fire after finishing primary school, a young dragon named $hero failed dragon-fire class three times.

On the fourth try, $hero didn't roar. $hero *whispered*. A tiny spark curled out — shy, blue, and shaped like a question mark. The teacher gasped. Some dragons, she said, weren't meant to burn things down. They were meant to light things up.

$hero graduated with honors. And the library, which had been dark for a hundred years, finally had a very good reason to open late.

*The End* — try "sci-fi story" or "adventure story"."""
            else -> """🧭 **The Map With No Roads**

$hero found it in a secondhand bookshop: a map with no roads, no cities, and only one sentence written across the middle — *"The way is not drawn. The way is walked."*

That afternoon, $hero walked. The map was right: every turn that felt like a mistake turned out to be a shortcut, and every shortcut led somewhere better than the destination on the old, inked map.

By sunset, $hero had a story, a new favorite bakery, and a map they could finally fold without tearing it.

*The End* — ask for another genre: fantasy, sci-fi, mystery, horror, comedy."""
        }
    }

    // ---------------------------------------------------------------- quiz
    private data class QuizQ(val q: String, val options: List<String>, val answer: Int)

    private val quizBank = listOf(
        QuizQ("What is the capital of France?", listOf("London", "Paris", "Berlin", "Madrid"), 1),
        QuizQ("What planet is known as the Red Planet?", listOf("Venus", "Jupiter", "Mars", "Saturn"), 2),
        QuizQ("What is 12 × 8?", listOf("96", "88", "104", "92"), 0),
        QuizQ("Which gas do plants absorb?", listOf("Oxygen", "Nitrogen", "Carbon dioxide", "Helium"), 2),
        QuizQ("Who wrote Romeo and Juliet?", listOf("Charles Dickens", "William Shakespeare", "Jane Austen", "Mark Twain"), 1),
        QuizQ("What is the largest ocean on Earth?", listOf("Atlantic", "Indian", "Arctic", "Pacific"), 3),
        QuizQ("How many sides does a hexagon have?", listOf("5", "6", "7", "8"), 1),
        QuizQ("What is the chemical symbol for gold?", listOf("Gd", "Au", "Ag", "Go"), 1),
        QuizQ("Which animal is the largest land mammal?", listOf("Elephant", "Giraffe", "Hippopotamus", "Rhino"), 0),
        QuizQ("At what temperature does water freeze at sea level?", listOf("0°C", "10°C", "-5°C", "5°C"), 0),
        QuizQ("Which is the smallest prime number?", listOf("0", "1", "2", "3"), 2),
        QuizQ("What year did humans first land on the Moon?", listOf("1957", "1965", "1969", "1975"), 2),
    )

    private fun answerQuiz(text: String): String {
        val t = text.trim().lowercase()
        if (t in setOf("start", "start quiz", "play", "yes", "begin") || !quizActive) {
            quizActive = true; quizIndex = 0; quizScore = 0
            return quizQuestion()
        }
        if (t == "restart") {
            quizActive = true; quizIndex = 0; quizScore = 0
            return "🔄 Restarted! Score reset to 0.\n\n${quizQuestion()}"
        }
        val picked = when (t) {
            "a", "1", "option a", "option 1" -> 0
            "b", "2", "option b", "option 2" -> 1
            "c", "3", "option c", "option 3" -> 2
            "d", "4", "option d", "option 4" -> 3
            else -> return "Answer with A, B, C or D (or 1–4). Type \"restart\" to play again."
        }
        val current = quizBank[quizIndex]
        val correct = picked == current.answer
        if (correct) quizScore++
        quizIndex++
        val feedback = if (correct) "✅ Correct!" else "❌ Not quite — the answer was **${"ABCD"[current.answer]}. ${current.options[current.answer]}**."
        if (quizIndex >= quizBank.size) {
            quizActive = false
            val grade = when {
                quizScore == quizBank.size -> "🏆 Perfect score! You know your stuff."
                quizScore >= quizBank.size * 2 / 3 -> "🎉 Great job!"
                quizScore >= quizBank.size / 2 -> "👍 Solid effort!"
                else -> "📚 Good try — play again and you'll climb!"
            }
            return "$feedback\n\n🏁 **Quiz finished!** Score: **$quizScore / ${quizBank.size}**\n$grade\nType \"start\" to play again."
        }
        return "$feedback  (Score: $quizScore / $quizIndex)\n\n${quizQuestion()}"
    }

    private fun quizQuestion(): String {
        val q = quizBank[quizIndex]
        return "❓ **Question ${quizIndex + 1} of ${quizBank.size}** (score: $quizScore)\n\n${q.q}\nA. ${q.options[0]}\nB. ${q.options[1]}\nC. ${q.options[2]}\nD. ${q.options[3]}\n\nReply A, B, C or D."
    }

    // -------------------------------------------------------------- health
    private fun answerHealth(text: String): String {
        val t = text.lowercase()
        val numbers = Regex("""\d+(?:\.\d+)?""").findAll(t).map { it.value.toDouble() }.toList()
        if ("bmi" in t && numbers.size >= 2) {
            var weightKg = numbers[0]
            var heightM = numbers[1]
            if ("lb" in t) weightKg *= 0.45359237
            if (heightM > 3) heightM /= 100.0 // cm -> m
            if (heightM <= 0) return "Height looks off — try \"BMI 70kg 175cm\" or \"BMI 70 1.75\"."
            val bmi = weightKg / (heightM * heightM)
            val category = when {
                bmi < 18.5 -> "underweight"
                bmi < 25 -> "healthy range ✅"
                bmi < 30 -> "overweight"
                else -> "obese range"
            }
            return "⚖️ **BMI = ${String.format(Locale.US, "%.1f", bmi)}** ($category)\n\nBased on ${String.format(Locale.US, "%.1f", weightKg)} kg and ${String.format(Locale.US, "%.2f", heightM)} m. This is a rough estimate, not medical advice."
        }
        if (("water" in t || "drink" in t) && numbers.isNotEmpty()) {
            val ml = numbers[0] * 35
            return "💧 For ${numbers[0].toInt()} kg, a good daily target is about **${ml.toInt()} ml** of water (≈ ${(ml / 250).toInt()} glasses of 250 ml).\nMore if it's hot or you're active. 🥤"
        }
        if ("sleep" in t) {
            val times = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""").findAll(t).toList()
            if (times.size >= 2) {
                fun toMinutes(m: MatchResult): Int {
                    var h = m.groupValues[1].toInt()
                    val min = m.groupValues[2].ifEmpty { "0" }.toInt()
                    val ampm = m.groupValues[3].lowercase()
                    if (ampm == "pm" && h < 12) h += 12
                    if (ampm == "am" && h == 12) h = 0
                    return h * 60 + min
                }
                var diff = toMinutes(times[1]) - toMinutes(times[0])
                if (diff < 0) diff += 24 * 60
                val h = diff / 60; val min = diff % 60
                val quality = when {
                    diff in 420..540 -> "✅ That's in the recommended 7–9 hour range!"
                    diff < 420 -> "⚠️ Shorter than recommended — aim for 7–9 hours."
                    else -> "💤 Longer than usual — that's fine occasionally."
                }
                return "😴 From ${times[0].value} to ${times[1].value} is **$h h $min min** of sleep. $quality"
            }
            return "😴 Try \"Sleep at 11pm, wake at 7am\" — I'll calculate your sleep duration and check if it's in the healthy 7–9 hour range."
        }
        if ("calorie" in t && numbers.size >= 3) {
            val age = numbers[0]; val weight = numbers[1]; var height = numbers[2]
            if (height > 3) height /= 100.0
            val isMale = !("female" in t || "woman" in t || "girl" in t)
            val bmr = if (isMale) 10 * weight + 6.25 * (height * 100) - 5 * age + 5
                      else 10 * weight + 6.25 * (height * 100) - 5 * age - 161
            return "🔥 Estimated **BMR ≈ ${bmr.toInt()} kcal/day** (resting metabolism) for a ${age.toInt()}-year-old ${if (isMale) "man" else "woman"} at ${weight.toInt()} kg, ${String.format(Locale.US, "%.0f", height * 100)} cm.\n\nMultiply by ~1.4 for light activity, ~1.6 for moderate, ~1.8 for active. General estimate only — not medical advice."
        }
        return "🏥 I can do:\n• **\"BMI 70kg 175cm\"**\n• **\"How much water for 70kg?\"**\n• **\"Sleep at 11pm, wake at 7am\"**\n• **\"Calories 25 year old man 70kg 175cm\"**\n\nGeneral estimates only — not medical advice."
    }

    // --------------------------------------------------------------- facts
    private val facts = listOf(
        Triple("space", "🌌", "There are more stars in the observable universe than grains of sand on all of Earth's beaches."),
        Triple("space", "🌌", "A day on Venus is longer than a year on Venus."),
        Triple("space", "🌌", "Neutron stars can spin 600 times per second."),
        Triple("science", "🔬", "Hot water can freeze faster than cold water — it's called the Mpemba effect."),
        Triple("science", "🔬", "Octopuses have three hearts and blue blood."),
        Triple("science", "🔬", "Bananas are slightly radioactive (they contain potassium-40)."),
        Triple("animals", "🐾", "A group of flamingos is called a flamboyance."),
        Triple("animals", "🐾", "Wombat poop is cube-shaped."),
        Triple("animals", "🐾", "The mantis shrimp can punch with the force of a bullet."),
        Triple("animals", "🐾", "Honeybees can recognize human faces."),
        Triple("history", "🏛️", "The Great Wall of China is not visible from space with the naked eye — that's a myth."),
        Triple("history", "🏛️", "Cleopatra lived closer in time to the iPhone than to the building of the Great Pyramid."),
        Triple("history", "🏛️", "Vikings used sunscreen made from animal fat and flowers."),
        Triple("technology", "💻", "The first computer bug was a real moth found in Harvard's Mark II in 1947."),
        Triple("technology", "💻", "The first webpage is still online at info.cern.ch."),
        Triple("technology", "💻", "There are more than 1 billion websites on the internet."),
        Triple("science", "🔬", "Your body produces about 25 million new cells every second."),
        Triple("animals", "🐾", "Dolphins sleep with one half of their brain awake."),
        Triple("space", "🌌", "Jupiter's moon Europa may have a salty ocean under its ice — a possible place for life."),
        Triple("history", "🏛️", "Baghdad was once one of the wealthiest cities in the world during the Golden Age of Islam."),
        Triple("technology", "💻", "The first smartphone (1992, IBM Simon) had a touchscreen and cost about \$900."),
        Triple("science", "🔬", "Sound travels about 4.3× faster in water than in air."),
        Triple("animals", "🐾", "A snail can sleep for up to three years."),
        Triple("space", "🌌", "The Sun makes up 99.86% of the mass of the entire Solar System."),
        Triple("history", "🏛️", "Ancient Romans used lead pipes — one reason historians link lead exposure to falling Roman literacy."),
        Triple("technology", "💻", "QR codes were invented in 1994 by a Japanese company, specifically for tracking car parts."),
    )

    private fun answerFacts(text: String): String {
        val lower = text.lowercase()
        val pool = when {
            "space" in lower || "planet" in lower || "star" in lower -> facts.filter { it.first == "space" }
            "animal" in lower -> facts.filter { it.first == "animals" }
            "histor" in lower -> facts.filter { it.first == "history" }
            "tech" in lower || "computer" in lower -> facts.filter { it.first == "technology" }
            else -> facts
        }.ifEmpty { facts }
        val (cat, icon, fact) = pool[Random.nextInt(pool.size)]
        return "$icon **$cat fact:** $fact\n\nAsk for another one, or try \"fact about space\", \"animal fact\", \"history fact\", \"technology fact\"."
    }

    // --------------------------------------------------------------- ideas
    private fun answerIdeas(text: String): String {
        val lower = text.lowercase()
        val rnd = Random(text.hashCode() xor System.nanoTime().toInt())
        val adjectives = listOf("Smart", "Eco", "Swift", "Bright", "Nova", "Pure", "Hyper", "Lumo", "Zen", "Pixel", "Orbit", "Vital")
        val nouns = listOf("Nest", "Loop", "Leaf", "Pulse", "Hive", "Dock", "Path", "Wave", "Spark", "Grid", "Bloom", "Beam")
        val domains = when {
            "fit" in lower -> listOf("habit tracking with streaks", "AI form-checking workout videos", "community challenges with rewards", "smartwater & recovery plans")
            "food" in lower -> listOf("fridge-scanner meal ideas", "group ordering for friends", "subscription snack boxes by mood", "recipe swaps for allergies")
            "travel" in lower -> listOf("offline city guides with audio tours", "shared itinerary voting", "packing lists that adapt to weather", "local gem discovery from reviews")
            else -> listOf("smart reminders that actually stick", "one-tap group planning", "local discovery with verified reviews", "habit tracking with streaks & friends")
        }
        val sb = StringBuilder("💡 **Here are ${if (lower.contains("3")) 3 else 3} ideas for you:**\n\n")
        repeat(3) { i ->
            val name = "${adjectives[rnd.nextInt(adjectives.size)]}${nouns[rnd.nextInt(nouns.size)]}"
            val domain = domains[rnd.nextInt(domains.size)]
            sb.append("${i + 1}. **$name** — an app for $domain.\n")
        }
        sb.append("\nWant a different niche? Ask for \"startup ideas for fitness\", \"food\", or \"travel\".")
        return sb.toString()
    }

    // ----------------------------------------------------------- password
    private fun answerPassword(text: String): String {
        val lower = text.lowercase()
        val length = Regex("(\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(6, 64) ?: 16
        val count = Regex("generate\\s+(\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 10) ?: 1
        if ("passphrase" in lower || "phrase" in lower) {
            val words = listOf("apple", "river", "mountain", "silver", "ocean", "forest", "dragon", "sunset", "rocket", "garden",
                "eagle", "crystal", "thunder", "meadow", "harbor", "velvet", "compass", "lantern", "falcon", "willow")
            val out = (1..count).joinToString("\n") { i ->
                val picks = (1..5).map { words[Random.nextInt(words.size)] }
                val joined = picks.joinToString("-")
                val withDigit = joined + Random.nextInt(10, 100)
                "${i}. **$withDigit**"
            }
            return "🔐 **Passphrases** (easy to remember, hard to guess):\n\n$out\n\nStore them in a password manager — never reuse one across sites."
        }
        val useSymbols = "no symbol" !in lower && "no special" !in lower
        val pool = buildString {
            append("ABCDEFGHJKLMNPQRSTUVWXYZ") // no I/O to avoid confusion
            append("abcdefghijkmnpqrstuvwxyz") // no l
            append("23456789")                 // no 0/1
            if (useSymbols) append("!@#%^&*_=+-")
        }
        val rng = java.security.SecureRandom()
        val out = (1..count).joinToString("\n") { i ->
            val sb = StringBuilder()
            repeat(length) { sb.append(pool[rng.nextInt(pool.length)]) }
            "${i}. `${sb}`"
        }
        return "🔐 **$count strong password(s)** — $length characters, generated on-device:\n\n$out\n\nCopy one, use a password manager, and don't share it. Passwords are generated locally and never sent anywhere."
    }

    // ------------------------------------------------------------- random
    private fun answerRandom(text: String): String {
        val lower = text.lowercase()
        if ("coin" in lower || "flip" in lower || "heads" in lower) {
            return if (Random.nextBoolean()) "🪙 **Heads!**" else "🪙 **Tails!**"
        }
        if ("yes" in lower || "no" in lower) {
            return "🔮 The answer is: **${if (Random.nextBoolean()) "YES" else "NO"}**"
        }
        if ("dice" in lower || "die" in lower || "roll" in lower) {
            val sides = Regex("(\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 6
            val count = Regex("(\\d+)\\s*(dice|die|d\\d+)").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            val rolls = (1..count.coerceIn(1, 10)).map { Random.nextInt(1, sides + 1) }
            return "🎲 Rolled ${if (count == 1) "a d$sides" else "$count d$sides dice"}: **${rolls.joinToString(", ")}**" +
                if (rolls.size > 1) " — total **${rolls.sum()}**" else ""
        }
        if ("pick" in lower || "choose" in lower || "between" in lower) {
            val range = Regex("(\\d+)\\s*(?:to|-|–)\\s*(\\d+)").find(lower)
            if (range != null) {
                val a = range.groupValues[1].toInt(); val b = range.groupValues[2].toInt()
                if (a > b) return "That range is backwards — try "random number 1 to 100"."
                return "🎲 A random number between $a and $b is: **${Random.nextInt(a, b + 1)}**"
            }
            val after = lower.substringAfter("from").trim().trimEnd('?', '.')
            if (after.isNotBlank()) {
                val options = after.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (options.isNotEmpty()) {
                    return "🎯 I pick: **${options[Random.nextInt(options.size)]}**"
                }
            }
        }
        val numRange = Regex("between\\s+(\\d+)\\s+(?:to|and|-)\\s+(\\d+)").find(lower)
        if (numRange != null) {
            val a = numRange.groupValues[1].toInt(); val b = numRange.groupValues[2].toInt()
            return "🎲 Random number between $a and $b: **${Random.nextInt(a.coerceAtMost(b), b.coerceAtLeast(a) + 1)}**"
        }
        return "🎲 Try: `Roll a die`, `2d20`, `Flip a coin`, `Random number 1 to 100`, or `Pick from pizza, sushi, pasta`."
    }

    // ---------------------------------------------------------------- word
    private data class WordEntry(
        val word: String, val definition: String,
        val synonyms: List<String>, val antonyms: List<String>, val rhymes: List<String>,
    )

    private val wordBank = listOf(
        WordEntry("happy", "Feeling pleasure or contentment.", listOf("joyful", "delighted", "cheerful"), listOf("sad", "unhappy"), listOf("snappy", "rappy")),
        WordEntry("serendipity", "The gift of finding something wonderful by accident.", listOf("luck", "chance", "fortune"), listOf("misfortune"), listOf("melody", "harmony")),
        WordEntry("big", "Of considerable size.", listOf("large", "huge", "enormous"), listOf("small", "tiny"), listOf("pig", "fig")),
        WordEntry("smart", "Able to learn or understand quickly.", listOf("clever", "intelligent", "bright"), listOf("dull", "dim"), listOf("art", "chart")),
        WordEntry("beautiful", "Pleasing the senses or mind aesthetically.", listOf("lovely", "gorgeous", "stunning"), listOf("ugly"), listOf("cruel")),
        WordEntry("brave", "Ready to face danger or pain without fear.", listOf("courageous", "bold", "fearless"), listOf("cowardly", "timid"), listOf("save", "crave")),
        WordEntry("quick", "Moving or acting fast.", listOf("fast", "rapid", "swift"), listOf("slow"), listOf("thick", "sick")),
        WordEntry("kind", "Generous and caring in nature.", listOf("gentle", "compassionate", "thoughtful"), listOf("cruel", "harsh"), listOf("mild", "wild")),
        WordEntry("strong", "Having great physical power.", listOf("powerful", "mighty", "robust"), listOf("weak", "frail"), listOf("long", "song")),
        WordEntry("bright", "Giving out much light.", listOf("shining", "luminous", "vivid"), listOf("dim", "dark"), listOf("light", "night")),
        WordEntry("ancient", "Belonging to the very distant past.", listOf("old", "antique", "archaic"), listOf("modern", "new"), listOf("patient")),
        WordEntry("curious", "Eager to learn or know something.", listOf("inquisitive", "nosy", "interested"), listOf("indifferent"), listOf("furious")),
        WordEntry("delicious", "Extremely pleasant to taste or smell.", listOf("tasty", "savory", "yummy"), listOf("bland", "nasty"), listOf("mischievous")),
        WordEntry("freedom", "The power to act or speak as one wishes.", listOf("liberty", "independence"), listOf("captivity", "slavery"), listOf("kingdom")),
        WordEntry("generous", "Willing to give or share freely.", listOf("giving", "charitable", "bountiful"), listOf("stingy", "selfish"), listOf("famous")),
        WordEntry("harmony", "A pleasing combination of sounds or parts.", listOf("peace", "unity", "balance"), listOf("conflict", "discord"), listOf("melody", "serendipity")),
        WordEntry("imagination", "The ability to create new ideas in the mind.", listOf("creativity", "vision"), listOf("reality"), listOf("creation")),
        WordEntry("journey", "A long trip or series of experiences.", listOf("travel", "voyage", "trip"), listOf("stay"), listOf("away", "day")),
        WordEntry("knowledge", "Facts, information, and skills acquired through learning.", listOf("wisdom", "insight", "learning"), listOf("ignorance"), listOf("acknowledge")),
        WordEntry("legendary", "Famous for being extremely good.", listOf("mythical", "iconic", "fabled"), listOf("ordinary"), listOf("epic")),
    )

    private fun answerWord(text: String): String {
        val lower = text.lowercase()
        if ("word of the day" in lower || "word of today" in lower) {
            val dayIndex = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
            val entry = wordBank[dayIndex % wordBank.size]
            return "📖 **Word of the Day:** **${entry.word}**\n\n${entry.definition}\n\nSynonyms: ${entry.synonyms.joinToString(", ")}"
        }
        val queryWord = lower
            .replace(Regex("^.*\\b(synonyms?|antonyms?|definition|meaning|what does|define)\\b"), "")
            .replace(Regex("\\b(for|of|the|please)\\b"), "")
            .trim().trim('?', '.')
        val entry = wordBank.firstOrNull { it.word == queryWord }
            ?: wordBank.firstOrNull { lower.contains(it.word) }
            ?: return "I know ${wordBank.size} words offline (happy, serendipity, brave, curious…). Try "Synonyms for happy" or "What does serendipity mean?""
        return when {
            "antonym" in lower -> "↔ **Antonyms of "${entry.word}":** ${entry.antonyms.joinToString(", ").ifEmpty { "(none in my mini-dictionary)" }}"
            "synonym" in lower -> "🔄 **Synonyms of "${entry.word}":** ${entry.synonyms.joinToString(", ")}"
            "rhyme" in lower -> "🎵 **Rhymes with "${entry.word}":** ${entry.rhymes.joinToString(", ").ifEmpty { "(none listed)" }}"
            else -> "📖 **${entry.word}** — ${entry.definition}\n\nSynonyms: ${entry.synonyms.joinToString(", ")} · Antonyms: ${entry.antonyms.joinToString(", ").ifEmpty { "—"}}"
        }
    }

    // ---------------------------------------------------------------- core
    private val capitals = mapOf(
        "france" to "Paris", "japan" to "Tokyo", "iraq" to "Baghdad", "united states" to "Washington, D.C.",
        "usa" to "Washington, D.C.", "america" to "Washington, D.C.", "uk" to "London", "united kingdom" to "London",
        "england" to "London", "germany" to "Berlin", "italy" to "Rome", "spain" to "Madrid", "portugal" to "Lisbon",
        "greece" to "Athens", "egypt" to "Cairo", "saudi arabia" to "Riyadh", "turkey" to "Ankara",
        "china" to "Beijing", "india" to "New Delhi", "pakistan" to "Islamabad", "iran" to "Tehran",
        "russia" to "Moscow", "canada" to "Ottawa", "mexico" to "Mexico City", "brazil" to "Brasília",
        "australia" to "Canberra", "south korea" to "Seoul", "thailand" to "Bangkok", "indonesia" to "Jakarta",
        "sweden" to "Stockholm", "norway" to "Oslo", "finland" to "Helsinki", "netherlands" to "Amsterdam",
        "switzerland" to "Bern", "austria" to "Vienna", "poland" to "Warsaw", "ukraine" to "Kyiv",
        "argentina" to "Buenos Aires", "chile" to "Santiago", "peru" to "Lima", "colombia" to "Bogotá",
    )

    private fun answerCore(text: String): String {
        val lower = text.lowercase().trim()
        return when {
            lower in setOf("hello", "hi", "hey", "salam", "مرحبا", "hola", "yo", "hello!", "hi!", "hey!") ||
                lower.startsWith("hello ") || lower.startsWith("hi ") ->
                "👋 Hello! I'm **XiaoAI Core** — I work fully offline. Ask me a capital, the time, a calculation, or a fact. Or open one of the other AIs for specialized help!"
            "who are you" in lower || "your name" in lower ->
                "I'm **XiaoAI** 🤖 — an on-device assistant built into this app. My 11 local AIs work without any server: math, code, translation, units, jokes, stories, quizzes, health, facts and ideas. The 12th (Local LLM) connects to a real model on Ollama / LM Studio / OpenRouter when you want deep chat."
            "what can you do" in lower || "help" in lower ->
                "I can:\n• Answer greetings & general questions\n• Give capitals (try \"Capital of Japan?\")\n• Tell the time & date\n• Do math (try \"What is 24 * 7?\")\n• Tell jokes & facts\n\nThe other AIs go deeper: **MathAI** (calculator), **TranslateAI** (EN ⇄ AR/ES/FR), **UnitAI** (km→miles…), **CodeAI** (snippets), **StoryAI**, **QuizAI**, **HealthAI**, **IdeaAI**, and **Local LLM** for real model chat."
            "what time" in lower ->
                "🕐 It's **${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())}** (${SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())})."
            "what day" in lower || "what date" in lower || "today" in lower ->
                "📅 Today is **${SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())}**."
            "capital of" in lower -> {
                val country = lower.substringAfter("capital of").trim().trim('?')
                val cap = capitals[country] ?: capitals.entries.firstOrNull { country in it.key }?.value
                if (cap != null) "🏛️ The capital of **${country.replaceFirstChar { it.uppercase() }}** is **$cap**."
                else "I don't know the capital of \"$country\" yet — my offline list covers 40+ countries. Try France, Japan, Iraq, Germany, or Brazil."
            }
            "joke" in lower -> answerJokes("joke")
            "fact" in lower -> answerFacts("random fact")
            "translate" in lower -> answerTranslate(text)
            "convert" in lower && Regex("""\d+\s*[a-zA-Z°]+\s+(to|in)\s+[a-zA-Z°]+""").containsMatchIn(lower) -> answerUnit(text)
            Regex("""^\s*-?\d[\d\s.,]*(\s*[+\-*/^%]\s*-?\d[\d\s.,]*)+""").containsMatchIn(text) ||
                (Regex("""\d+\s*[+\-*/^%]\s*\d+""").containsMatchIn(text) && "what is" in lower) ->
                answerMath(text)
            "thank" in lower -> "You're welcome! 😊 Anything else?"
            "bye" in lower -> "Goodbye! 👋 Come back anytime — I'll still be here, offline and ready."
            "how are you" in lower -> "Running great, thank you for asking! ⚡ All 11 of my local AIs are working offline. How can I help you?"
            else -> "🤔 I didn't catch that one. I work best with: greetings, capitals, time/date, simple math, jokes and facts.\n\nFor deeper help, try one of the other AIs — **MathAI** for calculations, **TranslateAI** for words, **CodeAI** for code, **UnitAI** for conversions, **QuizAI** for a game, or **Local LLM** for a real language model."
        }
    }
}
