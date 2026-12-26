# KRONIX 1 GEN — Engineering Plan

## Milestone A: Android foundation
- [x] Jetpack Compose application shell
- [x] Internet permission
- [x] Hand URLs to Android's app chooser so the user can select an installed browser
- [x] GitHub Actions debug APK workflow
- [x] Set app identity to KRONIX 1 GEN / version 1.0.0

## Milestone B: Local intelligence
- [x] Set an initial device-aware model target: Qwen3-1.7B Instruct, GGUF Q4_K_M (candidate; must be benchmarked on the target phone)
- [x] Select llama.cpp as the initial Android inference-runtime direction
- [ ] Benchmark Qwen3-1.7B Q4_K_M on Redmi Note 13 Pro 4G; keep Qwen3-0.6B Q4 as the low-memory fallback
- [ ] Integrate the llama.cpp Android runtime
- [ ] Add model download/import, storage checks, and model selection
- [ ] Stream generated tokens into the chat UI
- [ ] Keep ordinary chat available offline after the model is installed

## Milestone C: Web tools
- [ ] Implement web search with source URLs
- [ ] Summarize search results and user-approved page content
- [ ] Add an in-app browser or safe page handoff
- [ ] Ask before submitting forms, signing in, purchasing, or taking other sensitive actions

## Milestone D: Personalization
- [ ] Local conversation history and user-controlled memory
- [ ] Dark navy/cyan, dark premium, and light/blue themes
- [ ] Personality and response-style settings
- [ ] Battery, temperature, and performance controls

## Important
The checked items describe repository changes already made. Unchecked items are not implemented yet. Do not describe KRONIX as a functioning AI until an actual model runtime is integrated and tested.
