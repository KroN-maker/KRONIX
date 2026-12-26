package com.kronmaker.kronix

import android.content.Context
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class LocalAiManager(context: Context) {
    val engine: InferenceEngine = AiChat.getInferenceEngine(context.applicationContext)
    private val modelDir = File(context.filesDir, "models").apply { mkdirs() }
    val modelFile = File(modelDir, "Qwen3-1.7B-Q4_K_M.gguf")
    val hasModel: Boolean get() = modelFile.exists() && modelFile.length() > 100_000_000L

    suspend fun downloadModel(onProgress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        if (modelDir.usableSpace < 2_000_000_000L) {
            throw IllegalStateException("Нужно освободить минимум 2 ГБ памяти.")
        }
        val partial = File(modelDir, modelFile.name + ".part")
        val connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Сервер модели ответил: HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            connection.inputStream.buffered().use { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    var copied = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        copied += count
                        if (total > 0) onProgress(((copied * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            if (partial.length() < 1_000_000_000L) {
                throw IllegalStateException("Файл модели скачался не полностью. Попробуй ещё раз.")
            }
            if (modelFile.exists()) modelFile.delete()
            if (!partial.renameTo(modelFile)) {
                throw IllegalStateException("Не удалось сохранить файл модели.")
            }
            onProgress(100)
        } catch (error: Exception) {
            partial.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    suspend fun loadModel() {
        engine.loadModel(modelFile.absolutePath)
        engine.setSystemPrompt(
            "Ты KRONIX — самостоятельный ИИ-помощник. Отвечай на русском языке, " +
            "дружелюбно, умно и уверенно. Будь честным: не выдумывай факты и говори, " +
            "если чего-то не знаешь. Не утверждай, что у тебя есть доступ к интернету, " +
            "файлам или устройству, если такого доступа нет."
        )
    }

    fun answer(prompt: String): Flow<String> = engine.sendUserPrompt(prompt, 320)

    companion object {
        const val MODEL_URL =
            "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf"
    }
}
