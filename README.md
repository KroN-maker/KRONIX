# KRONIX 1 GEN

The first generation of an independent, Android-first AI assistant.

## Product principles
- KRONIX is not a wrapper around Claude or ChatGPT.
- The target is an open-weight language model running directly on the Android device.
- Internet access is used for web search and browser features; the assistant should retain an offline-capable local core.
- Chat history and preferences should be stored locally and remain under the user's control.
- Personality: friendly, clever, confident, with humor and a distinct character.
- Interface direction: customizable dark navy/cyan, dark premium, and light/blue themes.

## Browser support
- The app can hand a URL to Android's system app chooser. The user can select any compatible installed browser, including Chrome, Firefox, Opera, or Yandex Browser when installed and registered to open links.
- Directly reading browser tabs, extracting page contents, and controlling browser sessions are not implemented yet.
- Web search with citations and page summarization are planned next.

## Generation 1 roadmap
1. Stabilize the Android app shell and repeatable APK builds.
2. Integrate an on-device open model runtime and model download/import flow.
3. Add local conversation history, memory controls, and model settings.
4. Add web search with source links and page summarization.
5. Add an in-app browser/page handoff with user approval for sensitive actions.
6. Add theme, personality, and performance settings for Android phones.

## Current status
The repository now includes the official llama.cpp Android inference library as a pinned source checkout in CI, a local Qwen3-1.7B Q4_K_M model downloader, and chat wiring to the on-device inference API. The model is downloaded separately (about 1.28 GB) and is not bundled into the APK. The first native build and on-device inference still require successful CI validation and a real-device test. Web search is not implemented.

## Build
Pushing to main triggers the Android Debug APK workflow. On success, GitHub Actions uploads app-debug.apk as a workflow artifact.
