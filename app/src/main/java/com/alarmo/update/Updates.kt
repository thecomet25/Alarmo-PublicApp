package com.alarmo.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.alarmo.data.AppSettings
import com.alarmo.data.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks GitHub for a newer build. This is the app's only network use: it asks the public
 * repository's latest release for its build number, at most every few hours. Nothing about
 * the phone or its alarms is sent.
 */
object Updates {
    private const val REPO = "thecomet25/Alarmo-PublicApp"
    private const val LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    /** Always the newest build's APK. */
    const val DOWNLOAD = "https://github.com/$REPO/releases/latest/download/Alarmo.apk"
    private const val EVERY = 6 * 60 * 60 * 1000L

    fun installedBuild(context: Context): Int = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
    }.getOrDefault(0)

    fun available(context: Context, settings: Settings = AppSettings.current): Boolean =
        settings.latestBuild > installedBuild(context) && settings.latestBuild != settings.updateDismissed

    /** Looks up the newest build unless it was looked up recently ([force] to look anyway). */
    suspend fun check(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - AppSettings.current.updateCheckedAt < EVERY) return
        val latest = withContext(Dispatchers.IO) { runCatching { fetchLatest() }.getOrNull() } ?: return
        AppSettings.update { it.copy(latestBuild = latest, updateCheckedAt = now) }
    }

    private fun fetchLatest(): Int? {
        val conn = URL(LATEST).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "Alarmo")
        return try {
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            Regex("\"tag_name\"\\s*:\\s*\"build-(\\d+)\"").find(body)?.groupValues?.get(1)?.toIntOrNull()
        } finally {
            conn.disconnect()
        }
    }

    /** Opens the newest APK in the browser, which downloads it; tapping the download installs. */
    fun download(context: Context) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
