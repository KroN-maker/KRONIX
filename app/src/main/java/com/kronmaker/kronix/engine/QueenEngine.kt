package com.kronmaker.kronix.engine

import android.content.Context
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * QUEEN is KRONIX's application-owned inference facade.
 *
 * The native llama.cpp backend is deliberately isolated behind this class so
 * that its implementation can be replaced without changing chat or UI code.
 */
class QueenEngine(context: Context) {
    private val runtime: InferenceEngine =
        AiChat.getInferenceEngine(context.applicationContext)

    val state: StateFlow<InferenceEngine.State>
        get() = runtime.state

    suspend fun loadModel(modelPath: String) {
        runtime.loadModel(modelPath)
    }

    suspend fun setSystemPrompt(prompt: String) {
        runtime.setSystemPrompt(prompt)
    }

    fun generate(prompt: String, maxTokens: Int = 320): Flow<String> =
        runtime.sendUserPrompt(prompt, maxTokens)

    fun resetAfterError() {
        runtime.cleanUp()
    }

    fun shutdown() {
        runtime.destroy()
    }
}
