package com.djphy.quotemate.core.document

import com.djphy.quotemate.core.document.share.DocumentSharer
import com.djphy.quotemate.core.document.share.ShareRequest
import com.djphy.quotemate.core.document.share.ShareResult
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import kotlin.coroutines.resume

/** iOS doesn't let an app send a file straight to a WhatsApp chat, so every channel opens the share sheet. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class IosDocumentSharer : DocumentSharer {
    override suspend fun share(request: ShareRequest): ShareResult = withContext(Dispatchers.Main) {
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + request.fileName)
        val data = request.pdf.usePinned {
            NSData.create(bytes = it.addressOf(0), length = request.pdf.size.toULong())
        }
        val presenter = topViewController()
        if (presenter == null || !data.writeToURL(url, atomically = true)) return@withContext ShareResult.Unavailable

        suspendCancellableCoroutine { continuation ->
            val sheet = UIActivityViewController(listOf(url, request.message), applicationActivities = null)
            sheet.completionWithItemsHandler = { _, completed, _, _ ->
                if (continuation.isActive) {
                    continuation.resume(if (completed) ShareResult.Opened else ShareResult.Cancelled)
                }
            }
            // iPad shows the sheet as a popover and crashes without an anchor.
            sheet.popoverPresentationController?.let { popover ->
                popover.sourceView = presenter.view
                popover.sourceRect = presenter.view.bounds.useContents {
                    CGRectMake(size.width / 2, size.height, 1.0, 1.0)
                }
            }
            presenter.presentViewController(sheet, animated = true, completion = null)
        }
    }

    private fun topViewController(): UIViewController? {
        val scene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
        val window = scene?.windows?.filterIsInstance<UIWindow>()?.firstOrNull { it.isKeyWindow() }
        var controller = window?.rootViewController
        while (controller?.presentedViewController != null) controller = controller.presentedViewController
        return controller
    }
}
