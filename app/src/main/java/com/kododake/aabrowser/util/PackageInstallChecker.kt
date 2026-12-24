package com.kododake.aabrowser.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object PackageInstallChecker {

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return isPackageInstalled(packageName) { pkg ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkg, 0)
            }
        }
    }

    internal fun isPackageInstalled(
        packageName: String,
        lookup: (String) -> Any?
    ): Boolean {
        if (packageName.isBlank()) return false
        return try {
            lookup(packageName) != null
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
