# Game API Capture 

A native Android application that intercepts and captures game API traffic using Shizuku for privileged file access.

## Features

- **Shizuku integration** — full-screen gate blocks access until Shizuku is running and permission is granted
- **localconfig.json injection** — writes `{"serverLoginUrl":"https://127.0.0.1:8080/"}` to both FreeFire data directories via Shizuku shell
- **Embedded proxy server** — NanoHTTPD on 127.0.0.1:8080, forwards all traffic to `https://clientbp.ggpolarbear.com`
- **Live capture viewer** — HTTP Canary-style request/response list with search, endpoint filtering, and status badges
- **Detailed inspector** — TEXT / HEADERS / RAW / HEX view modes for every request and response
- **Log files per endpoint** — saved to `/Android/data/com.gameapicapture/files/captures/session_*/`
- **Export** — share all captures as a plain-text log file

## Setup Instructions

### Prerequisites

1. Android Studio Hedgehog (2023.1.1) or newer
2. Android SDK 34
3. Gradle 8.4 (downloaded automatically by the wrapper)

### Gradle Wrapper

The `gradle-wrapper.jar` is not included (binary). Generate it:

```bash
# Inside the project directory
gradle wrapper --gradle-version 8.4
```

Or let Android Studio download it automatically when you open the project.

### Build

```bash
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

### Shizuku Setup (on device)

1. Install **Shizuku** from Google Play.
2. Start Shizuku via ADB pairing (wireless) or:
   ```bash
   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
   ```
3. Launch Game API Capture — grant Shizuku permission when prompted.
4. Press **Start** — the app writes `localconfig.json` to both FreeFire directories and starts the proxy on `127.0.0.1:8080`.
5. Launch the game — all traffic is captured live.

## Architecture

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM (ViewModel + StateFlow) |
| Proxy server | NanoHTTPD 2.3.1 |
| HTTP forwarding | OkHttp 4.12 |
| Privileged file I/O | Shizuku 13.1.5 shell process |
| Logging | Per-endpoint .txt + raw binary |
| Background service | Foreground Service (dataSync) |

## Log File Locations

- `Android/data/com.gameapicapture/files/captures/session_YYYYMMDD_HHMMSS/`
  - `GetLoginData.txt` — request + response text log
  - `GetLoginData_request.bin` — raw binary request body
  - `GetLoginData_response.bin` — raw binary response body
  - (one file per distinct endpoint)

## Target Directories Writtennn

```
/storage/emulated/0/Android/data/com.dts.freefireth/files/localconfig.json
/storage/emulated/0/Android/data/com.dts.freefireth.max/files/localconfig.json
```

Content:
```json
{"serverLoginUrl":"https://127.0.0.1:8080/"}
```



