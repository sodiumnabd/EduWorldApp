package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "AppUpdateChecker"
private const val LATEST_RELEASE_API = "https://api.github.com/repos/sodiumnabd/EduWorldApp/releases/latest"
private const val FALLBACK_APK_URL = "https://github.com/sodiumnabd/EduWorldApp/releases/latest/download/app-debug.apk"
private const val UPDATE_PREFS = "eduworld_update_prefs"
private const val KEY_DISMISSED_BUILD = "dismissed_build_number"

private val BUILD_TAG_REGEX = Regex("""debug-apk-build-(\d+)(?:-\d+)?""")

data class AppUpdateInfo(
    val buildNumber: Int,
    val tagName: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentBuild: Int, val latestBuild: Int) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {
    val currentBuildNumber: Int get() = BuildConfig.APP_BUILD_NUMBER
    val currentVersionLabel: String
        get() = if (BuildConfig.APP_BUILD_NUMBER > 0) {
            "v${BuildConfig.VERSION_NAME} (Build #${BuildConfig.APP_BUILD_NUMBER})"
        } else {
            "v${BuildConfig.VERSION_NAME} (Preview)"
        }

    fun isBuildDismissed(context: Context, buildNumber: Int): Boolean {
        val prefs = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_DISMISSED_BUILD, -1) == buildNumber
    }

    fun dismissBuild(context: Context, buildNumber: Int) {
        context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_DISMISSED_BUILD, buildNumber)
            .apply()
    }

    suspend fun checkForUpdate(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "EduWorld-Android/${BuildConfig.VERSION_NAME}")
            }
            val body = try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("Could not reach GitHub (HTTP $code).")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }

            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val title = json.optString("name").ifBlank { tagName }
            val releaseUrl = json.optString("html_url").ifBlank {
                "https://github.com/sodiumnabd/EduWorldApp/releases/latest"
            }
            val notes = json.optString("body").trim()
            val assets = json.optJSONArray("assets")
            var apkUrl = FALLBACK_APK_URL
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        apkUrl = url
                        break
                    }
                }
            }

            val remoteBuild = BUILD_TAG_REGEX.find(tagName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: return@withContext UpdateCheckResult.Error("Latest release tag is unrecognized.")

            val localBuild = BuildConfig.APP_BUILD_NUMBER
            if (remoteBuild > localBuild) {
                UpdateCheckResult.Available(
                    AppUpdateInfo(
                        buildNumber = remoteBuild,
                        tagName = tagName,
                        title = title,
                        notes = notes,
                        downloadUrl = apkUrl,
                        releasePageUrl = releaseUrl
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(currentBuild = localBuild, latestBuild = remoteBuild)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed: ${e.message}")
            UpdateCheckResult.Error("Could not check for updates. Check your internet connection.")
        }
    }

    fun openDownloadInBrowser(context: Context, url: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

@Composable
fun UpdateAvailableDialog(
    update: AppUpdateInfo,
    onDownload: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Update Available",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "${update.title} is ready to download.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Installed: ${AppUpdateChecker.currentVersionLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Latest: Build #${update.buildNumber} (${update.tagName})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (update.notes.isNotBlank()) {
                    Text(
                        text = update.notes.take(420),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                modifier = Modifier.testTag("update_download_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Download Update")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                modifier = Modifier.testTag("update_later_button")
            ) {
                Text("Later")
            }
        }
    )
}
