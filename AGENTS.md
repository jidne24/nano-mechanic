# Nano Mechanic — Project Rules & Guardrails

## Core Mission
Native Android Kotlin app for the #BuildHybridAI 2026 hackathon. Uses Firebase AI Logic (`InferenceMode.PREFER_ON_DEVICE`) to diagnose vehicle issues offline via Gemini Nano on supported flagships, and automatically falls back to Cloud Gemini on mid-range hardware or complex queries.

## Mandatory Toolchain & SDK Standards
- Language: Kotlin 2.x with Jetpack Compose (Material 3) and Gradle Kotlin DSL (`build.gradle.kts`).
- Target/Min SDK: `minSdk = 26`, `targetSdk = 34`, compatible with OpenJDK 21 and AGP 8.5+.
- Architecture: Clean MVVM/MVI with `StateFlow`, `collectAsStateWithLifecycle()`, and structured JSON responses.
- Firebase Stack: Use the latest Firebase Android BoM (`com.google.firebase:firebase-bom`), `firebase-ai`, `firebase-appcheck-debug` (for debug builds), and `firebase-config` (Remote Config).
- Persistence: Store diagnostic history in Room and diagnostic JPEGs in app-private internal storage. Do not use Firestore or Firebase Auth for diagnostic history.
- Security Rule: Never hardcode API keys or App Check debug tokens in Kotlin files or `build.gradle.kts`. Read `APP_CHECK_DEBUG_TOKEN` from gitignored `local.properties` via `manifestPlaceholders`.

## UI/UX Aesthetic
- Clean, bright **light-mode** first design inspired by native iOS aesthetics.
- Crisp card surfaces, subtle frosted glassmorphism overlays on the camera viewfinder, generous padding, and balanced top/bottom navigation spacing.
- Always display a clear inference source pill badge (`⚡ On-Device Nano` vs. `☁️ Cloud Fallback`) on diagnostic results.

## Testing & Build Verification
- Physical device testing only via ADB (`./gradlew installDebug`). Never configure or reference Android emulators.
- After writing code, always run `./gradlew assembleDebug` to verify compilation before finishing a task.
