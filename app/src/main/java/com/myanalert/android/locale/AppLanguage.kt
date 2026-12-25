package com.myanalert.android.locale

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.myanalert.android.core.designsystem.theme.MyanAlertThemeMode

enum class AppLanguage(val languageTag: String) {
    MYANMAR("my"),
    ENGLISH("en"),
    ;

    fun toggled(): AppLanguage = when (this) {
        MYANMAR -> ENGLISH
        ENGLISH -> MYANMAR
    }

    companion object {
        val DEFAULT: AppLanguage = MYANMAR

        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase().orEmpty()
            return when {
                normalized.startsWith("en") -> ENGLISH
                normalized.startsWith("my") -> MYANMAR
                else -> DEFAULT
            }
        }
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage {
        val stored = prefs.getString(KEY_LANGUAGE, null)
        return AppLanguage.fromTag(stored)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.languageTag).apply()
        applyLocale(language)
    }

    fun ensureDefaultLocaleApplied() {
        val target = getLanguage()
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (currentTags.isBlank()) {
            applyLocale(target)
        }
    }

    fun getThemeMode(): MyanAlertThemeMode {
        val stored = prefs.getString(KEY_THEME_MODE, null)
        return MyanAlertThemeMode.entries.firstOrNull { it.name == stored } ?: MyanAlertThemeMode.SYSTEM
    }

    fun setThemeMode(mode: MyanAlertThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "myanalert_m1_prefs"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME_MODE = "theme_mode"

        fun applyLocale(language: AppLanguage) {
            val locales = LocaleListCompat.forLanguageTags(language.languageTag)
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
