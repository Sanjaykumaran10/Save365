# Tester guide and screenshot capture

Use the signed candidate or the Play testing build only. Use a test phone or synthetic records; do not reset a daily-use installation. If upgrading, export and verify a portable encrypted backup first and keep it outside app storage.

## Test tasks
1. Start a Daily challenge and Weekly challenge, roll and reroll, confirm a deposit, undo it; compare totals and untouched challenges.
2. Create a custom goal; manually select an amount, save a deposit, check correct remaining goal and deadline.
3. Open Insights, monthly calendar, dashboard, and savings jar. Switch appearance and check a small screen and large text.
4. Set daily and weekly reminders; deny and grant notification permission. Savings features must still work without permission.
5. Lock and reopen with PIN, optionally biometric. With capture disabled, verify screen recording/screenshot restrictions; re-enable only for synthetic screenshots.
6. Create a backup, verify the password, check that a wrong password fails without restoring. On a separate test device, restore and compare sample totals. Check that exports and archive history are accurate.
7. Open the privacy policy both offline and online. Confirm app works in airplane mode and there are no ad screens.
8. Report Android version, phone model, app version, expected result, actual result, and reproduction steps. Avoid including personal financial data or credentials.

## Actual screenshots to capture
Capture portrait phone screenshots (prefer 1080 × 1920 or device-native 9:16; check current Play limits). Keep screen content true to the release, with synthetic records only:
- Home daily deck with dice and jar.
- Weekly challenge deck.
- Custom savings goal or goal creation.
- Overall dashboard / Insights.
- Optional privacy controls (not PIN or actual passwords).

Use Settings → Privacy & security → Allow screenshots & recording while unlocked on the test installation. Turn it off again after capture. No fabricated UI or screenshots are included in this branch.

For applicable closed testing, track consented participants' continuous opt-in dates and actual feedback privately; never store participant contact details or actual records in this repository.
