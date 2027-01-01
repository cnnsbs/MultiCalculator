package com.example.multicalc.logic

import com.example.multicalc.i18n.Lang
import com.example.multicalc.i18n.t

/** 단위 하나: 기준 단위로 바꾸는 계수 (온도는 별도 처리) / One unit and its factor to the base unit */
data class UnitDef(
    val ko: String,
    val en: String,
    val symbol: String,
    val factor: Double,
    val symbolKo: String? = null,
) {
    fun name(lang: Lang) = lang.t(ko, en)
    fun sym(lang: Lang) = if (lang == Lang.KO && symbolKo != null) symbolKo else symbol
}

enum class UnitCategory(private val ko: String, private val en: String) {
    TEMPERATURE("온도", "Temperature"),
    LENGTH("길이", "Length"),
    WEIGHT("무게", "Weight"),
    AREA("넓이", "Area"),
    VOLUME("부피", "Volume");

    fun label(lang: Lang) = lang.t(ko, en)

    val units: List<UnitDef>
        get() = when (this) {
            TEMPERATURE -> listOf(
                UnitDef("섭씨", "Celsius", "°C", 1.0),
                UnitDef("화씨", "Fahrenheit", "°F", 1.0),
                UnitDef("켈빈", "Kelvin", "K", 1.0),
            )
            // 기준 / base: meter
            LENGTH -> listOf(
                UnitDef("밀리미터", "Millimeter", "mm", 0.001),
                UnitDef("센티미터", "Centimeter", "cm", 0.01),
                UnitDef("미터", "Meter", "m", 1.0),
                UnitDef("킬로미터", "Kilometer", "km", 1000.0),
                UnitDef("인치", "Inch", "in", 0.0254),
                UnitDef("피트", "Foot", "ft", 0.3048),
                UnitDef("야드", "Yard", "yd", 0.9144),
                UnitDef("마일", "Mile", "mi", 1609.344),
                UnitDef("해리", "Nautical mile", "nmi", 1852.0),
                UnitDef("자(尺)", "Ja (Korean foot)", "ja", 10.0 / 33.0, "자"),
            )
            // 기준 / base: kilogram
            WEIGHT -> listOf(
                UnitDef("밀리그램", "Milligram", "mg", 1e-6),
                UnitDef("그램", "Gram", "g", 0.001),
                UnitDef("킬로그램", "Kilogram", "kg", 1.0),
                UnitDef("톤", "Metric ton", "t", 1000.0),
                UnitDef("온스", "Ounce", "oz", 0.028349523125),
                UnitDef("파운드", "Pound", "lb", 0.45359237),
                UnitDef("돈", "Don (Korean)", "don", 0.00375, "돈"),
                UnitDef("근", "Geun (Korean)", "geun", 0.6, "근"),
            )
            // 기준 / base: square meter
            AREA -> listOf(
                UnitDef("제곱센티미터", "Square centimeter", "cm²", 1e-4),
                UnitDef("제곱미터", "Square meter", "m²", 1.0),
                UnitDef("제곱킬로미터", "Square kilometer", "km²", 1e6),
                UnitDef("평", "Pyeong (Korean)", "pyeong", 400.0 / 121.0, "평"),
                UnitDef("아르", "Are", "a", 100.0),
                UnitDef("헥타르", "Hectare", "ha", 10000.0),
                UnitDef("제곱피트", "Square foot", "ft²", 0.09290304),
                UnitDef("제곱야드", "Square yard", "yd²", 0.83612736),
                UnitDef("에이커", "Acre", "ac", 4046.8564224),
                UnitDef("제곱마일", "Square mile", "mi²", 2589988.110336),
            )
            // 기준 / base: liter
            VOLUME -> listOf(
                UnitDef("밀리리터", "Milliliter", "mL", 0.001),
                UnitDef("리터", "Liter", "L", 1.0),
                UnitDef("세제곱미터", "Cubic meter", "m³", 1000.0),
                UnitDef("세제곱센티미터", "Cubic centimeter", "cm³", 0.001),
                UnitDef("티스푼(US)", "Teaspoon (US)", "tsp", 0.00492892159375),
                UnitDef("테이블스푼(US)", "Tablespoon (US)", "tbsp", 0.01478676478125),
                UnitDef("컵(US)", "Cup (US)", "cup", 0.2365882365),
                UnitDef("액량온스(US)", "Fluid ounce (US)", "fl oz", 0.0295735295625),
                UnitDef("파인트(US)", "Pint (US)", "pt", 0.473176473),
                UnitDef("쿼트(US)", "Quart (US)", "qt", 0.946352946),
                UnitDef("갤런(US)", "Gallon (US)", "gal", 3.785411784),
                UnitDef("되", "Doe (Korean)", "doe", 1.8039, "되"),
                UnitDef("말", "Mal (Korean)", "mal", 18.039, "말"),
            )
        }
}

object UnitConverter {
    fun convert(value: Double, category: UnitCategory, from: UnitDef, to: UnitDef): Double {
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (from.symbol) {
                "°F" -> (value - 32) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> value
            }
            return when (to.symbol) {
                "°F" -> celsius * 9.0 / 5.0 + 32
                "K" -> celsius + 273.15
                else -> celsius
            }
        }
        return value * from.factor / to.factor
    }
}
