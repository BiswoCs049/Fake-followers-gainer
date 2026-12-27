# GramPulse — Organic Instagram Growth Assistant

[![Download latest.apk](https://img.shields.io/badge/Download-latest.apk%20(32%20MB)-D81B60?style=for-the-badge&logo=android&logoColor=white)](apk/latest.apk?raw=true)

**Direct APK Download:** [**Download `latest.apk`**](apk/latest.apk?raw=true) · [View `apk/latest.apk` file](apk/latest.apk)

> Click **Download `latest.apk`** above to download the compiled Android installer (`com.aistudio.grampulse.vkpwrm`) directly from this GitHub repository and install it on Android 7.0+ (API 24+).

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

# Build the debug APK and refresh apk/latest.apk
./gradlew exportLatestApk
```

The compiled APK is generated at `app/build/outputs/apk/debug/app-debug.apk` and copied to `apk/latest.apk`.
