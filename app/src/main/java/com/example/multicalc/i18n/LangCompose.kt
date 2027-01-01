package com.example.multicalc.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalLang = staticCompositionLocalOf { Lang.KO }

/** Compose 안에서 쓰는 번역 함수 / Translation helper for composables */
@Composable
@ReadOnlyComposable
fun tr(ko: String, en: String): String = LocalLang.current.t(ko, en)

object LangPrefs {
    private const val PREFS = "settings"
    private const val KEY = "language"

    fun load(context: Context): LangSetting {
        val v = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return LangSetting.entries.firstOrNull { it.name == v } ?: LangSetting.SYSTEM
    }

    fun save(context: Context, setting: LangSetting) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, setting.name).apply()
    }
}
