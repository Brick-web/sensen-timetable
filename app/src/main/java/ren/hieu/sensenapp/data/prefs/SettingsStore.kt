package ren.hieu.sensenapp.data.prefs

import android.content.Context
import ren.hieu.sensenapp.domain.Countdown
import ren.hieu.sensenapp.domain.Appearance

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("sensen_settings", Context.MODE_PRIVATE)

    var appearance: Appearance
        get() = Appearance.fromIds(
            prefs.getString(KEY_PRESET, null),
            prefs.getString(KEY_CARD_STYLE, null),
            prefs.getString(KEY_THEME_MODE, null),
        ).restoreOptions(prefs.getString("image", null), prefs.getString("display", null))
        set(value) = prefs.edit()
            .putString("image", value.image)
            .putString("display", value.displayOptions())
            .putString(KEY_PRESET, value.preset.id)
            .putString(KEY_CARD_STYLE, value.cardStyle.id)
            .putString(KEY_THEME_MODE, value.mode.id)
            .apply()

    var countdowns: List<Countdown>
        get() = prefs.getStringSet("countdowns", null).orEmpty().mapNotNull(Countdown::decode)
            .sortedWith(compareBy({ it.date }, { it.name }))
        set(value) = prefs.edit().putStringSet("countdowns", value.map { it.encode() }.toSet()).apply()

    var courseStatus: Boolean
        get() = prefs.getBoolean("course_status", false)
        set(value) = prefs.edit().putBoolean("course_status", value).apply()

    var quietClasses: Boolean
        get() = prefs.getBoolean("quiet_classes", false)
        set(value) = prefs.edit().putBoolean("quiet_classes", value).apply()

    var classReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_CLASS_REMINDER, false)
        set(value) = prefs.edit().putBoolean(KEY_CLASS_REMINDER, value).apply()

    var classReminderMinutesBefore: Int
        get() = prefs.getInt(KEY_REMINDER_MINUTES, 15).coerceIn(5, 60)
        set(value) = prefs.edit().putInt(KEY_REMINDER_MINUTES, value.coerceIn(5, 60)).apply()

    var holidayAdjustmentsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HOLIDAY_ADJUSTMENTS, true)
        set(value) = prefs.edit().putBoolean(KEY_HOLIDAY_ADJUSTMENTS, value).apply()

    companion object {
        private const val KEY_PRESET = "appearance_preset"
        private const val KEY_THEME_MODE = "appearance_mode"
        private const val KEY_CARD_STYLE = "course_card_style"
        private const val KEY_CLASS_REMINDER = "class_reminder_enabled"
        private const val KEY_REMINDER_MINUTES = "class_reminder_minutes"
        private const val KEY_HOLIDAY_ADJUSTMENTS = "holiday_adjustments_enabled"
    }
}
