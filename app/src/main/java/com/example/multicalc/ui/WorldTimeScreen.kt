package com.example.multicalc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.multicalc.i18n.Lang
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.t
import com.example.multicalc.i18n.tr
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class City(val ko: String, val en: String, val zone: String) {
    fun name(lang: Lang) = lang.t(ko, en)

    /** 꼭 포함하기로 한 도시(서울·내슈빌)는 굵게 표시 / Always-included cities are shown in bold */
    val pinned get() = en == "Seoul" || en == "Nashville"
}

val CITIES = listOf(
    City("서울", "Seoul", "Asia/Seoul"),
    City("내슈빌", "Nashville", "America/Chicago"),
    City("뉴욕", "New York", "America/New_York"),
    City("로스앤젤레스", "Los Angeles", "America/Los_Angeles"),
    City("시카고", "Chicago", "America/Chicago"),
    City("호놀룰루", "Honolulu", "Pacific/Honolulu"),
    City("밴쿠버", "Vancouver", "America/Vancouver"),
    City("런던", "London", "Europe/London"),
    City("파리", "Paris", "Europe/Paris"),
    City("베를린", "Berlin", "Europe/Berlin"),
    City("두바이", "Dubai", "Asia/Dubai"),
    City("방콕", "Bangkok", "Asia/Bangkok"),
    City("하노이", "Hanoi", "Asia/Ho_Chi_Minh"),
    City("싱가포르", "Singapore", "Asia/Singapore"),
    City("베이징", "Beijing", "Asia/Shanghai"),
    City("도쿄", "Tokyo", "Asia/Tokyo"),
    City("시드니", "Sydney", "Australia/Sydney"),
    City("오클랜드", "Auckland", "Pacific/Auckland"),
)

private fun timeFmt(lang: Lang, seconds: Boolean = false): DateTimeFormatter = when {
    lang == Lang.EN -> DateTimeFormatter.ofPattern(if (seconds) "h:mm:ss a" else "h:mm a", Locale.ENGLISH)
    else -> DateTimeFormatter.ofPattern(if (seconds) "a h:mm:ss" else "a h:mm", Locale.KOREAN)
}

private fun dateFmt(lang: Lang): DateTimeFormatter =
    if (lang == Lang.EN) DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
    else DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)

private fun offsetText(seconds: Int, lang: Lang): String {
    val sign = if (seconds >= 0) "+" else "−"
    val abs = kotlin.math.abs(seconds)
    val h = abs / 3600
    val m = (abs % 3600) / 60
    return if (lang == Lang.EN) {
        if (m == 0) "$sign${h}h" else "$sign${h}h ${m}m"
    } else {
        if (m == 0) "$sign${h}시간" else "$sign${h}시간 ${m}분"
    }
}

private fun utcText(seconds: Int): String {
    val sign = if (seconds >= 0) "+" else "−"
    val abs = kotlin.math.abs(seconds)
    val m = (abs % 3600) / 60
    return "UTC$sign${abs / 3600}" + if (m != 0) ":%02d".format(m) else ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldTimeScreen() {
    var baseIdx by rememberSaveable { mutableIntStateOf(0) }
    var useNow by rememberSaveable { mutableStateOf(true) }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var minuteOfDay by rememberSaveable { mutableIntStateOf(9 * 60) }
    var showTimePicker by remember { mutableStateOf(false) }

    // 현재 시각 모드에서는 1초마다 갱신
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(useNow) {
        while (useNow) {
            now = ZonedDateTime.now()
            delay(1000)
        }
    }

    val lang = LocalLang.current
    val base = CITIES[baseIdx]
    val baseZone = ZoneId.of(base.zone)
    val instant = if (useNow) now.toInstant()
    else ZonedDateTime.of(date, LocalTime.of(minuteOfDay / 60, minuteOfDay % 60), baseZone).toInstant()
    val baseTime = instant.atZone(baseZone)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Selector(tr("기준 도시", "Base city"), CITIES, base, { it.name(lang) }, { baseIdx = CITIES.indexOf(it) })

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("현재 시각", "Current time"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = useNow, onCheckedChange = {
                if (!it) {
                    // 지정 모드로 바꿀 때 현재 기준 도시 시각에서 시작
                    val t = ZonedDateTime.now(baseZone)
                    date = t.toLocalDate()
                    minuteOfDay = t.hour * 60 + t.minute
                }
                useNow = it
            })
        }

        if (!useNow) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField(lang.t("${base.name(lang)} 날짜", "Date in ${base.name(lang)}"), date, { date = it }, Modifier.weight(1.4f))
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("시각", "Time"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Text(LocalTime.of(minuteOfDay / 60, minuteOfDay % 60).format(timeFmt(lang)),
                            style = MaterialTheme.typography.bodyLarge)
                    }
                    Text("🕘")
                }
            }
        }

        ResultCard(
            title = lang.t("${base.name(lang)} 기준", "Time in ${base.name(lang)}"),
            value = baseTime.format(timeFmt(lang, seconds = useNow)),
            sub = baseTime.format(dateFmt(lang)) + " · " + utcText(baseTime.offset.totalSeconds),
        )

        SectionTitle(tr("세계 시간", "World clock"))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                CITIES.filter { it != base }.forEachIndexed { i, city ->
                    if (i > 0) HorizontalDivider()
                    val t = instant.atZone(ZoneId.of(city.zone))
                    val diff = t.offset.totalSeconds - baseTime.offset.totalSeconds
                    val dayDiff = Duration.between(baseTime.toLocalDate().atStartOfDay(), t.toLocalDate().atStartOfDay()).toDays()
                    val isNight = t.hour < 6 || t.hour >= 19
                    val highlight = city.pinned
                    val dst = ZoneId.of(city.zone).rules.isDaylightSavings(instant)
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isNight) "🌙" else "☀️", Modifier.padding(end = 10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(city.name(lang), fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
                                style = MaterialTheme.typography.bodyLarge)
                            Text(
                                (if (diff == 0) lang.t("시차 없음", "Same time") else offsetText(diff, lang)) +
                                    when (dayDiff) {
                                        1L -> lang.t(" · 다음 날", " · next day")
                                        -1L -> lang.t(" · 전날", " · previous day")
                                        else -> ""
                                    } +
                                    if (dst) lang.t(" · 서머타임", " · DST") else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(t.format(timeFmt(lang)), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                            Text(t.format(dateFmt(lang)), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    minuteOfDay = state.hour * 60 + state.minute
                    showTimePicker = false
                }) { Text(tr("확인", "OK")) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(tr("취소", "Cancel")) } },
            text = { TimePicker(state = state) },
        )
    }
}
