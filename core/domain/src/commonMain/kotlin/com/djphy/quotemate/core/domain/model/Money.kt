package com.djphy.quotemate.core.domain.model

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** An amount in whole paise. Floating point is never used for money. */
@JvmInline
@Serializable
value class Money(val paise: Long) : Comparable<Money> {
    operator fun plus(other: Money) = Money(paise + other.paise)
    operator fun minus(other: Money) = Money(paise - other.paise)
    operator fun unaryMinus() = Money(-paise)

    /** Price for [quantity] units at this rate, rounded half-up to the paisa. */
    operator fun times(quantity: Quantity) = Money(divideHalfUp(paise * quantity.hundredths, 100))

    fun percent(basisPoints: Int) = Money(divideHalfUp(paise * basisPoints, 10_000))

    fun roundedToRupee() = Money(divideHalfUp(paise, 100) * 100)

    val isZero: Boolean get() = paise == 0L
    val isPositive: Boolean get() = paise > 0L

    override fun compareTo(other: Money) = paise.compareTo(other.paise)

    companion object {
        val Zero = Money(0)
        fun rupees(value: Long) = Money(value * 100)

        /** Largest amount the app accepts from input: ₹1,000 crore. Keeps every calculation inside a Long. */
        val MaxInput = rupees(10_000_000_000)

        /** Parses user input such as `1,233.50`. Returns null when it isn't a valid non-negative amount. */
        fun parse(text: String): Money? = parseHundredths(text)?.let(::Money)?.takeIf { it <= MaxInput }
    }
}

fun Iterable<Money>.sum(): Money = Money(sumOf { it.paise })

/** A quantity with two decimals, the precision printed on documents, so printed figures always multiply out. */
@JvmInline
@Serializable
value class Quantity(val hundredths: Long) : Comparable<Quantity> {
    operator fun plus(other: Quantity) = Quantity(hundredths + other.hundredths)
    operator fun times(count: Int) = Quantity(hundredths * count)
    override fun compareTo(other: Quantity) = hundredths.compareTo(other.hundredths)

    companion object {
        val Zero = Quantity(0)
        val One = of(1)
        val MaxInput = of(1_000_000)
        fun of(value: Int) = Quantity(value * 100L)
        fun parse(text: String): Quantity? = parseHundredths(text)?.let(::Quantity)?.takeIf { it <= MaxInput }
    }
}

internal fun divideHalfUp(numerator: Long, denominator: Long): Long {
    val half = denominator / 2
    return if (numerator >= 0) (numerator + half) / denominator else -((-numerator + half) / denominator)
}

private val DecimalPattern = Regex("""\d{0,12}(\.\d{0,2})?""")

private fun parseHundredths(text: String): Long? {
    val clean = text.replace(",", "").trim()
    if (clean.none { it.isDigit() } || !DecimalPattern.matches(clean)) return null
    val whole = clean.substringBefore('.').ifEmpty { "0" }.toLong()
    val fraction = clean.substringAfter('.', "").padEnd(2, '0').toLong()
    return whole * 100 + fraction
}
