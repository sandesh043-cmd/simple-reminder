# Simple Reminder

A native Android reminder app that fires reliable local notifications, syncs across devices in real time through Firebase, and ships with an Australian public holiday calendar built in.

## Why I built this

Stock reminder apps on Android have two failure modes I kept running into. They either rely on push notifications, which battery optimization on certain Android skins drops without warning, or they sync only on a manual refresh, so a reminder I added on one device takes hours to appear on the other. I wanted local AlarmManager exact alarms that fire even in Doze, plus real time Firestore sync that propagates the moment a change is saved. I also wanted public holiday reminders for Victoria, Australia, three days in advance, baked in. Off the shelf apps did one or the other. So I built my own.

## Features

* **Reliable local notifications.** Every reminder is scheduled with `AlarmManager.setExactAndAllowWhileIdle`, which fires through Doze and battery optimization. Push notifications are never used to deliver reminders, only to nudge the sync worker.
* **Real time cross device sync.** Reminders live under `users/{uid}/reminders/{id}` in Firestore. A `FirestoreSyncManager` snapshot listener keeps every signed in device up to date instantly. Last write wins based on a UTC timestamp, with offline edits protected from being overwritten.
* **Offline first.** Room is the source of truth for the UI. Edits made offline are queued locally with an `isSynced = false` flag, and a periodic WorkManager job pushes them to Firestore when the network is back.
* **Recurring patterns galore.** One off, daily, weekly, bi weekly, tri weekly, monthly, quarterly, yearly, every weekday, weekdays only, weekends only, first or last weekday of the month, last day of the month, last Friday or Saturday or Sunday of the quarter.
* **Snooze.** Bottom sheet with 5, 15, 30 minutes, 1 hour, 3 hours, and Tomorrow.
* **Categories.** Personal, work, health, trading, and birthdays, each with a color tag.
* **Australian holiday calendar.** National plus Victoria public holidays and Melbourne specific events for the current year and next year. Optional reminders fire three days before each holiday at 9 AM Melbourne time.
* **Survives reboots and time changes.** A boot receiver listens for `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIMEZONE_CHANGED`, `TIME_SET`, and `DATE_CHANGED`, and re registers all alarms without touching the data.
* **Time zone safe.** Every reminder stores both an absolute UTC epoch and the local hour, minute, and IANA time zone. The next occurrence is computed in the original wall clock time even across DST or device travel.
* **Reliability health check.** A settings screen surfaces whether notifications, exact alarms, and battery optimization exemption are correctly granted, with Samsung specific guidance for the One UI battery quirks.
* **Pitch black dark theme.** Material 3 colors on a true black background.

## Tech stack

| Layer | Choice |
|---|---|
| Language | Kotlin 1.9.22 (JVM target 17) |
| UI | Jetpack Compose with Material 3, navigation compose, and material icons extended |
| Architecture | Single activity, MVVM with Hilt for DI |
| Local storage | Room 2.6.1 |
| Background work | WorkManager 2.9.0 with Hilt worker factory |
| Sync backend | Firebase Firestore (Firebase BOM 32.7.2) |
| Auth | Firebase Auth with Google Sign In (`play-services-auth` 21.0.0) |
| Push transport | Firebase Cloud Messaging, data only sync nudges |
| Local notifications | AlarmManager exact alarms with Doze bypass |
| Build | Android Gradle Plugin 8.2.2, Kotlin DSL build files |
| minSdk / targetSdk | 26 / 34 |

## Project structure

```
android/
|-- build.gradle.kts                Root project plugins
|-- settings.gradle.kts
|-- gradle.properties
`-- app/
    |-- build.gradle.kts            App module dependencies
    |-- proguard-rules.pro
    `-- src/main/
        |-- AndroidManifest.xml
        |-- res/                    drawables, themes, strings, mipmaps
        `-- java/com/simplereminder/
            |-- SimpleReminderApp.kt        @HiltAndroidApp Application class
            |-- MainActivity.kt             Single activity Compose host
            |-- auth/
            |   `-- AuthManager.kt          Google Sign In plus post auth setup
            |-- data/
            |   |-- local/                  Room layer (Entity, Dao, Database)
            |   |-- repository/             Repository interface plus sync aware impl
            |   `-- sync/                   FirestoreDataSource, Mapper, SyncManager,
            |                               OfflineSyncWorker, MyFirebaseMessagingService
            |-- di/
            |   `-- AppModule.kt            Hilt module
            |-- domain/model/               Pure Kotlin enums and the Reminder data class
            |-- notifications/
            |   |-- AlarmReceiver.kt        Fires when a reminder is due
            |   |-- AlarmScheduler.kt       Wraps AlarmManager exact alarms
            |   |-- BootReceiver.kt         Re registers alarms after reboot or update
            |   |-- NotificationHelper.kt   Builds notifications and channels
            |   `-- HolidayNotificationScheduler.kt
            |-- ui/
            |   |-- components/             ReminderItem, SnoozeDialog
            |   |-- navigation/             NavHost plus sealed Screen routes
            |   |-- screens/                auth, reminderlist, allreminders,
            |   |                           addedit, calendar, settings
            |   `-- theme/                  Pitch black palette plus Material 3 theme
            `-- util/
                |-- PermissionManager.kt
                `-- RecurrenceCalculator.kt
```

## Build and run

### Prerequisites

* Android Studio Hedgehog or newer
* JDK 17
* Android SDK with platform 34 installed

### Firebase setup (required for sign in and sync)

This repository does not include `app/google-services.json` or any OAuth client identifiers. To run the app you need to provide your own.

1. Create a Firebase project at `https://console.firebase.google.com`.
2. Add an Android app with package name `com.simplereminder`. Use the SHA1 of your debug keystore for OAuth (`gradlew signingReport`).
3. Enable Authentication with the Google provider, and enable Cloud Firestore.
4. Download the generated `google-services.json` and drop it into `app/`.
5. Open `google-services.json`, find the OAuth client of `client_type: 3` (the web client), copy its `client_id`, and paste it into `app/src/main/res/values/strings.xml` as the value of `default_web_client_id`. The committed file ships with `REPLACE_WITH_YOUR_OAUTH_CLIENT_ID` as a placeholder.
6. Add the following Firestore security rules at minimum (refine for production):

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

### Build

```
git clone https://github.com/sandesh043-cmd/simple-reminder.git
cd simple-reminder
gradlew.bat assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/`. On macOS or Linux use `./gradlew assembleDebug` instead. The simplest path is to open the `simple-reminder` folder in Android Studio and click Run.

### Install on a connected device

```
gradlew.bat installDebug
```

### Permissions to grant on first run

The app requests several permissions at runtime. The Settings screen surfaces a health check for each one.

* Notifications (Android 13 and above)
* Exact alarms (`SCHEDULE_EXACT_ALARM`)
* Battery optimization exemption (recommended)
* On Samsung devices, also disable any "Put unused app to sleep" entries for Reminder under Device Care

## Architecture notes

### Local first, last write wins

Room is the single source of truth for the UI. ViewModels expose `Flow<List<ReminderEntity>>` from the DAO and never read directly from Firestore. `SyncAwareReminderRepository` writes to Room first with `isSynced = false`, then attempts a Firestore upload in the background. If the upload fails, the periodic `OfflineSyncWorker` retries.

For incoming changes, `FirestoreSyncManager.startListening()` registers a real time snapshot listener and runs a merge function that compares `remote.updatedAtUtc > local.updatedAtUtc`. If `local.isSynced == false` the local row wins, so an offline edit is never overwritten by a stale remote copy. Deletes propagate as tombstones (a `deletedAt` field) instead of hard deletes.

### Why local AlarmManager and not FCM for delivery

Push notifications under battery optimization are unreliable on many Android devices, especially Samsung One UI and Xiaomi MIUI. Local exact alarms scheduled through `AlarmManager.setExactAndAllowWhileIdle` fire through Doze. FCM in this app is used only as a data only "SYNC_NUDGE" message that triggers `OfflineSyncWorker`. It is never used to deliver a reminder.

### Date and time storage

Every reminder stores both `dateTimeUtc` (epoch millis) and the original `localHour`, `localMinute`, and IANA `timeZone`. `RecurrenceCalculator` always computes the next occurrence in the original wall clock time, so a 7 AM reminder stays at 7 AM across DST and across timezone changes.

### BootReceiver safety rule

`BootReceiver` must never write to Room. It only re registers AlarmManager alarms with the existing `dateTimeUtc`. An earlier version had a `recomputeNextFireTime()` function that wiped all future reminders to "today" because `ACTION_DATE_CHANGED` fires at every midnight. That function has been deleted.

## Built with Claude

I used Claude as a development partner throughout this project. The local first sync model, the BootReceiver safety rule, the FCM data only nudge pattern, and the time zone storage approach were all worked out in conversation. Every line in the repository was written and reviewed by me. Claude turned what would otherwise have been a long side project into a few focused weekends of work.

## License

This project is released for portfolio and reference purposes. Feel free to read the code and borrow ideas.
