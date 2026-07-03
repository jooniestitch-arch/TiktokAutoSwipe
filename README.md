# TikTok Auto Swipe

An Android app that auto-swipes up inside TikTok on a configurable timer, using
an Accessibility Service.

## What it does

- **Auto-swipe**: while enabled, swipes up inside TikTok every N seconds (N is
  set in the app, default 15).
- **Resolution logging**: at each swipe, logs the device's screen resolution
  and orientation with a timestamp, shown in the log panel at the bottom of
  the app.

## Important limitation — please read

There is **no public Android API that exposes TikTok's actual internal
streaming/decoding resolution** (e.g. whether a given video is being served
at 480p, 720p, or 1080p). That value lives entirely inside TikTok's own video
player and isn't surfaced to other apps — getting it would require rooting
the device or reverse-engineering TikTok's app internals, which this project
does not do.

What the app logs instead is your **device's screen resolution/orientation**,
which is the closest signal available to a normal, non-root third-party app.
If what you actually need is the per-video encode resolution for analytics
purposes, that would need to come from TikTok's own creator/analytics tools
(if you're the video owner) rather than an on-device automation app.

## Getting an APK

This source was written and organized by hand but not compiled here — the
environment it was built in has no internet access, so Gradle can't download
the Android SDK/dependencies needed to produce a `.apk`. Two ways to get an
actual installable APK from this project:

### Option A — Android Studio (easiest, a few minutes)
1. Install [Android Studio](https://developer.android.com/studio) (Hedgehog or newer).
2. Open this folder (`TikTokAutoSwipe`) as a project — Android Studio
   generates the Gradle wrapper automatically on first sync.
3. `Build > Build App Bundle(s) / APK(s) > Build APK(s)`, or just hit Run
   with a device/emulator connected.

### Option B — GitHub Actions (no Android Studio needed)
This project includes `.github/workflows/build-apk.yml`, which builds a
debug APK in the cloud every time you push:
1. Push this folder to a new GitHub repo.
2. Go to the repo's **Actions** tab — the workflow runs automatically.
3. Once it finishes, open the run and download the `TikTokAutoSwipe-debug-apk`
   artifact — that's your installable APK.

## Using the app

1. Tap **Open Accessibility Settings** and turn on "TikTok Auto Swipe".
2. Set your desired interval in seconds.
3. Flip the **Auto-swipe enabled** switch on.
4. Open TikTok — the service detects TikTok is in the foreground and starts
   swiping up on your configured interval. It automatically stops swiping the
   moment you leave TikTok.
5. Tap **Export / Share CSV** any time to share the log file (via email,
   Drive, Files app, etc.) — or pull it directly with:
   `adb pull /sdcard/Android/data/com.example.tiktokautoswipe/files/tiktok_auto_swipe_log.csv`

### CSV format

```
Date,Time,Width,Height,Resolution,Framerate
2026-07-03,14:02:11,1080,2400,1080x2400,N/A
```

- **Width / Height / Resolution** — the device's real screen dimensions in
  pixels at the moment of the swipe. This is a proxy for "the video's
  resolution" since Android has no API exposing what resolution TikTok is
  actually decoding internally.
- **Framerate** — always `N/A`. There is no Android API, public or private,
  that lets a third-party app read the frame rate of a video being decoded
  by another app. Getting real per-video framerate would require rooting
  the device and hooking TikTok's media pipeline directly (e.g. via Frida),
  which is outside what this app does.

## Notes on TikTok's Terms of Service

Automating interactions with a third-party app via an Accessibility Service
is a personal on-device automation, not a hack of TikTok's servers or app —
but it's still an automated interaction with TikTok's client. TikTok's Terms
of Service prohibit automated use/scraping of their platform (bots,
crawlers, etc.) in various contexts, particularly for commercial or
data-collection purposes. For purely personal, on-device convenience use
(e.g. hands-free scrolling for accessibility reasons) this is generally a
gray area rather than a clear violation, but it's worth being aware of if
you plan to distribute this app or use it in ways that resemble bulk content
farming or engagement manipulation.

## Project structure

- `AutoSwipeAccessibilityService.kt` — the core service: detects TikTok in
  the foreground, dispatches the swipe gesture, and logs resolution.
- `MainActivity.kt` — settings screen (interval, enable/disable, permission
  shortcut, live log).
- `PrefsStore.kt` — small SharedPreferences wrapper for settings + log.
