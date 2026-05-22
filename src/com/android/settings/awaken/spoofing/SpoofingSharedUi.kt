/*
 * SPDX-FileCopyrightText: Evolution X (adapted for AOSP 13 – no Compose)
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.awaken.spoofing

import android.app.ActivityManager
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import java.util.Locale

// ── Data class (tetap, digunakan oleh TrickyStoreAppSettings) ─────────────
data class AppListEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystem: Boolean,
    val isSelected: Boolean = false,
)

// ── Fungsi bantu ──────────────────────────────────────────────────────────
fun stopPackage(activityManager: ActivityManager?, pkg: String) {
    try {
        activityManager?.forceStopPackage(pkg)
    } catch (_: Exception) {}
}

fun killPackages(activityManager: ActivityManager?, packages: Set<String>) {
    packages.forEach { stopPackage(activityManager, it) }
}

fun filterInstalledApps(
    pm: PackageManager,
    showSystem: Boolean,
    targeted: Set<String>,
    hidden: Set<String> = emptySet(),
    extraFilter: ((ApplicationInfo) -> Boolean)? = null,
): List<ApplicationInfo> {
    val overlayPackages = pm.getInstalledPackages(0)
        .filter { it.overlayTarget != null }
        .map { it.packageName }
        .toSet()

    return pm.getInstalledApplications(PackageManager.GET_META_DATA)
        .filter { app ->
            if (app.packageName in overlayPackages) return@filter false
            if (app.packageName in hidden) return@filter false
            if (extraFilter != null && !extraFilter(app)) return@filter false
            val isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0
            if (isSystem && !showSystem && app.packageName !in targeted) return@filter false
            true
        }
}

fun targetedFirstComparator(
    pm: PackageManager,
    targeted: Set<String>,
): Comparator<ApplicationInfo> = compareBy(
    { app -> app.packageName !in targeted },
    { app -> pm.getApplicationLabel(app).toString().lowercase(Locale.getDefault()) },
)