package com.djphy.quotemate.core.domain

import com.djphy.quotemate.core.domain.calc.amount
import com.djphy.quotemate.core.domain.calc.areaOf
import com.djphy.quotemate.core.domain.calc.areaSqFt
import com.djphy.quotemate.core.domain.calc.boxesToCover
import com.djphy.quotemate.core.domain.calc.calculateTotals
import com.djphy.quotemate.core.domain.calc.describeBoxes
import com.djphy.quotemate.core.domain.calc.measurementDetail
import com.djphy.quotemate.core.domain.model.Charge
import com.djphy.quotemate.core.domain.model.Gstin
import com.djphy.quotemate.core.domain.model.Measurement
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.UnitRule
import com.djphy.quotemate.core.domain.model.format
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.core.domain.usecase.monthStart
import com.djphy.quotemate.core.domain.usecase.wholePercents
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalculationTest {
    private val tile = UnitRule.Boxed(piecesPerBox = 2, areaPerBox = Quantity(1550))

    @Test
    fun formatsRupeesWithIndianGrouping() {
        assertEquals("₹1,84,681.00", Money.rupees(184_681).format())
        assertEquals("₹999.05", Money(99_905).format())
        assertEquals("₹12,34,56,789", Money.rupees(123_456_789).formatRounded())
        assertEquals("-₹1,234", Money(-123_350).formatRounded())
    }

    @Test
    fun parsesOnlyValidAmounts() {
        assertEquals(Money(123_350), Money.parse("1,233.50"))
        assertEquals(Money(50), Money.parse(".5"))
        listOf("", ".", "1.234", "-5", "abc", "1.2.3", "99999999999").forEach { assertNull(Money.parse(it), it) }
    }

    @Test
    fun windowAreaMatchesTheDesignSample() {
        assertEquals(Quantity(4193), areaSqFt(1846, 2110))
        val window = line(rate = Money(123_350), measurement = Measurement.Dimensions(1846, 2110))
        assertEquals(Money(5_172_066), window.amount)
        assertEquals("W 1846 × H 2110 mm • 41.93 Sq.Ft", window.measurementDetail)
    }

    @Test
    fun multipleWindowsBillTheAreaTimesTheCount() {
        val windows = line(rate = Money.rupees(100), measurement = Measurement.Dimensions(1846, 2110, count = 3))
        assertEquals(Money.rupees(12_579), windows.amount)
    }

    @Test
    fun tilesConvertBetweenBoxesAreaAndPieces() {
        val tiles = line(Money(58_125), tile, Measurement.Pieces(24, MeasureUnit.Box))
        assertEquals(Money.rupees(13_950), tiles.amount)
        assertEquals(Quantity.of(186), tile.areaOf(24))
        assertEquals("12 Boxes", tile.describeBoxes(24))
        assertEquals("12 Boxes + 1 Pc", tile.describeBoxes(25))
        assertEquals("1 Pc", tile.describeBoxes(1))
        assertEquals(13, tile.boxesToCover(Quantity.of(200)))
        assertEquals(12, tile.boxesToCover(Quantity.of(186)))
    }

    @Test
    fun localSaleSplitsGstEquallyAndRoundsToTheRupee() {
        val lines = listOf(line(rate = Money(123_350), measurement = Measurement.Dimensions(1846, 2110)))
        val charges = listOf(Charge("Transport", Money.rupees(5_000)), Charge("Labour", Money.rupees(4_500), false))
        val totals = calculateTotals(lines, charges, gstEnabled = true, interState = false)
        assertEquals(Money(5_672_066), totals.subTotal)
        assertEquals(totals.taxLines.single().cgst, totals.taxLines.single().sgst)
        assertEquals(Money(1_020_972), totals.tax)
        assertEquals(Money.rupees(66_930), totals.grandTotal)
        assertEquals(Money(-38), totals.roundOff)
    }

    @Test
    fun interStateSaleUsesIgst() {
        val totals = calculateTotals(listOf(line(rate = Money.rupees(1_000))), emptyList(), true, interState = true)
        assertEquals(Money.rupees(180), totals.taxLines.single().igst)
        assertEquals(Money.Zero, totals.taxLines.single().cgst)
    }

    @Test
    fun mixedRatesAreTaxedSeparatelyAndExemptItemsAreNot() {
        val lines = listOf(1_800, 500, 0).map { line(rate = Money.rupees(1_000)).copy(gstBasisPoints = it) }
        val totals = calculateTotals(lines, emptyList(), gstEnabled = true, interState = false)
        assertEquals(listOf(500, 1_800), totals.taxLines.map { it.basisPoints })
        assertEquals(Money.rupees(230), totals.tax)
        assertEquals(Money.rupees(3_000), calculateTotals(lines, emptyList(), false, false).grandTotal)
    }

    @Test
    fun validatesGstin() {
        assertTrue(Gstin.isValid("29AABCU9603R1ZM"))
        assertFalse(Gstin.isValid("29AABCU9603R1Z"))
        assertEquals("29", Gstin.stateCode("29AABCU9603R1ZM"))
    }

    @Test
    fun percentagesAlwaysAddUpTo100() {
        assertEquals(listOf(55, 29, 16), wholePercents(listOf(264_200, 142_600, 77_900)))
        assertEquals(100, wholePercents(listOf(1, 1, 1)).sum())
        assertEquals(listOf(0), wholePercents(listOf(0)))
    }

    @Test
    fun monthsCountBackAcrossYears() {
        assertEquals(LocalDate(2026, 12, 1), monthStart(LocalDate(2027, 1, 31), 1))
        assertEquals(LocalDate(2025, 12, 1), monthStart(LocalDate(2026, 12, 28), 12))
    }
}
