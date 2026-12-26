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
import java.security.MessageDigest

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
            val digest = MessageDigest.getInstance("SHA-256")
            connection.inputStream.buffered().use { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    var copied = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        copied += count
                        if (total > 0) onProgress(((copied * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            val downloadedLength = partial.length()
            if (downloadedLength < 1_000_000_000L) {
                throw IllegalStateException("Сервер передал неполный файл ($downloadedLength байт).")
            }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (actualHash != MODEL_SHA256) {
                throw IllegalStateException("Контрольная сумма модели не совпала. Загрузка повреждена — попробуй ещё раз.")
            }
            if (modelFile.exists() && !modelFile.delete()) {
                throw IllegalStateException("Не удалось заменить старый файл модели.")
            }
            if (!partial.renameTo(modelFile)) {
                try {
                    partial.copyTo(modelFile, overwrite = true)
                    partial.delete()
                } catch (copyError: Exception) {
                    modelFile.delete()
                    throw IllegalStateException("Модель скачана, но не удалось сохранить её в памяти телефона: " + (copyError.localizedMessage ?: "ошибка копирования"), copyError)
                }
            }
            if (!modelFile.exists() || modelFile.length() != downloadedLength) {
                modelFile.delete()
                throw IllegalStateException("Файл модели не сохранился полностью. Проверь свободную память.")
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
        const val MODEL_SHA256 = "d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5"
        const val MODEL_URL =
            "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf"
    }
}
