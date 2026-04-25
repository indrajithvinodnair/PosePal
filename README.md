# PosePal 📸

An open source Android camera app that guides you into better poses using AI — with a hype-friend encouragement engine that keeps you loose, laughing, and actually enjoying the shoot.

Inspired by the AI Pose Recommendation feature introduced in the Huawei Pura 90 series. Built for everyone.

---

## What it does

- **Step-into-outline guidance** — a translucent body silhouette appears on the viewfinder for the recommended pose; you align yourself to fill it (inspired by HUAWEI Pura 90's AI Posture Recommendation)
- **Real-time alignment feedback** — the outline shifts colour as you align: white → amber → green pulse when locked
- **On-device encouragement** — short, joint-specific guidance ("Drop your right shoulder slightly") and hype lines, generated entirely locally
- **Fully offline** — no network calls, no API keys, no accounts. Pose detection and encouragement both run on-device

---

## Setup — clone to running in under 5 minutes

### Prerequisites

- [Android Studio](https://developer.android.com/studio) (Hedgehog or newer)
- An Android phone running **Android 7.0 (API 24) or higher**
- USB cable or wireless ADB

### Steps

```bash
# 1. Clone
git clone https://github.com/your-org/posepal.git
cd posepal

# 2. Open in Android Studio
# File → Open → select the posepal folder

# 3. Run
# Plug in your phone, hit the green Run button
```

That's it. No config files, no secrets, no build variants to set up.

---

## Optional: Save photos to your camera roll

Camera roll access is **opt-in only**. PosePal will never ask for it until you explicitly tap the save button. When you do, Android's standard permission dialog will appear. You can decline and the rest of the app continues working normally.

---

## Permissions

| Permission | Required? | Why |
|---|---|---|
| `CAMERA` | ✅ Yes | Live viewfinder and on-device pose detection |
| `WRITE_EXTERNAL_STORAGE` | ☑️ Opt-in | Only requested if you choose to save a photo. Never accessed otherwise. Android 10+ uses scoped storage — this permission is only needed on Android 9 and below. |

---

## Privacy

**Nothing leaves your device.** PosePal does not declare the `INTERNET` permission and makes no network calls — pose detection, alignment scoring, and encouragement messages all run locally:

- Camera frames stay in the camera pipeline
- Pose landmarks live in memory and are discarded each frame
- Photos you take are written only to your camera roll, only if you opt in
- No accounts, no analytics, no telemetry

---

## Architecture

```
posepal/
├── camera/             CameraX lifecycle wrapper
├── pose/               MediaPipe Pose Landmarker + silhouette outline Canvas
├── recommendation/     Pose template library + scene classifier + matching
├── encouragement/      Trigger logic + on-device line bank (joint-aware nudges)
├── data/               DataStore preferences repository
├── ui/
│   ├── camera/         Main camera screen
│   ├── onboarding/     2-screen first-launch flow
│   └── theme/          Colors, typography, dark theme
└── assets/poses/       JSON pose template definitions
```

**Key technology choices:**
- **CameraX** — lifecycle-aware camera, consistent across devices
- **MediaPipe Pose Landmarker** — 33 body landmarks, on-device, ~30fps
- **Jetpack Compose** — all UI
- **DataStore** — local preferences storage

---

## Contributing

Contributions are very welcome. A few areas where help would be great:

- **More pose templates** — the JSON schema is in `assets/poses/`. Adding poses for specific scenarios (group shots, action poses, formal portraits) is the highest-leverage contribution
- **Encouragement copy** — the local bank lives in `encouragement/LocalEncouragementBank.kt`. More lines = better variety
- **Tablet layout** — the UI is currently phone-first
- **Accessibility** — TalkBack support for the pose overlay

Please open an issue before starting large changes so we can discuss approach first.

---

## Building a release APK

```bash
./gradlew assembleRelease
```

The unsigned APK will be at `app/build/outputs/apk/release/app-release-unsigned.apk`.

---

## License

MIT — see [LICENSE](LICENSE)
