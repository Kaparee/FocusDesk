package com.example.focusdesk.data

import androidx.room.TypeConverter
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.VibrationMode
import com.example.focusdesk.data.model.VibrationPattern

class Converters {
    @TypeConverter
    fun fromSessionStatus(status: SessionStatus): String { return status.name }

    @TypeConverter
    fun toSessionStatus(value: String): SessionStatus { return SessionStatus.valueOf(value) }

    @TypeConverter
    fun fromDndRuleMode(mode: DndRuleMode): String { return mode.name }

    @TypeConverter
    fun toDndRuleMode(value: String): DndRuleMode { return DndRuleMode.valueOf(value) }

    @TypeConverter
    fun fromVibrationMode(mode: VibrationMode): String { return mode.name }

    @TypeConverter
    fun toVibrationMode(value: String): VibrationMode { return VibrationMode.valueOf(value) }

    @TypeConverter
    fun fromVibrationPattern(pattern: VibrationPattern): String { return pattern.name }

    @TypeConverter
    fun toVibrationPattern(value: String): VibrationPattern { return VibrationPattern.valueOf(value) }
}