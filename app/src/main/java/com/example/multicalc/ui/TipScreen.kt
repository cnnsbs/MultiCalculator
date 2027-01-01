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
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.t
import com.example.multicalc.i18n.tr
import com.example.multicalc.logic.Evaluator
import kotlin.math.ceil

private val TIP_RATES = listOf(15, 18, 20, 22)

@Composable
fun TipCalculatorScreen() {
    var bill by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableIntStateOf(18) }
    var people by rememberSaveable { mutableIntStateOf(1) }
    var roundUp by rememberSaveable { mutableStateOf(false) }

    val lang = LocalLang.current
    val amount = bill.toDoubleOrNull() ?: 0.0
    fun money(v: Double) = Evaluator.formatGrouped(v, 2)

    val tip = amount * rate / 100.0
    val rawTotal = amount + tip
    val total = if (roundUp) ceil(rawTotal) else rawTotal
    val perPerson = total / people

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NumberField(bill, { bill = it }, tr("계산서 금액", "Bill amount"), suffix = "$")

        SectionTitle(tr("팁 비율", "Tip rate"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TIP_RATES.forEach { r ->
                val selected = r == rate
                val colors = if (selected) ButtonDefaults.buttonColors()
                else ButtonDefaults.filledTonalButtonColors()
                Button(onClick = { rate = r }, colors = colors, modifier = Modifier.weight(1f).height(56.dp),
                    contentPadding = PaddingValues(0.dp)) {
                    Text("$r%", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        SectionTitle(tr("인원 (나눠 내기)", "Split between"))
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = { if (people > 1) people-- }) { Text("−") }
            Text(lang.t("${people}명", if (people == 1) "1 person" else "$people people"), style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp))
            FilledTonalButton(onClick = { if (people < 50) people++ }) { Text("+") }
            Spacer(Modifier.weight(1f))
            Text(tr("합계 올림", "Round up"))
            Switch(checked = roundUp, onCheckedChange = { roundUp = it }, modifier = Modifier.padding(start = 8.dp))
        }

        ResultCard(
            title = if (people > 1) tr("1인당 금액", "Per person") else tr("총 결제 금액", "Total"),
            value = "$${money(if (people > 1) perPerson else total)}",
            sub = lang.t("팁", "Tip") + " $${money(tip)} ($rate%) · " + lang.t("합계", "Total") + " $${money(total)}" +
                if (people > 1) " · " + lang.t("1인당 팁", "Tip per person") + " $${money(tip / people)}" else "",
        )

        SectionTitle(tr("비율별 비교", "Compare rates"))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    listOf(tr("팁", "Rate"), tr("팁 금액", "Tip"), tr("합계", "Total"), tr("1인당", "Each")).forEach {
                        Text(it, Modifier.weight(1f), fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
                HorizontalDivider()
                TIP_RATES.forEach { r ->
                    val t = amount * r / 100.0
                    val tot = (amount + t).let { if (roundUp) ceil(it) else it }
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        val w = if (r == rate) FontWeight.Bold else FontWeight.Normal
                        Text("$r%", Modifier.weight(1f), fontWeight = w)
                        Text("$${money(t)}", Modifier.weight(1f), fontWeight = w)
                        Text("$${money(tot)}", Modifier.weight(1f), fontWeight = w)
                        Text("$${money(tot / people)}", Modifier.weight(1f), fontWeight = w)
                    }
                }
            }
        }
        Text(
            tr("미국 식당에서는 보통 15~22% 팁을 줍니다. 세전 금액 기준이 일반적이지만 세후 금액으로 계산하기도 합니다.",
                "At US restaurants a 15–22% tip is typical. It is usually based on the pre-tax amount, though some tip on the total."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}
