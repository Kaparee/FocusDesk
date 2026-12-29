package com.example.focusdesk.wear.data

object WearProtocol {
    const val PATH_STATE = "/focusdesk/state"

    const val PATH_ACTION_EMERGENCY_STOP = "/focusdesk/action/emergency_stop"
    const val PATH_ACTION_RETURN_TO_WORK = "/focusdesk/action/return_to_work"
    const val PATH_ACTION_RETURN_HOME = "/focusdesk/action/return_home"
    const val PATH_ACTION_STEPS = "/focusdesk/action/steps"

    const val KEY_STATUS = "status"
    const val KEY_PROFILE_NAME = "profile_name"
    const val KEY_CURRENT_CYCLE = "current_cycle"
    const val KEY_MAX_CYCLES = "max_cycles"
    const val KEY_END_TIME_MILLIS = "end_time_millis"
    const val KEY_TOTAL_DURATION_SECONDS = "total_duration_seconds"
    const val KEY_IS_EMERGENCY_PAUSE = "is_emergency_pause"
    const val KEY_EMERGENCY_END_TIME_MILLIS = "emergency_end_time_millis"
    const val KEY_PAUSED_REMAINING_SECONDS = "paused_remaining_seconds"
    const val KEY_OVERTIME_START_MILLIS = "overtime_start_millis"
    const val KEY_STEPS_COUNT = "steps_count"
    const val KEY_STEP_GATE_BYPASSED = "step_gate_bypassed"
    const val KEY_DND_ACTIVE = "dnd_active"
    const val KEY_TODAY_MINUTES = "today_minutes"
    const val KEY_LAST_STATUS_LABEL = "last_status_label"
    const val KEY_COMPLETED_FOCUS_MINUTES = "completed_focus_minutes"
    const val KEY_VIBRATION_MODE = "vibration_mode"
    const val KEY_VIBRATION_PATTERN = "vibration_pattern"
    const val KEY_SERVER_NOW_MILLIS = "server_now_millis"
    const val KEY_UPDATED_AT = "updated_at"
}
