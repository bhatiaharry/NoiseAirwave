package com.yoyoh.noiseairwave.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

/** An installed app the user can pick as the "media app" to launch on connect. */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isMediaApp: Boolean,
)

/**
 * Lists launchable apps so the user can choose which one to start when the headphones connect.
 * Apps that look like media players are surfaced first.
 */
class AppRepository(private val context: Context) {

    fun loadApps(): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val mediaIntent = Intent(Intent.ACTION_VIEW).setType("audio/*")

        val mediaPackages = runCatching {
            pm.queryIntentActivities(mediaIntent, PackageManager.MATCH_ALL)
                .map { it.activityInfo.packageName }
                .toSet()
        }.getOrDefault(emptySet())

        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName }
            .distinct()

        return resolved.map { packageName ->
            val appInfo = runCatching { pm.getApplicationInfo(packageName, 0) }.getOrNull()
            val label = runCatching { pm.getApplicationLabel(appInfo!!).toString() }.getOrDefault(packageName)
            val isMedia = packageName in mediaPackages ||
                MEDIA_KEYWORDS.any { label.contains(it, ignoreCase = true) }
            InstalledApp(
                packageName = packageName,
                label = label,
                icon = runCatching { pm.getApplicationIcon(packageName) }.getOrNull(),
                isMediaApp = isMedia,
            )
        }.sortedWith(
            compareByDescending<InstalledApp> { it.isMediaApp }.thenBy { it.label.lowercase() },
        )
    }

    private companion object {
        val MEDIA_KEYWORDS = listOf(
            "music", "media", "player", "audio", "radio", "podcast",
            "youtube", "spotify", "soundcloud", "deezer", "tidal", "amazon music",
        )
    }
}
