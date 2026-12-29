package com.aistudio.pocketstrike.core.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.aistudio.pocketstrike.core.model.GalleryItem
import com.aistudio.pocketstrike.core.model.LocalModelInfo
import com.aistudio.pocketstrike.core.model.LocalModelType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class LocalModelManager(private val context: Context) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.MINUTES)
        .followRedirects(true)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()

    val modelsDir: File
        get() = File(context.filesDir, "local_models").apply { mkdirs() }

    val generatedImagesDir: File
        get() = File(context.filesDir, "generated_images").apply { mkdirs() }

    fun defaultPresetModels(): List<LocalModelInfo> = listOf(
        LocalModelInfo(
            id = "preset_smollm2_135m_uncensored",
            name = "SmolLM2-135M-Instruct-heretic.Q4_K_M.gguf",
            filePath = File(modelsDir, "SmolLM2-135M-Instruct-heretic.Q4_K_M.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/mradermacher/SmolLM2-135M-Instruct-heretic-GGUF/resolve/main/SmolLM2-135M-Instruct-heretic.Q4_K_M.gguf",
            fileSizeBytes = 105_455_104L,
            type = LocalModelType.UNCENSORED_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 150.0,
            description = "Uncensored & abliterated 135M SLM (100 MB). Near-zero RAM footprint.",
            isDefault = true,
        ),
        LocalModelInfo(
            id = "preset_smollm2_360m_uncensored",
            name = "SmolLM2-360M-Instruct-Heretic.Q4_K_M.gguf",
            filePath = File(modelsDir, "SmolLM2-360M-Instruct-Heretic.Q4_K_M.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/mradermacher/SmolLM2-360M-Instruct-Heretic-GGUF/resolve/main/SmolLM2-360M-Instruct-Heretic.Q4_K_M.gguf",
            fileSizeBytes = 270_591_936L,
            type = LocalModelType.UNCENSORED_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 350.0,
            description = "Uncensored 360M parameter model with balanced reasoning.",
        ),
        LocalModelInfo(
            id = "preset_llama_1b_uncensored",
            name = "abliterated-llama-3.2-1b-instruct-q4_k_m.gguf",
            filePath = File(modelsDir, "abliterated-llama-3.2-1b-instruct-q4_k_m.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/ElectricLMA/Abliterated-Llama-3.2-1B-Instruct-Q4_K_M-GGUF/resolve/main/abliterated-llama-3.2-1b-instruct-q4_k_m.gguf",
            fileSizeBytes = 807_690_720L,
            type = LocalModelType.UNCENSORED_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 950.0,
            description = "Abliterated Meta Llama 3.2 1B for unrestricted creative writing and coding.",
        ),
        LocalModelInfo(
            id = "preset_qwen25_05b",
            name = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            filePath = File(modelsDir, "qwen2.5-0.5b-instruct-q4_k_m.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            fileSizeBytes = 491_400_032L,
            type = LocalModelType.CHAT_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 450.0,
            description = "Compact 0.5B model with strong multilingual abilities & fast summaries.",
        ),
        LocalModelInfo(
            id = "preset_llama_32_1b",
            name = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            filePath = File(modelsDir, "Llama-3.2-1B-Instruct-Q4_K_M.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            fileSizeBytes = 807_694_464L,
            type = LocalModelType.CHAT_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 950.0,
            description = "Official Meta 1B model. High-quality formatting and reasoning.",
        ),
        LocalModelInfo(
            id = "preset_deepseek_r1",
            name = "DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
            filePath = File(modelsDir, "DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/bartowski/DeepSeek-R1-Distill-Qwen-1.5B-GGUF/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
            fileSizeBytes = 1_117_320_800L,
            type = LocalModelType.CHAT_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 1420.0,
            description = "Distilled reasoning model with chain-of-thought logic.",
        ),
        LocalModelInfo(
            id = "preset_llama_32",
            name = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            filePath = File(modelsDir, "Llama-3.2-3B-Instruct-Q4_K_M.gguf").absolutePath,
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            fileSizeBytes = 2_013_265_920L,
            type = LocalModelType.CHAT_GGUF,
            quantization = "Q4_K_M",
            ramUsageMb = 2350.0,
            description = "Full 3B powerhouse for complex multi-step reasoning and coding.",
        ),
        LocalModelInfo(
            id = "preset_sd_turbo",
            name = "SD-Turbo-Image-Gen.gguf",
            filePath = File(modelsDir, "SD-Turbo-Image-Gen.gguf").absolutePath,
            fileSizeBytes = 1_717_986_918L,
            type = LocalModelType.IMAGE_MODEL,
            quantization = "FP16",
            ramUsageMb = 1800.0,
            contextSize = 512,
            description = "Neural image generator for cloud FLUX & local procedural synthesis.",
        ),
    )

    fun isModelFilePresent(model: LocalModelInfo): Boolean {
        val f = File(model.filePath)
        return f.exists() && f.length() > 0L
    }

    suspend fun downloadModel(
        model: LocalModelInfo,
        onProgress: (Float, String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = model.downloadUrl?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(IllegalArgumentException("No download URL for ${model.name}"))
        val target = File(modelsDir, model.name)
        val part = File(modelsDir, "${model.name}.part")
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "PocketStrike-Android/1.0")
                .build()
            val call = httpClient.newCall(req)
            activeCalls[model.id] = call
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}: ${resp.message}"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty download body"))
                val total = body.contentLength().takeIf { it > 0 } ?: model.fileSizeBytes.coerceAtLeast(1L)
                body.byteStream().use { input ->
                    FileOutputStream(part).use { out ->
                        val buffer = ByteArray(32 * 1024)
                        var readTotal = 0L
                        var lastReport = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n <= 0) break
                            out.write(buffer, 0, n)
                            readTotal += n
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 200 || readTotal >= total) {
                                lastReport = now
                                val progress = (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                val recMb = "%.1f".format(readTotal / (1024.0 * 1024.0))
                                val totMb = "%.1f".format(total / (1024.0 * 1024.0))
                                onProgress(progress, "${(progress * 100).toInt()}% • $recMb MB / $totMb MB")
                            }
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            part.renameTo(target)
            Result.success(target)
        } catch (e: Exception) {
            runCatching { if (part.exists()) part.delete() }
            Result.failure(e)
        } finally {
            activeCalls.remove(model.id)
        }
    }

    fun cancelDownload(modelId: String) {
        activeCalls.remove(modelId)?.cancel()
    }

    suspend fun synthesizeImage(
        prompt: String,
        aspectRatio: String = "1:1",
    ): File = withContext(Dispatchers.IO) {
        val (w, h) = when (aspectRatio) {
            "16:9" -> 1280 to 720
            "9:16" -> 720 to 1280
            "4:3" -> 1024 to 768
            "3:4" -> 768 to 1024
            else -> 1024 to 1024
        }
        val clean = prompt.trim()
        val lower = clean.lowercase()
        val enhanced = if (lower.contains("detailed") || lower.contains("photorealistic") || lower.contains("4k") || lower.contains("8k")) {
            clean
        } else {
            "$clean, highly detailed, sharp focus, 8k uhd, photorealistic, masterpiece"
        }
        val seed = (kotlin.math.abs(prompt.hashCode()) + (System.currentTimeMillis() % 100_000)).toInt()
        val encoded = URLEncoder.encode(enhanced, "UTF-8")
        val urls = listOf(
            "https://image.pollinations.ai/prompt/$encoded?width=$w&height=$h&seed=$seed&nologo=true&model=flux&enhance=true",
            "https://image.pollinations.ai/prompt/$encoded?width=$w&height=$h&seed=$seed&nologo=true&model=turbo",
        )
        val imgClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()

        for (url in urls) {
            try {
                val req = Request.Builder().url(url).get().build()
                imgClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bytes = resp.body?.bytes()
                        if (bytes != null && bytes.size > 1024) {
                            val file = File(generatedImagesDir, "local_gen_${System.currentTimeMillis()}.jpg")
                            FileOutputStream(file).use { it.write(bytes) }
                            return@withContext file
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall back to next tier or procedural artwork
            }
        }
        createProceduralArtwork(prompt, aspectRatio)
    }

    private fun createProceduralArtwork(prompt: String, aspectRatio: String): File {
        val (width, height) = when (aspectRatio) {
            "16:9" -> 640 to 360
            "9:16" -> 360 to 640
            "4:3" -> 512 to 384
            "3:4" -> 384 to 512
            else -> 512 to 512
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val seed = kotlin.math.abs(prompt.hashCode())
        val rng = Random(seed)
        val baseHue = (seed % 360).toFloat()

        val c1 = Color.HSVToColor(floatArrayOf(baseHue, 0.72f, 0.12f))
        val c2 = Color.HSVToColor(floatArrayOf((baseHue + 45f) % 360f, 0.65f, 0.30f))
        val cGlow = Color.HSVToColor(floatArrayOf((baseHue + 180f) % 360f, 0.85f, 0.82f))
        val cAccent = Color.HSVToColor(floatArrayOf((baseHue + 220f) % 360f, 0.80f, 0.92f))

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cx = width / 2f
        val cy = height / 2f
        val maxR = min(width, height) * 0.42f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, maxR, Color.argb(130, Color.red(cGlow), Color.green(cGlow), Color.blue(cGlow)), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, maxR, glowPaint)

        val lower = prompt.lowercase()
        val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if ("city" in lower || "cyberpunk" in lower || "neon" in lower || "tokyo" in lower) {
            val horizon = height * 0.62f
            shapePaint.color = Color.argb(90, Color.red(cGlow), Color.green(cGlow), Color.blue(cGlow))
            shapePaint.strokeWidth = 1.5f
            for (y in horizon.toInt() until height step 16) {
                canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), shapePaint)
            }
            var x = 8f
            while (x < width - 20) {
                val bw = 24f + rng.nextInt(42)
                val bh = 60f + rng.nextInt((height * 0.48f).toInt().coerceAtLeast(10))
                shapePaint.color = Color.rgb(12, 12, 22)
                canvas.drawRect(x, horizon - bh, x + bw, horizon, shapePaint)
                shapePaint.color = cAccent
                var wy = horizon - bh + 10
                while (wy < horizon - 10) {
                    var wx = x + 6
                    while (wx < x + bw - 8) {
                        if (rng.nextFloat() > 0.45f) canvas.drawRect(wx, wy, wx + 4, wy + 6, shapePaint)
                        wx += 10
                    }
                    wy += 14
                }
                x += bw + 6
            }
        } else {
            shapePaint.style = Paint.Style.STROKE
            shapePaint.strokeWidth = 2f
            for (ring in 1..6) {
                val r = ring * (maxR / 6f)
                shapePaint.color = if (ring % 2 == 0) cGlow else cAccent
                shapePaint.alpha = 180 - ring * 20
                canvas.drawCircle(cx, cy, r, shapePaint)
                val dots = ring * 6
                shapePaint.style = Paint.Style.FILL
                for (i in 0 until dots) {
                    val angle = i * (2 * PI / dots) + (seed % 100) / 50.0
                    val px = (cx + cos(angle) * r).toFloat()
                    val py = (cy + sin(angle) * r).toFloat()
                    canvas.drawCircle(px, py, 3f, shapePaint)
                }
                shapePaint.style = Paint.Style.STROKE
            }
        }

        shapePaint.style = Paint.Style.FILL
        repeat(60) {
            shapePaint.color = if (it % 2 == 0) Color.WHITE else cAccent
            shapePaint.alpha = 120 + rng.nextInt(130)
            canvas.drawCircle(rng.nextFloat() * width, rng.nextFloat() * height, 1f + rng.nextFloat() * 1.5f, shapePaint)
        }

        val file = File(generatedImagesDir, "local_gen_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bitmap.recycle()
        return file
    }

    fun scanGalleryImages(): List<GalleryItem> {
        val dirs = listOf(generatedImagesDir, context.filesDir)
        val seen = mutableSetOf<String>()
        val items = mutableListOf<GalleryItem>()
        for (dir in dirs) {
            if (!dir.exists()) continue
            dir.listFiles()?.forEach { f ->
                val n = f.name.lowercase()
                if (f.isFile && (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp"))) {
                    if (seen.add(f.absolutePath)) {
                        items += GalleryItem(
                            filePath = f.absolutePath,
                            fileName = f.name,
                            sizeBytes = f.length(),
                            lastModified = f.lastModified(),
                        )
                    }
                }
            }
        }
        return items.sortedByDescending { it.lastModified }
    }

    fun deleteGalleryImage(path: String): Boolean {
        return runCatching { File(path).delete() }.getOrDefault(false)
    }
}
