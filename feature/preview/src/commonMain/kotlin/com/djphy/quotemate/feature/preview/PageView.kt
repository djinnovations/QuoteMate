package com.djphy.quotemate.feature.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.djphy.quotemate.core.document.layout.DocumentPage
import com.djphy.quotemate.core.document.layout.DrawOp
import com.djphy.quotemate.core.document.layout.PAGE_HEIGHT
import com.djphy.quotemate.core.document.layout.PAGE_WIDTH
import com.djphy.quotemate.core.document.layout.TextAlignment
import androidx.compose.foundation.layout.Box

/** Draws the same commands the PDF is made from, so the preview can't drift from the file. */
@Composable
internal fun PageView(page: DocumentPage, description: String, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(PAGE_WIDTH / PAGE_HEIGHT)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .semantics { contentDescription = description }
            .drawWithCache {
                val scale = size.width / PAGE_WIDTH
                val texts = page.ops.filterIsInstance<DrawOp.Text>().map { op ->
                    op to measurer.measure(
                        op.text,
                        TextStyle(
                            color = Color(op.color),
                            fontSize = (op.size * scale).toSp(),
                            fontWeight = if (op.bold) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = FontFamily.SansSerif,
                        ),
                        softWrap = false,
                        maxLines = 1,
                    )
                }
                onDrawBehind {
                    page.ops.filterIsInstance<DrawOp.Rect>().forEach { op ->
                        drawRect(
                            Color(op.color),
                            Offset(op.x * scale, op.y * scale),
                            Size(op.width * scale, op.height * scale),
                        )
                    }
                    texts.forEach { (op, layout) ->
                        val x = op.x * scale - if (op.alignment == TextAlignment.End) layout.size.width else 0
                        drawText(layout, topLeft = Offset(x, op.baseline * scale - layout.firstBaseline))
                    }
                }
            },
    )
}
