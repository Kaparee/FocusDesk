package com.example.focusdesk.data.model
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tag_profiles")
data class TagProfile(
    @PrimaryKey val tagUid: String,
    val name: String,
    val workDurationMinutes: Int,
    val breakDurationMinutes: Int,
    val dndMode: DndRuleMode,
    val muteMedia: Boolean,
    val totalCycles: Int,
    val vibrationMode: VibrationMode = VibrationMode.ALWAYS,
    val vibrationPattern: VibrationPattern = VibrationPattern.STANDARD,
    val breakWarningSeconds: Int = 10,
    val enableNotifications: Boolean = true,
    val overtimePenaltyEnabled: Boolean = true,
    val iconKey: String = "biurko",
    val accentColorHex: String = "#38BDF8",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
