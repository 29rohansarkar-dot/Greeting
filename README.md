# Rohan Greeting Widget (Android)

A minimal, zero-dependency Android home-screen widget with:
- **100% transparent background** (white left-aligned text with a subtle dark shadow for readability)
- Line 1: `Hello Rohan,`
- Line 2: `Good Morning` / `Good Afternoon` / `Good Evening` (based on device time)
- Line 3: `The weather today is <condition>, <temp>°C` (live weather from Open-Meteo, no API key needed)
- Tap the widget anytime to refresh.

## Option 1: Build the APK automatically with GitHub Actions (No Android Studio needed)
1. Create a new repository on [GitHub](https://github.com/new).
2. Upload all files from this ZIP (including the hidden `.github/workflows/build-apk.yml` folder).
3. Open the **Actions** tab on GitHub and wait ~2 minutes for **Build Android APK** to finish.
4. Click the finished run → download **RohanGreetingWidget-debug-apk** under **Artifacts**.
5. Unzip it on your phone and install `app-debug.apk` (allow "Install unknown apps" if prompted).

## Option 2: Build in Android Studio
1. Open the extracted folder in **Android Studio**.
2. Let Gradle sync, then choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. Transfer `app/build/outputs/apk/debug/app-debug.apk` to your phone and install it.

## After Installing
1. Open **Rohan Greeting Widget** from your app drawer and tap **Allow Location & Refresh Widget**.
2. Long-press your home screen → **Widgets** → add **Rohan Greeting Widget**.
3. Resize it horizontally as needed—everything stays left-aligned.
