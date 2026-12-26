package org.esncy.omnia.library.auth

import kotlinx.browser.window
import org.w3c.dom.MessageEvent
import org.w3c.dom.events.Event

@OptIn(ExperimentalWasmJsInterop::class)
private external interface OAuthPopupMessage : JsAny {
    val type: String?
    val code: String?
    val error: String?
}

/**
 * Browser popup OAuth launcher for `wasmJs`.
 *
 * Opens a URL in a centered popup window and listens for a same-origin `postMessage`
 * from the OAuth callback page:
 * - `{ type: "omnia_oauth_callback", code: "<authorization_code>" }`
 * - `{ type: "omnia_oauth_error", error: "<message>" }`
 */
actual class AuthLauncher actual constructor(
    private val callbackScheme: String,
    private val activity: Any?,
    private val onCodeReceived: ((String) -> Unit)?,
    private val onError: ((String) -> Unit)?,
) : AuthLauncherInterface {

    private var activeListener: ((Event) -> Unit)? = null

    @OptIn(ExperimentalWasmJsInterop::class)
    actual override fun launchBrowser(url: String) {
        cleanupListener()

        val width = 520
        val height = 680
        val left = ((window.screen.width - width) / 2).coerceAtLeast(0)
        val top = ((window.screen.height - height) / 2).coerceAtLeast(0)

        val popup = window.open(
            url = url,
            target = "omnia_oauth",
            features = "popup=yes,width=$width,height=$height,left=$left,top=$top",
        )
        if (popup == null) {
            onError?.invoke("Login popup was blocked by the browser.")
            return
        }

        val listener: (Event) -> Unit = { event ->
            val messageEvent = event as? MessageEvent
            if (messageEvent != null && messageEvent.origin == window.location.origin) {
                val payload = messageEvent.data?.unsafeCast<OAuthPopupMessage>()
                when (payload?.type) {
                    "omnia_oauth_callback" -> {
                        val code = payload.code
                        if (code != null) {
                            cleanupListener()
                            onCodeReceived?.invoke(code)
                        }
                    }

                    "omnia_oauth_error" -> {
                        cleanupListener()
                        onError?.invoke(payload.error ?: "Authentication failed.")
                    }
                }
            }
        }

        activeListener = listener
        window.addEventListener("message", listener)
    }

    private fun cleanupListener() {
        activeListener?.let { listener ->
            window.removeEventListener("message", listener)
            activeListener = null
        }
    }
}
