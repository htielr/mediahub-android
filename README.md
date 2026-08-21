# MediaHub Android Companion App 📱

A native Android mobile companion app for **MediaHub** built using **Kotlin**, **Jetpack Compose**, and **Material 3 (Material You)**.

## ✨ Features

- **🧲 System Magnet Link Interceptor**:
  - Automatically intercepts `magnet:?xt=...` links clicked in mobile browsers (Chrome, Firefox, Brave, Kiwi, etc.).
  - Supports sharing magnet URLs from any app via the Android system Share sheet.
  - Shows a sleek Material 3 Bottom Sheet allowing you to choose the target server and select **Real-Debrid** or **TorBox** with 1 tap.
- **🌐 Multi-Server Profile Manager**:
  - Connect to your home server (LAN IP, Tailscale IP, or custom reverse-proxy domain).
  - Save multiple server profiles and switch between them instantly.
  - Built-in latency ping diagnostic and health check.
- **📊 Live Transfer Queue Monitoring**:
  - Real-time download progress tracking with animated status bars and transfer speeds.
  - Clear completed/failed downloads with 1 tap.
- **☁️ Remote Cloud Explorers**:
  - Browse Real-Debrid cloud drive folders and trigger recursive downloads to your server.
  - Browse TorBox Torrents, Usenet, and WebDL with status badges and "Get All" bundle downloads.
- **📁 Media Library & Disk Info**:
  - View home server storage pool capacity and free space.
  - Rename and delete files remotely.

---

## 🛠️ Building & Installing the App

### Option A: Open with Android Studio
1. Open Android Studio.
2. Select **Open** and choose the `/home/karthick/mediahub-android` folder.
3. Allow Gradle to sync dependencies.
4. Click **Run 'app'** or connect your phone via USB debugging / WiFi debugging.

### Option B: Build APK via Command Line
On your development PC, navigate to this folder and run:
```bash
# On Linux/macOS
./gradlew assembleDebug

# On Windows
gradlew.bat assembleDebug
```
The compiled debug APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 🧭 Setting MediaHub as Default Magnet Link Handler on Android
1. Install the APK on your Android device.
2. Open any webpage in Chrome, Firefox, or your mobile browser containing a magnet link.
3. Tap on the magnet link. Android will ask: **"Open with..."** -> Select **MediaHub** -> Tap **"Always"**.
4. The MediaHub companion bottom sheet will slide up displaying the torrent title, server target, and Real-Debrid / TorBox provider choices.
