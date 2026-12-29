package com.djphy.quotemate.core.document

import com.djphy.quotemate.core.document.layout.DocumentLayout
import com.djphy.quotemate.core.document.layout.PdfRenderer
import com.djphy.quotemate.core.document.share.DocumentSharer
import com.djphy.quotemate.core.document.share.ShareRequest
import com.djphy.quotemate.core.document.share.ShareResult
import com.djphy.quotemate.core.document.template.DocumentStyle
import com.djphy.quotemate.core.domain.calc.totals
import com.djphy.quotemate.core.domain.model.BusinessProfile
import com.djphy.quotemate.core.domain.model.DocumentType
import com.djphy.quotemate.core.domain.model.SalesDocument
import com.djphy.quotemate.core.domain.model.ShareChannel
import com.djphy.quotemate.core.domain.model.formatRounded
import com.djphy.quotemate.core.domain.usecase.MarkSharedUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Generates the PDF, hands it to the chosen app, and marks the quotation as shared. */
class ShareDocumentUseCase(
    private val layout: DocumentLayout,
    private val renderer: PdfRenderer,
    private val sharer: DocumentSharer,
    private val markShared: MarkSharedUseCase,
) {
    suspend operator fun invoke(
        document: SalesDocument,
        business: BusinessProfile,
        style: DocumentStyle,
        channel: ShareChannel,
    ): ShareResult {
        val pdf = withContext(Dispatchers.Default) { renderer.render(layout.layout(document, business, style)) }
        val kind = if (document.type == DocumentType.Quotation) "quotation" else "invoice"
        val result = sharer.share(
            ShareRequest(
                fileName = "${document.number}.pdf",
                pdf = pdf,
                subject = "${business.name} $kind ${document.number}".trim(),
                message = "Hello ${document.customer.name}, please find $kind ${document.number} " +
                    "for ${document.totals.grandTotal.formatRounded()} attached.",
                channel = channel,
            ),
        )
        if (result == ShareResult.Opened) markShared(document.id, channel)
        return result
    }
}
