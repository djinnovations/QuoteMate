package com.djphy.quotemate.core.document

import com.djphy.quotemate.core.document.layout.DocumentPage
import com.djphy.quotemate.core.document.layout.DrawOp
import com.djphy.quotemate.core.document.layout.PAGE_HEIGHT
import com.djphy.quotemate.core.document.layout.PAGE_WIDTH
import com.djphy.quotemate.core.document.layout.PdfRenderer
import com.djphy.quotemate.core.document.layout.TextAlignment
import com.djphy.quotemate.core.document.layout.TextMeasure
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsPDFRenderer
import platform.UIKit.UIRectFill
import platform.UIKit.drawAtPoint
import platform.UIKit.sizeWithAttributes
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal class IosPdfRenderer : PdfRenderer {
    override val textMeasure = TextMeasure { text, size, bold -> width(text, attributes(size, bold)) }

    override fun render(pages: List<DocumentPage>): ByteArray {
        val bounds = CGRectMake(0.0, 0.0, PAGE_WIDTH.toDouble(), PAGE_HEIGHT.toDouble())
        return UIGraphicsPDFRenderer(bounds = bounds).PDFDataWithActions { context ->
            pages.forEach { page ->
                context?.beginPage()
                page.ops.forEach(::draw)
            }
        }.toByteArray()
    }

    private fun draw(op: DrawOp) = when (op) {
        is DrawOp.Rect -> {
            uiColor(op.color).setFill()
            UIRectFill(CGRectMake(op.x.toDouble(), op.y.toDouble(), op.width.toDouble(), op.height.toDouble()))
        }
        is DrawOp.Text -> {
            val attributes = attributes(op.size, op.bold) + (NSForegroundColorAttributeName to uiColor(op.color))
            val x = if (op.alignment == TextAlignment.End) op.x - width(op.text, attributes) else op.x
            // UIKit positions text by its top edge.
            val top = op.baseline - font(op.size, op.bold).ascender
            op.text.asNSString().drawAtPoint(CGPointMake(x.toDouble(), top), withAttributes = attributes)
        }
    }

    private fun font(size: Float, bold: Boolean): UIFont =
        if (bold) UIFont.boldSystemFontOfSize(size.toDouble()) else UIFont.systemFontOfSize(size.toDouble())

    private fun attributes(size: Float, bold: Boolean): Map<Any?, *> = mapOf(NSFontAttributeName to font(size, bold))

    private fun width(text: String, attributes: Map<Any?, *>): Float =
        text.asNSString().sizeWithAttributes(attributes).useContents { width.toFloat() }

    private fun uiColor(argb: Long): UIColor {
        fun channel(shift: Int) = ((argb shr shift) and 0xFF) / 255.0
        return UIColor(red = channel(16), green = channel(8), blue = channel(0), alpha = channel(24))
    }

    @Suppress("CAST_NEVER_SUCCEEDS")
    private fun String.asNSString() = this as NSString
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size == 0) return ByteArray(0)
    return ByteArray(size).also { target -> target.usePinned { memcpy(it.addressOf(0), bytes, length) } }
}
