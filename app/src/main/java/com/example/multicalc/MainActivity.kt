package com.example.multicalc

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.example.multicalc.i18n.LangPrefs
import com.example.multicalc.i18n.LangSetting
import com.example.multicalc.i18n.LocalLang
import com.example.multicalc.i18n.tr
import com.example.multicalc.ui.*

private data class TabItem(val ko: String, val en: String, val content: @Composable () -> Unit)

private val TABS = listOf(
    TabItem("기본", "Basic") { BasicCalculatorScreen() },
    TabItem("단위", "Units") { UnitConverterScreen() },
    TabItem("환율", "Currency") { CurrencyScreen() },
    TabItem("공학용", "Scientific") { ScientificCalculatorScreen() },
    TabItem("날짜", "Date") { DateCalculatorScreen() },
    TabItem("음력", "Lunar") { LunarCalculatorScreen() },
    TabItem("팁", "Tip") { TipCalculatorScreen() },
    TabItem("세계시간", "World clock") { WorldTimeScreen() },
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            var langSetting by remember { mutableStateOf(LangPrefs.load(context)) }
            CompositionLocalProvider(LocalLang provides langSetting.resolve()) {
                AppTheme {
                    App(langSetting) {
                        langSetting = it
                        LangPrefs.save(context, it)
                    }
                }
            }
        }
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = Color(0xFF9CC2FF), secondaryContainer = Color(0xFF3A4A60))
        else -> lightColorScheme(
            primary = Color(0xFF1F3A5F),
            primaryContainer = Color(0xFFD6E3FF),
            secondaryContainer = Color(0xFFFFE0B2),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
private fun App(langSetting: LangSetting, onLangChange: (LangSetting) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    // 탭을 옮겨 다녀도 각 탭의 입력값이 유지되도록 저장
    val stateHolder = rememberSaveableStateHolder()

    Scaffold(
        topBar = {
            Surface(shadowElevation = 2.dp) {
                Row(Modifier.statusBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                    ScrollableTabRow(
                        selectedTabIndex = selected,
                        edgePadding = 8.dp,
                        modifier = Modifier.weight(1f),
                        divider = {},
                    ) {
                        TABS.forEachIndexed { i, tab ->
                            Tab(
                                selected = i == selected,
                                onClick = { selected = i },
                                text = { Text(tr(tab.ko, tab.en)) },
                            )
                        }
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Text("⚙", fontSize = 22.sp)
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            stateHolder.SaveableStateProvider(selected) {
                TABS[selected].content()
            }
        }
    }

    if (showSettings) {
        LanguageDialog(langSetting, onDismiss = { showSettings = false }) {
            onLangChange(it)
            showSettings = false
        }
    }
}

/** 언어 설정 / Language setting */
@Composable
private fun LanguageDialog(current: LangSetting, onDismiss: () -> Unit, onSelect: (LangSetting) -> Unit) {
    val options = listOf(
        LangSetting.SYSTEM to tr("시스템 설정 따르기", "System default"),
        LangSetting.KO to "한국어",
        LangSetting.EN to "English",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("언어 / Language", "Language / 언어")) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { (setting, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = setting == current,
                                onClick = { onSelect(setting) },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = setting == current, onClick = null)
                        Text(label, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("닫기", "Close")) } },
    )
}
