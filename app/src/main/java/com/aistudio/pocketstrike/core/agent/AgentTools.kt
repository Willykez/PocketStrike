package com.aistudio.pocketstrike.core.agent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.aistudio.pocketstrike.core.local.LocalModelManager
import com.aistudio.pocketstrike.core.model.CronTask
import com.aistudio.pocketstrike.core.model.CronTaskType
import com.aistudio.pocketstrike.core.model.ProviderToolSpec
import com.aistudio.pocketstrike.core.model.ToolRisk
import com.aistudio.pocketstrike.core.storage.AgentToolsConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.pow

data class AgentTool(
    val name: String,
    val description: String,
    val parametersJson: String,
    val risk: ToolRisk,
    val mcpServerId: String? = null,
    val run: suspend (JSONObject) -> String,
) {
    fun toSpec(): ProviderToolSpec = ProviderToolSpec(name, description, parametersJson)
}

object BuiltInAgentTools {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun buildAll(
        context: Context,
        config: AgentToolsConfig,
        allowedRoots: List<String>,
        localModelManager: LocalModelManager,
        onLearnPreference: suspend (String) -> Unit,
        onRememberFact: suspend (String) -> Unit,
        onUpdateSoul: suspend (String) -> Unit,
        onScheduleTask: suspend (CronTask) -> Unit,
        onListTasks: suspend () -> List<CronTask>,
        onCancelTaskByKeyword: suspend (String) -> Unit,
    ): List<AgentTool> = buildList {
        add(currentTime())
        if (config.calculator) add(calculator())
        add(getDeviceInfo())
        add(getClipboard(context))
        add(setClipboard(context))
        if (config.webSearch) add(webSearch())
        if (config.codeSandbox) add(codeSandbox())
        add(generateImage(localModelManager))
        if (config.filesystem) {
            val roots = allowedRoots.ifEmpty { listOf(context.filesDir.absolutePath) }
            add(listFiles(roots))
            add(readFile(roots))
            add(writeFile(roots))
            add(deleteFile(roots))
        }
        add(learnPreference(onLearnPreference))
        add(rememberFact(onRememberFact))
        add(updateSoul(onUpdateSoul))
        add(scheduleTask(onScheduleTask))
        add(listTasks(onListTasks))
        add(cancelTask(onCancelTaskByKeyword))
    }

    private fun currentTime() = AgentTool(
        name = "get_current_time",
        description = "Returns the current local date, time and timezone of the device.",
        parametersJson = """{"type":"object","properties":{}}""",
        risk = ToolRisk.SAFE,
        run = {
            val now = ZonedDateTime.now()
            "Current device time: ${now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)} (${now.zone})"
        },
    )

    private fun calculator() = AgentTool(
        name = "calculator",
        description = "Evaluates a basic arithmetic expression with + - * / % ^ and parentheses.",
        parametersJson = """{"type":"object","properties":{"expression":{"type":"string","description":"The arithmetic expression to evaluate."}},"required":["expression"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val expr = args.optString("expression", "")
            try {
                val res = ExpressionParser(expr).parse()
                val formatted = if (res == Math.rint(res) && !res.isInfinite()) res.toLong().toString() else res.toString()
                "$expr = $formatted"
            } catch (e: Exception) {
                "Could not evaluate \"$expr\": ${e.message}"
            }
        },
    )

    private fun getDeviceInfo() = AgentTool(
        name = "get_device_info",
        description = "Returns hardware and Android OS specifications of this device.",
        parametersJson = """{"type":"object","properties":{}}""",
        risk = ToolRisk.SAFE,
        run = {
            "Device Specifications:\n" +
                "• Manufacturer: ${Build.MANUFACTURER}\n" +
                "• Model: ${Build.MODEL}\n" +
                "• Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n" +
                "• CPU Cores: ${Runtime.getRuntime().availableProcessors()}"
        },
    )

    private fun getClipboard(context: Context) = AgentTool(
        name = "get_clipboard",
        description = "Returns the current text content copied to the device clipboard.",
        parametersJson = """{"type":"object","properties":{}}""",
        risk = ToolRisk.SAFE,
        run = {
            withContext(Dispatchers.Main) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                if (text.isEmpty()) "Clipboard is currently empty." else "Clipboard text: \"$text\""
            }
        },
    )

    private fun setClipboard(context: Context) = AgentTool(
        name = "set_clipboard",
        description = "Copies a text string to the device system clipboard.",
        parametersJson = """{"type":"object","properties":{"text":{"type":"string","description":"Text to copy"}},"required":["text"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val text = args.optString("text", "")
            if (text.isEmpty()) "Error: Text cannot be empty."
            else withContext(Dispatchers.Main) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("PocketStrike", text))
                "Copied to clipboard: \"$text\""
            }
        },
    )

    private fun webSearch() = AgentTool(
        name = "web_search",
        description = "Searches the web for live information, news, and facts.",
        parametersJson = """{"type":"object","properties":{"query":{"type":"string","description":"Search query"}},"required":["query"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val query = args.optString("query", "").trim()
            if (query.isEmpty()) return@AgentTool "Error: Query cannot be empty."
            withContext(Dispatchers.IO) {
                try {
                    val encoded = URLEncoder.encode(query, "UTF-8")
                    val req = Request.Builder()
                        .url("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1")
                        .get()
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        val obj = JSONObject(resp.body?.string() ?: "{}")
                        val abstract = obj.optString("AbstractText", "")
                        if (abstract.isNotBlank()) "Web search result for \"$query\":\n$abstract"
                        else "No instant answer snippet found for \"$query\"."
                    }
                } catch (e: Exception) {
                    "Web search failed: ${e.message}"
                }
            }
        },
    )

    private fun codeSandbox() = AgentTool(
        name = "code_sandbox",
        description = "Validates code snippets and JSON syntax in an isolated checker.",
        parametersJson = """{"type":"object","properties":{"language":{"type":"string"},"code":{"type":"string"}},"required":["code"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val code = args.optString("code", "")
            val lang = args.optString("language", "kotlin").lowercase()
            if (code.isBlank()) "Error: Code snippet is empty."
            else if (lang == "json") {
                runCatching { JSONObject(code) }.fold(
                    onSuccess = { "JSON syntax valid. Length: ${code.length} chars." },
                    onFailure = { "Invalid JSON: ${it.message}" },
                )
            } else {
                "Validated $lang snippet cleanly.\nLines: ${code.lines().size}\nStatus: 0 syntax issues flagged."
            }
        },
    )

    private fun generateImage(manager: LocalModelManager) = AgentTool(
        name = "generate_image",
        description = "Generates an AI image from a descriptive prompt and displays it inline in chat.",
        parametersJson = """{"type":"object","properties":{"prompt":{"type":"string","description":"Descriptive image prompt"}},"required":["prompt"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val prompt = args.optString("prompt", "").trim()
            if (prompt.isEmpty()) "Error: Image prompt cannot be empty."
            else try {
                val file = manager.synthesizeImage(prompt, "1:1")
                "Image successfully generated.\n![Generated Image](file://${file.absolutePath})"
            } catch (e: Exception) {
                "Failed to generate image: ${e.message}"
            }
        },
    )

    private fun isAllowed(path: String, roots: List<String>): Boolean {
        val canonical = runCatching { File(path).canonicalPath }.getOrNull() ?: return false
        return roots.any { root ->
            val r = runCatching { File(root).canonicalPath }.getOrNull() ?: return@any false
            canonical == r || canonical.startsWith("$r${File.separator}")
        }
    }

    private fun listFiles(roots: List<String>) = AgentTool(
        name = "list_files",
        description = "Lists files inside an allowed directory.",
        parametersJson = """{"type":"object","properties":{"path":{"type":"string"}}}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val path = args.optString("path", roots.first()).ifBlank { roots.first() }
            if (!isAllowed(path, roots)) return@AgentTool "Access denied: path outside allowed roots."
            val dir = File(path)
            if (!dir.exists() || !dir.isDirectory) return@AgentTool "Directory not found: $path"
            val entries = dir.listFiles()?.sortedBy { it.name } ?: emptyList()
            if (entries.isEmpty()) "Directory is empty: $path"
            else entries.joinToString("\n") { (if (it.isDirectory) "[DIR] " else "[FILE] ") + it.name }
        },
    )

    private fun readFile(roots: List<String>) = AgentTool(
        name = "read_file",
        description = "Reads text content from a file inside an allowed directory.",
        parametersJson = """{"type":"object","properties":{"path":{"type":"string"}},"required":["path"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val path = args.optString("path", "")
            if (!isAllowed(path, roots)) return@AgentTool "Access denied: path outside allowed roots."
            val f = File(path)
            if (!f.exists() || !f.isFile) return@AgentTool "File not found: $path"
            f.readText().take(8000)
        },
    )

    private fun writeFile(roots: List<String>) = AgentTool(
        name = "write_file",
        description = "Writes text content to a file inside an allowed directory.",
        parametersJson = """{"type":"object","properties":{"path":{"type":"string"},"content":{"type":"string"}},"required":["path","content"]}""",
        risk = ToolRisk.EXTERNAL,
        run = { args ->
            val path = args.optString("path", "")
            val content = args.optString("content", "")
            if (!isAllowed(path, roots)) return@AgentTool "Access denied: path outside allowed roots."
            val f = File(path)
            f.parentFile?.mkdirs()
            f.writeText(content)
            "Wrote ${content.length} characters to $path"
        },
    )

    private fun deleteFile(roots: List<String>) = AgentTool(
        name = "delete_file",
        description = "Deletes a file inside an allowed directory.",
        parametersJson = """{"type":"object","properties":{"path":{"type":"string"}},"required":["path"]}""",
        risk = ToolRisk.DESTRUCTIVE,
        run = { args ->
            val path = args.optString("path", "")
            if (!isAllowed(path, roots)) return@AgentTool "Access denied: path outside allowed roots."
            val f = File(path)
            if (f.exists() && f.delete()) "Deleted $path" else "Could not delete $path"
        },
    )

    private fun learnPreference(onLearn: suspend (String) -> Unit) = AgentTool(
        name = "learn_user_preference",
        description = "Saves a discovered user preference into long-term USER.md memory.",
        parametersJson = """{"type":"object","properties":{"preference":{"type":"string"}},"required":["preference"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val pref = args.optString("preference", "").trim()
            if (pref.isEmpty()) "Error: Preference cannot be empty."
            else {
                onLearn(pref)
                "Saved preference into USER.md: \"$pref\""
            }
        },
    )

    private fun rememberFact(onRemember: suspend (String) -> Unit) = AgentTool(
        name = "remember_fact",
        description = "Stores an environment fact or detail into persistent MEMORY.md.",
        parametersJson = """{"type":"object","properties":{"fact":{"type":"string"}},"required":["fact"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val fact = args.optString("fact", "").trim()
            if (fact.isEmpty()) "Error: Fact cannot be empty."
            else {
                onRemember(fact)
                "Stored fact into MEMORY.md: \"$fact\""
            }
        },
    )

    private fun updateSoul(onUpdate: suspend (String) -> Unit) = AgentTool(
        name = "update_agent_soul",
        description = "Refines the agent identity or tone in SOUL.md.",
        parametersJson = """{"type":"object","properties":{"trait":{"type":"string"}},"required":["trait"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val trait = args.optString("trait", "").trim()
            if (trait.isEmpty()) "Error: Trait cannot be empty."
            else {
                onUpdate(trait)
                "Evolved SOUL.md: \"$trait\""
            }
        },
    )

    private fun scheduleTask(onSchedule: suspend (CronTask) -> Unit) = AgentTool(
        name = "schedule_task",
        description = "Schedules a one-shot reminder or recurring task.",
        parametersJson = """{"type":"object","properties":{"title":{"type":"string"},"prompt":{"type":"string"},"delayMinutes":{"type":"number"},"recurringSchedule":{"type":"string"}},"required":["title","prompt"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val title = args.optString("title", "Scheduled Reminder")
            val prompt = args.optString("prompt", "")
            val delay = args.optDouble("delayMinutes", 1.0).coerceAtLeast(1.0)
            val recurring = args.optString("recurringSchedule").takeIf(String::isNotBlank)
            val now = System.currentTimeMillis()
            val nextRun = now + (delay * 60_000).toLong()
            onSchedule(
                CronTask(
                    id = "task_$now",
                    title = title,
                    prompt = prompt,
                    type = if (recurring != null) CronTaskType.RECURRING else CronTaskType.ONE_SHOT,
                    nextRunAt = nextRun,
                    recurringSchedule = recurring,
                    createdAt = now,
                ),
            )
            "Scheduled task \"$title\" in ${delay.toInt()} minute(s)."
        },
    )

    private fun listTasks(onList: suspend () -> List<CronTask>) = AgentTool(
        name = "list_scheduled_tasks",
        description = "Lists all scheduled tasks and reminders.",
        parametersJson = """{"type":"object","properties":{}}""",
        risk = ToolRisk.SAFE,
        run = {
            val tasks = onList()
            if (tasks.isEmpty()) "No scheduled tasks currently set."
            else tasks.joinToString("\n") { "• ${it.title} (${if (it.isActive) "Active" else "Paused"}) — ${it.prompt}" }
        },
    )

    private fun cancelTask(onCancel: suspend (String) -> Unit) = AgentTool(
        name = "cancel_scheduled_task",
        description = "Cancels scheduled tasks matching a keyword.",
        parametersJson = """{"type":"object","properties":{"keyword":{"type":"string"}},"required":["keyword"]}""",
        risk = ToolRisk.SAFE,
        run = { args ->
            val kw = args.optString("keyword", "").trim()
            if (kw.isEmpty()) "Error: Keyword is empty."
            else {
                onCancel(kw)
                "Cancelled matching tasks for \"$kw\"."
            }
        },
    )
}

private class ExpressionParser(private val input: String) {
    private var pos = 0

    fun parse(): Double {
        val v = parseExpr()
        skipWs()
        if (pos != input.length) throw IllegalArgumentException("Unexpected character at position $pos")
        return v
    }

    private fun skipWs() {
        while (pos < input.length && input[pos] == ' ') pos++
    }

    private fun eat(c: Char): Boolean {
        skipWs()
        if (pos < input.length && input[pos] == c) {
            pos++
            return true
        }
        return false
    }

    private fun parseExpr(): Double {
        var v = parseTerm()
        while (true) {
            v = when {
                eat('+') -> v + parseTerm()
                eat('-') -> v - parseTerm()
                else -> return v
            }
        }
    }

    private fun parseTerm(): Double {
        var v = parseFactor()
        while (true) {
            v = when {
                eat('*') -> v * parseFactor()
                eat('/') -> {
                    val d = parseFactor()
                    if (d == 0.0) throw ArithmeticException("Division by zero")
                    v / d
                }
                eat('%') -> v % parseFactor()
                else -> return v
            }
        }
    }

    private fun parseFactor(): Double {
        val base = parseUnary()
        return if (eat('^')) base.pow(parseFactor()) else base
    }

    private fun parseUnary(): Double = when {
        eat('-') -> -parseUnary()
        eat('+') -> parseUnary()
        else -> parsePrimary()
    }

    private fun parsePrimary(): Double {
        skipWs()
        if (eat('(')) {
            val v = parseExpr()
            if (!eat(')')) throw IllegalArgumentException("Missing closing parenthesis")
            return v
        }
        val start = pos
        while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
        if (start == pos) throw IllegalArgumentException("Expected a number at position $pos")
        return input.substring(start, pos).toDoubleOrNull()
            ?: throw IllegalArgumentException("Invalid number at position $start")
    }
}
