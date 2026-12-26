package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.IntentHelpers
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleTrafficWebMap(
    latitude: Double,
    longitude: Double,
    zoom: Int = 14,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    val url = remember(latitude, longitude, zoom) {
        val fLat = String.format(Locale.US, "%.6f", latitude)
        val fLng = String.format(Locale.US, "%.6f", longitude)
        "https://www.google.com/maps/@$fLat,$fLng,${zoom}z/data=!5m1!1e1"
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val reqUrl = request?.url?.toString().orEmpty()
                            return !(reqUrl.startsWith("https://www.google.com/maps") ||
                                reqUrl.startsWith("https://maps.google.com") ||
                                reqUrl.startsWith("https://consent.google.com") ||
                                reqUrl.startsWith("https://accounts.google.com"))
                        }
                    }
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url && webView.tag != url) {
                    webView.tag = url
                    webView.loadUrl(url)
                }
            }
        )

        if (isLoading) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                tonalElevation = 4.dp,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Google Maps লাইভ ট্রাফিক লোড হচ্ছে…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Quick native Google Maps app launch button
        FilledTonalButton(
            onClick = { IntentHelpers.openGoogleMapsTraffic(context, latitude, longitude, zoom) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 128.dp, end = 12.dp)
                .testTag("open_native_google_traffic_button")
        ) {
            Icon(Icons.Filled.Traffic, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("অ্যাপে খুলুন", maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
        }
    }
}
