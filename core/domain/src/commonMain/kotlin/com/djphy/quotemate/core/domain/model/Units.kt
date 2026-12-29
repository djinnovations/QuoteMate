package com.djphy.quotemate.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MeasureUnit(val singular: String, val plural: String) {
    SquareFoot("Sq.Ft", "Sq.Ft"),
    Piece("Pc", "Pcs"),
    Box("Box", "Boxes"),
    Point("Point", "Points"),
    Metre("Metre", "Metres"),
    RunningFoot("Running Ft", "Running Ft"),
    Kilogram("Kg", "Kg"),
    Litre("Litre", "Litres"),
    Hour("Hour", "Hours"),
    Day("Day", "Days"),
    Job("Job", "Jobs"),
    ;

    fun label(quantity: Quantity): String = if (quantity == Quantity.One) singular else plural
}

/**
 * How an item is measured and billed. This is the extension point for new kinds of material:
 * add a rule here, its [Measurement], and one input control on the "Sizes & units" step.
 * A trade that only needs a different unit uses [PerUnit] and needs no code at all.
 */
@Serializable
sealed interface UnitRule {
    /** The unit the item's rate applies to. */
    val billingUnit: MeasureUnit
    val defaultMeasurement: Measurement

    /** Width × height in millimetres, billed by area. Windows, doors, glass, false ceilings. */
    @Serializable
    @SerialName("area")
    data object Area : UnitRule {
        override val billingUnit get() = MeasureUnit.SquareFoot
        override val defaultMeasurement get() = Measurement.Dimensions(widthMm = 1200, heightMm = 1200)
    }

    /** Boxed pieces that cover an area, billed per piece. Tiles and stone. */
    @Serializable
    @SerialName("boxed")
    data class Boxed(val piecesPerBox: Int, val areaPerBox: Quantity) : UnitRule {
        init {
            require(piecesPerBox > 0) { "A box needs at least one piece" }
            require(areaPerBox > Quantity.Zero) { "A box must cover some area" }
        }

        override val billingUnit get() = MeasureUnit.Piece
        override val defaultMeasurement get() = Measurement.Pieces(piecesPerBox, MeasureUnit.Box)
    }

    /** A plain count of one unit: points, metres, hours, kilograms. */
    @Serializable
    @SerialName("per_unit")
    data class PerUnit(val unit: MeasureUnit) : UnitRule {
        override val billingUnit get() = unit
        override val defaultMeasurement get() = Measurement.Count(Quantity.One)
    }
}

/** What the user entered for one line. */
@Serializable
sealed interface Measurement {
    @Serializable
    @SerialName("dimensions")
    data class Dimensions(val widthMm: Int, val heightMm: Int, val count: Int = 1) : Measurement

    /** [entryUnit] only remembers which unit the user was typing in; [pieces] is the truth. */
    @Serializable
    @SerialName("pieces")
    data class Pieces(val pieces: Int, val entryUnit: MeasureUnit) : Measurement

    @Serializable
    @SerialName("count")
    data class Count(val quantity: Quantity) : Measurement
}
