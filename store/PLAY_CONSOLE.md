# Play Console preparation — Save365 1.1.0
Reviewed 1 January 2027. This is a draft, not approval or a submission. Applies only to the ad-free package `com.sanjay.save365.app`, versionCode 16, min SDK 28, target SDK 36. Review the live console and current policies before distributing.

## Build and signing
- [ ] Merge the separately tested v1.0.2 privacy changes, then review the v1.1.0 candidate.
- [ ] On the exact release commit, run unit tests, lint, assembleRelease and bundleRelease. CI uploads unsigned APK and AAB separately and checks the AAB ZIP and core entries. Use official bundletool validate on the final bundle, inspect merged manifest and check 16 KB page alignment for generated APKs; ZIP integrity is not equivalent to bundle validation.
- [ ] Sign the standalone APK with the original permanent app signing key. Verify certificate SHA-256 `d37901f8ac79fdbe97ea1b71ffd756318b990034f45fab7df7d09d3111c9816f`, package, version, checksum and install-over-upgrade. Never commit the key or password.
- [ ] Before the first Play distribution, decide on Play App Signing. To preserve upgrades for existing sideloaded installations, configure Play to use the existing app signing key instead of accepting a different default key. Only the owner should authorize key transfer, using the encrypted PEPK process presented in the Console; compare the registered certificate with the existing fingerprint.
- [ ] Create and enroll a separate RSA upload key, kept privately and backed up. Sign the AAB with the enrolled upload key using jarsigner or Android Studio; verify using jarsigner and bundletool. Do not use apksigner on an AAB, or send private keys in chat or GitHub.
- [ ] Verify a Play-generated APK's signing certificate matches the existing sideload certificate before relying on migration. Test upgrade and encrypted backup/restore with synthetic records.

## Play Console setup
- [ ] Owner chooses account type, countries, free/paid availability and confirms developer identity/device verification and any applicable Android developer verification. No developer registration, payments or enrollment have been performed.
- [ ] Use the draft listing and original brand assets in LISTING.md; upload at least two real phone screenshots, ideally four or more, after checking current device/form-factor rules. Include support email and public HTTPS policy.
- [ ] Review and complete content rating, target audience, app access, ads (none in this edition), permissions, and data safety. For PIN setup, explain how a reviewer creates their own PIN; no private credentials required. Review DATA_SAFETY.md against final artifacts.
- [ ] Complete Financial features declaration even for testing tracks. Suggested category for review: Support services > Other, description: offline manual savings habit tracker; no bank links, transactions, stored funds, loan, investment or advice service. Confirm the exact option available and country-specific requirements; do not assert exemption from financial rules.
- [ ] For applicable personal accounts created after Nov 13, 2023, complete closed testing with 12 continuously opted-in testers for at least 14 days before applying for production access. Start with internal testing; document actual feedback and fixes. Do not fabricate tester evidence.
- [ ] Review Play pre-launch report, crash and ANR findings, verify policy links, test real upgrade and restore, and only then request production access/submit to review.
- [ ] Update GitHub release and portfolio link only after acceptance. Public sideload APK and Play AAB serve different distribution paths.

## Official references
- Play App Signing: https://support.google.com/googleplay/android-developer/answer/9842756
- Listing setup: https://support.google.com/googleplay/android-developer/answer/9859152
- Preview assets: https://support.google.com/googleplay/android-developer/answer/9866151
- Financial declaration: https://support.google.com/googleplay/android-developer/answer/13849271
- Data Safety: https://support.google.com/googleplay/android-developer/answer/10787469
- Closed testing: https://support.google.com/googleplay/android-developer/answer/14151465
- Android Bundletool: https://developer.android.com/tools/bundletool
- 16 KB support: https://developer.android.com/guide/practices/page-sizes
