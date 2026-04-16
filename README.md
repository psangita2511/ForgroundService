# 🎵📍 Foreground Service App — Music Player + GPS Tracking

## Overview
Android Foreground Services demo with:
- **Music Player** — MediaPlayer + background playback
- **GPS Tracker** — FusedLocationProviderClient + real-time location

## ⚡ Setup Steps

### 1. MP3 File Add Karo (REQUIRED)
```
app/src/main/res/raw/sample_music.mp3
```
- `res/raw/` folder banavo
- Koi pan `.mp3` file rename kari `sample_music.mp3` rakhvo

### 2. Android Studio ma Import Karo
- File → Open → `ForegroundServiceApp` folder select karo
- Gradle sync thava do

### 3. Run Karo
- Emulator ya real device par run karo
- GPS test mate: Android Studio → Extended Controls → Location → fake coordinates set karo

---

## API Version Notes

| Feature | API |
|---|---|
| `FOREGROUND_SERVICE` permission | Required from API 28+ |
| `startForegroundService()` | Required from API 26+ |
| `foregroundServiceType` in manifest | Required from API 29+ |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permission | Required from API 34+ |
| `FOREGROUND_SERVICE_LOCATION` permission | Required from API 34+ |
| `ACCESS_BACKGROUND_LOCATION` separate request | Required from API 29+ |
| `POST_NOTIFICATIONS` runtime permission | Required from API 33+ |
| `FLAG_IMMUTABLE` for PendingIntent | Required from API 31+ |

---

## Architecture
- **Bound Service** — Activity-Service Binder communication
- **START_STICKY** — System kill thay to service restart thay
- **Callback pattern** — Service → Fragment UI updates
