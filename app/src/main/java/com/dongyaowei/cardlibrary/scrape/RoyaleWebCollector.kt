package com.dongyaowei.cardlibrary.scrape

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import java.lang.ref.WeakReference
import org.json.JSONObject

enum class ScrapeStage(
    val displayName: String,
    val relativePath: String,
    val scriptName: String,
) {
    SUMMARY("玩家概况", "cards/summary", "summary"),
    OVERVIEW("游戏数据", "", "overview"),
    LEVELS("卡牌等级", "cards/levels", "levels"),
    UPGRADES("升级明细", "cards/upgrades", "upgrades");

    val progress: Int get() = ordinal + 1
}

sealed interface CollectionEvent {
    data class Stage(
        val stage: ScrapeStage,
        val needsVerification: Boolean,
    ) : CollectionEvent

    data class Complete(
        val summary: String,
        val overview: String,
        val levels: String,
        val upgrades: String,
    ) : CollectionEvent

    data class Failed(val message: String) : CollectionEvent
}

class RoyaleWebCollector(
    context: Context,
    webView: WebView,
    private val tag: String,
    private val onEvent: (CollectionEvent) -> Unit,
) {
    private val appContext = context.applicationContext
    private val webViewRef = WeakReference(webView)
    private val handler = Handler(Looper.getMainLooper())
    private val parser = PageParser()
    private var stage = ScrapeStage.SUMMARY
    private var summaryResult: String? = null
    private var overviewResult: String? = null
    private var levelsResult: String? = null
    private var retryCount = 0
    private var cancelled = false

    init {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = false
            loadWithOverviewMode = false
            userAgentString = MOBILE_USER_AGENT
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (url.startsWith("https://royaleapi.com/")) {
                    scheduleInspection()
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (url.startsWith("https://royaleapi.com/")) {
                    scheduleInspection()
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                if (!request.isForMainFrame) return false
                val host = Uri.parse(request.url.toString()).host.orEmpty()
                return !(host == "royaleapi.com" || host.endsWith(".royaleapi.com"))
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (request.isForMainFrame && !cancelled) {
                    onEvent(CollectionEvent.Failed("网页加载失败：${error.description}"))
                }
            }
        }
    }

    fun start() {
        loadStage(ScrapeStage.SUMMARY)
    }

    fun cancel() {
        cancelled = true
        handler.removeCallbacksAndMessages(null)
    }

    private fun loadStage(nextStage: ScrapeStage) {
        stage = nextStage
        retryCount = 0
        onEvent(CollectionEvent.Stage(stage, needsVerification = false))
        val suffix = stage.relativePath.takeIf { it.isNotBlank() }?.let { "/$it" }.orEmpty()
        val url = "https://royaleapi.com/player/$tag$suffix"
        webViewRef.get()?.loadUrl(url)
    }

    private fun scheduleInspection(delayMillis: Long = 700L) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ inspectPage() }, delayMillis)
    }

    private fun inspectPage() {
        if (cancelled) return
        val webView = webViewRef.get() ?: return
        webView.evaluateJavascript(
            """
            (() => JSON.stringify({
              title: document.title || '',
              body: (document.body?.innerText || '').slice(0, 1400)
            }))()
            """.trimIndent(),
        ) { raw ->
            if (cancelled) return@evaluateJavascript
            val encoded = runCatching {
                org.json.JSONTokener(raw).nextValue() as String
            }.getOrNull().orEmpty()
            val pageInfo = runCatching { JSONObject(encoded) }.getOrNull()
            val title = pageInfo?.optString("title").orEmpty()
            val body = pageInfo?.optString("body").orEmpty()
            val challenge = CHALLENGE_MARKERS.any {
                title.contains(it, ignoreCase = true) || body.contains(it, ignoreCase = true)
            }

            if (challenge) {
                onEvent(CollectionEvent.Stage(stage, needsVerification = true))
                retryLimited()
                return@evaluateJavascript
            }

            val script = appContext.assets.open("scraper/${stage.scriptName}.js")
                .bufferedReader()
                .use { it.readText() }
            webView.evaluateJavascript(script) { result ->
                if (cancelled) return@evaluateJavascript
                if (result.isNullOrBlank() || result == "null") {
                    retryLimited()
                    return@evaluateJavascript
                }
                acceptResult(result)
            }
        }
    }

    private fun acceptResult(result: String) {
        val valid = runCatching {
            when (stage) {
                ScrapeStage.SUMMARY -> parser.parseSummary(result).name.isNotBlank()
                ScrapeStage.OVERVIEW -> parser.parseOverview(result).let {
                    it.totalGames.isNotBlank() || it.totalPlayTime.isNotBlank()
                }
                ScrapeStage.LEVELS -> parser.parseLevels(result).size >= MINIMUM_LEVEL_CARDS
                ScrapeStage.UPGRADES -> parser.parseUpgrades(result).isNotEmpty()
            }
        }.getOrDefault(false)
        if (!valid) {
            retryLimited()
            return
        }

        retryCount = 0
        onEvent(CollectionEvent.Stage(stage, needsVerification = false))
        when (stage) {
            ScrapeStage.SUMMARY -> {
                summaryResult = result
                loadStage(ScrapeStage.OVERVIEW)
            }

            ScrapeStage.OVERVIEW -> {
                overviewResult = result
                loadStage(ScrapeStage.LEVELS)
            }

            ScrapeStage.LEVELS -> {
                levelsResult = result
                loadStage(ScrapeStage.UPGRADES)
            }

            ScrapeStage.UPGRADES -> {
                val summary = summaryResult
                val overview = overviewResult
                val levels = levelsResult
                if (summary == null || overview == null || levels == null) {
                    onEvent(CollectionEvent.Failed("页面数据不完整，请重试"))
                } else {
                    onEvent(CollectionEvent.Complete(summary, overview, levels, result))
                }
            }
        }
    }

    private fun retryLimited() {
        retryCount += 1
        if (retryCount > MAX_RETRIES) {
            onEvent(CollectionEvent.Failed("数据读取超时，请完成网页验证后重试"))
            return
        }
        if (stage == ScrapeStage.LEVELS) {
            webViewRef.get()?.evaluateJavascript(
                "window.scrollBy(0, Math.max(window.innerHeight, 600));",
                null,
            )
        }
        scheduleInspection(delayMillis = if (retryCount < 4) 900L else 2_000L)
    }

    private companion object {
        const val MAX_RETRIES = 60
        const val MINIMUM_LEVEL_CARDS = 100
        const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) " +
                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/157.0.0.0 Mobile Safari/537.36"
        val CHALLENGE_MARKERS = listOf(
            "请稍候",
            "Just a moment",
            "正在进行安全验证",
            "安全验证",
            "Verify you are human",
            "Enable JavaScript and cookies",
        )
    }
}
