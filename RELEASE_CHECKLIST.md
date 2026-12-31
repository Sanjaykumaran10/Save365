# Save365 release checklist

## Automated checks (run on the exact release commit)
- [ ] Unit tests: legacy daily and weekly challenges, custom goal arithmetic, selection, undo, milestones, analytics, backup encryption, malformed backups and migration.
- [ ] Android release lint, minified APK assembly and AAB generation. Validate the final bundle with bundletool and verify the upload signature.
- [ ] Confirm package com.sanjay.save365.app, versionCode 16, versionName 1.1.0 (for this release), no app INTERNET permission and the existing certificate SHA-256.
- [ ] Sign with the existing permanent private key; verify the output and record SHA-256 and file size.

## On-device acceptance (must be performed on real devices)
- [ ] Save and verify an encrypted 1.0.1 backup outside app storage before updating. Install over the prior signed release without uninstalling. Compare all amounts, active cards, weekly and goal records, PIN/biometric and theme preferences.
- [ ] Create a new backup in 1.1.0, verify it from Settings and the locked recovery guide. Incorrect password, truncated/tampered file, and cancel should reveal no records and perform no restore.
- [ ] Restore on a second device with a new PIN; compare challenge totals, histories, modes and archived records. Do not erase the original device for a test.
- [ ] Verify lock after switching apps, and screenshot policy while unlocked/locked.
- [ ] Confirm daily and weekly reminders are independent; test notification permission denied and granted.
- [ ] Review readability on small screens and enlarged text, TalkBack labels, light/dark appearance, savings board scrolling with a long challenge, jar animation and stacked-card swipe.
- [ ] Check help/privacy and recovery instructions.
- [ ] Publish a signed APK only after acceptance; update latest release link and release notes.

The build number alone is not evidence of device testing.

## API 36 and publishing readiness
- [ ] Verify notification explanation, cancel, first grant, denial, permanent denial/settings, system notifications disabled, independently for daily and weekly reminders; verify savings still work after denial.
- [ ] Test edge-to-edge in gesture and three-button navigation, keyboard, dialog and predictive Back, on small and large screens (including Android 16).
- [ ] Check the pinned compliance guard report for critical, high and medium findings; review current official rules and any stale rule pack.
- [ ] Before Play submission, separately verify the publicly hosted privacy policy, Data Safety and Financial features declarations, account type and developer verification, closed test eligibility, listing metadata, and Play App Signing with the existing certificate. These are not certified by the source scan.

## Privacy and recovery acceptance for v1.0.2
- [ ] Open Settings -> Privacy policy -> Read online privacy policy. Verify the public HTTPS page opens in the browser, is readable without authentication, and does not disclose personal savings records.
- [ ] With airplane mode enabled, confirm the complete offline policy remains readable and the app continues to track savings.
- [ ] Create and verify a portable backup with daily, weekly, custom-goal and archived records. Incorrect password and modified/truncated backup must fail without changing existing records.
- [ ] Restore the verified file on a separate test device or fresh test installation; choose a new PIN and compare all totals, histories, and archive states. Do not clear the primary phone's data as a test.
- [ ] Confirm the Data Safety draft against the final merged APK and all enabled SDKs; submit declarations only through the owner's Play Console once the listing/account are ready.

## Store-ready candidate (v1.1.0)
- [ ] Complete [store checklist](store/PLAY_CONSOLE.md), verify icon / feature graphic, and capture authentic screenshots with dummy data.
- [ ] Confirm app signing key continuity and enroll a separate upload key before submitting an AAB.
- [ ] Verify signed APK and AAB on the same release commit; do not publish unsigned build artifacts.
- [ ] Test the Play-distributed build before production access; confirm all applicable account, policy and testing requirements.
