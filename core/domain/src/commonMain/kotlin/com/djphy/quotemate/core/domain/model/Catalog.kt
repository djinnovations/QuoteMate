package com.djphy.quotemate.core.domain.model

import kotlinx.serialization.Serializable

/** Stable names the UI maps to drawables, so the domain stays free of UI types. */
@Serializable
enum class TradeIcon { Window, Tiles, Electrical, Plumbing, Painting, Carpentry, AirConditioning, Photography, Contracting }

/** A spec the user picks with a tap while quoting, e.g. "Glass Type": Toughened, DGU. */
@Serializable
data class QuickField(val name: String, val options: List<String>)

@Serializable
data class ChargePreset(val name: String, val amount: Money)

/** A line of business. Trades are data: everything a quote pre-fills comes from here. */
@Serializable
data class Trade(
    val id: String,
    val name: String,
    val shortName: String,
    val fieldsHint: String,
    val icon: TradeIcon,
    val sortOrder: Int,
    val unitRules: List<UnitRule>,
    val defaultFields: List<QuickField>,
    val defaultCharges: List<ChargePreset>,
    val defaultGstBasisPoints: Int = GstRates.STANDARD,
)

data class InventoryItem(
    val id: String,
    val tradeId: String,
    val name: String,
    val code: String,
    val description: String,
    val rate: Money,
    /** What the item costs the business. Null means unknown, and reports say so. */
    val costRate: Money?,
    val hsnCode: String,
    val gstBasisPoints: Int,
    val unitRule: UnitRule,
    val fields: List<QuickField>,
    /** In billing units. Null means stock isn't tracked. */
    val stock: Quantity?,
)

object GstRates {
    const val STANDARD = 1_800

    /** Rates offered in the item form, in basis points. */
    val Options = listOf(0, 500, STANDARD, 4_000)
}
