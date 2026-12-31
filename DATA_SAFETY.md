# Save365 ad-free — Play Console Data Safety preparation

Last reviewed 1 January 2027. Applies to package `com.sanjay.save365.app` (ad-free, offline). This is a source-based draft; it is not a submitted or approved declaration. Review the final AAB/APK and current Play Console questions as part of store submission. Do not reuse for the separate ads edition.

Privacy policy: https://portfolio-psi-six-95.vercel.app/save365/privacy.html

## Draft declaration and basis

| Topic | Proposed response / evidence |
|---|---|
| Collect or share user data? | App does not collect or share user data in the Play definition: app records stay on the device. There is no INTERNET permission, backend, ad SDK, analytics or tracking SDK. Verify the final merged manifest and SDK behavior. |
| Financial data | Savings goals, amounts, dates, closure and withdrawal records are manually entered, stored in an encrypted local vault; no account balance access, lending, money transfers or purchases. |
| Personal information | No account signup; optional challenge names may contain user-entered text. No collection of identifiers, email address, phone number or location by the app. |
| Authentication | Local PIN verifier; Android system biometric authentication. No biometric templates received by the app, and no remote account or password database. |
| Sharing/export | User intentionally selects a destination in Android's document picker; external/cloud providers operate under their own policies. Password-encrypted .s365 backup and plaintext CSV/JSON exports. Do not classify this as app-initiated collection; confirm eligibility for the user-initiated transfer exception. |
| Encryption in transit | No app-initiated network transfer; do not claim app network encryption merely because the local vault and portable backup are encrypted. Browser/support email are separate user actions. |
| Deletion | Delete challenge or clear app storage/uninstall; close challenge retains history. External copies must be deleted separately. No account, so account-deletion flow not applicable. |
| Advertising | None for this package/build. |
| Support | Public policy lists the existing developer support email and repository; support is voluntary and outside app data collection. |

## Technical evidence to retain

- Review `app/src/main/AndroidManifest.xml`, final merged manifest and actual APK permissions. AndroidX WorkManager can contribute background scheduling and network-state permissions; this is not INTERNET permission.
- Review `app/build.gradle.kts` dependencies, `Storage.kt` for Room payload encryption/device keystore and `PinLock.kt` for local authentication, `PortableBackup.kt` for authenticated encrypted backup, `BackupRecords.kt` for verification and `MainActivity.kt` for the document picker and exports. The privacy dialog opens the policy in a separate browser.
- Run the compliance and Android CI workflows, verify the signing certificate and run recovery and permission tests on actual devices.
- Financial features and account-type declarations are separate: disclose the manual savings record keeper accurately and confirm the required category/account with Google; do not characterize it as banking or a money transfer service. Complete content rating, developer verification and testing as required.

Official reference:
- https://support.google.com/googleplay/android-developer/answer/10787469
- https://support.google.com/googleplay/android-developer/answer/10144311
- https://support.google.com/googleplay/android-developer/answer/13849271
