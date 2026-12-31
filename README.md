# Save365

Native Android savings challenge tracker. Generate a unique random deposit, transfer the amount yourself, then strike it. A 365-deposit challenge totals ₹66,795 before interest; the 52-week challenge totals ₹13,780.

## Download

[Download the latest signed Android APK](https://github.com/Sanjaykumaran10/Save365/releases/latest/download/Save365.apk) (Android 9+). The stable v1.1.0 build is 3.54 MB (3.38 MiB). [Release notes and checksum](https://github.com/Sanjaykumaran10/Save365/releases/latest). Install over an existing signed release to retain records; create an encrypted backup first. No bank integration or INTERNET permission.

## Early development features
- v0.2: neutral light UI, interactive animated dice, optimized row-based savings board.
- v0.3: persisted light/dark appearance, password-encrypted portable backup/restore, CSV and JSON export, and configurable local reminders.
- The Phase 2 preview uses a separate package ID (com.sanjay.save365.phase2) from both previous debug-signed builds. It starts with empty data and does not alter either previous installation. The stable release will need a privately managed signing key.
- Preview build is minified and resource-shrunk; it has a separate application ID so it can be installed next to the v0.1 debug build without deleting existing records.
- Multiple independent challenges: 1–3650 unique deposits, optional integer multiplier.
- Daily limit of ten rerolls per challenge, excluding the initial draw; resets based on local calendar day. A selected amount persists between sessions.
- Strike with confirmation, undo from history, progress, saved-number board.
- Mandatory six-digit PIN on first launch, salted PBKDF2 verifier with a Keystore-held HMAC key, temporary cooldown after five failed attempts, optional strong Android biometrics, background auto-lock and screenshot protection.
- App data is persisted as an authenticated AES-GCM encrypted payload in a Room database; the device Keystore protects its key. No network or banking permissions.
- This is a manual record keeper, not a banking app. Undo never reverses a real transfer.

## Build and test
Open the project in Android Studio with JDK 17, Android SDK 36, and Gradle 8.11.1. The project does not yet ship a wrapper; choose a local Gradle 8.11.1 installation in Android Studio, or run:
```sh
gradle testDebugUnitTest lintRelease assembleRelease bundleRelease
```
GitHub Actions has an Android CI workflow that installs the SDK and Gradle, runs unit tests and lint, and builds both the optimized unsigned release APK and Android App Bundle (AAB). Download it from a **successful** Actions run. CI uploads unsigned APK and AAB artifacts; sign the APK separately with the private permanent release key. Review the [Play signing and store checklist](store/PLAY_CONSOLE.md) before choosing an upload key for the AAB. Never install the unsigned artifact. The key and password are never stored in GitHub.

## v0.4 release
- The app display name is Save365. Permanent release package: `com.sanjay.save365.app` (previous test builds use different package IDs).
- All challenges appear in a swipeable stacked-card deck on Home. Creating a challenge appends it behind the current one without changing the front card. Fingerprint unlock is an accessible icon.
- Before migrating, create a password-encrypted backup in v0.3 and restore it in v0.4. The signed v0.4 release installs alongside older test apps; keep them until verified.
- Public release certificate SHA-256: D3:79:01:F8:AC:79:FD:BE:97:EA:1B:71:FF:D7:56:31:8B:99:00:34:F4:5F:AB:7D:F7:D0:9D:31:11:C9:81:6F. Use the same private key and increment versionCode for future upgrades.

## v0.4.1
- Delete a challenge using its trash icon on the Home deck or Challenges list. A confirmation identifies the challenge and recorded savings that will be removed; actual bank transfers and other challenges are unaffected.
- After deleting the front card, its next neighbour becomes active (or the preceding card if it was last). Deleting the final card returns to the empty Home screen. Make an encrypted backup first if needed.
- Signed updates from v0.4.0 retain the same package and certificate.

## v0.5.0
- Home shows a current streak and a shortcut to the Insights tab. Insights follow the selected challenge.
- Monthly savings calendar highlights deposit dates; selecting a date shows the saved amount and number of deposits. The calendar uses the phone’s local timezone.
- Current and all-time longest streak count consecutive local dates with at least one deposit. A streak ending yesterday remains active until today ends.
- Monthly totals, saving days, deposit count, rounded average per saving day, highest-saving day and a six-month trend are derived from recorded deposits. Undo and deletion are reflected automatically.
- No database change, new permissions or network access. The signed update uses the same package and certificate as v0.4.1.

## v0.6.0
- Overall dashboard combines total savings, goals, remaining amounts, completed challenges, monthly activity and the consecutive-day streak across all challenges; selecting a challenge opens its own insights.
- Milestones celebrate the first deposit and 25%, 50%, 75% and 100% of a challenge goal. New celebrations only appear after a deposit is durably saved, and earned awards are recorded in the existing encrypted payload to avoid replay after undo.
- A new adaptive launcher icon and matching in-app Save365 logo use a dice and rising savings mark.
- The optional milestone metadata is backward-compatible with older encrypted backups. No Room schema changes, new permissions or network access.

## v0.6.1
- Adopted the selected abstract growth mark in charcoal and lime across the launcher, app branding, notification mark and UI.
- Dark and light themes share the new identity, with high-contrast foregrounds on light surfaces and vivid lime primary actions.
- No changes to deposit logic, stored records, lock settings or database schema.

## v0.6.2
- Settings → Privacy & security → Allow screenshots & recording. Off by default and persisted locally.
- The Android secure window is cleared only when capture is enabled, the app is unlocked and the activity is in the foreground. Lock, backgrounding, PIN changes and password dialogs remain protected. Recent-task screenshots are suppressed independently on Android 13+.
- Capture availability is still subject to device/OS policy. Existing data and PIN remain unchanged.

## v0.8.0 (source)
- Daily / Weekly toggle on Home and Challenges. Each deck keeps its own selected card, deposits and pending dice roll.
- Weekly challenges roll randomly from 52 unique amounts (₹10, ₹20, … ₹520), totalling ₹13,780. Aim for one deposit per week; catch up anytime. Existing ten-reroll daily limit, strike, undo, milestone and archive behavior is unchanged.
- Weekly challenge insights use Monday-based weekly streaks; the overall dashboard combines both modes and continues to show the combined daily activity.
- Existing encrypted records and backups load as Daily by default. New backups preserve the challenge types and both deck selections; keep a pre-upgrade backup if you need to downgrade.

## v0.7.0
- Card actions (⋮) on Home and Challenges include Close challenge and Delete challenge. Closing is irreversible, archives the existing deposits and milestone history, clears any unstruck roll, and records a required reason for closing (up to 120 characters) and lets you record the amount used or withdrawn (whole rupees, from zero up to the recorded savings).
- Closed cards are read-only and excluded from the active deck and combined active goal. The next open card becomes selected; if none remain, start a new challenge. Closed challenges remain accessible in Challenges, with their deposit history, closure reason and closure details. They can be deliberately deleted later.
- The dashboard separates active totals from previously saved, withdrawn and retained amounts at closure. Historical deposit activity still includes archived deposits; retained amounts are records at closure, not live bank balances. Closing does not move money.
- Closure fields are optional in JSON and encrypted backups, so legacy data loads as open. CSV continues to export deposit history; use JSON or the encrypted backup to retain closure metadata. No database schema or permissions change.

## v0.9.0 (source, feature preview)
- Custom goals live in the Daily deck: set a name, exact whole-rupee target and duration. The app produces distinct positive deposit amounts whose sum equals the target; the duration determines the number of deposits and inclusive deadline. The minimum possible target is 1 + 2 + ... + duration; no bank transfer is made by the app.
- Choose any unused amount manually without spending a dice reroll; the selected amount is saved only when you confirm Strike. Random dice rolling retains its existing ten-reroll daily limit.
- Rename an open challenge via its card menu without affecting deposits, pending selections or milestone history.
- An animated illustrated glass savings jar fills with coins according to recorded savings progress; exact figures remain visible.
- Weekly reminders have their own enable switch, weekday and time, using separate local WorkManager jobs from daily reminders. Delivery is approximate and may shift with device clock/timezone or battery policies.
- Existing v0.8 encrypted records and legacy backups remain readable, with no Room schema change. Custom goal records are intentionally rejected by older app versions to avoid incorrect balances. Make and retain an encrypted pre-upgrade backup before installing; do not downgrade after creating a custom goal. CSV exports append goal amount and deadline columns for these challenges.
- VersionCode 12; permanent package ID and existing signing workflow are unchanged. No ads, networking or additional permissions.

## v1.0.0 (stable release)
- Backups created in the app are read back, authenticated and checked against the original records before success is reported. Settings shows the last verified export time; this is not proof the file is still present or current.
- Validate an existing encrypted backup without restoring it or showing its contents. The lock screen offers a recovery guide: verify and retain the most recent backup before an optional system-level reset. Verification never bypasses the PIN or accesses the current vault.
- Offline help, privacy policy, improved accessibility descriptions and expanded backup regression tests. See [privacy policy](PRIVACY.md) and [release checklist](RELEASE_CHECKLIST.md).
- VersionCode 13, same package name and signing certificate. No network, ads, new permissions or database schema changes. The existing 0.9.0 backup format is unchanged.
- Android CI passed and the owner confirmed that the signed APK works on their Android phone. Consult the release checklist for broader device-level verification of upgrades, restore, security and accessibility.

## v1.0.1 (tested and merged)
- Target and compile SDK 36; Android Gradle plugin 8.10.1 and Gradle 8.11.1. Android 9 minimum support, permanent package and existing vault format are unchanged. VersionCode 14.
- Optional daily and weekly notifications now explain their purpose before the OS prompts, handle denial and explain how to enable notifications in Android settings. Edge-to-edge uses AndroidX with existing insets-aware layouts.
- Settings offers the online privacy policy as well as the offline policy text.
- GitHub Actions runs the read-only [App Store Compliance Playbook](https://github.com/mjmirza/app-store-compliance) by mjmirza, pinned to v2.6.2 commit `72edc225b1d535de043de2b6475857edc93998cf` (OpenRoots Agent License 2.3). Review the report and upstream rule updates before submitting. A critical finding fails the guard; no scan alone certifies Play approval.

## v1.0.2 (privacy compliance, merged)
- Public [privacy policy](https://portfolio-psi-six-95.vercel.app/save365/privacy.html) for the ad-free edition, accessible without a login; the offline in-app policy is retained.
- Developer support contact, aligned public and repository policy, and a [Data Safety declaration draft](DATA_SAFETY.md) for review before submission.
- Independently generated S365BK01 compatibility fixture covering daily, weekly, goal and archived records. No changes to backup format, package, signing certificate, data storage or permissions.
- VersionCode 15; privacy changes are included in the owner-tested v1.1.0 release.

## v1.1.0 (stable ad-free GitHub release)
- VersionCode 16; builds an unsigned release APK and Android App Bundle in CI, with ZIP and required-entry checks on the bundle.
- [Store listing draft](store/LISTING.md), original-brand store icon and feature graphic, [publishing checklist](store/PLAY_CONSOLE.md) and [tester instructions](store/TESTING.md).
- No new permissions, networking, ads, savings logic, backup format or schema changes. Same package and signing identity. The owner confirmed device testing of the signed v1.1.0 APK.
- The [official bundletool verification workflow](https://github.com/Sanjaykumaran10/Save365/actions/runs/53040618055) passed against the exact v1.1.0 AAB, including 16 KB generated-APK ZIP alignment. See [bundle verification](store/BUNDLE_VERIFICATION.md).
- Source readiness does not mean Google Play approval. Actual screenshot captures, upload-key enrollment, final declarations and Play account/testing requirements remain outstanding.

## Status
[v1.1.0](https://github.com/Sanjaykumaran10/Save365/releases/tag/v1.1.0) is the currently published stable ad-free APK. The owner confirmed testing of the signed release on 1 January 2027 (IST). The release tag points to the exact successful build source `512dc1944aa5e04f8bde7ae30b4cb1ed1582b938`; the subsequent verification-only workflow is merged in main. No Play submission has occurred. Broader device-level verification, including cross-device restore and the security and accessibility checklist, is not implied by this confirmation. The Room database stores encrypted payloads, not SQLCipher full-database encryption. It does not protect against a fully compromised running device. Keep verified encrypted backups and test recovery before relying on the app for irreplaceable financial records.

Backups use AES-256-GCM with random nonce and salt and PBKDF2-HMAC-SHA256 (310,000 iterations). The separately chosen backup password is required to restore and is not stored in the file. Restore validates data and asks before replacing existing records. CSV/JSON exports are plaintext and should be kept private. Reminders use WorkManager and are approximate, subject to Android battery restrictions.

The stable signing key is retained privately by the owner. Test backup and recovery on your own device before relying on the app. Do not commit signing credentials or private records.

Copyright © 2026 Sanjay Kumaran V. No reuse license has been selected.


