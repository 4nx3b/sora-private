// MuzoWorkosSheet.kt
// The Muzo server's own sign-in page (WorkOS AuthKit: Google, GitHub or email) in an in-app WebView. The callback hands
// the session over by redirecting to the Muzo web app with #access_token=..&refresh_token=.., an https page rather than
// an app link, so the redirect is caught here before it loads and handed to MuzoWorkos.finish().

package com.mochyy.mochymusic.ui.screens.settings.importsync

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoWorkos
import com.mochyy.mochymusic.muzo.MuzoWorkosCore
import com.mochyy.mochymusic.muzo.muzoBackendUrl
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MuzoWorkosSheet(onDismiss: () -> Unit, onSignedIn: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loginUrl by remember { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    val handled = remember { AtomicBoolean(false) }

    LaunchedEffect(Unit) { loginUrl = MuzoWorkosCore.loginUrl(muzoBackendUrl(context)) }

    // true when the URL was the sign-in return (it is then not loaded)
    fun handle(target: String?): Boolean {
        val result = target?.let { MuzoWorkosCore.parseReturn(it) } ?: return false
        when (result) {
            is MuzoWorkosCore.Return.Tokens -> if (handled.compareAndSet(false, true)) {
                working = true
                problem = null
                scope.launch {
                    val error = MuzoWorkos.finish(context, result.access, result.refresh)
                    working = false
                    if (error == null) onSignedIn() else {
                        problem = error
                        handled.set(false)
                    }
                }
            }
            is MuzoWorkosCore.Return.Error -> {
                problem = result.message
                MuzoWorkos.report(result.message)
            }
        }
        return true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.muzo_workos_close))
                }
                Text(
                    stringResource(R.string.muzo_workos_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            if (working || loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            problem?.let {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        // sign-in pages refuse obvious embedded browsers
                        settings.userAgentString = settings.userAgentString.replace("; wv", "")
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                if (handle(request.url.toString())) return true
                                val scheme = request.url.scheme
                                return scheme != "http" && scheme != "https"
                            }

                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                loading = true
                                if (handle(url)) view.stopLoading()
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                loading = false
                                handle(url)
                            }
                        }
                    }
                },
                update = { view ->
                    val target = loginUrl
                    if (target != null && view.url == null) view.loadUrl(target)
                },
                onRelease = { it.destroy() },
            )
        }
    }
}
