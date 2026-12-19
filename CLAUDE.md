# JARVIS Android — contributor instructions

## Project goal
Build a capable Russian-speaking Android personal assistant for Android 15, with voice and text interaction, an OpenAI-powered conversational core, user-approved phone actions, and a clear permission model.

## Current baseline
- Kotlin, Jetpack Compose, Material 3.
- Package and namespace: `com.jarvis.assistant`.
- Minimum SDK 26; compile/target SDK 35; Java 17.
- The current app is an early starter: one Compose screen and system speech-recognition intent.
- GitHub Actions workflow: `.github/workflows/android-build.yml`.
- Validate changes with `./gradlew assembleDebug`.

## Architecture rules
- Keep UI, domain logic, data/repository code, and Android platform integrations separate.
- Prefer small, testable Kotlin classes and interfaces; use ViewModel and Kotlin coroutines/Flow for UI state and asynchronous work.
- Keep user-facing text in Russian unless a technical identifier must remain English.
- Do not add fake AI answers or claim that a feature works when it is only a placeholder.
- Do not hardcode API keys, passwords, tokens, or private endpoints in source code, resources, Gradle files, or the APK.
- Do not send OpenAI requests directly from a production APK with a bundled secret. Use a backend proxy; keep the client-side API contract injectable/configurable until the backend exists.
- Request Android permissions only when needed and explain why. Handle denial and unavailable services gracefully.
- Use Android intents and official APIs for other apps. Do not promise unrestricted control of Telegram, WhatsApp, YouTube, or the operating system.
- Any AccessibilityService, background microphone, lock-screen, or default-assistant functionality must be implemented only with explicit user consent and within Android/Google Play policies.
- Avoid unnecessary dependencies. Explain why a new dependency is needed.

## Device and UX constraints
- Primary test target: Xiaomi Redmi Note 13 4G, Android 15 / HyperOS 2.
- Design for a phone screen, Russian language, dark theme, and accessible touch targets.
- HyperOS may restrict background execution; never assume persistent microphone access or wake-word support.

## Collaboration rules
- Before editing, inspect the existing files and preserve working functionality.
- Do not rewrite the whole project to make a small change.
- Keep commits focused and describe what changed.
- Add or update tests for non-trivial logic.
- Report build/test results honestly. A successful compile does not prove runtime behavior.
- Never commit secrets, local machine files, generated build outputs, or signing credentials.
