package com.sanjay.save365

/** The privacy default takes precedence whenever the vault is locked or not in use. */
internal fun shouldProtectScreen(locked: Boolean, allowScreenCapture: Boolean, foreground: Boolean): Boolean =
    locked || !allowScreenCapture || !foreground
