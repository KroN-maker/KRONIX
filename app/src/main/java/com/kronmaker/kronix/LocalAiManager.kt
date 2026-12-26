package com.kronmaker.kronix

import android.content.Context
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class LocalAiManager(context: Context) {
    val engine: InferenceEngine = AiChat.getInferenceEngine(context.applicationContext)
    private val modelDir = File(context.filesDir, "models").apply {
        if (!exists() && !mkdirs()) throw IllegalStateException("Не удалось создать папку для модели.")
    }
    val modelFile = File(modelDir, "Qwen3-1.7B-Q4_K_M.gguf")
    val hasModel: Boolean get() = modelFile.isFile && modelFile.length() == MODEL_SIZE_BYTES

    suspend fun downloadModel(onProgress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        if (modelDir.usableSpace < MODEL_SIZE_BYTES + 300_000_000L) {
            throw IllegalStateException("Недостаточно места: освободи не менее 1,6 ГБ во внутренней памяти телефона.")
        }

        val partial = File(modelDir, modelFile.name + ".part")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 30_000
                readTimeout = 120_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("Accept-Encoding", "identity")
                useCaches = false
            }
            connection.connect()
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Хранилище модели вернуло HTTP $code.")
            }

            val remoteLength = connection.contentLengthLong
            if (remoteLength > 0 && remoteLength != MODEL_SIZE_BYTES) {
                throw IllegalStateException("Сервер отдал неожиданный размер файла: $remoteLength байт.")
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var copied = 0L
            connection.inputStream.buffered().use { input ->
                FileOutputStream(partial, false).use { fileOutput ->
                    val output = fileOutput.buffered()
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        copied += count
                        onProgress(((copied * 100L) / MODEL_SIZE_BYTES).toInt().coerceIn(0, 99))
                    }
                    output.flush()
                    fileOutput.fd.sync()
                }
            }

            if (copied != MODEL_SIZE_BYTES || partial.length() != MODEL_SIZE_BYTES) {
                throw IllegalStateException("Загрузка завершилась, но размер файла неверный: $copied байт из $MODEL_SIZE_BYTES. Попробуй ещё раз через стабильный Wi-Fi.")
            }

            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualHash.equals(MODEL_SHA256, ignoreCase = true)) {
                throw IllegalStateException("Файл скачался, но проверка целостности не прошла (SHA-256). Повтори загрузку.")
            }

            if (modelFile.exists() && !modelFile.delete()) {
                throw IllegalStateException("Не удалось удалить старую версию файла модели.")
            }
            if (!partial.renameTo(modelFile)) {
                try {
                    partial.copyTo(modelFile, overwrite = true)
                    if (modelFile.length() != MODEL_SIZE_BYTES) {
                        throw IllegalStateException("После копирования размер файла не совпал.")
                    }
                    if (!partial.delete()) partial.deleteOnExit()
                } catch (copyError: Exception) {
                    modelFile.delete()
                    throw IllegalStateException("Модель проверена, но Android не смог сохранить её в папке приложения: ${copyError.message ?: copyError.javaClass.simpleName}.", copyError)
                }
            }

            if (!modelFile.isFile || modelFile.length() != MODEL_SIZE_BYTES) {
                modelFile.delete()
                throw IllegalStateException("Android не сохранил файл модели полностью. Проверь свободное место.")
            }
            onProgress(100)
        } catch (error: Exception) {
            partial.delete()
            if (error is IllegalStateException && !error.message.isNullOrBlank()) throw error
            throw IllegalStateException("Сбой загрузчика (${error.javaClass.simpleName}): ${error.message ?: "подробности ошибки недоступны"}. Проверь интернет и свободную память.", error)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun loadModel() {
        if (!hasModel) throw IllegalStateException("Файл модели отсутствует или повреждён. Скачай его заново.")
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
        const val MODEL_SIZE_BYTES = 1_282_439_264L
        const val MODEL_SHA256 = "d2387ca2dbfee2ffabce7120d3770dadca0b293052bc2f0e138fdc940d9bc7b5"
        const val MODEL_URL =
            "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf"
    }
}
