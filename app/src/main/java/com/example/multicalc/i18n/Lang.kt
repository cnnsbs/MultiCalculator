package com.example.multicalc.i18n

import java.util.Locale

/** 화면에 표시할 언어 / Display language */
enum class Lang { KO, EN }

/** 설정 화면의 선택지 / Choice stored in settings */
enum class LangSetting { SYSTEM, KO, EN;

    fun resolve(): Lang = when (this) {
        KO -> Lang.KO
        EN -> Lang.EN
        SYSTEM -> if (Locale.getDefault().language == "ko") Lang.KO else Lang.EN
    }
}

/** 한국어/영어 중 현재 언어에 맞는 문자열 / Pick the string for a language */
fun Lang.t(ko: String, en: String): String = if (this == Lang.EN) en else ko
