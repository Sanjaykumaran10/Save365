package com.sanjay.save365

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

@Composable
private fun HelpSection(title:String,body:String) {
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(title,fontWeight=FontWeight.SemiBold)
        Text(body,color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=14.sp)
    }
}

@Composable
internal fun RecoveryHelpDialog(onDismiss:()->Unit,onVerify:()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn),
        title={Text("Recover access")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            HelpSection("Try fingerprint unlock","If you previously enabled biometric unlock, use it on the lock screen. You can then make a new encrypted backup.")
            HelpSection("Verify your latest backup","Choose your encrypted .s365 file and enter its backup password. Checking a backup does not unlock the app or replace its records.")
            HelpSection("Reset only if you have a verified backup","If you still cannot unlock, keep the latest verified file outside app storage and remember its password. Only then may you clear Save365 storage in Android Settings, open the app, set a new PIN and use Settings → Restore from backup.")
            Text("Clearing storage permanently deletes all local records and settings. Anything added since the backup will be lost. Do not clear storage without a safe copy. A forgotten PIN cannot otherwise be recovered.",color=MaterialTheme.colorScheme.error,fontSize=13.sp)
        }},
        confirmButton={Button(colors=brandButtonColors(),onClick=onVerify){Text("Verify backup")}},
        dismissButton={TextButton(onClick=onDismiss){Text("Cancel")}})
}

@Composable
internal fun Save365HelpDialog(onDismiss:()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={Text("Help & getting started")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
            HelpSection("Start a challenge","Choose Daily or Weekly, then New. Daily challenges can use a random sequence or a custom goal and duration. Weekly challenges contain 52 unique amounts from ₹10 to ₹520.")
            HelpSection("Roll or choose, then strike","Roll the dice or select an unused amount. Transfer money yourself, then tap Strike to record it. Undo edits the record only; it does not reverse a bank transfer.")
            HelpSection("Track your progress","Swipe through your challenges, see the jar fill and open Insights for the calendar, streak and combined totals. Use the card menu to rename, close or delete challenges.")
            HelpSection("Keep a portable backup","In Settings, create an encrypted backup and keep its separate password. Save a copy outside app storage, then use Verify a backup file to check the copy. Exported CSV and JSON files are not encrypted.")
            HelpSection("Move to a new phone","Install the app, set a new PIN, copy your encrypted backup and restore it in Settings. Restoration replaces all existing records on that phone. PINs, biometrics, theme and reminder settings are not transferred.")
            HelpSection("Forgot your PIN?","Use the recovery guide on the lock screen. If you cannot unlock and have no verified backup, do not clear the app's storage.")
            HelpSection("Reminders","Daily and weekly reminders are optional and scheduled locally. Android battery and notification settings can delay or prevent delivery.")
        }},
        confirmButton={Button(colors=brandButtonColors(),onClick=onDismiss){Text("Done")}})
}

@Composable
internal fun Save365PrivacyDialog(onDismiss:()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={Text("Privacy policy")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Text("Save365 ad-free · v1.0.0",fontWeight=FontWeight.SemiBold)
            HelpSection("Information stored on your phone","Save365 stores challenge names, amounts, timestamps, progress, withdrawal records and preferences locally. The app does not require an account, phone number, location, bank credentials or access to financial accounts.")
            HelpSection("No tracking or advertising","This edition does not contain advertisements, analytics or a backend service, and does not request internet access. Savings are not uploaded by the app.")
            HelpSection("Security","Savings records are encrypted using a device-keystore-protected key. Your PIN is verified locally; optional biometric authentication is handled by Android. Screenshot protection is enabled by default. A compromised unlocked device may still expose data.")
            HelpSection("Backups and exports","Encrypted backup files are protected by your separate password. CSV and JSON exports are plaintext. If you select cloud storage or another document provider, that provider handles the chosen file under its own policies. Save365 does not control those providers.")
            HelpSection("Retention and deletion","You may delete challenges or clear all app storage using Android Settings. Uninstalling removes the local vault. Backups and exported copies in other locations are not removed automatically; delete them separately if you wish.")
            HelpSection("Permissions","Biometric authentication and optional notifications are used for app unlock and local savings reminders. No bank connection or payment is made.")
        }},
        confirmButton={Button(colors=brandButtonColors(),onClick=onDismiss){Text("Done")}})
}
