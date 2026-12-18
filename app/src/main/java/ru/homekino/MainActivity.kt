package ru.homekino

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = true
        web.webViewClient = WebViewClient()
        web.addJavascriptInterface(AppBridge(this), "AndroidBridge")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    class AppBridge(private val activity: Activity) {
        @JavascriptInterface
        fun get(address: String): String {
            var connection: HttpURLConnection? = null
            return try {
                val url = URL(address)
                require(url.protocol == "https" || url.protocol == "http") { "Разрешены только HTTP и HTTPS адреса" }
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12000
                    readTimeout = 20000
                    setRequestProperty("User-Agent", "HomeKino/0.2 Android")
                    setRequestProperty("Accept", "application/json, application/xml, text/xml, */*")
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (code !in 200..299) JSONObject().put("error", "HTTP $code: " + body.take(300)).toString()
                else JSONObject().put("body", body).toString()
            } catch (e: Exception) {
                JSONObject().put("error", e.message ?: "Ошибка соединения").toString()
            } finally {
                connection?.disconnect()
            }
        }

        @JavascriptInterface
        fun copy(value: String) {
            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Magnet", value))
        }
    }
}
