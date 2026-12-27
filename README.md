# GramPulse — Organic Instagram Growth Assistant

[![Download GramPulse APK](https://img.shields.io/badge/Download-GramPulse--debug.apk-D81B60?style=for-the-badge&logo=android&logoColor=white)](DIRECT_APK_DOWNLOAD_URL)

**Direct APK Download:** [Download GramPulse-debug.apk](DIRECT_APK_DOWNLOAD_URL)

> Built automatically on every push via GitHub Actions (`.github/workflows/release-apk.yml`). If you just pushed this repository for the first time, wait ~2–3 minutes for the **Build & Release Android APK** workflow in the **Actions** tab to finish—the link above and the **Releases** sidebar will automatically point directly to **`GramPulse-debug.apk`**.

---

## Overview

GramPulse is a native Android application built with Kotlin and Jetpack Compose (Material 3) that helps creators grow organically with AI-powered captions and hashtags, growth & engagement analytics, a monthly content planner, public competitor benchmarks, PDF analytics exports, and Meta Instagram Graph API integration.

## Key Features

- **Google Sign-In & Cloud Sync**: Secure authentication via Credential Manager and Cloud Firestore.
- **Dashboard & Analytics**: Follower growth trends, daily/weekly/30-day velocity, reach, engagement rate, and top-performing format insights.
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
