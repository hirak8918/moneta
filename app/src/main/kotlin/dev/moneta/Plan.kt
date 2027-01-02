package dev.moneta

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class MoneyUnit(val symbol: String, val label: String) {
    INR("₹", "Indian rupee"),
    USD("$", "US dollar"),
    EUR("€", "Euro"),
    GBP("£", "British pound"),
    JPY("¥", "Japanese yen");

    fun format(value: Int) = symbol + String.format(Locale.ENGLISH, "%,d", value)
}

data class Plan(
    val start: LocalDate,
    val saved: Set<Int> = emptySet(),
    val currency: MoneyUnit = MoneyUnit.INR
) {
    companion object {
        const val DAYS = 365
        const val GOAL = 66_795
    }

    init {
        require(saved.all { it in 0 until DAYS })
    }

    val total: Int = saved.sumOf(::amount)

    fun money(value: Int) = currency.format(value)

    fun date(day: Int): LocalDate = start.plusDays(day.toLong())

    fun index(date: LocalDate): Int = Math.toIntExact(ChronoUnit.DAYS.between(start, date))

    fun amount(day: Int): Int {
        require(day in 0 until DAYS)
        if (day == DAYS - 1) return 183

        // Rotate through three bands, reserving the pairs closest to 183 for the end.
        val pair = day / 2
        val low = if (pair < 156) 1 + (pair % 3) * 52 + pair / 3 else pair + 1
        return if (day % 2 == 0) low else 366 - low
    }

    fun toggle(day: Int): Plan = copy(saved = if (day in saved) saved - day else saved + day)
}
