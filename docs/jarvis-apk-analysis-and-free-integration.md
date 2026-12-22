# JARVIS APK analysis and local AI integration

Date: 2026-12-22

## What was observed in the supplied JarvisFree APK

The uploaded APK could be opened for an initial ZIP inventory (1,773 entries). The mounted copy later failed ZIP central-directory reads, so this is a partial inventory, not complete reverse engineering.

Observed components:
- `libllama.so`, `libllama_jni.so`, and `libggml*.so`: llama.cpp/ggml native inference stack.
- ONNX Runtime and Sherpa-ONNX native libraries.
- ONNX speech model assets, including Russian and English recognition assets, Silero VAD, OpenWakeWord, and a Russian voice asset.
- OCR-related libraries/assets were present in the initial inventory.

The APK's complete manifest, exact service behavior, and internal app-side wiring have not been verified. This project does not copy proprietary APK code or unverified third-party model weights.

## Changes implemented in this branch

### Local language model
- Added `dev.ffmpegkit-maintained:llama-android:0.1.1`, a prebuilt Android llama.cpp runtime (MIT license; ARM64 CPU/NEON build).
- Added `LocalLlmEngine.kt` to load a GGUF model and run inference on-device.
- Added `LocalModelDownload.kt` to download the official Qwen2.5-0.5B-Instruct Q4_K_M GGUF from a pinned Hugging Face revision.
- Qwen model card identifies the model as Apache-2.0. The quantized model is approximately 491 MB. Model weights are not bundled in the APK.
- Added a top-bar control: first tap starts the model download; after the download finishes, tap again to toggle Local / Cloud mode.
- In Local mode, chat and a limited allowlisted phone-tool set are processed locally. No JARVIS cloud endpoint or API token is used by that chat path.

### Phone interaction
- Preserved existing Intent-based phone actions: launching installed apps, opening selected apps, opening Android settings, adjusting media volume, searching contacts, opening the dialer, and preparing share/Telegram/WhatsApp drafts.
- Added an opt-in Android AccessibilityService that reads visible accessible screen text only when explicitly requested through the local agent.
- The accessibility service does not tap controls, type, submit forms, send messages, place calls, or persist screen contents. Password and editable text fields are skipped.
- User must manually enable the service in Android Accessibility settings. Android permission and system confirmation remain in control.

### Existing speech
- The repository already uses Sherpa-ONNX for Supertonic 3 local text-to-speech.
- Speech input still uses Android SpeechRecognizer. Offline Sherpa-ONNX ASR and wake-word activation are not yet wired into the microphone capture flow; the APK inventory alone is not enough to safely reproduce those behaviors.

## Cost and limitations

- Runtime libraries: free/open-source under their respective licenses.
- Qwen model weights: Apache-2.0, downloaded separately; no per-request API charge.
- Local inference uses device storage, RAM, CPU, and battery. The Qwen 0.5B model is a compact baseline, not a high-capability assistant. Tool selection is constrained by a local allowlist and may be less reliable than a larger cloud model.
- The current llama Android AAR is ARM64-only; this branch deliberately limits APK ABI to `arm64-v8a`.
- Model download requires internet once. After successful download, local chat inference runs without network access.
- The existing cloud mode remains available and continues to require the configured JARVIS backend token.

## Build and verification status

GitHub Actions is configured to build this integration branch on push. A successful CI run is still required before treating the APK as build-verified. The Android app must also be tested on a real ARM64 phone, including model download, offline chat, voice output, and the accessibility opt-in flow.
