package com.example.multicalc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.multicalc.i18n.Lang
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.t
import com.example.multicalc.i18n.tr
import com.example.multicalc.logic.DateCalc
import com.example.multicalc.logic.LunarCalendar
import com.example.multicalc.logic.LunarDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LunarCalculatorScreen() {
    val today = LocalDate.now()
    val lang = LocalLang.current
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val modes = listOf(tr("양력 → 음력", "Solar → Lunar"), tr("음력 → 양력", "Lunar → Solar"))

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { i, label ->
                SegmentedButton(
                    selected = mode == i,
                    onClick = { mode = i },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                ) { Text(label) }
            }
        }
        if (mode == 0) SolarToLunar(today, lang) else LunarToSolar(today, lang)

        HolidaySection(today.year, lang)

        Text(
            tr("한국천문연구원 기준 음력 · 지원 범위 ", "Korean lunar calendar (KASI data) · supported range ") +
                "${LunarCalendar.minSolar} ~ ${LunarCalendar.maxSolar}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun SolarToLunar(today: LocalDate, lang: Lang) {
    var date by rememberSaveable { mutableStateOf(today) }
    DateField(tr("양력 날짜", "Solar (Gregorian) date"), date, { date = it })
    val lunar = LunarCalendar.solarToLunar(date)
    if (lunar == null) {
        ResultCard(tr("음력", "Lunar date"), tr("지원 범위 밖의 날짜입니다", "Date is outside the supported range"))
    } else {
        ResultCard(
            title = tr("음력", "Lunar date"),
            value = if (lang == Lang.EN) "${if (lunar.isLeap) "Leap " else ""}${lunar.month}/${lunar.day}/${lunar.year}"
            else "${lunar.year}년 ${if (lunar.isLeap) "윤" else ""}${lunar.month}월 ${lunar.day}일",
            sub = LunarCalendar.ganji(lunar.year, lang) + if (lunar.isLeap) tr(" · 윤달", " · leap month") else "",
        )
    }
}

@Composable
private fun LunarToSolar(today: LocalDate, lang: Lang) {
    val todayLunar = LunarCalendar.solarToLunar(today)
    var y by rememberSaveable { mutableStateOf((todayLunar?.year ?: today.year).toString()) }
    var m by rememberSaveable { mutableStateOf((todayLunar?.month ?: 1).toString()) }
    var d by rememberSaveable { mutableStateOf((todayLunar?.day ?: 1).toString()) }
    var leap by rememberSaveable { mutableStateOf(false) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(y, { y = it.take(4) }, tr("음력 년", "Lunar year"), Modifier.weight(1.3f), allowDecimal = false)
        NumberField(m, { m = it.take(2) }, tr("월", "Month"), Modifier.weight(1f), allowDecimal = false)
        NumberField(d, { d = it.take(2) }, tr("일", "Day"), Modifier.weight(1f), allowDecimal = false)
    }

    val year = y.toIntOrNull()
    val month = m.toIntOrNull()
    val day = d.toIntOrNull()
    val leapMonth = year?.takeIf { it in LunarCalendar.yearRange }?.let { LunarCalendar.leapMonth(it) } ?: 0
    val leapAvailable = month != null && leapMonth == month
    val isLeap = leap && leapAvailable

    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = isLeap, onCheckedChange = { leap = it }, enabled = leapAvailable)
        Text(
            if (leapMonth > 0) lang.t("윤달 (${year}년은 윤${leapMonth}월이 있음)", "Leap month ($year has leap month $leapMonth)")
            else tr("윤달 (이 해에는 윤달 없음)", "Leap month (none this year)"),
            color = if (leapAvailable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
        )
    }

    val solar = if (year != null && month != null && day != null)
        LunarCalendar.lunarToSolar(LunarDate(year, month, day, isLeap)) else null

    if (solar == null) {
        val maxDay = if (year != null && month != null) LunarCalendar.monthLength(year, month, isLeap) else 0
        ResultCard(
            tr("양력", "Solar date"),
            tr("올바른 음력 날짜가 아닙니다", "Not a valid lunar date"),
            sub = if (maxDay > 0) lang.t("이 달은 ${maxDay}일까지 있습니다", "This month has $maxDay days")
            else lang.t("연도 ${LunarCalendar.yearRange.first}~${LunarCalendar.yearRange.last}, 월 1~12",
                "Year ${LunarCalendar.yearRange.first}–${LunarCalendar.yearRange.last}, month 1–12"),
        )
    } else {
        ResultCard(tr("양력", "Solar date"), DateCalc.format(solar, lang), sub = DateCalc.dDayLabel(today, solar))
    }

    // 음력 생일·제사 등 매년 날짜 찾기
    if (month != null && day != null && month in 1..12 && day in 1..30) {
        SectionTitle(lang.t("매년 음력 ${month}월 ${day}일 (양력)", "Lunar $month/$day in coming years (solar dates)"))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val startYear = todayLunar?.year ?: today.year
                for (yy in startYear until startYear + 10) {
                    if (yy !in LunarCalendar.yearRange) break
                    // 해당 해에 30일이 없으면 29일로 (관례)
                    val len = LunarCalendar.monthLength(yy, month, false)
                    val dd = minOf(day, len)
                    val s = LunarCalendar.lunarToSolar(LunarDate(yy, month, dd, false)) ?: continue
                    val note = if (dd != day) lang.t(" (29일)", " (29th)") else ""
                    InfoRow(lang.t("${yy}년", "$yy") + note, "${DateCalc.format(s, lang)}  ${DateCalc.dDayLabel(today, s)}")
                }
            }
        }
    }
}

@Composable
private fun HolidaySection(solarYear: Int, lang: Lang) {
    val holidays = listOf(
        Triple(lang.t("설날", "Seollal (Lunar New Year)"), 1, 1),
        Triple(lang.t("정월대보름", "Daeboreum (first full moon)"), 1, 15),
        Triple(lang.t("부처님오신날", "Buddha's Birthday"), 4, 8),
        Triple(lang.t("단오", "Dano"), 5, 5),
        Triple(lang.t("추석", "Chuseok"), 8, 15),
    )
    if (solarYear !in LunarCalendar.yearRange) return
    SectionTitle(lang.t("${solarYear}년 음력 명절", "Lunar holidays in $solarYear"))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            holidays.forEach { (name, m, d) ->
                LunarCalendar.lunarToSolar(LunarDate(solarYear, m, d, false))?.let {
                    InfoRow(lang.t("$name (음 $m.$d)", "$name (L $m/$d)"), DateCalc.format(it, lang))
                }
            }
        }
    }
}
