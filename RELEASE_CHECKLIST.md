# Save365 1.0.0 release checklist

## Automated checks (run on the exact release commit)
- [ ] Unit tests: legacy daily and weekly challenges, custom goal arithmetic, selection, undo, milestones, analytics, backup encryption, malformed backups and migration.
- [ ] Android release lint and minified APK assembly.
- [ ] Confirm package com.sanjay.save365.app, versionCode 13, versionName 1.0.0, no app INTERNET permission and the existing certificate SHA-256.
- [ ] Sign with the existing permanent private key; verify the output and record SHA-256 and file size.

## On-device acceptance (must be performed on real devices)
- [ ] Save and verify an encrypted 0.9 backup outside app storage before updating. Install over 0.9.0 without uninstalling. Compare all amounts, active cards, weekly and goal records, PIN/biometric and theme preferences.
- [ ] Create a new backup in 1.0.0, verify it from Settings and the locked recovery guide. Incorrect password, truncated/tampered file, and cancel should reveal no records and perform no restore.
- [ ] Restore on a second device with a new PIN; compare challenge totals, histories, modes and archived records. Do not erase the original device for a test.
- [ ] Verify lock after switching apps, and screenshot policy while unlocked/locked.
- [ ] Confirm daily and weekly reminders are independent; test notification permission denied and granted.
- [ ] Review readability on small screens and enlarged text, TalkBack labels, light/dark appearance, savings board scrolling with a long challenge, jar animation and stacked-card swipe.
- [ ] Check help/privacy and recovery instructions.
- [ ] Publish a signed APK only after acceptance; update latest release link and release notes.

The build number alone is not evidence of device testing.
