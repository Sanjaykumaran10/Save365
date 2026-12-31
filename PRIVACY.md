# Save365 ad-free privacy policy

Effective for the ad-free edition, versions 1.0.0 and 1.0.1.

Save365 is an offline Android savings record keeper. It does not hold, deposit, withdraw, transfer or access money.

## Data and storage

Challenge names, deposit amounts and dates, progress, closure and withdrawal records, and preferences are stored on the phone. Savings records are encrypted using a device-keystore-protected key. PIN verification is performed on the device, and optional biometric authentication is handled by Android. No accounts, names, email addresses, phone numbers, bank credentials, location or payment details are required. No ads, tracking, analytics, backend service or internet permission are included in this edition.

## Backups and exports

The application can create password-encrypted portable backups, verify backups, restore them, and export plaintext CSV/JSON files. A backup password and file are necessary to restore the records on another device. PINs, biometric settings and UI or reminder preferences are not included. The app does not upload backups itself. If the user chooses a cloud or third-party document provider through Android's file picker, that provider handles the selected file according to its own policies. Users are responsible for retaining or deleting exported copies.

## Permissions

Biometric authentication is used for optional app unlock and Android notifications for optional local savings reminders. AndroidX WorkManager also includes background scheduling permissions (wake lock, boot completion, foreground service and network state); the app does not request INTERNET or send savings records over a network. The device may open the online privacy policy in a separate browser at the user’s request. Android and user settings can delay or prevent reminders. The app does not request internet access or access to bank accounts.

## Retention, deletion and security

The user controls records on the device. Deleting a challenge removes its records from the app; clearing app storage or uninstalling removes the local vault. Files saved outside app storage must be deleted separately. Screen capture is blocked by default. Local security cannot guarantee protection on a compromised or unlocked device. Verify an up-to-date portable backup before clearing storage, uninstalling or changing phones.

## Questions

Contact the project maintainer via the [Save365 repository](https://github.com/Sanjaykumaran10/Save365). Do not post private savings records, passwords, backup files, or signing credentials.
