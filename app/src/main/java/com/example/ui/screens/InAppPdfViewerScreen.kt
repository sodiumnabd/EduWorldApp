package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

private const val MAX_PDF_BYTES = 40 * 1024 * 1024 // 40 MB safety limit
private const val MAX_REDIRECTS = 6

private val GOOGLE_DRIVE_FILE_REGEX = Regex("""drive\.google\.com/(?:file/d/|open\?id=|uc\?(?:.*&)?id=)([a-zA-Z0-9_-]{15,})""")
private val GOOGLE_DRIVE_VIEW_REGEX = Regex("""/file/d/([a-zA-Z0-9_-]{15,})""")

private fun extractGoogleDriveFileId(rawUrl: String): String? {
    val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return null
    val host = uri.host?.lowercase().orEmpty()
    if (!host.contains("drive.google.com") && !host.contains("docs.google.com")) return null
    val pathMatch = GOOGLE_DRIVE_VIEW_REGEX.find(uri.path.orEmpty())?.groupValues?.getOrNull(1)
    if (!pathMatch.isNullOrBlank()) return pathMatch
    val idParam = uri.getQueryParameter("id")
    if (!idParam.isNullOrBlank() && idParam.length >= 15) return idParam
    return GOOGLE_DRIVE_FILE_REGEX.find(rawUrl)?.groupValues?.getOrNull(1)
}

private fun resolveDirectPdfUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    val driveId = extractGoogleDriveFileId(trimmed)
    if (driveId != null) {
        return "https://drive.google.com/uc?export=download&id=$driveId"
    }
    if (trimmed.contains("dropbox.com", ignoreCase = true)) {
        return when {
            trimmed.contains("dl=0") -> trimmed.replace("dl=0", "dl=1")
            trimmed.contains("dl=1") -> trimmed
            trimmed.contains("?") -> "$trimmed&dl=1"
            else -> "$trimmed?dl=1"
        }
    }
    if (trimmed.contains("github.com/", ignoreCase = true) && trimmed.contains("/blob/", ignoreCase = true)) {
        return trimmed
            .replace("://github.com/", "://raw.githubusercontent.com/")
            .replace("/blob/", "/")
    }
    return trimmed
}

private fun resolveEmbeddedViewerUrl(originalUrl: String): String {
    val driveId = extractGoogleDriveFileId(originalUrl)
    if (driveId != null) {
        return "https://drive.google.com/file/d/$driveId/preview"
    }
    val encoded = URLEncoder.encode(originalUrl, "UTF-8")
    return "https://docs.google.com/gview?embedded=true&url=$encoded"
}

private fun fileLooksLikePdf(file: File): Boolean {
    if (!file.exists() || file.length() < 8L) return false
    return runCatching {
        FileInputStream(file).use { input ->
            val header = ByteArray(1024)
            val count = input.read(header)
            if (count < 5) return false
            val text = String(header, 0, count, Charsets.ISO_8859_1)
            text.contains("%PDF-")
        }
    }.getOrDefault(false)
}

private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
    var currentUrl = startUrl
    repeat(MAX_REDIRECTS) {
        val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            setRequestProperty("Accept", "application/pdf,application/octet-stream,*/*")
        }
        val code = conn.responseCode
        if (code in 300..399) {
            val location = conn.getHeaderField("Location")
            conn.disconnect()
            if (location.isNullOrBlank()) {
                throw IllegalStateException("Redirect returned without a target URL.")
            }
            currentUrl = URL(URL(currentUrl), location).toString()
        } else {
            return conn
        }
    }
    throw IllegalStateException("Too many redirects while loading document.")
}

private sealed class PdfLoadOutcome {
    data class NativePdf(val file: File) : PdfLoadOutcome()
    data class FallbackWeb(val webUrl: String, val reason: String) : PdfLoadOutcome()
}

/**
 * In-app PDF viewer built on Android's native PdfRenderer with seamless in-app WebView fallback
 * for Google Drive links, web document readers, and encoded/non-standard PDFs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppPdfViewerScreen(
    title: String,
    pdfUrl: String,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val normalizedUrl = remember(pdfUrl) { pdfUrl.trim() }
    var retryTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var fallbackWebUrl by remember { mutableStateOf<String?>(null) }

    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val rendererHolder = remember { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { rendererHolder.value?.second?.close() }
            runCatching { rendererHolder.value?.first?.close() }
            rendererHolder.value = null
            pageBitmap?.recycle()
        }
    }

    LaunchedEffect(normalizedUrl, retryTick) {
        isLoading = true
        errorMessage = null
        fallbackWebUrl = null
        pageBitmap = null
        pageCount = 0
        runCatching { rendererHolder.value?.second?.close() }
        runCatching { rendererHolder.value?.first?.close() }
        rendererHolder.value = null

        if (!normalizedUrl.startsWith("https://", ignoreCase = true) &&
            !normalizedUrl.startsWith("http://", ignoreCase = true)
        ) {
            errorMessage = "Please provide a valid HTTP or HTTPS PDF link."
            isLoading = false
            return@LaunchedEffect
        }

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val downloadUrl = resolveDirectPdfUrl(normalizedUrl)
                val cacheDir = File(context.cacheDir, "eduworld_pdf_cache").apply { mkdirs() }
                val hash = MessageDigest.getInstance("SHA-256")
                    .digest(downloadUrl.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                    .take(24)
                val target = File(cacheDir, "$hash.pdf")

                if (target.exists() && retryTick == 0 && fileLooksLikePdf(target)) {
                    return@runCatching PdfLoadOutcome.NativePdf(target)
                }

                // Clear any previously cached non-PDF HTML file
                if (target.exists() && !fileLooksLikePdf(target)) {
                    runCatching { target.delete() }
                }

                val conn = openFollowingRedirects(downloadUrl)
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@runCatching PdfLoadOutcome.FallbackWeb(
                            webUrl = resolveEmbeddedViewerUrl(normalizedUrl),
                            reason = "HTTP $code"
                        )
                    }
                    val contentType = conn.contentType?.lowercase().orEmpty()
                    if (contentType.contains("text/html")) {
                        return@runCatching PdfLoadOutcome.FallbackWeb(
                            webUrl = if (extractGoogleDriveFileId(normalizedUrl) != null) {
                                resolveEmbeddedViewerUrl(normalizedUrl)
                            } else {
                                normalizedUrl
                            },
                            reason = "HTML viewer page"
                        )
                    }

                    val temp = File(cacheDir, "$hash.tmp")
                    conn.inputStream.use { input ->
                        FileOutputStream(temp).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                total += read
                                if (total > MAX_PDF_BYTES) {
                                    throw IllegalStateException("PDF exceeds 40 MB limit.")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }

                    if (!fileLooksLikePdf(temp)) {
                        runCatching { temp.delete() }
                        return@runCatching PdfLoadOutcome.FallbackWeb(
                            webUrl = if (extractGoogleDriveFileId(normalizedUrl) != null) {
                                resolveEmbeddedViewerUrl(normalizedUrl)
                            } else {
                                resolveEmbeddedViewerUrl(normalizedUrl)
                            },
                            reason = "Non-PDF response"
                        )
                    }

                    if (target.exists()) target.delete()
                    val moved = temp.renameTo(target)
                    if (!moved) {
                        temp.copyTo(target, overwrite = true)
                        runCatching { temp.delete() }
                    }
                    PdfLoadOutcome.NativePdf(target)
                } finally {
                    conn.disconnect()
                }
            }
        }

        result.onSuccess { outcome ->
            when (outcome) {
                is PdfLoadOutcome.NativePdf -> {
                    try {
                        val pfd = ParcelFileDescriptor.open(outcome.file, ParcelFileDescriptor.MODE_READ_ONLY)
                        val renderer = PdfRenderer(pfd)
                        if (renderer.pageCount <= 0) {
                            renderer.close()
                            pfd.close()
                            fallbackWebUrl = resolveEmbeddedViewerUrl(normalizedUrl)
                        } else {
                            rendererHolder.value = pfd to renderer
                            pageCount = renderer.pageCount
                            currentPage = 0
                        }
                    } catch (_: Exception) {
                        runCatching { outcome.file.delete() }
                        fallbackWebUrl = resolveEmbeddedViewerUrl(normalizedUrl)
                    }
                }
                is PdfLoadOutcome.FallbackWeb -> {
                    fallbackWebUrl = outcome.webUrl
                }
            }
            isLoading = false
        }.onFailure { err ->
            val msg = err.localizedMessage.orEmpty()
            if (msg.contains("40 MB")) {
                errorMessage = msg
            } else {
                fallbackWebUrl = if (extractGoogleDriveFileId(normalizedUrl) != null) {
                    resolveEmbeddedViewerUrl(normalizedUrl)
                } else {
                    resolveEmbeddedViewerUrl(normalizedUrl)
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(rendererHolder.value, currentPage) {
        val renderer = rendererHolder.value?.second ?: return@LaunchedEffect
        if (currentPage !in 0 until renderer.pageCount) return@LaunchedEffect
        scale = 1f
        offset = Offset.Zero
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                synchronized(renderer) {
                    renderer.openPage(currentPage).use { page ->
                        val maxWidth = 1440
                        val ratio = maxWidth.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetW = maxWidth
                        val targetH = (page.height * ratio).toInt().coerceIn(200, 3200)
                        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }.getOrNull()
        }
        val previous = pageBitmap
        pageBitmap = rendered
        if (previous != null && previous != rendered) previous.recycle()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pdf_viewer_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (fallbackWebUrl != null) "Document Viewer" else "PDF Viewer",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = title.ifBlank { "Document" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (fallbackWebUrl == null && scale > 1.05f) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            modifier = Modifier.testTag("pdf_reset_zoom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomOutMap,
                                contentDescription = "Reset zoom"
                            )
                        }
                    }
                    if (fallbackWebUrl == null && normalizedUrl.startsWith("http", ignoreCase = true)) {
                        IconButton(
                            onClick = { fallbackWebUrl = resolveEmbeddedViewerUrl(normalizedUrl) },
                            modifier = Modifier.testTag("pdf_web_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInBrowser,
                                contentDescription = "Open in web document viewer"
                            )
                        }
                    }
                    IconButton(
                        onClick = { retryTick++ },
                        modifier = Modifier.testTag("pdf_reload_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload PDF"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!isLoading && errorMessage == null && fallbackWebUrl == null && pageCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (currentPage > 0) currentPage-- },
                            enabled = currentPage > 0,
                            modifier = Modifier.testTag("pdf_prev_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous page"
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Page ${currentPage + 1} of $pageCount",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = { if (currentPage < pageCount - 1) currentPage++ },
                            enabled = currentPage < pageCount - 1,
                            modifier = Modifier.testTag("pdf_next_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next page"
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading PDF…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                fallbackWebUrl != null -> {
                    PdfFallbackWebView(
                        url = fallbackWebUrl!!,
                        originalUrl = normalizedUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                errorMessage != null -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { retryTick++ },
                                modifier = Modifier.testTag("pdf_retry_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                            if (normalizedUrl.startsWith("http", ignoreCase = true)) {
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        fallbackWebUrl = resolveEmbeddedViewerUrl(normalizedUrl)
                                    },
                                    modifier = Modifier.testTag("pdf_open_web_fallback_button")
                                ) {
                                    Text("Web Viewer")
                                }
                            }
                        }
                    }
                }
                pageBitmap != null -> {
                    val bmp = pageBitmap!!
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF Page ${currentPage + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .pointerInput(currentPage) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    offset = if (newScale > 1f) {
                                        Offset(
                                            x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                            y = (offset.y + pan.y).coerceIn(-900f, 900f)
                                        )
                                    } else Offset.Zero
                                }
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PdfFallbackWebView(
    url: String,
    originalUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var progress by remember { mutableIntStateOf(0) }
    var webError by remember { mutableStateOf<String?>(null) }
    var activeUrl by remember(url) { mutableStateOf(url) }
    var retryTick by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val safeDestroy: (WebView?) -> Unit = { wv ->
        if (wv != null) {
            runCatching {
                wv.stopLoading()
                wv.onPause()
                wv.loadUrl("about:blank")
                wv.clearHistory()
                wv.removeAllViews()
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
        }
    }

    DisposableEffect(activeUrl, retryTick, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching { webViewRef?.onPause() }
                Lifecycle.Event.ON_RESUME -> runCatching { webViewRef?.onResume() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val wv = webViewRef
            webViewRef = null
            safeDestroy(wv)
        }
    }

    Column(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (webError != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = webError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            webError = null
                            retryTick++
                        }) {
                            Text("Retry")
                        }
                        if (activeUrl != originalUrl) {
                            OutlinedButton(onClick = {
                                webError = null
                                activeUrl = originalUrl
                                retryTick++
                            }) {
                                Text("Load Direct")
                            }
                        }
                    }
                }
            }
        } else {
            key(activeUrl, retryTick) {
                AndroidView(
                    factory = {
                        WebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                builtInZoomControls = true
                                displayZoomControls = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                    progress = 100
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        webError = "Could not load document: ${error?.description ?: "Network error"}"
                                    }
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    return scheme != "https" && scheme != "http"
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    val dead = webViewRef ?: view
                                    webViewRef = null
                                    safeDestroy(dead)
                                    webError = "Document viewer stopped unexpectedly. Tap Retry to reload."
                                    return true
                                }
                            }
                            loadUrl(activeUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
