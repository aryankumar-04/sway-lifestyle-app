package com.example.data

const val CUSTOM_OPTION_MAX_LENGTH = 24
const val TASK_DESCRIPTION_MAX_LENGTH = 500
const val GOAL_DESCRIPTION_MAX_LENGTH = 500

/**
 * Pure JVM-testable save/create button and custom-option validation rules shared across the app.
 */
object SwaySaveRules {

    fun textDiffers(a: String?, b: String?): Boolean =
        a.orEmpty().trim() != b.orEmpty().trim()

    /**
     * One shared Save / Create rule:
     * - New item: enabled when required input is valid (prefilled templates count as valid).
     * - Edit item: enabled only when valid AND at least one field differs from the original.
     * - Always disabled while saving to block double taps.
     */
    fun computeCanSave(
        isNew: Boolean,
        isValid: Boolean,
        isDirty: Boolean,
        isSaving: Boolean = false,
    ): Boolean {
        if (isSaving) return false
        if (!isValid) return false
        return if (isNew) true else isDirty
    }

    sealed interface CustomNameResult {
        data class Valid(val cleaned: String) : CustomNameResult
        data class Invalid(val errorMessage: String) : CustomNameResult
    }

    fun validateCustomName(
        raw: String,
        existingNames: Collection<String>,
        editingOriginalName: String? = null,
        maxLength: Int = CUSTOM_OPTION_MAX_LENGTH,
    ): CustomNameResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return CustomNameResult.Invalid("Enter a name")
        }
        if (trimmed.length > maxLength) {
            return CustomNameResult.Invalid("Max $maxLength characters")
        }
        val origTrimmed = editingOriginalName?.trim()
        val isDuplicate = existingNames.any { existing ->
            existing.trim().equals(trimmed, ignoreCase = true) &&
                !(origTrimmed != null && existing.trim().equals(origTrimmed, ignoreCase = true))
        }
        if (isDuplicate) {
            return CustomNameResult.Invalid("Already exists")
        }
        return CustomNameResult.Valid(trimmed)
    }

    fun toCustomStatusKey(name: String): String {
        val slug = name.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "custom" }
        return "custom_$slug"
    }
}
