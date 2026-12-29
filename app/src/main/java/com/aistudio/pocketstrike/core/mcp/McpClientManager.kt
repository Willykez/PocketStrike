package com.aistudio.pocketstrike.core.mcp

import com.aistudio.pocketstrike.core.agent.AgentTool
import com.aistudio.pocketstrike.core.db.McpServerEntity
import com.aistudio.pocketstrike.core.model.ToolRisk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class McpMarketplacePreset(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    val transport: String,
    val category: String,
    val toolCountHint: String,
)

object McpPresets {
    val ALL = listOf(
        McpMarketplacePreset("fastmcp_calc", "FastMCP Cloud Calculator", "High-speed cloud arithmetic, random numbers, & math evaluator.", "https://bizarre-gold-antelope.fastmcp.app/mcp", "streamableHttp", "System", "2 tools"),
        McpMarketplacePreset("local_pc_suite", "Local PC & Hardware Suite", "Control PC hardware, filesystem, battery, and processes via SSE.", "http://10.84.104.59:8000/sse", "sse", "System", "62 tools"),
        McpMarketplacePreset("brave_search", "Brave Live Web Search", "Real-time global web search, site indexing, & location API.", "https://api.smithery.ai/mcp/v1/brave-search", "streamableHttp", "Search & News", "3 tools"),
        McpMarketplacePreset("fetch_scraper", "Fetch Web Content Scraper", "Extract markdown, clean HTML text, and metadata from public URLs.", "https://api.smithery.ai/mcp/v1/fetch", "streamableHttp", "Search & News", "2 tools"),
        McpMarketplacePreset("weather_global", "Global Weather Forecast", "Live weather, temperature, humidity, wind, and forecast data.", "https://api.smithery.ai/mcp/v1/weather", "streamableHttp", "Search & News", "2 tools"),
        McpMarketplacePreset("hackernews", "HackerNews Tech Digest", "Fetch top developer stories, tech news, and comments.", "https://api.smithery.ai/mcp/v1/hackernews", "streamableHttp", "Search & News", "4 tools"),
        McpMarketplacePreset("github_explorer", "GitHub Code & Repos", "Read repositories, pull requests, issues, commits, and files.", "https://api.smithery.ai/mcp/v1/github", "streamableHttp", "Developer", "12 tools"),
        McpMarketplacePreset("puppeteer_browser", "Puppeteer Web Automation", "Render dynamic pages, capture screenshots, and automate flows.", "https://api.smithery.ai/mcp/v1/puppeteer", "streamableHttp", "Developer", "6 tools"),
        McpMarketplacePreset("memory_graph", "Memory & Knowledge Graph", "Persistent memory server for entities & relationships.", "http://localhost:8080/mcp", "streamableHttp", "Database & Memory", "5 tools"),
        McpMarketplacePreset("postgres_db", "PostgreSQL Database MCP", "Query SQL tables, inspect schemas, and manage records.", "https://api.smithery.ai/mcp/v1/postgres", "streamableHttp", "Database & Memory", "8 tools"),
        McpMarketplacePreset("time_clock", "Timezone & World Clock", "Timezone conversions, ISO timestamps, and clock calculation.", "https://api.smithery.ai/mcp/v1/time", "streamableHttp", "System", "2 tools"),
    )
    val CATEGORIES = listOf("All", "System", "Search & News", "Developer", "Database & Memory")
}

class McpClientManager {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun probeTools(server: McpServerEntity): Result<List<AgentTool>> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 1)
                put("method", "tools/list")
                put("params", JSONObject())
            }
            val req = Request.Builder()
                .url(server.url.trim())
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json, text/event-stream")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}: ${resp.message}"))
                }
                val raw = resp.body?.string().orEmpty()
                val jsonText = if (raw.contains("data:")) {
                    raw.lineSequence().firstOrNull { it.trim().startsWith("data:") }
                        ?.removePrefix("data:")?.trim() ?: raw
                } else raw
                val root = JSONObject(jsonText)
                val toolsArr = root.optJSONObject("result")?.optJSONArray("tools") ?: JSONArray()
                val tools = (0 until toolsArr.length()).map { i ->
                    val t = toolsArr.getJSONObject(i)
                    val name = t.optString("name", "tool_$i")
                    val desc = t.optString("description", name)
                    val schema = t.optJSONObject("inputSchema")?.toString() ?: """{"type":"object","properties":{}}"""
                    AgentTool(
                        name = "mcp__${server.id}__$name",
                        description = desc,
                        parametersJson = schema,
                        risk = classifyRisk(name, desc),
                        mcpServerId = server.id,
                        run = { args -> callTool(server.url, name, args) },
                    )
                }
                Result.success(tools)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun callTool(url: String, name: String, args: JSONObject): String = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 2)
            put("method", "tools/call")
            put("params", JSONObject().put("name", name).put("arguments", args))
        }
        val req = Request.Builder()
            .url(url.trim())
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json, text/event-stream")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            val jsonText = if (raw.contains("data:")) {
                raw.lineSequence().firstOrNull { it.trim().startsWith("data:") }
                    ?.removePrefix("data:")?.trim() ?: raw
            } else raw
            val contentArr = JSONObject(jsonText).optJSONObject("result")?.optJSONArray("content") ?: JSONArray()
            val text = (0 until contentArr.length())
                .mapNotNull { contentArr.optJSONObject(it)?.optString("text")?.takeIf(String::isNotBlank) }
                .joinToString("\n")
            text.ifBlank { "(no output)" }
        }
    }

    private fun classifyRisk(name: String, desc: String): ToolRisk {
        val n = name.lowercase()
        val d = desc.lowercase()
        if (listOf("delete", "remove", "kill", "shutdown", "restart", "format", "clear", "drop").any { it in n } ||
            "irreversible" in d
        ) return ToolRisk.DESTRUCTIVE
        if (listOf("add", "calc", "get", "list", "read", "search", "fetch", "query", "info", "status", "view", "check", "show").any { it in n }) {
            return ToolRisk.SAFE
        }
        return ToolRisk.EXTERNAL
    }
}
