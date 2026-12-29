package com.djphy.quotemate.core.document.share

import com.djphy.quotemate.core.domain.model.ShareChannel

class ShareRequest(
    val fileName: String,
    val pdf: ByteArray,
    val subject: String,
    val message: String,
    val channel: ShareChannel,
)

enum class ShareResult {
    /** Handed to another app. Platforms don't reveal whether the user then pressed send. */
    Opened,

    /** The user closed the share sheet without choosing anything. */
    Cancelled,

    /** Nothing on this device can take the file. */
    Unavailable,
}

interface DocumentSharer {
    suspend fun share(request: ShareRequest): ShareResult
}
