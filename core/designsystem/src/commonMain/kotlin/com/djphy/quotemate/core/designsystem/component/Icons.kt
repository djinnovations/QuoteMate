package com.djphy.quotemate.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.djphy.quotemate.core.designsystem.resources.Res
import com.djphy.quotemate.core.designsystem.resources.*
import com.djphy.quotemate.core.domain.model.TradeIcon
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** Material Symbols (Outlined), the set the designs use. */
enum class QmIcon(internal val resource: DrawableResource) {
    Bank(Res.drawable.ic_account_balance),
    Add(Res.drawable.ic_add),
    AddBox(Res.drawable.ic_add_box),
    AddCircle(Res.drawable.ic_add_circle),
    Back(Res.drawable.ic_arrow_back),
    Forward(Res.drawable.ic_arrow_forward),
    Chart(Res.drawable.ic_bar_chart),
    Bolt(Res.drawable.ic_bolt),
    Call(Res.drawable.ic_call),
    Check(Res.drawable.ic_check),
    CheckCircle(Res.drawable.ic_check_circle),
    Copy(Res.drawable.ic_content_copy),
    Edit(Res.drawable.ic_edit),
    Grid(Res.drawable.ic_grid_view),
    Inventory(Res.drawable.ic_inventory_2),
    Mail(Res.drawable.ic_mail),
    Pdf(Res.drawable.ic_picture_as_pdf),
    Plumbing(Res.drawable.ic_plumbing),
    Unchecked(Res.drawable.ic_radio_button_unchecked),
    Receipt(Res.drawable.ic_receipt_long),
    Quote(Res.drawable.ic_request_quote),
    Share(Res.drawable.ic_share),
    TrendingUp(Res.drawable.ic_trending_up),
    Verified(Res.drawable.ic_verified),
    Window(Res.drawable.ic_window),
    Delete(Res.drawable.ic_delete),
    Close(Res.drawable.ic_close),
    ExpandMore(Res.drawable.ic_expand_more),
    Paint(Res.drawable.ic_format_paint),
    Carpenter(Res.drawable.ic_carpenter),
    AirConditioner(Res.drawable.ic_ac_unit),
    Camera(Res.drawable.ic_photo_camera),
    Construction(Res.drawable.ic_construction),
    Payments(Res.drawable.ic_payments),
    Info(Res.drawable.ic_info),
    Business(Res.drawable.ic_business_center),
}

val TradeIcon.icon: QmIcon
    get() = when (this) {
        TradeIcon.Window -> QmIcon.Window
        TradeIcon.Tiles -> QmIcon.Grid
        TradeIcon.Electrical -> QmIcon.Bolt
        TradeIcon.Plumbing -> QmIcon.Plumbing
        TradeIcon.Painting -> QmIcon.Paint
        TradeIcon.Carpentry -> QmIcon.Carpenter
        TradeIcon.AirConditioning -> QmIcon.AirConditioner
        TradeIcon.Photography -> QmIcon.Camera
        TradeIcon.Contracting -> QmIcon.Construction
    }

/** Pass [description] when the icon is the only label on something tappable. */
@Composable
fun QmIcon(
    icon: QmIcon,
    modifier: Modifier = Modifier,
    description: String? = null,
    size: Dp = 20.dp,
    tint: Color = LocalContentColor.current,
) {
    Icon(painterResource(icon.resource), description, modifier.size(size), tint)
}
