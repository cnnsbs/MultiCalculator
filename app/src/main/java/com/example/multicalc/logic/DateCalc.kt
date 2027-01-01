package com.example.multicalc.logic

import java.time.LocalDate
import com.example.multicalc.i18n.Lang
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateCalc {
    /** D-day 표기: 목표일이 미래면 D-n, 당일 D-Day, 지났으면 D+n */
    fun dDayLabel(today: LocalDate, target: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(today, target)
        return when {
            diff > 0 -> "D-$diff"
            diff == 0L -> "D-Day"
            else -> "D+${-diff}"
        }
    }

    /** 시작일을 1일째로 셀 때 기준일이 며칠째인지 (시작일 이전이면 0 이하) */
    fun nthDay(start: LocalDate, date: LocalDate): Long = ChronoUnit.DAYS.between(start, date) + 1

    /** 시작일을 1일째로 셀 때 n일째 되는 날 */
    fun dateOfNthDay(start: LocalDate, n: Long): LocalDate = start.plusDays(n - 1)

    /** 두 날짜 사이의 기간 ("1년 2개월 3일" / "1 yr 2 mo 3 days") */
    fun periodText(a: LocalDate, b: LocalDate, lang: Lang = Lang.KO): String {
        val (from, to) = if (a <= b) a to b else b to a
        val p = java.time.Period.between(from, to)
        val en = lang == Lang.EN
        val parts = buildList {
            if (p.years > 0) add(if (en) "${p.years} yr" else "${p.years}년")
            if (p.months > 0) add(if (en) "${p.months} mo" else "${p.months}개월")
            if (p.days > 0 || isEmpty()) add(if (en) "${p.days} day${if (p.days == 1) "" else "s"}" else "${p.days}일")
        }
        return parts.joinToString(" ")
    }

    /** 날짜 표시: "2026년 10월 12일 (월)" / "Mon, Oct 12, 2026" */
    fun format(d: LocalDate, lang: Lang = Lang.KO): String = if (lang == Lang.EN) {
        val dow = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        val mon = d.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        "$dow, $mon ${d.dayOfMonth}, ${d.year}"
    } else {
        val dow = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)
        "${d.year}년 ${d.monthValue}월 ${d.dayOfMonth}일 ($dow)"
    }
}
