# GramPulse — Organic Instagram Growth Assistant

GramPulse is a native Android application built with Kotlin and Jetpack Compose (Material 3) that helps creators grow organically with AI-powered captions and hashtags, growth & engagement analytics, a monthly content planner, public competitor benchmarks, PDF analytics exports, and Meta Instagram Graph API integration.

---

## Download Direct APK

When this repository is pushed to GitHub, the GitHub Actions workflow (`.github/workflows/release-apk.yml`) automatically compiles **`GramPulse-debug.apk`** and attaches it directly to the repository's **Releases** page:

1. Open **Releases → `GramPulse Latest APK`** in the right-hand sidebar of this GitHub repository page.
2. Click **`GramPulse-debug.apk`** under **Assets** to download the APK directly.
3. For a shareable direct-download URL, use:
   ```text
   https://github.com/<your-username>/<your-repo>/releases/latest/download/GramPulse-debug.apk
   ```

> **Note:** You can also download the APK artifact from the **Actions** tab after any workflow run completes, or generate an APK/AAB directly from the Google AI Studio settings menu.

---

## Key Features

- **Google Sign-In & Cloud Sync**: Secure authentication via Credential Manager and Cloud Firestore.
- **Dashboard & Analytics**: Follower growth trends, reach, engagement rate, and top-performing post insights.
- **AI Studio (Gemini)**: Topic-based hashtag grouping (popular, medium, niche) and multi-style caption generation across 8 post formats.
- **Monthly Content Planner**: Schedule Reels/posts, manage draft captions, reminders, and publishing status.
- **Profile Optimization & Public Competitor Analysis**: Bio/CTA checklists and policy-compliant public profile benchmarking.
- **PDF Reports & Admin Panel**: Zero-permission PDF analytics sharing via `FileProvider`, plus user, usage, and system health controls.
- **Official Meta OAuth & Demo Mode**: Connects via the official Meta Graph API (encrypted locally with Android Keystore) or an instant safe Demo Mode.

---

## Build Locally

Requirements: Android SDK and JDK 21.

```bash
# Restore the debug signing keystore if not present
base64 -d debug.keystore.base64 > debug.keystore

# Build the debug APK
./gradlew :app:assembleDebug
```

The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`
