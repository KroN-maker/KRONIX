# KRONIX

KRONIX is an Android-first AI assistant project.

## Product direction
- The assistant's core language model is intended to run on the phone using an open model/runtime; it is not a Claude or ChatGPT wrapper.
- Internet access is available for online search and browser-based tools.
- Chat history, preferences, and local assistant data are stored on-device.
- Customizable dark navy/cyan, dark, and light themes.
- Friendly, confident assistant personality.

## Browser and web features
Planned capabilities:
- Search the web and summarize results with source links.
- Open links in installed Android browsers (such as Chrome, Firefox, or another browser selected by the user).
- Add an in-app browsing view and page-content handoff to KRONIX, with clear user consent before sensitive actions.
- Browser access is not implemented in this initial scaffold yet.

## Current prototype
This first project scaffold provides the Android app shell and a GitHub Actions debug-APK build. **The language model, web search, and browser integration are not connected yet.** The next engineering steps are to integrate a compatible model runtime and add web-search/browser components.

## Build
Push to `main` or run the **Android Debug APK** workflow manually. The workflow uploads an installable debug APK as an artifact.
