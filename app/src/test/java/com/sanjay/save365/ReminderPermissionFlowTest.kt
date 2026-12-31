package com.sanjay.save365

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPermissionFlowTest {
    @Test fun permittedEnablesReminder() {
        assertEquals(ReminderPermissionAction.ENABLE,reminderPermissionAction(true,false,false,false))
    }
    @Test fun firstRequestExplainsThenRequests() {
        assertEquals(ReminderPermissionAction.REQUEST,reminderPermissionAction(false,true,false,false))
    }
    @Test fun retryAfterDenialWithRationale() {
        assertEquals(ReminderPermissionAction.REQUEST,reminderPermissionAction(false,true,true,true))
    }
    @Test fun permanentlyDeniedRoutesToSettings() {
        assertEquals(ReminderPermissionAction.SETTINGS,reminderPermissionAction(false,true,true,false))
    }
    @Test fun systemNotificationsDisabledRoutesToSettings() {
        assertEquals(ReminderPermissionAction.SETTINGS,reminderPermissionAction(false,false,false,false))
    }
}
