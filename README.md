# F1 Companion

An Android app (Kotlin, XML views) that shows the current Formula 1 driver standings and includes a small karting G-meter built on the phone's accelerometer.

Built as the final project of the *Advanced Mobile Development* workshop at ISET Béja. It is deliberately small: two screens, each one demonstrating a set of Android techniques from the course.

<!-- Add screenshots here, for example:
<p align="center">
  <img src="docs/standings.png" width="260" />
  <img src="docs/gmeter.png" width="260" />
</p>
-->

## Features

**Standings screen (home)**
- Driver championship in a `RecyclerView`, shown as cards with a position badge (gold, silver and bronze for the top 3)
- Data fetched from a public web service with Retrofit and Gson
- Cached in a local SQLite table, so the list still works offline
- Long-press a driver to mark or unmark a favorite (★); favorites survive refreshes
- Status line showing whether the data is fresh, or why the refresh failed (no connection, server error)

**Karting G-meter screen**
- **Calibrate:** averages the accelerometer for 2 seconds while the phone is mounted and still, to learn the direction of gravity
- **Start / Stop:** records a session and keeps the highest horizontal G-force
- Shows the session peak and the all-time record
- The record is stored in `SharedPreferences`; beating it plays a short beep with `SoundPool`
- Keeps the screen on during a session

## Tech stack

| Area | Used |
|---|---|
| Language | Kotlin |
| UI | XML layouts, Material Components, `RecyclerView` |
| Networking | Retrofit 2.11.0, Gson converter, OkHttp logging interceptor 4.12.0 |
| Concurrency | Kotlin coroutines 1.8.1, `lifecycleScope` (lifecycle-runtime-ktx 2.8.7) |
| Local storage | Raw `SQLiteOpenHelper` (no ORM), `SharedPreferences` |
| Sensors | `SensorManager`, accelerometer |
| Multimedia | `SoundPool` |

## How it works

```
Jolpica web service
      |  HTTPS GET (Retrofit + OkHttp, inside a coroutine)
      v
Gson -> StandingsResponse
      |
      v
DbHelper.saveStandings()  ->  SQLite table "standings"
      |
      v
DbHelper.getAllStandings()  ->  StandingAdapter  ->  RecyclerView
```

SQLite is the single source of truth: the screen never displays the web response directly. It is saved first, and the list is always rebuilt from the database. If the network call fails, the list simply shows the data already stored.

### Web service

Data comes from [Jolpica F1](https://github.com/jolpica/jolpica-f1), the successor of the Ergast API. No API key is needed.

```
GET https://api.jolpi.ca/ergast/f1/current/driverstandings/
```

The JSON is nested as `MRData -> StandingsTable -> StandingsLists[] -> DriverStandings[]`, and each entry holds the position, points, driver and constructors.

### Database

Single table `standings` in the database `F1Companion`:

| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER PRIMARY KEY AUTOINCREMENT | |
| `position` | INTEGER NOT NULL | |
| `driver` | TEXT NOT NULL UNIQUE | used to find the row to update |
| `team` | TEXT | |
| `points` | REAL | |
| `favorite` | INTEGER NOT NULL DEFAULT 0 | 0 or 1 |

On each fetch, every driver is updated if it already exists and inserted otherwise, inside one transaction. The `favorite` column is never touched by the update, which is why favorites persist.

### G-meter algorithm

1. **Calibration:** average the accelerometer readings over 2 s. This vector is the gravity reference `ref`, and its normalized form `u` is the direction of gravity in the phone's frame.
2. **For each reading during a session:**
   - subtract the reference: `a = reading - ref`
   - remove the component along gravity: `d = a - (a . u) u`. This discards vertical bumps and vibration and keeps cornering, braking and acceleration
   - apply a low-pass filter on each axis: `f = 0.8 f + 0.2 d`
   - convert to g: `g = |f| / 9.81`, and keep the maximum
3. **Stop:** show the peak, and if it beats the stored record, save it and play the beep.

Readings outside a calibration or a session are ignored through a simple state flag (`IDLE`, `CALIBRATION`, `SESSION`). The sensor is registered in `onResume` at `SENSOR_DELAY_GAME` and unregistered in `onPause`.

## Project structure

```
app/src/main/
├── java/isetb/tp4/f1companion/
│   ├── MainActivity.kt        standings screen logic
│   ├── GMeterActivity.kt      G-meter screen logic
│   ├── StandingAdapter.kt     RecyclerView adapter and ViewHolder
│   ├── DbHelper.kt            SQLiteOpenHelper and the Standing data class
│   ├── ApiModels.kt           Gson data classes mirroring the JSON
│   ├── ApiService.kt          Retrofit interface (one endpoint)
│   └── RetrofitClient.kt      singleton Retrofit/OkHttp client
├── res/
│   ├── layout/                activity_main, activity_gmeter, standing_item
│   ├── color/                 f1_button_tint (enabled/disabled button color)
│   ├── raw/                   record_beep.wav
│   └── values/                colors.xml
└── AndroidManifest.xml        INTERNET permission, two activities
```

## Build and run

Requirements: Android Studio and a device or emulator. An internet connection is needed for the first fetch.

1. Clone the repository and open it in Android Studio.
2. Let Gradle sync.
3. Run the `app` configuration.

The G-meter needs a real device with an accelerometer. Emulator sensors are only simulated.

### Trying the G-meter

1. Put the phone flat on a table (or mount it in the car) and press **Calibrate**. Wait for "Calibrated, ready".
2. Press **Start**, move or drive, then press **Stop**.
3. Lifting the phone straight up and down should give a peak close to 0. Sliding it sideways should register.

Do not move the phone in its mount after calibrating. If you leave the screen, the session ends and the app must be calibrated again.

## Limitations

- The G-meter gives the magnitude of the horizontal acceleration. It does not tell braking from cornering.
- It assumes a rigid mount and a roughly level vehicle.
- No GPS and no background service: a session only runs while the screen is open.
- Database writes run on the main thread, which is fine for 25 rows but would need a background dispatcher for large datasets.
- Delete is not used: the table is only inserted into, read and updated.

## Course topics covered

| Topic | Where |
|---|---|
| SharedPreferences | all-time G record |
| SQLite (`SQLiteOpenHelper`, `ContentValues`, `insert`, `update`, `query`, `Cursor`) | `DbHelper.kt` |
| Web services (Retrofit, Gson, `suspend`, `lifecycleScope`, error handling) | `ApiService.kt`, `RetrofitClient.kt`, `MainActivity.kt` |
| RecyclerView | `StandingAdapter.kt` |
| Sensors (listener lifecycle, sampling delay, low-pass filter) | `GMeterActivity.kt` |
| Multimedia (`SoundPool`) | record beep |

## Credits

- F1 data: [Jolpica F1 API](https://github.com/jolpica/jolpica-f1)
- Author: Mohamed, final-year Embedded & Mobile Systems Engineering student, ISET Béja

## License

Add a license of your choice (for example MIT) before publishing.
