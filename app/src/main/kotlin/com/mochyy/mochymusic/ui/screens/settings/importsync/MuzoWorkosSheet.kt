// MuzoWorkosSheet.kt
// "Continue with Google or GitHub": the Muzo server's own WorkOS sign-in in a full-screen WebView. Muzo's login ignores
// return-address parameters and always lands on https://web.muzo.dpdns.org/#access_token=..&refresh_token=.. (or
// #auth_error=..), so the sheet catches that URL before it loads and hands it to MuzoWorkos. Google may refuse sign-in
// inside a WebView (disallowed_useragent); GitHub and email work.

package com.mochyy.mochymusic.ui.screens.settings.importsync

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.cloud.MuzoWorkosCore
import com.mochyy.mochymusic.muzo.cloud.WorkosCallbackResult

/** opens [loginUrl]; [onResult] gets the parsed return once, [onClose] runs on Close (cookies are cleared) */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MuzoWorkosSheet(loginUrl: String, onResult: (WorkosCallbackResult) -> Unit, onClose: () -> Unit) {
    val handled = remember { booleanArrayOf(false) }
    fun catchReturn(view: WebView?, url: String?): Boolean {
        val result = MuzoWorkosCore.parseWorkosCallback(url) ?: return false
        view?.stopLoading()
        if (!handled[0]) {
            handled[0] = true
            onResult(result)
        }
        return true
    }
    fun close() {
        CookieManager.getInstance().removeAllCookies(null)
        onClose()
    }
    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp)) {
                Text(
                    stringResource(R.string.muzo_workos_title),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Center),
                )
                TextButton(onClick = ::close, modifier = Modifier.align(Alignment.CenterEnd).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.muzo_workos_close), color = Color.White)
                }
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = chromeUserAgent(settings.userAgentString)
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                                catchReturn(view, request.url?.toString())
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                if (!catchReturn(view, url)) super.onPageStarted(view, url, favicon)
                            }
                        }
                        loadUrl(loginUrl)
                    }
                },
                onRelease = { it.stopLoading(); it.destroy() },
            )
        }
    }
}
