package com.example.labexam03_wellnesstracker

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Small SharedPreferences wrapper used across the app.
 * - Typed get/put for lists via Gson.
 * - Keys are collected here for consistency.
 */
class Prefs(ctx: Context) {

    @PublishedApi internal val sp = ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)
    @PublishedApi internal val gson = Gson()

    fun putBoolean(key: String, value: Boolean) =
        sp.edit().putBoolean(key, value).apply()

    fun getBoolean(key: String, def: Boolean = false): Boolean =
        sp.getBoolean(key, def)

    fun putString(key: String, value: String) =
        sp.edit().putString(key, value).apply()

    fun getString(key: String, def: String = ""): String =
        sp.getString(key, def) ?: def

    // *** ADDED: int helpers used for theme mode, etc.
    fun putInt(key: String, value: Int) =
        sp.edit().putInt(key, value).apply()

    fun getInt(key: String, def: Int = 0): Int =
        sp.getInt(key, def)

    fun <T> putList(key: String, list: List<T>) {
        sp.edit().putString(key, gson.toJson(list)).apply()
    }

    inline fun <reified T> getList(key: String): MutableList<T> {
        val json = sp.getString(key, "[]") ?: "[]"
        val type = object : TypeToken<MutableList<T>>() {}.type
        return gson.fromJson<MutableList<T>>(json, type) ?: mutableListOf()
    }

    companion object {
        // Flags
        const val KEY_ONBOARDED = "onboarding_done"

        // Habits
        const val KEY_HABITS = "habits"                       // List<Habit>

        // (legacy) Only if you used this elsewhere: completed_today_yyyy-MM-dd
        const val KEY_COMPLETED_TODAY = "completed_today_"

        // New prefix we use now: completed_yyyyMMdd
        const val KEY_COMPLETED_PREFIX = "completed_"

        // Mood
        const val KEY_MOODS = "moods"

        // Hydration
        const val KEY_HYDRATION_ENABLED = "hydration_enabled"
        const val KEY_HYDRATION_NEXT_AT = "hydration_next_at"

        const val KEY_HYDRATION_INTERVAL_MIN = "hydration_interval_min"

        // Theme
        const val KEY_THEME_MODE = "theme_mode" // 0=system, 1=light, 2=dark
    }
}
