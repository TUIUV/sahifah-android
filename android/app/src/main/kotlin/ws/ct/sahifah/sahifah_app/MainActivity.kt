package ws.ct.sahifah.sahifah_app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.StandardMessageCodec
import io.flutter.plugin.platform.PlatformView
import io.flutter.plugin.platform.PlatformViewFactory
import org.json.JSONObject

class MainActivity : FlutterActivity() {
    private var webViewRef: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        NotificationScheduler.rescheduleAll(this)
    }

    override fun onResume() {
        super.onResume()
        pushNativeCountToWeb()
    }

    private fun pushNativeCountToWeb() {
        val wv = webViewRef ?: return
        val day = SahifahStore.todayKey()
        val count = SahifahStore.getTodayCount(this)
        wv.post {
            wv.evaluateJavascript("window.SahifahApp && window.SahifahApp.applyNativeCount('$day', $count);", null)
        }
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        flutterEngine.platformViewsController.registry.registerViewFactory(
            "sahifah_webview",
            SahifahWebViewFactory(this) { wv -> webViewRef = wv }
        )

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "ws.ct.sahifah/app")
            .setMethodCallHandler { call, result ->
                if (call.method == "onBackPressed") {
                    val wv = webViewRef
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                        result.success(true)
                    } else {
                        result.success(false)
                    }
                } else {
                    result.notImplemented()
                }
            }
    }
}

class SahifahWebViewFactory(
    private val ctx: Context,
    private val onReady: (WebView) -> Unit
) : PlatformViewFactory(StandardMessageCodec.INSTANCE) {
    override fun create(context: Context, viewId: Int, args: Any?): PlatformView {
        return SahifahWebView(ctx, onReady)
    }
}

@SuppressLint("SetJavaScriptEnabled")
class SahifahWebView(
    private val ctx: Context,
    onReady: (WebView) -> Unit
) : PlatformView {

    private val webView = WebView(ctx).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val day = SahifahStore.todayKey()
                val count = SahifahStore.getTodayCount(ctx)
                view?.evaluateJavascript("window.SahifahApp && window.SahifahApp.applyNativeCount('$day', $count);", null)
            }
        }
        addJavascriptInterface(SahifahJsBridge(ctx), "SahifahBridge")
        loadUrl("file:///android_asset/flutter_assets/assets/sahifah.html")
    }

    init {
        onReady(webView)
    }

    override fun getView(): View = webView
    override fun dispose() {}
}

class SahifahJsBridge(private val ctx: Context) {
    @JavascriptInterface
    fun postMessage(raw: String) {
        try {
            val obj = JSONObject(raw)
            when (obj.optString("type")) {
                "sync" -> {
                    val day = obj.optString("day", SahifahStore.todayKey())
                    val webCount = obj.optInt("todayCount", 0)
                    val nativeCount = SahifahStore.getTodayCount(ctx)
                    val mergedCount = maxOf(webCount, nativeCount)
                    val slogansArr = obj.optJSONArray("notifSlogans")?.toString() ?: "[]"
                    SahifahStore.saveFromWeb(
                        ctx = ctx,
                        day = day,
                        todayCount = mergedCount,
                        goal = obj.optInt("goal", 100),
                        streak = obj.optInt("streak", 0),
                        dhikrText = obj.optString("dhikrText", "أستغفر الله"),
                        vib = obj.optBoolean("vib", true),
                        notifStreak = obj.optBoolean("notifStreak", true),
                        notifDhikr = obj.optBoolean("notifDhikr", true),
                        notifMode = obj.optString("notifMode", "interval"),
                        notifIntervalHrs = obj.optInt("notifIntervalHrs", 3),
                        notifStartHr = obj.optInt("notifStartHr", 11),
                        notifEndHr = obj.optInt("notifEndHr", 23),
                        slogansJson = slogansArr
                    )
                    SahifahWidgetProvider.refreshAll(ctx)
                    NotificationScheduler.rescheduleAll(ctx)
                }
                "test_notif" -> {
                    NotificationReceiver.showNotification(
                        ctx,
                        4003,
                        "صَحِيفَة",
                        "الإشعارات مفعّلة وتعمل بنجاح."
                    )
                }
            }
        } catch (_: Exception) {}
    }
}
