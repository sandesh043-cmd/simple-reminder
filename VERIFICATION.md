# Portfolio verification

Checked 8 September 2026 on Windows using an isolated source copy, the existing Android SDK and cached Gradle dependencies.

* `testDebugUnitTest assembleDebug` completed successfully with inert Firebase build configuration.
* All 13 unit tests passed: DAO query coverage 2, Australian holidays 3, overdue reminder policy 4 and recurrence 4.
* The README image was rendered from the actual Compose reminder components in a separate Android emulator using three fictional records. The preview package had no internet permission and did not initialise account, database or notification services.
* The publication copy contains no `google-services.json`, real OAuth client ID, signing key, APK or reminder database. Documentation examples use invented records and UTC timestamps.

The placeholder build configuration and preview activity are verification tools, not part of the published app. The build emitted existing Kotlin and annotation processor warnings. Firebase sign-in, sync rules, reboot rescheduling, exact alarm delivery and battery restrictions were not tested against a live account or physical phone during this refresh. Configure and test a separate Firebase project before using cloud features.
