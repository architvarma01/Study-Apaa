package com.example.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * Lightweight local-only preferences store.
 * Keeps StudyDatabase at v1 (zero schema migration churn) while persisting user targets & custom chips offline.
 */
class SettingsStore(context: Context) {

    companion object {
        const val DEFAULT_DAILY_GOAL_MINUTES = 240 // 4 hours
        const val MIN_DAILY_GOAL_MINUTES = 15
        const val MAX_DAILY_GOAL_MINUTES = 960 // 16 hours
        private const val PREFS_NAME = "studylog_settings_prefs"
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val KEY_EXAM_NAME = "exam_name"
        private const val KEY_EXAM_DATE_ISO = "exam_date_iso"
        private const val KEY_CUSTOM_MISTAKE_CHIPS = "custom_mistake_chips"
        private const val KEY_CUSTOM_FIX_CHIPS = "custom_fix_chips"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _dailyGoalMinutes = MutableStateFlow(
        prefs.getInt(KEY_DAILY_GOAL_MINUTES, DEFAULT_DAILY_GOAL_MINUTES)
            .coerceIn(MIN_DAILY_GOAL_MINUTES, MAX_DAILY_GOAL_MINUTES),
    )
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    private val _examName = MutableStateFlow(prefs.getString(KEY_EXAM_NAME, "") ?: "")
    val examName: StateFlow<String> = _examName.asStateFlow()

    private val _examDateIso = MutableStateFlow(prefs.getString(KEY_EXAM_DATE_ISO, "") ?: "")
    val examDateIso: StateFlow<String> = _examDateIso.asStateFlow()

    private val _customMistakeChips = MutableStateFlow(loadStringList(KEY_CUSTOM_MISTAKE_CHIPS))
    val customMistakeChips: StateFlow<List<String>> = _customMistakeChips.asStateFlow()

    private val _customFixChips = MutableStateFlow(loadStringList(KEY_CUSTOM_FIX_CHIPS))
    val customFixChips: StateFlow<List<String>> = _customFixChips.asStateFlow()

    fun setDailyGoalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(MIN_DAILY_GOAL_MINUTES, MAX_DAILY_GOAL_MINUTES)
        prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, clamped).apply()
        _dailyGoalMinutes.value = clamped
    }

    fun setExamMilestone(name: String, dateIso: String) {
        val cleanName = name.trim()
        val cleanDate = dateIso.trim()
        prefs.edit()
            .putString(KEY_EXAM_NAME, cleanName)
            .putString(KEY_EXAM_DATE_ISO, cleanDate)
            .apply()
        _examName.value = cleanName
        _examDateIso.value = cleanDate
    }

    fun clearExamMilestone() {
        prefs.edit()
            .remove(KEY_EXAM_NAME)
            .remove(KEY_EXAM_DATE_ISO)
            .apply()
        _examName.value = ""
        _examDateIso.value = ""
    }

    fun addCustomMistakeChip(label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val current = _customMistakeChips.value
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        val updated = (current + clean).takeLast(20)
        saveStringList(KEY_CUSTOM_MISTAKE_CHIPS, updated)
        _customMistakeChips.value = updated
    }

    fun removeCustomMistakeChip(label: String) {
        val updated = _customMistakeChips.value.filterNot { it.equals(label, ignoreCase = true) }
        saveStringList(KEY_CUSTOM_MISTAKE_CHIPS, updated)
        _customMistakeChips.value = updated
    }

    fun addCustomFixChip(label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val current = _customFixChips.value
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        val updated = (current + clean).takeLast(20)
        saveStringList(KEY_CUSTOM_FIX_CHIPS, updated)
        _customFixChips.value = updated
    }

    fun removeCustomFixChip(label: String) {
        val updated = _customFixChips.value.filterNot { it.equals(label, ignoreCase = true) }
        saveStringList(KEY_CUSTOM_FIX_CHIPS, updated)
        _customFixChips.value = updated
    }

    fun replaceCustomChips(mistakes: List<String>?, fixes: List<String>?) {
        if (mistakes != null) {
            val clean = mistakes.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(20)
            saveStringList(KEY_CUSTOM_MISTAKE_CHIPS, clean)
            _customMistakeChips.value = clean
        }
        if (fixes != null) {
            val clean = fixes.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(20)
            saveStringList(KEY_CUSTOM_FIX_CHIPS, clean)
            _customFixChips.value = clean
        }
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i, "").trim().takeIf { it.isNotEmpty() }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveStringList(key: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }
}
