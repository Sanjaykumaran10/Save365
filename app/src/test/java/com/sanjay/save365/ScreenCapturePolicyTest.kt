package com.sanjay.save365

import org.junit.Assert.*
import org.junit.Test

class ScreenCapturePolicyTest {
    @Test fun defaultBlocksCaptureInAllStates() {
        for (locked in listOf(false, true))
            for (foreground in listOf(false, true))
                assertTrue(shouldProtectScreen(locked, false, foreground))
    }

    @Test fun explicitPermissionOnlyAllowsUnlockedForegroundCapture() {
        assertFalse(shouldProtectScreen(false, true, true))
        assertTrue(shouldProtectScreen(true, true, true))
        assertTrue(shouldProtectScreen(false, true, false))
        assertTrue(shouldProtectScreen(true, true, false))
    }
}
