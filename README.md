# Save365

Native Android savings challenge tracker. Generate a unique random deposit, transfer the amount yourself, then strike it. A 365-deposit challenge totals ₹66,795 before interest.

## Alpha features
- v0.2: neutral light UI, interactive animated dice, optimized row-based savings board.
- Preview build is minified and resource-shrunk; it has a separate application ID so it can be installed next to the v0.1 debug build without deleting existing records.
- Multiple independent challenges: 1–3650 unique deposits, optional integer multiplier.
- Daily limit of ten rerolls per challenge, excluding the initial draw; resets based on local calendar day. A selected amount persists between sessions.
- Strike with confirmation, undo from history, progress, saved-number board.
- Mandatory six-digit PIN on first launch, salted PBKDF2 verifier with a Keystore-held HMAC key, temporary cooldown after five failed attempts, optional strong Android biometrics, background auto-lock and screenshot protection.
- App data is persisted as an authenticated AES-GCM encrypted payload in a Room database; the device Keystore protects its key. No network or banking permissions.
- This is a manual record keeper, not a banking app. Undo never reverses a real transfer.

## Build and test
Open the project in Android Studio with JDK 17, Android SDK 35, and Gradle 8.9. The project does not yet ship a wrapper; choose a local Gradle 8.9 installation in Android Studio, or run:
```sh
gradle testDebugUnitTest lintPreview assemblePreview
```
GitHub Actions has an Android CI workflow that installs the SDK and Gradle, runs unit tests and lint, and uploads the optimized preview APK. Download it from a **successful** Actions run. Preview APKs use a CI debug signing key and are for testing, not stable release distribution.

## Status
Alpha; review the Android CI run for build and test status. Not yet device tested. Device-level verification is required for PIN, biometric, encryption, storage durability, accessibility and lock lifecycle. The Room database stores encrypted payloads, not SQLCipher full-database encryption. It does not protect against a fully compromised running device. Do not use for irreplaceable financial records until backup/restore and testing are completed.

Next: encrypted portable backup/restore, reminders, stable release signing with a privately held key, update notifications, and on-device tests. Do not commit signing credentials or private records.

Copyright © 2026 Sanjay Kumaran V. No reuse license has been selected.
