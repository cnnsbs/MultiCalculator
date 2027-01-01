package com.example.multicalc.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.tr
import com.example.multicalc.logic.Evaluator
import com.example.multicalc.logic.UnitCategory
import com.example.multicalc.logic.UnitConverter

private val DEFAULT_PAIRS = mapOf(
    UnitCategory.TEMPERATURE to (0 to 1), // °C → °F
    UnitCategory.LENGTH to (3 to 7),      // km → mi
    UnitCategory.WEIGHT to (2 to 5),      // kg → lb
    UnitCategory.AREA to (1 to 3),        // m² → 평
    UnitCategory.VOLUME to (1 to 10),     // L → gal
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterScreen() {
    var category by rememberSaveable { mutableStateOf(UnitCategory.TEMPERATURE) }
    var fromIdx by rememberSaveable { mutableIntStateOf(0) }
    var toIdx by rememberSaveable { mutableIntStateOf(1) }
    var input by rememberSaveable { mutableStateOf("1") }

    val lang = LocalLang.current
    val units = category.units
    val from = units[fromIdx.coerceIn(units.indices)]
    val to = units[toIdx.coerceIn(units.indices)]
    val value = input.toDoubleOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UnitCategory.entries.forEach { c ->
                FilterChip(
                    selected = c == category,
                    onClick = {
                        category = c
                        val (f, t) = DEFAULT_PAIRS.getValue(c)
                        fromIdx = f; toIdx = t
                    },
                    label = { Text(c.label(lang)) },
                )
            }
        }

        NumberField(input, { input = it }, tr("값 입력", "Value"), suffix = from.sym(lang))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Selector(tr("변환할 단위", "From"), units, from, { "${it.name(lang)} (${it.sym(lang)})" }, { fromIdx = units.indexOf(it) },
                Modifier.weight(1f))
            IconButton(onClick = { val t = fromIdx; fromIdx = toIdx; toIdx = t }) { Text("⇄") }
            Selector(tr("결과 단위", "To"), units, to, { "${it.name(lang)} (${it.sym(lang)})" }, { toIdx = units.indexOf(it) },
                Modifier.weight(1f))
        }

        val result = value?.let { UnitConverter.convert(it, category, from, to) }
        ResultCard(
            title = "${input.ifEmpty { "0" }} ${from.sym(lang)} =",
            value = result?.let { "${Evaluator.format(it, 10)} ${to.sym(lang)}" } ?: tr("숫자를 입력하세요", "Enter a number"),
        )

        if (value != null) {
            SectionTitle(tr("모든 ${category.label(lang)} 단위", "All ${category.label(lang).lowercase()} units"))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    units.filter { it != from }.forEach { u ->
                        InfoRow(u.name(lang), "${Evaluator.format(UnitConverter.convert(value, category, from, u), 10)} ${u.sym(lang)}")
                    }
                }
            }
        }
    }
}
