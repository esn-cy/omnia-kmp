package org.esncy.omnia.library.auth

import platform.AuthenticationServices.ASPresentationAnchor
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLQueryItem
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject

actual class AuthLauncher actual constructor(
    private val callbackScheme: String,
    activity: Any?,
    private val onCodeReceived: ((String) -> Unit)?,
    private val onError: ((String) -> Unit)?,
) : AuthLauncherInterface {
    private val contextProvider = PresentationContextProvider()
    private var webAuthSession: ASWebAuthenticationSession? = null

    actual override fun launchBrowser(url: String) {
        val nsUrl = NSURL.URLWithString(url) ?: return

        val session = ASWebAuthenticationSession(
            uRL = nsUrl,
            callbackURLScheme = callbackScheme,
        ) { callbackURL, error ->
            this.webAuthSession = null

            if (error != null) {
                onError?.invoke(error.localizedDescription)
                return@ASWebAuthenticationSession
            }

            callbackURL?.let { resolvedUrl ->
                val components = NSURLComponents.componentsWithURL(resolvedUrl, false)
                val code = components?.queryItems
                    ?.firstOrNull { (it as? NSURLQueryItem)?.name == "code" }
                    ?.let { (it as? NSURLQueryItem)?.value }

                if (code != null) {
                    onCodeReceived?.invoke(code)
                } else {
                    onError?.invoke("No authorization code found in callback.")
                }
            }
        }

        session.presentationContextProvider = contextProvider
        session.prefersEphemeralWebBrowserSession = false
        this.webAuthSession = session
        session.start()
    }

    private class PresentationContextProvider : NSObject(),
        ASWebAuthenticationPresentationContextProvidingProtocol {
        override fun presentationAnchorForWebAuthenticationSession(
            session: ASWebAuthenticationSession,
        ): ASPresentationAnchor = UIApplication.sharedApplication.keyWindow ?: UIWindow()
    }
}
