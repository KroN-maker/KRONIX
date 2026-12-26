# KRONIX 1 GEN — Local AI Engine Plan

## Target device
Primary development and test device: Xiaomi Redmi Note 13 Pro 4G.
- SoC: MediaTek Helio G99-Ultra
- CPU: 8 cores, up to 2.2 GHz
- GPU: Mali-G57 MC2
- Officially listed configuration used as a baseline: 8 GB physical RAM; regional configurations may differ.

## Architecture decision
- Run inference on the phone; no ChatGPT, Claude, or other hosted model API in the core chat path.
- Initial runtime direction: llama.cpp with its Android integration and GGUF model format.
- Start with CPU inference for broad compatibility. Benchmark before attempting any device-specific acceleration.
- Keep the model as a separately downloaded file rather than bundling a multi-gigabyte model into the APK.
- Ordinary chat must work offline after the model has been downloaded.

## Initial model candidates
1. Primary candidate: Qwen3-1.7B Instruct, GGUF Q4_K_M. Approximate quantized file size is around 1.1 GB in the surfaced mobile model catalog. This is a candidate, not a confirmed performance result for this phone.
2. Fallback: Qwen3-0.6B, quantized GGUF. Smaller and lighter, but less capable.

The final choice must be based on an on-device test measuring load time, generation speed, peak memory, heat, and battery use. Do not promise a token-per-second rate before testing.

## Implementation sequence
1. Add native llama.cpp Android runtime through the Android NDK/CMake build.
2. Add model manager: download/import, progress, free-space check, integrity check, delete, and model selection.
3. Load GGUF from app-private storage and stream generated tokens to the Compose chat.
4. Add configurable context length and generation limits to control memory.
5. Persist conversations locally; never send chat content to a cloud model.
6. Add optional online search as a separate tool. It may use the internet, but must not replace the local model.

## Safety and product behavior
- Show a clear offline/online indicator.
- Never claim the model is loaded until the runtime confirms successful loading.
- Ask before opening links that submit data or performing sensitive actions.
- Provide a stop-generation control and handle low-memory failures without crashing.
- Preserve the existing Firebase account flow; authentication is not the AI engine.

## References
- llama.cpp Android documentation: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- Qwen3 model family: https://huggingface.co/Qwen
