package com.djphy.quotemate.core.designsystem.component

import com.djphy.quotemate.core.domain.model.UnitRule

val UnitRule.badgeLabel: String
    get() = when (this) {
        UnitRule.Area -> "W × H mm → Sq.Ft"
        is UnitRule.Boxed -> "Boxes ↔ Sq.Ft ↔ Pcs"
        is UnitRule.PerUnit -> "Per ${unit.singular}"
    }

val UnitRule.badgeTone: BadgeTone
    get() = when (this) {
        UnitRule.Area -> BadgeTone.Primary
        is UnitRule.Boxed -> BadgeTone.Success
        is UnitRule.PerUnit -> BadgeTone.Accent
    }
