# EV — Offline Voice Assistant for Android

A fully offline, battery-efficient Android voice assistant that responds to the wake word **"EV"**.

---

## Tech Stack

| Component       | Choice                      | Why                                      |
|-----------------|-----------------------------|------------------------------------------|
| Language        | Kotlin                      | Native, modern, safe                     |
| UI              | Jetpack Compose             | Declarative, simple                      |
| Wake Word       | Vosk (→ Porcupine in P2)   | Free, offline, no API key needed         |
| Speech Recog    | Vosk (small English model)  | Fully offline, ~40MB, good accuracy      |
| TTS Feedback    | Android TextToSpeech        | Built-in, no dependency                  |
| Architecture    | MVVM + Foreground Service   | Clean, lifecycle-safe                    |

---

## Project Structure

```
app/src/main/
├── AndroidManifest.xml
└── kotlin/com/ev/assistant/
    ├── MainActivity.kt              ← Entry point, permission handling
    ├── MainViewModel.kt             ← UI state management
    ├── audio/
    │   └── AudioFeedback.kt        ← TTS + beep sounds
    ├── commands/
    │   ├── CommandEngine.kt        ← Routes commands to handlers
    │   ├── FlashlightController.kt ← Camera2 torch API
    │   └── AlarmController.kt      ← Timers & alarms
    ├── recognition/
    │   ├── VoskModelManager.kt     ← Shared Vosk model singleton
    │   ├── WakeWordDetector.kt     ← Listens for "EV"
    │   └── CommandRecognizer.kt    ← Captures one command
    ├── receiver/
    │   ├── BootReceiver.kt         ← Auto-start on boot
    │   └── AlarmReceiver.kt        ← Fires alarm/timer notifications
    ├── service/
    │   └── VoiceAssistantService.kt ← Foreground service backbone
    └── ui/
        ├── screens/MainScreen.kt   ← Main Compose UI
        └── theme/Theme.kt          ← Dark cyan theme
```

---

## Setup (Do This First)

### 1. Download the Vosk Model
1. Go to: https://alphacephei.com/vosk/models
2. Download: `vosk-model-small-en-us-0.15` (~40MB)
3. Extract and rename folder to: `vosk-model-small-en-us`
4. Place it at: `app/src/main/assets/vosk-model-small-en-us/`

### 2. Add Notification Drawable
In Android Studio: Right-click `res/drawable` → **New → Vector Asset**  
- Name: `ic_notification`  
- Choose any microphone icon

### 3. Add Maven Repository for Vosk
In `settings.gradle.kts` add:
```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://alphacephei.com/maven/") }  // ← ADD THIS
    }
}
```

### 4. Android Studio Setup
- Android Studio Hedgehog or newer
- Compile SDK: 35
- Min SDK: 26 (Android 8.0)
- Enable `Build Features → Compose` (already in build.gradle)

---

## Phase 2 Upgrade — Porcupine Wake Word (Better Accuracy)

1. Register free at: https://console.picovoice.ai
2. Get your **Access Key** (free tier)
3. Go to **Wake Word** → Create custom model → Type "EV"
4. Download the `.ppn` file for Android
5. Place in `app/src/main/assets/ev_android.ppn`
6. Replace `WakeWordDetector.kt` with Porcupine implementation (see comments in file)

> Porcupine uses ~1-2% CPU vs Vosk's ~5-8%. Battery life improves significantly.

---

## Supported Commands

| Say after "EV"              | Action                          |
|-----------------------------|---------------------------------|
| "flashlight on / off"       | Toggles torch                   |
| "set timer 5 minutes"       | Starts 5-minute countdown       |
| "set timer 30 seconds"      | Starts 30-second countdown      |
| "set alarm 7 am"            | Sets alarm for 7:00 AM          |
| "set alarm 8 30 pm"         | Sets alarm for 8:30 PM          |
| "play music / outer tune"   | Launches OuterTune              |
| "stop / cancel"             | Cancels current action          |

---

## Development Roadmap

- [x] Phase 1 — Foundation (Project, UI, Service skeleton, Permissions)
- [ ] Phase 2 — Wake Word (Vosk keyword → Porcupine upgrade)
- [ ] Phase 3 — Command Engine (Flash, Timer, Alarm, OuterTune)
- [ ] Phase 4 — Polish (Battery opt, Error handling, Settings, Voice feedback)
