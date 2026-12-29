package com.djphy.quotemate.core.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlin.math.abs

/** Groups digits the Indian way: 1,84,681. */
fun formatIndianDigits(value: Long): String {
    val digits = abs(value).toString()
    if (digits.length <= 3) return digits
    val head = digits.dropLast(3)
    val groupedHead = head.reversed().chunked(2).joinToString(",").reversed()
    return "$groupedHead,${digits.takeLast(3)}"
}

/** `₹1,233.50` */
fun Money.format(symbol: String = "₹"): String {
    val sign = if (paise < 0) "-" else ""
    val fraction = (abs(paise) % 100).toString().padStart(2, '0')
    return "$sign$symbol${formatIndianDigits(abs(paise) / 100)}.$fraction"
}

/** `₹1,234`, rounded to the rupee for headline figures. */
fun Money.formatRounded(symbol: String = "₹"): String {
    val rupees = roundedToRupee().paise / 100
    return (if (rupees < 0) "-" else "") + symbol + formatIndianDigits(rupees)
}

/** Text for an editable field: `1233.50`, or `5000` when there are no paise. */
fun Money.toInputText(): String = hundredthsToInput(paise)

fun Quantity.toInputText(): String = hundredthsToInput(hundredths)

/** `41.93`, `186`, `1,460.68` */
fun Quantity.format(): String {
    val whole = formatIndianDigits(hundredths / 100)
    val fraction = (hundredths % 100).toInt()
    return when {
        fraction == 0 -> whole
        fraction % 10 == 0 -> "$whole.${fraction / 10}"
        else -> "$whole.${fraction.toString().padStart(2, '0')}"
    }
}

fun formatPercent(basisPoints: Int): String = "${Quantity(basisPoints.toLong()).format()}%"

private fun hundredthsToInput(value: Long): String {
    val fraction = value % 100
    return if (fraction == 0L) "${value / 100}" else "${value / 100}.${fraction.toString().padStart(2, '0')}"
}

private val Months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

val LocalDate.shortMonth: String get() = Months[month.number - 1]
fun LocalDate.formatShort(): String = "$day $shortMonth"
fun LocalDate.formatLong(): String = "$day $shortMonth $year"
