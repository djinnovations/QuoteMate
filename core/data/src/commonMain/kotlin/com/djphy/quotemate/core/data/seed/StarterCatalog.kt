package com.djphy.quotemate.core.data.seed

import com.djphy.quotemate.core.domain.model.ChargePreset
import com.djphy.quotemate.core.domain.model.GstRates
import com.djphy.quotemate.core.domain.model.InventoryItem
import com.djphy.quotemate.core.domain.model.MeasureUnit
import com.djphy.quotemate.core.domain.model.Money
import com.djphy.quotemate.core.domain.model.Quantity
import com.djphy.quotemate.core.domain.model.QuickField
import com.djphy.quotemate.core.domain.model.Trade
import com.djphy.quotemate.core.domain.model.TradeIcon
import com.djphy.quotemate.core.domain.model.UnitRule

/**
 * What a new install starts with. Add a trade by adding an entry here; no screen changes are needed.
 * Rates and HSN/SAC codes are editable samples, not tax advice.
 */
internal object StarterCatalog {
    private fun perUnit(vararg units: MeasureUnit) = units.map { UnitRule.PerUnit(it) }
    private fun field(name: String, vararg options: String) = QuickField(name, options.toList())
    private fun charge(name: String, rupees: Long) = ChargePreset(name, Money.rupees(rupees))

    private val windowFields = listOf(
        field("uPVC Profile Color", "Black RAL 9005", "Ivory White", "Walnut"),
        field("Glass Type", "Toughened", "Clear Float", "DGU"),
        field("Glass Thickness", "8 mm", "5 mm", "24 mm"),
        field("Tint", "Clear", "Frosted", "Bronze"),
    )
    private val tileFields = listOf(field("Finish", "Glossy", "Matt", "Satin"), field("Grade", "Premium", "Standard"))
    private val wiringFields = listOf(
        field("Wire Gauge", "1.5 sqmm", "2.5 sqmm", "4 sqmm"),
        field("Brand", "Finolex", "Havells", "Polycab"),
    )
    private val plumbingFields = listOf(field("Pipe", "CPVC", "UPVC", "PPR"), field("Fittings", "Standard", "Premium"))
    private val paintFields = listOf(
        field("Paint", "Premium Emulsion", "Economy Emulsion", "Weatherproof"),
        field("Coats", "2 coats", "3 coats", "Putty + 2 coats"),
    )
    private val carpentryFields = listOf(
        field("Core", "BWP Plywood", "MDF", "HDHMR"),
        field("Finish", "Laminate", "Veneer", "Acrylic"),
    )
    private val acFields = listOf(field("AC Type", "Split", "Window", "Cassette"), field("Tonnage", "1.5 T", "1 T", "2 T"))
    private val photoFields = listOf(field("Delivery", "Edited photos", "Photos + Album", "Photos + Video"))
    private val contractFields = listOf(field("Scope", "Labour only", "With material"))

    val trades = listOf(
        Trade(
            id = "windows", name = "uPVC Windows & Doors", shortName = "Windows & Doors",
            fieldsHint = "W×H, Profile Color, Glass, Tint", icon = TradeIcon.Window, sortOrder = 0,
            unitRules = listOf(UnitRule.Area) + perUnit(MeasureUnit.Piece, MeasureUnit.RunningFoot),
            defaultFields = windowFields,
            defaultCharges = listOf(charge("Transport", 5_000), charge("Labour", 4_500)),
        ),
        Trade(
            id = "tiles", name = "Tiles & Stone Flooring", shortName = "Tiles & Flooring",
            fieldsHint = "Boxes ↔ Sq.Ft, Finish, Grade", icon = TradeIcon.Tiles, sortOrder = 1,
            unitRules = listOf(UnitRule.Boxed(2, Quantity(1_550))) + perUnit(MeasureUnit.SquareFoot, MeasureUnit.Piece),
            defaultFields = tileFields,
            defaultCharges = listOf(charge("Transport", 5_000), charge("Labour", 4_500)),
        ),
        Trade(
            id = "electrical", name = "Electrical & Wiring", shortName = "Electrical",
            fieldsHint = "Points, Wire Gauge, Brand", icon = TradeIcon.Electrical, sortOrder = 2,
            unitRules = perUnit(MeasureUnit.Point, MeasureUnit.Metre, MeasureUnit.Piece, MeasureUnit.Hour),
            defaultFields = wiringFields,
            defaultCharges = listOf(charge("Labour", 2_500), charge("Transport", 500)),
        ),
        Trade(
            id = "plumbing", name = "Plumbing & Sanitary", shortName = "Plumbing",
            fieldsHint = "Points, Pipe, Fittings", icon = TradeIcon.Plumbing, sortOrder = 3,
            unitRules = perUnit(MeasureUnit.Point, MeasureUnit.RunningFoot, MeasureUnit.Piece, MeasureUnit.Hour),
            defaultFields = plumbingFields,
            defaultCharges = listOf(charge("Labour", 2_000), charge("Transport", 500)),
        ),
        Trade(
            id = "painting", name = "Painting & Finishes", shortName = "Painting",
            fieldsHint = "Sq.Ft, Paint, Coats", icon = TradeIcon.Painting, sortOrder = 4,
            unitRules = perUnit(MeasureUnit.SquareFoot, MeasureUnit.Litre, MeasureUnit.Day),
            defaultFields = paintFields,
            defaultCharges = listOf(charge("Scaffolding", 3_000), charge("Transport", 500)),
        ),
        Trade(
            id = "carpentry", name = "Carpentry & Interiors", shortName = "Carpentry",
            fieldsHint = "W×H, Core, Finish", icon = TradeIcon.Carpentry, sortOrder = 5,
            unitRules = listOf(UnitRule.Area) + perUnit(MeasureUnit.RunningFoot, MeasureUnit.Piece, MeasureUnit.Day),
            defaultFields = carpentryFields,
            defaultCharges = listOf(charge("Transport", 2_000), charge("Labour", 4_500)),
        ),
        Trade(
            id = "ac", name = "AC & Appliance Service", shortName = "AC & Repairs",
            fieldsHint = "Jobs, AC Type, Tonnage", icon = TradeIcon.AirConditioning, sortOrder = 6,
            unitRules = perUnit(MeasureUnit.Job, MeasureUnit.Piece, MeasureUnit.Kilogram, MeasureUnit.Hour),
            defaultFields = acFields,
            defaultCharges = listOf(charge("Visit charge", 300)),
        ),
        Trade(
            id = "photography", name = "Photography & Events", shortName = "Photography",
            fieldsHint = "Days, Hours, Delivery", icon = TradeIcon.Photography, sortOrder = 7,
            unitRules = perUnit(MeasureUnit.Day, MeasureUnit.Hour, MeasureUnit.Job),
            defaultFields = photoFields,
            defaultCharges = listOf(charge("Travel", 1_500)),
        ),
        Trade(
            id = "contracting", name = "Civil & General Contracting", shortName = "Contracting",
            fieldsHint = "Sq.Ft, Days, Scope", icon = TradeIcon.Contracting, sortOrder = 8,
            unitRules = perUnit(MeasureUnit.SquareFoot, MeasureUnit.RunningFoot, MeasureUnit.Day, MeasureUnit.Job),
            defaultFields = contractFields,
            defaultCharges = listOf(charge("Transport", 2_000), charge("Debris removal", 1_500)),
        ),
    )

    private fun item(
        tradeId: String,
        code: String,
        name: String,
        description: String,
        ratePaise: Long,
        hsn: String,
        rule: UnitRule,
        fields: List<QuickField>,
        stock: Quantity? = null,
    ) = InventoryItem(
        id = "starter-$code", tradeId = tradeId, name = name, code = code, description = description,
        rate = Money(ratePaise), costRate = null, hsnCode = hsn, gstBasisPoints = GstRates.STANDARD,
        unitRule = rule, fields = fields, stock = stock,
    )

    val items = listOf(
        item("windows", "UMA-TS23", "TS-23 Sliding Window", "8mm Clear Toughened • Black RAL 9005",
            123_350, "3925", UnitRule.Area, windowFields),
        item("tiles", "37492", "600×1200mm Vitrified Tile", "Double charged floor tile",
            58_125, "6907", UnitRule.Boxed(2, Quantity(1_550)), tileFields, stock = Quantity.of(240)),
        item("windows", "UMA-TSD", "TS-D Casement Door", "Motorised Lock + 14\" Friction Stay",
            185_155, "3925", UnitRule.Area, windowFields),
        item("tiles", "38330", "400×400mm Parking Tile", "Heavy duty, anti-skid",
            11_710, "6907", UnitRule.Boxed(5, Quantity(861)), tileFields, stock = Quantity.of(425)),
        item("electrical", "EL-PNT", "Modular Switch Point", "Includes conduit, 1.5sqmm wire & labour",
            65_000, "995461", UnitRule.PerUnit(MeasureUnit.Point), wiringFields),
        item("electrical", "EL-WIRE", "House Wiring Cable", "FR grade copper wire",
            3_200, "8544", UnitRule.PerUnit(MeasureUnit.Metre), wiringFields),
        item("plumbing", "PL-PNT", "Bathroom Water Point", "Concealed pipe, fittings & labour",
            120_000, "995462", UnitRule.PerUnit(MeasureUnit.Point), plumbingFields),
        item("painting", "PT-INT", "Interior Wall Painting", "Surface prep, primer & paint",
            2_200, "995473", UnitRule.PerUnit(MeasureUnit.SquareFoot), paintFields),
        item("carpentry", "CP-WRD", "Sliding Wardrobe", "Soft-close channels & handles",
            145_000, "9403", UnitRule.Area, carpentryFields),
        item("ac", "AC-SRV", "AC Jet Service", "Indoor + outdoor unit deep clean",
            69_900, "9987", UnitRule.PerUnit(MeasureUnit.Job), acFields),
        item("photography", "PH-DAY", "Event Photography", "1 photographer, full-frame camera",
            1_800_000, "998383", UnitRule.PerUnit(MeasureUnit.Day), photoFields),
        item("contracting", "CV-PLS", "Wall Plastering", "12mm cement plaster",
            4_500, "9954", UnitRule.PerUnit(MeasureUnit.SquareFoot), contractFields),
    )
}
