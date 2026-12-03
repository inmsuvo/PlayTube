package com.suvo.playtube.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.suvo.playtube.MainActivity
import com.suvo.playtube.data.innertube.DeviceCodeSession
import com.suvo.playtube.data.innertube.DeviceTokenPollResult
import com.suvo.playtube.data.innertube.SuvoDeviceAuthClient
import com.suvo.playtube.ui.theme.LiquidIconButton
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebSignInScreen(
    onSignedIn: (String) -> Unit,
    onOAuthSignedIn: (accessToken: String, refreshToken: String) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDynamicPalette.current
    val authClient = remember { SuvoDeviceAuthClient() }

    var useWebFallback by remember { mutableStateOf(false) }
    var deviceSession by remember { mutableStateOf<DeviceCodeSession?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    var isWaitingForChrome by remember { mutableStateOf(false) }
    var isSignedInSuccess by remember { mutableStateOf(false) }
    var retryCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(useWebFallback, retryCounter) {
        if (useWebFallback) return@LaunchedEffect
        deviceSession = null
        authError = null
        isWaitingForChrome = false
        isSignedInSuccess = false

        val sessionResult = runCatching { authClient.requestDeviceCode() }
        if (sessionResult.isFailure) {
            authError = sessionResult.exceptionOrNull()?.message ?: "Could not start Google sign-in."
            return@LaunchedEffect
        }
        val session = sessionResult.getOrThrow()
        deviceSession = session

        var pollMs = (session.intervalSec * 1000L).coerceAtLeast(3000L)
        val deadline = System.currentTimeMillis() + session.expiresInSec * 1000L
        while (System.currentTimeMillis() < deadline) {
            delay(pollMs)
            when (val res = authClient.pollForToken(session)) {
                is DeviceTokenPollResult.Pending -> Unit
                is DeviceTokenPollResult.SlowDown -> pollMs = (pollMs + 2000L).coerceAtMost(10_000L)
                is DeviceTokenPollResult.Expired -> {
                    authError = res.message
                    return@LaunchedEffect
                }
                is DeviceTokenPollResult.Error -> {
                    authError = res.message
                    return@LaunchedEffect
                }
                is DeviceTokenPollResult.Success -> {
                    isSignedInSuccess = true
                    onOAuthSignedIn(res.accessToken, res.refreshToken)
                    runCatching {
                        val backIntent = Intent(context, MainActivity::class.java).apply {
                            addFlags(
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                            )
                        }
                        val act = context as? android.app.Activity
                        if (act != null) {
                            act.startActivity(backIntent)
                        } else {
                            context.startActivity(backIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    delay(600L)
                    onClose()
                    return@LaunchedEffect
                }
            }
        }
        authError = "Code expired. Tap Retry."
    }

    fun launchChromeCustomTab(url: String): Boolean {
        val uri = Uri.parse(url)
        val colorParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(palette.surfaceLow.toArgb())
            .build()

        // 1. Try Chrome Custom Tab pinned to Chrome
        val chromeOpened = runCatching {
            val ct = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setShowTitle(true)
                .build()
            ct.intent.setPackage("com.android.chrome")
            ct.launchUrl(context, uri)
            true
        }.getOrDefault(false)
        if (chromeOpened) return true

        // 2. Try default Custom Tabs provider
        val defaultTabOpened = runCatching {
            val ct = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setShowTitle(true)
                .build()
            ct.launchUrl(context, uri)
            true
        }.getOrDefault(false)
        if (defaultTabOpened) return true

        // 3. Fallback to standard browser VIEW intent
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    // Consume touches on root so background screen never scrolls underneath
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidIconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onBackground)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Sign in",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            LiquidPillButton(
                label = if (useWebFallback) "Chrome" else "Web",
                icon = if (useWebFallback) Icons.Rounded.OpenInBrowser else Icons.Rounded.Language,
                active = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                onClick = { useWebFallback = !useWebFallback }
            )
        }

        if (!useWebFallback) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                SuvoGlassSurface(
                    cornerRadius = 28.dp,
                    elevated = true,
                    useAmbientBackdrop = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        when {
                            isSignedInSuccess -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Signed in",
                                    tint = Color(0xFF22C55E),
                                    modifier = Modifier.size(52.dp)
                                )
                                Text(
                                    text = "Signed in",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                            authError != null -> {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LiquidPillButton(
                                        label = "Retry",
                                        icon = Icons.Rounded.Refresh,
                                        active = true,
                                        onClick = { retryCounter++ }
                                    )
                                    LiquidPillButton(
                                        label = "Web Sign-In",
                                        icon = Icons.Rounded.Language,
                                        active = false,
                                        onClick = { useWebFallback = true }
                                    )
                                }
                            }
                            deviceSession == null -> {
                                CircularProgressIndicator(color = palette.primary)
                            }
                            else -> {
                                val session = deviceSession!!
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = session.userCode,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            letterSpacing = 3.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.primary
                                    )
                                    LiquidIconButton(
                                        size = 36.dp,
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Code", session.userCode))
                                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy",
                                            tint = palette.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                LiquidPillButton(
                                    label = if (isWaitingForChrome) "Open Chrome Again" else "Continue with Google",
                                    icon = Icons.Rounded.OpenInBrowser,
                                    active = true,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    onClick = {
                                        val opened = launchChromeCustomTab(session.fullVerificationUrl)
                                        if (opened) {
                                            isWaitingForChrome = true
                                        } else {
                                            Toast.makeText(context, "No browser found to open sign-in", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (isWaitingForChrome) {
                                    CircularProgressIndicator(
                                        color = palette.primary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            var captured by remember { mutableStateOf(false) }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString =
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (captured || url.isNullOrBlank()) return
                                if (url.contains("youtube.com")) {
                                    val cookie = CookieManager.getInstance().getCookie("https://www.youtube.com").orEmpty()
                                    if (cookie.contains("SAPISID=") || cookie.contains("__Secure-3PAPISID=")) {
                                        captured = true
                                        CookieManager.getInstance().flush()
                                        onSignedIn(cookie)
                                    }
                                }
                            }
                        }
                        loadUrl("https://accounts.google.com/ServiceLogin?service=youtube&passive=true&continue=https%3A%2F%2Fm.youtube.com%2F")
                    }
                }
            )
        }
    }
}
