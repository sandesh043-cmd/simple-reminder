# Simple Reminder

A native Android app for the daily and recurring reminders I previously relied on Alexa to manage.

I wanted a reminder workflow that suited my routines. The app combines a local reminder list, scheduled notifications, snooze, recurrence and optional account-based synchronisation.

![Reminder components rendered with fictional records](docs/screenshots/reminders.png)

The image above is a preview of the actual Compose reminder components using fictional records. It is not a capture of my personal reminder list.

## Features

* Search active reminders from Home and browse the calendar or archive.
* Create one-off and recurring reminders, mark them complete and snooze them.
* Store reminders locally with Room and queue offline changes for synchronisation.
* Use AlarmManager for local notification scheduling, with permission guidance in Settings.
* Synchronise signed-in records through Firebase Auth and Firestore.

## Stack

Kotlin, Jetpack Compose, Material 3, Hilt, Room, WorkManager, Firebase and Android AlarmManager. The project targets Android SDK 34, supports Android 8 and later, and uses Java 17 language compatibility.

## Build with your own Firebase project

The repository excludes my Firebase configuration, OAuth client ID, signing keys and reminder database. It does not connect to my account.

1. Install Android Studio, a compatible JDK and Android SDK 34.
2. Create your own Firebase project and register an Android app named `com.simplereminder`.
3. Enable Google sign-in and Firestore in that project. Register your debug signing certificate as required by Firebase.
4. Put your project's `google-services.json` in `app/`. That file is ignored by Git.
5. Replace `REPLACE_WITH_YOUR_OAUTH_CLIENT_ID` in `app/src/main/res/values/strings.xml` with your project's web OAuth client ID. Keep your configured copy local.
6. Apply rules that restrict reminder records to their signed-in owner. For example:

```text
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
      match /reminders/{reminderId} {
        allow read, write: if request.auth != null && request.auth.uid == uid;
      }
    }
  }
}
```

The parent user document stores that user's device token metadata. These example rules isolate users; validate them in your own Firebase test project before use. Do not commit your configured OAuth resource value or Firebase configuration.

From the repository root on Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

The APK is created under `app/build/outputs/apk/debug/`. The checked-in wrapper script is for Windows; Android Studio provides the simplest setup on other platforms.

## Fictional examples

See [sample-reminders.json](sample-data/sample-reminders.json) for made-up reminder records, including recurrence, a completed item and a snoozed item. These are documentation fixtures, not an export of a real account and not an automatic importer. Use a separate test account when entering examples.

## Implementation notes

The UI observes Room. The repository layer coordinates edits, local alarms and Firestore synchronisation. UTC timestamps and the intended time zone are stored separately. The boot receiver reschedules saved alarm times; it does not rewrite reminder dates. Home periodically reevaluates date buckets to avoid stale Today and Tomorrow sections.

## Limits and verification

Notification delivery depends on Android permissions and device power management. A successful build does not prove alarm delivery on every phone. Cloud sign-in and synchronisation require the reader's own Firebase setup. Review [verification notes](VERIFICATION.md) for what was checked in this portfolio refresh.

## AI assistance

Developed with AI assistance. I set the requirements and refined the behaviour through daily use. The code and tests are included so readers can inspect the implementation.

## Reuse

Published for portfolio review. No open source licence is granted by this repository; contact the author before reusing substantial portions.
