# MiniGPT — HONOR 200 Pro optimized Android starter

MiniGPT is a native Android offline chat app starter using Kotlin/Jetpack Compose and llama.cpp for local GGUF inference. This profile targets the HONOR 200 Pro (Snapdragon 8s Gen 3 / Adreno 735 / 12 GB RAM / 512 GB storage configuration).

## Device-tuned starting profile

| Setting | Starting value | Reason |
|---|---:|---|
| Model | Qwen3-4B GGUF | Good quality-to-size for a phone |
| Quantization | Q5_K_M (2.89 GB) | High-quality starting point |
| Alternative quality | Q6_K (3.31 GB) | Try only if Q5 is stable and memory headroom is good |
| Fallback | Q4_K_M (2.50 GB) | Use if memory pressure, heat, or slowdowns occur |
| Context | 4,096 tokens | Keeps KV-cache memory bounded |
| Prompt batch | 256 | Lower peak memory than 512 |
| Micro-batch | 128 | Conservative prompt processing |
| CPU threads | 5 | Balanced initial setting for this 8-core SoC |
| GPU layers | 0 (CPU baseline) | Avoid assuming Vulkan/Adreno support before testing |
| Max response | 384 tokens | Limits long generation time and heat |

These are initial tuning values, not a measured performance guarantee. Actual speed and memory use depend on MagicOS version, background apps, thermal state, and the exact llama.cpp build. If the phone heats up or Android closes the app, switch to Q4_K_M, close background apps, and keep context at 4,096.

## Requirements to build

- Android Studio (current stable)
- Android SDK 35
- Android NDK (side by side)
- CMake 3.22.1
- JDK 17
- arm64-v8a Android device
- Keep at least 6–8 GB free storage for the model, app, and temporary import space.

## 1. Get llama.cpp

From the project root:

```bash
git clone --depth 1 https://github.com/ggml-org/llama.cpp.git external/llama.cpp
```

For a reproducible release build, pin the llama.cpp checkout to a commit after a successful test build. The native bridge uses the llama.cpp C API; upstream API changes can require small adjustments.

## 2. Build and install

1. Open the `MiniGPT` folder in Android Studio.
2. Install Android NDK and CMake from SDK Manager → SDK Tools.
3. Select JDK 17 for Gradle.
4. Sync Gradle and build the `app` configuration.
5. Install the resulting debug APK on the HONOR 200 Pro.

This project is a source starter, not a prebuilt or device-tested APK. The Android NDK build must be completed and tested on the phone.

## 3. Download and import a model

Download one GGUF file only (not the whole repository):

- Recommended: `Qwen3-4B-Q5_K_M.gguf` (~2.89 GB)
- Higher quality: `Qwen3-4B-Q6_K.gguf` (~3.31 GB)
- Lower memory fallback: `Qwen3-4B-Q4_K_M.gguf` (~2.50 GB)

Model repository: https://huggingface.co/qtum/Qwen3-4B-GGUF

Download it while connected to Wi-Fi, then open MiniGPT and select the `.gguf` file. Once the model is imported and loaded, turn off Wi-Fi and mobile data to chat offline. The model is not bundled in the APK.

## 4. Performance tuning on the phone

Start with Q5_K_M, 4,096 context, five CPU threads, and CPU inference. Test a few short prompts first. Watch for unusual heat, app restarts, or Android low-memory warnings. If stable, you can experiment with Q6_K. If unstable, use Q4_K_M and reduce context to 2,048 in the Kotlin model-load call.

GPU acceleration is intentionally not enabled in this baseline. llama.cpp has Vulkan support, but the Android build and Adreno driver path must be built and tested before enabling GPU layers. Do not assume GPU offload is automatically faster or more stable on every MagicOS firmware.

## What is included

- Compose chat interface
- GGUF file picker and import to app-private storage
- JNI bridge to llama.cpp
- On-device inference
- Local chat history
- arm64-v8a build target

## Current limitations

- Not yet compiled or tested on an HONOR 200 Pro.
- CPU inference baseline; Vulkan GPU offload not enabled.
- Model import is manual; model download is not built into the app.
- The native bridge is a starter and should be validated against the pinned llama.cpp commit.
- Add streaming, stop-generation, robust model lifecycle handling, and memory-pressure handling before production release.

## References

- HONOR 200 Pro specifications: https://www.honor.com/np/phones/honor-200-pro/spec/
- Qwen3-4B GGUF quantizations: https://huggingface.co/qtum/Qwen3-4B-GGUF
- llama.cpp Android documentation: https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md
- Qwen3 llama.cpp guide: https://github.com/QwenLM/Qwen3/blob/main/docs/source/run_locally/llama.cpp.md
