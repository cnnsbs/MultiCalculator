package com.example.multicalc.logic

import com.example.multicalc.i18n.Lang
import java.time.LocalDate

data class LunarDate(val year: Int, val month: Int, val day: Int, val isLeap: Boolean)

/** 양력 ↔ 음력 변환 (한국 기준, 음력 1901~2050년) */
object LunarCalendar {
    private const val FIRST = LunarData.FIRST_YEAR
    private val LAST = FIRST + LunarData.NEW_YEAR.size - 1

    private val STEMS = arrayOf("갑", "을", "병", "정", "무", "기", "경", "신", "임", "계")
    private val BRANCHES = arrayOf("자", "축", "인", "묘", "진", "사", "오", "미", "신", "유", "술", "해")
    private val ANIMALS = arrayOf("쥐", "소", "호랑이", "토끼", "용", "뱀", "말", "양", "원숭이", "닭", "개", "돼지")
    private val STEMS_EN = arrayOf("Gap", "Eul", "Byeong", "Jeong", "Mu", "Gi", "Gyeong", "Sin", "Im", "Gye")
    private val BRANCHES_EN = arrayOf("ja", "chuk", "in", "myo", "jin", "sa", "o", "mi", "sin", "yu", "sul", "hae")
    private val ANIMALS_EN = arrayOf("Rat", "Ox", "Tiger", "Rabbit", "Dragon", "Snake", "Horse", "Goat", "Monkey", "Rooster", "Dog", "Pig")

    val minSolar: LocalDate get() = LocalDate.ofEpochDay(LunarData.NEW_YEAR.first().toLong())
    val maxSolar: LocalDate
        get() = LocalDate.ofEpochDay((LunarData.NEW_YEAR.last() + yearLength(LAST) - 1).toLong())
    val yearRange: IntRange get() = FIRST..LAST

    private fun info(year: Int) = LunarData.MONTH_INFO[year - FIRST]

    /** 해당 음력년의 윤달 (없으면 0) */
    fun leapMonth(year: Int): Int = (info(year) shr 13) and 0xF

    private fun slotCount(year: Int) = if (leapMonth(year) == 0) 12 else 13
    private fun slotLength(year: Int, slot: Int) = if ((info(year) shr slot) and 1 == 1) 30 else 29
    private fun yearLength(year: Int) = (0 until slotCount(year)).sumOf { slotLength(year, it) }

    private fun slotOf(year: Int, month: Int, isLeap: Boolean): Int {
        val leap = leapMonth(year)
        return when {
            isLeap -> leap
            leap == 0 || month <= leap -> month - 1
            else -> month
        }
    }

    /** 해당 음력 월의 일수. 존재하지 않는 달이면 0 */
    fun monthLength(year: Int, month: Int, isLeap: Boolean): Int {
        if (year !in yearRange || month !in 1..12) return 0
        if (isLeap && leapMonth(year) != month) return 0
        return slotLength(year, slotOf(year, month, isLeap))
    }

    /** 양력 → 음력. 범위 밖이면 null */
    fun solarToLunar(date: LocalDate): LunarDate? {
        val ed = date.toEpochDay()
        if (ed < LunarData.NEW_YEAR.first() || date.isAfter(maxSolar)) return null
        val idx = LunarData.NEW_YEAR.indexOfLast { it <= ed }
        val year = FIRST + idx
        var offset = (ed - LunarData.NEW_YEAR[idx]).toInt()
        val leap = leapMonth(year)
        for (slot in 0 until slotCount(year)) {
            val len = slotLength(year, slot)
            if (offset < len) {
                val (month, isLeap) = when {
                    leap == 0 || slot < leap -> slot + 1 to false
                    slot == leap -> leap to true
                    else -> slot to false
                }
                return LunarDate(year, month, offset + 1, isLeap)
            }
            offset -= len
        }
        return null
    }

    /** 음력 → 양력. 존재하지 않는 날짜면 null */
    fun lunarToSolar(lunar: LunarDate): LocalDate? {
        val (year, month, day, isLeap) = lunar
        val len = monthLength(year, month, isLeap)
        if (len == 0 || day !in 1..len) return null
        val slot = slotOf(year, month, isLeap)
        var ed = LunarData.NEW_YEAR[year - FIRST].toLong()
        for (s in 0 until slot) ed += slotLength(year, s)
        return LocalDate.ofEpochDay(ed + day - 1)
    }

    /** 60갑자 연도 이름: "병오년 (말띠)" / "Year of the Horse (Byeong-o)" */
    fun ganji(lunarYear: Int, lang: Lang = Lang.KO): String {
        val s = Math.floorMod(lunarYear - 4, 10)
        val b = Math.floorMod(lunarYear - 4, 12)
        return if (lang == Lang.EN) "Year of the ${ANIMALS_EN[b]} (${STEMS_EN[s]}-${BRANCHES_EN[b]})"
        else "${STEMS[s]}${BRANCHES[b]}년 (${ANIMALS[b]}띠)"
    }

    /** 음력 날짜 표시 / Lunar date text */
    fun format(l: LunarDate, lang: Lang = Lang.KO): String = if (lang == Lang.EN)
        "Lunar ${if (l.isLeap) "leap " else ""}${l.month}/${l.day}/${l.year}"
    else "음력 ${l.year}년 ${if (l.isLeap) "윤" else ""}${l.month}월 ${l.day}일"
}
