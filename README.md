# 🚘 Nano Mechanic

**A Hybrid Automotive AI Dispatcher powered by Firebase Cloud and Android AICore.**

[![Android](https://img.shields.io/badge/Android-Native_Kotlin-3DDC84?logo=android)](#)
[![Firebase](https://img.shields.io/badge/Firebase-AI_Logic-FFCA28?logo=firebase)](#)
[![Gemini](https://img.shields.io/badge/Gemini-Cloud_%7C_Nano-8E75B2?logo=googlebard)](#)
[![Play Integrity](https://img.shields.io/badge/Security-App_Check-1A73E8)](#)

> **The Problem:** Vehicle breakdowns rarely happen in your driveway on a stable 5G connection. They happen on rural highways, in dead zones, and in underground parking garages. Relying purely on cloud-based AI in an emergency leaves stranded drivers with a crashed app and zero actionable advice. 
> 
> **The Solution:** Nano Mechanic is a dynamic, hybrid AI architecture. It acts as an enterprise-grade "Master Mechanic" when online, and a zero-latency "First Responder" when offline—guaranteeing a safe exit strategy without a single byte of internet.

---

## 🏗️ The Hybrid Architecture

Nano Mechanic implements **Network-Aware Dynamic Routing** to navigate the hardware constraints of mobile AI. The application actively monitors system network capabilities and intelligently delegates inference between Google's data centers and the device's local Neural Processing Unit (NPU).

| Feature | ☁️ Online Mode (Firebase Cloud) | 🔋 Offline Mode (Gemini Nano via AICore) |
| :--- | :--- | :--- |
| **Model Scope** | Gemini Carbon / Flash | Gemini Nano (1.5GB - 3GB) |
| **Execution** | Google Data Center GPUs | On-Device Neural Processing Unit (NPU) |
| **Image Pipeline** | High-Res Native Capture | 800px Downscaled (Memory Safe) |
| **Diagnostic Role** | The "Master Mechanic" | The "First Responder" |
| **Output Fidelity** | High (Exact parts, precise tools) | Conservative (Triage, dispatcher focus) |
| **Latency** | Network Dependent | ~5-45s (Cold boot NPU processing) |

---

## ✨ Core Engineering Features

*   **Dynamic Network-Aware Router:** Seamlessly falls back from Firebase Cloud API requests to local Android AICore execution if the internet drops, completely bypassing network timeout crashes.
*   **Synchronous UI Gatekeeper:** Instantly calculates the device's hardware capability (`checkNanoAvailability`) and network state. If a device lacks the on-device model and loses internet, the UI instantly blocks capture, saving battery and memory rather than hanging on an impossible inference.
*   **NPU Memory Exhaustion Prevention:** Raw camera bitmaps crash local smartphone NPUs. The app dynamically downscales captured bitmaps to a strict 800px maximum dimension while preserving the aspect ratio, allowing Gemini Nano to process the tensor arrays without throwing an `ErrorCode -110` Out-Of-Memory exception.
*   **Intelligent Emergency Dispatching:** Both Cloud and Nano models are constrained by strict system prompts to output a `mapsSearchQuery`. The app sanitizes this output and fires a URI-encoded intent to Google Maps (e.g., `geo:0,0?q=24+hour+tow+truck`), bridging the gap from AI diagnosis to physical roadside assistance.
*   **Offline Persistence:** All diagnostic reports and captured images are serialized into a local Room database, ensuring the user's emergency history is preserved even if the app is closed in a dead zone.
*   **Production-Grade Security:** Endpoints are protected by Firebase App Check using the Google Play Integrity provider. (Note: For hackathon sideloading, backend enforcement is temporarily set to 'Unenforced', and manual token exceptions are gracefully caught).

---

## 📱 Visual Showcase

*(Replace the placeholder links below with the actual paths to your screenshots in the repository, e.g., `docs/assets/cloud-report.jpg`)*

### 1. Organic Minimalist UI
<img src="docs/assets/minimalist-ui.jpeg" width="250" /> 

*Edge-to-edge CameraX integration with zero system bar overlap.*

### 2. The Cloud "Master Mechanic"
<img src="docs/assets/cloud-master-mechanic.jpeg" width="250" /> 

*Rich, JSON-enforced diagnostics parsing specific car parts and tooling recommendations.*

### 3. The Offline "First Responder"
<img src="docs/assets/offline-first-responder.jpeg" width="250" /> 

*Processed entirely offline on a Samsung S25. Prioritizes safety (Severity: Unknown) while successfully generating a dispatch query for a tow truck.*

### 4. Diagnostic History
<img src="docs/assets/diagnostic-history.jpeg" width="250" /> 

*All diagnostic reports and captured images are serialized into a local Room database*

---

## 🏆 Hackathon Judging Criteria Alignment

*   **Potential Impact:** Provides a guaranteed, life-saving fallback for drivers stranded outside cellular coverage, rather than failing gracefully.
*   **Design:** A completely immersive, distraction-free UI. Features smooth state transitions, iOS-inspired frosted glass bottom sheets, and native map hand-offs.
*   **Technological Implementation:** Demonstrates deep mastery of Android architecture by manually managing NPU memory downscaling, 45-second hardware cold boots, and custom Remote Config circuit breakers. 
*   **Quality of the Idea:** Proves that AI on mobile shouldn't just wrap an API. It intelligently splits responsibilities: leveraging the Cloud for deep reasoning, and Edge Computing for absolute reliability.

---

## 🛠️ Getting Started (For Judges & Reviewers)

Because this is a production-secured application, sensitive Firebase configurations and signing keys have been excluded from version control. 

To compile and run this project locally:

1.  Clone the repository:
    ```bash
    git clone https://github.com/jidne24/nano-mechanic.git
    ```
2.  **Firebase Configuration:** You must connect your own Firebase project.
    *   Create a Firebase project and enable Firebase App Check (Play Integrity).
    *   Download your `google-services.json` and place it in the `app/` directory.
3.  **Hardware Requirements:**
    *   To test the Cloud features, any standard Android device (or emulator) with Wi-Fi is sufficient.
    *   To test the **Offline AI**, you must deploy to a physical device supporting Android AICore (e.g., Samsung Galaxy S24/S25 series or Google Pixel 8/9 Pro).