package com.example.data

/**
 * Tracks unsaved profile photo edits inside Settings before "Save Profile" commits them.
 */
enum class PendingAvatarMode {
    KEEP,
    SET_TEMP,
    REMOVE,
}

/**
 * Pure JVM-testable helper determining whether Settings has unsaved profile edits
 * and whether the "Save Profile" button should be enabled.
 */
object SwayProfileDraft {

    fun hasAvatarChanged(
        pendingMode: PendingAvatarMode,
        pendingTempPath: String?,
        savedAvatarPath: String?,
    ): Boolean = when (pendingMode) {
        PendingAvatarMode.KEEP -> false
        PendingAvatarMode.SET_TEMP -> !pendingTempPath.isNullOrBlank()
        PendingAvatarMode.REMOVE -> !savedAvatarPath.isNullOrBlank()
    }

    fun hasUnsavedChanges(
        draftName: String,
        draftDescription: String,
        pendingAvatarMode: PendingAvatarMode,
        pendingTempPath: String?,
        savedName: String,
        savedDescription: String,
        savedAvatarPath: String?,
    ): Boolean {
        val textChanged = SwaySaveRules.textDiffers(draftName, savedName) ||
            SwaySaveRules.textDiffers(draftDescription, savedDescription)
        val photoChanged = hasAvatarChanged(pendingAvatarMode, pendingTempPath, savedAvatarPath)
        return textChanged || photoChanged
    }

    fun isSaveEnabled(
        draftName: String,
        draftDescription: String,
        pendingAvatarMode: PendingAvatarMode,
        pendingTempPath: String?,
        savedName: String,
        savedDescription: String,
        savedAvatarPath: String?,
        isBusy: Boolean = false,
    ): Boolean {
        if (isBusy) return false
        if (draftName.trim().isEmpty()) return false
        return hasUnsavedChanges(
            draftName = draftName,
            draftDescription = draftDescription,
            pendingAvatarMode = pendingAvatarMode,
            pendingTempPath = pendingTempPath,
            savedName = savedName,
            savedDescription = savedDescription,
            savedAvatarPath = savedAvatarPath,
        )
    }
}
