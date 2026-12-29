package com.djphy.quotemate.core.document

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.djphy.quotemate.core.document.share.DocumentSharer
import com.djphy.quotemate.core.document.share.ShareRequest
import com.djphy.quotemate.core.document.share.ShareResult
import com.djphy.quotemate.core.domain.model.ShareChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal class AndroidDocumentSharer(private val context: Context) : DocumentSharer {
    override suspend fun share(request: ShareRequest): ShareResult {
        val file = withContext(Dispatchers.IO) {
            File(context.cacheDir, SHARED_DIRECTORY).apply { mkdirs() }
                .resolve(request.fileName)
                .apply { writeBytes(request.pdf) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.documents", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, request.subject)
            putExtra(Intent.EXTRA_TEXT, request.message)
            clipData = ClipData.newRawUri(request.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val direct = if (request.channel == ShareChannel.WhatsApp) WhatsAppPackages else emptyList()
        val opened = direct.any { app -> start(Intent(send).setPackage(app)) } ||
            start(Intent.createChooser(send, request.subject))
        return if (opened) ShareResult.Opened else ShareResult.Unavailable
    }

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private companion object {
        /** Must match res/xml/document_paths.xml. */
        const val SHARED_DIRECTORY = "documents"
        val WhatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    }
}
