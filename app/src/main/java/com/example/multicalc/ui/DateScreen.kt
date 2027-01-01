package com.example.multicalc.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.multicalc.i18n.Lang
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.tr
import com.example.multicalc.logic.DateCalc
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private fun plural(n: Long, word: String) = "%,d %s%s".format(n, word, if (n == 1L) "" else "s")

/** 영어 서수: 1st, 2nd, 3rd, 11th ... / English ordinal */
private fun ordinal(n: Long): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1L -> "st"; 2L -> "nd"; 3L -> "rd"; else -> "th" }
    return "%,d%s".format(n, suffix)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateCalculatorScreen() {
    val today = LocalDate.now()
    val lang = LocalLang.current
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val modes = listOf("D-day", tr("며칠째", "Day count"), tr("날짜 간격", "Between"))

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
        Text(
            tr("오늘: ", "Today: ") + DateCalc.format(today, lang),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
        )

        when (mode) {
            0 -> DDaySection(today, lang)
            1 -> NthDaySection(today, lang)
            else -> IntervalSection(today, lang)
        }
    }
}

@Composable
private fun DDaySection(today: LocalDate, lang: Lang) {
    var target by rememberSaveable { mutableStateOf(today.plusDays(100)) }
    val en = lang == Lang.EN
    DateField(tr("목표 날짜", "Target date"), target, { target = it })
    val days = ChronoUnit.DAYS.between(today, target)
    ResultCard(
        title = when {
            days > 0 -> tr("목표일까지", "Until the target date")
            days == 0L -> tr("바로 오늘!", "It's today!")
            else -> tr("목표일로부터", "Since the target date")
        },
        value = DateCalc.dDayLabel(today, target),
        sub = when {
            days > 0 -> if (en) "${plural(days, "day")} to go (about ${DateCalc.periodText(today, target, lang)})"
            else "${days}일 남았습니다 (약 ${DateCalc.periodText(today, target, lang)})"
            days == 0L -> tr("오늘이 목표일입니다", "Today is the target date")
            else -> if (en) "${plural(-days, "day")} ago (about ${DateCalc.periodText(target, today, lang)})"
            else "${-days}일 지났습니다 (약 ${DateCalc.periodText(target, today, lang)})"
        },
    )
    SectionTitle(tr("빠른 설정", "Quick picks"))
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(100L, 365L, 1000L).forEach { n ->
            AssistChip(
                onClick = { target = today.plusDays(n) },
                label = { Text(if (en) "In $n days" else "${n}일 후") },
            )
        }
        AssistChip(
            onClick = { target = LocalDate.of(today.year, 12, 31) },
            label = { Text(tr("올해 말", "End of year")) },
        )
    }
}

@Composable
private fun NthDaySection(today: LocalDate, lang: Lang) {
    var start by rememberSaveable { mutableStateOf(today.minusDays(99)) }
    var nInput by rememberSaveable { mutableStateOf("100") }
    val en = lang == Lang.EN

    DateField(tr("시작일 (1일째)", "Start date (day 1)"), start, { start = it })
    val nth = DateCalc.nthDay(start, today)
    ResultCard(
        title = tr("오늘은", "Today is"),
        value = when {
            nth >= 1 -> if (en) "Day ${"%,d".format(nth)}" else "${"%,d".format(nth)}일째"
            else -> if (en) "${plural(1 - nth, "day")} before start" else "시작 ${1 - nth}일 전"
        },
        sub = tr("시작일을 1일째로 계산", "Counting the start date as day 1"),
    )

    SectionTitle(tr("N일째 되는 날", "Date of day N"))
    NumberField(nInput, { nInput = it }, tr("며칠째?", "Day number"),
        suffix = tr("일째", "th day"), allowDecimal = false)
    nInput.toLongOrNull()?.takeIf { it in 1..100_000 }?.let { n ->
        val d = DateCalc.dateOfNthDay(start, n)
        ResultCard(
            if (en) "The ${ordinal(n)} day" else "${"%,d".format(n)}일째 되는 날",
            DateCalc.format(d, lang),
            sub = DateCalc.dDayLabel(today, d),
        )
    }

    SectionTitle(tr("기념일", "Milestones"))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            listOf(100L, 200L, 300L, 500L, 1000L, 2000L, 3000L).forEach { n ->
                val d = DateCalc.dateOfNthDay(start, n)
                InfoRow(if (en) "Day $n" else "${n}일", "${DateCalc.format(d, lang)}  ${DateCalc.dDayLabel(today, d)}")
            }
            (1..10).forEach { y ->
                val d = start.plusYears(y.toLong())
                InfoRow(
                    if (en) "${ordinal(y.toLong())} anniversary" else "${y}주년",
                    "${DateCalc.format(d, lang)}  ${DateCalc.dDayLabel(today, d)}",
                )
            }
        }
    }
}

@Composable
private fun IntervalSection(today: LocalDate, lang: Lang) {
    var a by rememberSaveable { mutableStateOf(today) }
    var b by rememberSaveable { mutableStateOf(today.plusMonths(1)) }
    val en = lang == Lang.EN
    DateField(tr("시작 날짜", "Start date"), a, { a = it })
    DateField(tr("끝 날짜", "End date"), b, { b = it })
    val days = kotlin.math.abs(ChronoUnit.DAYS.between(a, b))
    val weeks = "%.1f".format(days / 7.0)
    ResultCard(
        title = tr("두 날짜 사이", "Between the two dates"),
        value = if (en) plural(days, "day") else "${"%,d".format(days)}일",
        sub = if (en) "${DateCalc.periodText(a, b, lang)} · about $weeks weeks · ${plural(days + 1, "day")} counting both ends"
        else "${DateCalc.periodText(a, b, lang)} · 약 ${weeks}주 · 양 끝 포함 ${"%,d".format(days + 1)}일",
    )
}
