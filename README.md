# KRONIX

KRONIX is an Android-first, on-device AI assistant project.

## Goals
- Run inference locally on the phone; no Claude, ChatGPT, or hosted inference backend.
- Store chat history and preferences on-device.
- Customizable dark navy/cyan, dark, and light themes.
- Friendly, confident assistant personality.

## Current prototype
This first project scaffold provides the Android app shell and a GitHub Actions debug-APK build. **Local model inference is not connected yet.** The next engineering step is integrating a compatible GGUF runtime (for example llama.cpp) and selecting a quantized model that fits the device's real RAM and thermal limits.

## Build
Push to `main` or run the **Android Debug APK** workflow manually. The workflow uploads an installable debug APK as an artifact.
