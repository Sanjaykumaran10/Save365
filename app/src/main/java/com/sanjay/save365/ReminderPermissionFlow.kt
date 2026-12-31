package com.sanjay.save365

internal enum class ReminderPermissionAction { ENABLE, REQUEST, SETTINGS }

// On older devices or when notifications are globally disabled, the OS settings
// screen is the correct route. After a prior denied prompt with no rationale,
// Android may no longer show another prompt; offer system settings instead.
internal fun reminderPermissionAction(
    notificationsAllowed: Boolean,
    runtimePermissionMissing: Boolean,
    requestedBefore: Boolean,
    canRequestAgain: Boolean
): ReminderPermissionAction = when {
    notificationsAllowed -> ReminderPermissionAction.ENABLE
    !runtimePermissionMissing -> ReminderPermissionAction.SETTINGS
    !requestedBefore || canRequestAgain -> ReminderPermissionAction.REQUEST
    else -> ReminderPermissionAction.SETTINGS
}
