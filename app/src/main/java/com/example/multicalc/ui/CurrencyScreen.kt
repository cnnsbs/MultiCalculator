package com.example.multicalc.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.multicalc.i18n.Lang
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.t
import com.example.multicalc.i18n.tr
import com.example.multicalc.logic.Evaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Currency(val code: String, val ko: String, val en: String, val flag: String) {
    fun name(lang: Lang) = lang.t(ko, en)
}

val CURRENCIES = listOf(
    Currency("KRW", "대한민국 원", "South Korean won", "🇰🇷"),
    Currency("USD", "미국 달러", "US dollar", "🇺🇸"),
    Currency("EUR", "유로", "Euro", "🇪🇺"),
    Currency("JPY", "일본 엔", "Japanese yen", "🇯🇵"),
    Currency("CNY", "중국 위안", "Chinese yuan", "🇨🇳"),
    Currency("GBP", "영국 파운드", "British pound", "🇬🇧"),
    Currency("AUD", "호주 달러", "Australian dollar", "🇦🇺"),
    Currency("CAD", "캐나다 달러", "Canadian dollar", "🇨🇦"),
    Currency("CHF", "스위스 프랑", "Swiss franc", "🇨🇭"),
    Currency("HKD", "홍콩 달러", "Hong Kong dollar", "🇭🇰"),
    Currency("SGD", "싱가포르 달러", "Singapore dollar", "🇸🇬"),
    Currency("TWD", "대만 달러", "New Taiwan dollar", "🇹🇼"),
    Currency("THB", "태국 바트", "Thai baht", "🇹🇭"),
    Currency("VND", "베트남 동", "Vietnamese dong", "🇻🇳"),
    Currency("PHP", "필리핀 페소", "Philippine peso", "🇵🇭"),
    Currency("NZD", "뉴질랜드 달러", "New Zealand dollar", "🇳🇿"),
    Currency("MXN", "멕시코 페소", "Mexican peso", "🇲🇽"),
    Currency("INR", "인도 루피", "Indian rupee", "🇮🇳"),
)

/** 인터넷이 안 될 때만 쓰는 근사치 (1 USD 기준) */
private val FALLBACK_RATES = mapOf(
    "USD" to 1.0, "KRW" to 1400.0, "EUR" to 0.87, "JPY" to 148.0, "CNY" to 7.15, "GBP" to 0.75,
    "AUD" to 1.52, "CAD" to 1.38, "CHF" to 0.80, "HKD" to 7.8, "SGD" to 1.29, "TWD" to 30.0,
    "THB" to 32.5, "VND" to 26000.0, "PHP" to 57.0, "NZD" to 1.7, "MXN" to 18.5, "INR" to 87.0,
)

private const val PREFS = "fx"
private const val API = "https://open.er-api.com/v6/latest/USD"
private const val ATTRIBUTION_URL = "https://www.exchangerate-api.com"
// 제공처는 하루 한 번 갱신하므로, 다음 갱신 시각이 지난 뒤에만 자동으로 다시 받음
// The provider updates once a day, so only refetch automatically after its next update time
private const val FALLBACK_REFRESH_MS = 24 * 60 * 60 * 1000L

private data class RateTable(val rates: Map<String, Double>, val updated: Long, val live: Boolean)

private fun parse(json: String): Map<String, Double> {
    val obj = JSONObject(json).getJSONObject("rates")
    return obj.keys().asSequence().associateWith { obj.getDouble(it) }
}

private fun loadCached(context: Context): RateTable? {
    val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val json = p.getString("json", null) ?: return null
    return runCatching { RateTable(parse(json), p.getLong("updated", 0), true) }.getOrNull()
}

/** 환율 다운로드. 성공하면 캐시에 저장 */
private suspend fun fetchRates(context: Context): RateTable = withContext(Dispatchers.IO) {
    val conn = URL(API).openConnection() as HttpURLConnection
    conn.connectTimeout = 8000
    conn.readTimeout = 8000
    try {
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(body)
        if (root.optString("result") != "success") error("bad response")
        val updated = root.optLong("time_last_update_unix", System.currentTimeMillis() / 1000) * 1000
        val next = root.optLong("time_next_update_unix", 0) * 1000
        val rates = parse(body)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("json", body).putLong("updated", updated)
            .putLong("fetched", System.currentTimeMillis()).putLong("next", next).apply()
        RateTable(rates, updated, true)
    } finally {
        conn.disconnect()
    }
}

@Composable
fun CurrencyScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var table by remember { mutableStateOf(loadCached(context) ?: RateTable(FALLBACK_RATES, 0, false)) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val lang = LocalLang.current
    val uriHandler = LocalUriHandler.current

    var fromCode by rememberSaveable { mutableStateOf("USD") }
    var toCode by rememberSaveable { mutableStateOf("KRW") }
    var amount by rememberSaveable { mutableStateOf("1") }

    fun refresh() {
        loading = true; failed = false
        scope.launch {
            try {
                table = fetchRates(context)
            } catch (e: Exception) {
                failed = true
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val next = p.getLong("next", 0)
        val fetched = p.getLong("fetched", 0)
        val due = if (next > 0) now >= next else now - fetched > FALLBACK_REFRESH_MS
        if (due) refresh()
    }

    val currencies = CURRENCIES.filter { table.rates.containsKey(it.code) }
    val from = currencies.firstOrNull { it.code == fromCode } ?: CURRENCIES[1]
    val to = currencies.firstOrNull { it.code == toCode } ?: CURRENCIES[0]

    fun convert(v: Double, f: String, t: String): Double? {
        val rf = table.rates[f] ?: return null
        val rt = table.rates[t] ?: return null
        return v / rf * rt
    }

    fun money(v: Double, code: String): String {
        val decimals = when (code) { "KRW", "JPY", "VND" -> 0; else -> 2 }
        return Evaluator.formatGrouped(v, decimals)
    }

    val value = amount.toDoubleOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NumberField(amount, { amount = it }, tr("금액", "Amount"), suffix = from.code)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Selector(tr("보내는 통화", "From"), currencies, from, { "${it.flag} ${it.code} ${it.name(lang)}" }, { fromCode = it.code },
                Modifier.weight(1f))
            IconButton(onClick = { val t = fromCode; fromCode = toCode; toCode = t }) { Text("⇄") }
            Selector(tr("받는 통화", "To"), currencies, to, { "${it.flag} ${it.code} ${it.name(lang)}" }, { toCode = it.code },
                Modifier.weight(1f))
        }

        val result = value?.let { convert(it, from.code, to.code) }
        val unit = if (from.code == "JPY" || from.code == "VND") 100.0 else 1.0
        ResultCard(
            title = "${from.flag} ${money(value ?: 0.0, from.code)} ${from.code} =",
            value = result?.let { "${to.flag} ${money(it, to.code)} ${to.code}" } ?: tr("금액을 입력하세요", "Enter an amount"),
            sub = convert(unit, from.code, to.code)?.let {
                "${Evaluator.formatGrouped(unit, 0)} ${from.code} = ${Evaluator.formatGrouped(it, 4)} ${to.code}"
            },
        )

        // 환율 정보 상태 / rate status
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (table.live) {
                        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        Text(tr("기준 시각: ", "Updated: ") + fmt.format(Date(table.updated)),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(tr("하루 한 번 갱신되는 참고용 환율이며, 실제 거래 환율과 다를 수 있습니다.",
                            "Reference rates updated once a day; actual exchange rates may differ."),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        // 환율 제공처가 요구하는 출처 표시 / attribution required by the rate provider
                        Text(
                            "Rates By Exchange Rate API",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable { uriHandler.openUri(ATTRIBUTION_URL) },
                        )
                    } else {
                        Text(tr("앱 내장 근사 환율 사용 중", "Using built-in approximate rates"), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error)
                        Text(tr("인터넷에 연결되면 최신 환율로 자동 갱신됩니다", "Rates update automatically once you are online"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                    if (failed) {
                        Text(tr("환율을 받아오지 못했습니다 (인터넷 연결 확인)", "Couldn't download rates (check your connection)"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                if (loading) CircularProgressIndicator(Modifier.size(28.dp))
                else TextButton(onClick = { refresh() }) { Text(tr("새로고침", "Refresh")) }
            }
        }

        if (value != null) {
            SectionTitle(tr("${money(value, from.code)} ${from.code} 은(는)", "${money(value, from.code)} ${from.code} equals"))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    currencies.filter { it.code != from.code }.forEach { c ->
                        convert(value, from.code, c.code)?.let {
                            InfoRow("${c.flag} ${c.name(lang)}", "${money(it, c.code)} ${c.code}")
                        }
                    }
                }
            }
        }
    }
}
