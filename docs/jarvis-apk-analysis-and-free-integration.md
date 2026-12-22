# JARVIS APK analysis and free integration plan

Date: 2026-12-22

## Scope and evidence

This note compares the uploaded JarvisFree 0.4.0 beta 3 ARM64 APK with this repository. The APK upload was readable during an initial ZIP inventory (1,773 entries), but subsequent reads of the mounted copy failed because the ZIP central directory was no longer available. Therefore this is a partial inventory, not a complete reverse-engineering report. No claim is made about the APK's full manifest, exact app permissions, or complete command list.

### Components observed in the APK inventory

- ARM64 native libraries included `libllama.so`, `libllama_jni.so`, `libggml.so`, `libggml-base.so`, `libggml-cpu.so`: evidence of a llama.cpp/ggml-based native inference stack.
- ONNX Runtime native libraries and Sherpa-ONNX native libraries.
- Model assets included ONNX encoder/decoder/joiner files, an English streaming Zipformer model, a Russian streaming Zipformer model, Silero VAD assets, OpenWakeWord assets, and a Russian ONNX voice asset.
- The largest observed model assets included an ASR encoder (~85 MB), a Russian voice model (~61 MB), and other speech model files.

These names and sizes are inventory observations only. The APK's model cards, weight licenses, and app-side wiring have not yet been verified.

## Current repository baseline

- Kotlin + Jetpack Compose Android app, minSdk 26, targetSdk 35.
- Existing Android permissions: INTERNET, RECORD_AUDIO, READ_CONTACTS.
- Existing system VoiceInteractionService and session service.
- Existing phone actions in MainActivity: launch installed apps, open a small allowlisted set of apps, open selected Android settings panels, adjust media volume, search contacts, open a dialer, and prepare share/Telegram/WhatsApp drafts. Sending a message or placing a call is left for the user to confirm.
- Existing local speech synthesis: Sherpa-ONNX + Supertonic 3, with model assets fetched by CI and copied into app assets.
- Existing speech input uses Android SpeechRecognizer.
- No AccessibilityService or llama.cpp runtime was found in the repository source files inspected so far.
- No local GGUF language model is currently configured in the app.

## Free implementation strategy

### 1. Keep the existing safe Android action layer

Extend the existing allowlisted Intent-based actions rather than copying third-party APK code. Keep explicit user confirmation for sending messages, calls, purchases, account changes, and other consequential actions. Avoid hidden screen scraping or broad unattended UI automation.

Android's official AccessibilityService documentation says accessibility services should be used to assist users with disabilities and are enabled explicitly by the user. It is not the default general-purpose automation API. Any future accessibility feature must have a genuine accessibility purpose, transparent disclosure, narrow scope, and user-controlled enablement.

### 2. Offline speech recognition

Use Sherpa-ONNX, already present in Gradle, for on-device ASR, VAD, and optional wake-word detection. Use only a model whose upstream license is explicitly permissive and verified. Do not copy the APK's Russian streaming Zipformer repack blindly: the observed repack's model card did not declare a license, so it is not approved for redistribution until upstream rights are established.

### 3. Offline language model

Use llama.cpp as an optional local inference backend, built for Android ARM64 with the Android NDK. Download a separately licensed GGUF model on demand into app-private storage; do not bundle a large model into the APK by default. The model's license must be checked independently from llama.cpp's license. Provide a small-model preset and memory checks; local inference is not guaranteed to be fast or practical on every phone.

### 4. Cost and network behavior

- sherpa-onnx runtime: open-source Apache-2.0 project.
- llama.cpp runtime: open-source MIT project.
- Model weights: license varies by model and must be checked separately.
- Local inference has no per-request API charge, but consumes device storage, RAM, battery, and CPU.
- Cloud providers such as OpenAI, Gemini, or Groq are separate optional services and may impose quotas or charges. They are not required for offline local inference.

## Next implementation stages

1. Recover a stable, complete APK copy and inspect its binary manifest, model inventory, and app code references. Verify the third-party model licenses before reuse.
2. Add a Sherpa-ONNX offline ASR adapter and a model manager using a verified licensed Russian model; preserve Android SpeechRecognizer as fallback.
3. Add a llama.cpp Android ARM64 inference adapter and an on-demand GGUF model manager; expose Local / Cloud / Auto mode.
4. Expand phone actions only through Android-supported APIs and explicit confirmation flows.
5. Build with GitHub Actions and test on a real ARM64 phone before calling the integration complete.

## Important limitations

This branch is an analysis/architecture checkpoint. It does not yet claim that the APK's proprietary implementation or its model weights have been copied into this project. The next code changes must be based on a complete APK inspection and independently verified licenses.
