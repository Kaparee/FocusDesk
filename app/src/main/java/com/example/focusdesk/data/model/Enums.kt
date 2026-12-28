package com.example.focusdesk.data.model

enum class SessionStatus {
    ACTIVE,
    COMPLETED,
    ABORTED_PHONE_LIFTED,
    ABORTED_MANUAL,
    ABORTED_EMERGENCY_TIMEOUT
}

enum class DndRuleMode {
    PRIORITY_ONLY,
    TOTAL_SILENCE
}

enum class VibrationMode {
    OFF,
    SCREEN_ON_ONLY,
    ALWAYS
}

enum class VibrationPattern {
    SHORT,
    STANDARD,
    STRONG
}