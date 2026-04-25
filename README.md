# PosePal 📸

An open source Android camera app that guides you into better poses using AI — with a hype-friend encouragement engine that keeps you loose, laughing, and actually enjoying the shoot.

Inspired by the AI Pose Recommendation feature introduced in the Huawei Pura 90 series. Built for everyone.

---

## What it does

- **Live pose overlay** — a ghost skeleton appears on your viewfinder showing a recommended pose for the scene
- **Real-time alignment** — your joints colour green as you match the target (yellow = close, red = off)
- **AI encouragement** — short, punchy lines delivered at the right moment to stop you overthinking it
- **Works on any Android phone** — no special hardware required, fully on-device pose detection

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

## Optional: Enable live AI encouragement

PosePal ships with a built-in bank of 40+ encouragement lines that work completely offline.

If you want **dynamic, context-aware encouragement** powered by Claude:

1. Go to [console.anthropic.com](https://console.anthropic.com) and create a free account
2. Generate an API key
3. On first launch, paste it into the API key screen
4. Or later: Settings → Claude API Key

Your key is stored **only on your device** using Android DataStore. It is never synced, backed up, or sent anywhere except directly to the Anthropic API when generating encouragement text.

---

## Optional: Save photos to your camera roll

Camera roll access is **opt-in only**. PosePal will never ask for it until you explicitly tap the save button. When you do, Android's standard permission dialog will appear. You can decline and the rest of the app continues working normally.

---

## Permissions

| Permission | Required? | Why |
|---|---|---|
| `CAMERA` | ✅ Yes | Live viewfinder and on-device pose detection |
| `INTERNET` | ✅ Yes | Sends a small JSON context to Claude API for encouragement text |
| `WRITE_EXTERNAL_STORAGE` | ☑️ Opt-in | Only requested if you choose to save a photo. Never accessed otherwise. Android 10+ uses scoped storage — this permission is only needed on Android 9 and below. |

---

## Privacy

PosePal is designed with a clear boundary between what stays on your device and what doesn't.

**What never leaves your device:**
- Camera frames and video
- Pose landmark data
- Photos you take
- Any personally identifying information

**What is sent to the Anthropic API:**
- A small JSON object containing: the current pose name, your alignment score (a number), the scene type (e.g. "selfie", "outdoor portrait"), and how many attempts you've made
- Example: `{"trigger":"nudge","pose":"Relaxed Portrait","score":0.62,"attempts":2}`
- No images. No names. No location. Nothing personal.

If you're running in demo mode (no API key), nothing is sent anywhere. The app is fully local.

---

## Architecture

```
posepal/
├── camera/             CameraX lifecycle wrapper
├── pose/               MediaPipe Pose Landmarker + overlay Canvas
├── recommendation/     Pose template library + scene classifier + matching
├── encouragement/      Claude API client + offline fallback bank
├── data/               DataStore preferences repository
├── ui/
│   ├── camera/         Main camera screen
│   ├── onboarding/     3-screen first-launch flow
│   └── theme/          Colors, typography, dark theme
└── assets/poses/       JSON pose template definitions
```

**Key technology choices:**
- **CameraX** — lifecycle-aware camera, consistent across devices
- **MediaPipe Pose Landmarker** — 33 body landmarks, on-device, ~30fps
- **ML Kit Image Labeling** — scene classification (indoor/outdoor/etc.)
- **Jetpack Compose** — all UI
- **DataStore** — preferences and API key storage
- **Retrofit + OkHttp** — Claude API calls (encouragement only)

---

## Contributing

Contributions are very welcome. A few areas where help would be great:

- **More pose templates** — the JSON schema is in `assets/poses/`. Adding poses for specific scenarios (group shots, action poses, formal portraits) is the highest-leverage contribution
- **Encouragement copy** — the offline bank lives in `encouragement/OfflineLines.kt`. More lines = better variety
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
