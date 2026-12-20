package com.cleanswipe.app.domain.model

enum class TriageDecision {
    KEEP,
    STAGE_TRASH
}

data class TriageAction(
    val photo: PhotoItem,
    val decision: TriageDecision,
    val bucketKey: String
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val totalBytesFreed: Long = 0L,
    val totalPhotosTrashed: Int = 0
)
