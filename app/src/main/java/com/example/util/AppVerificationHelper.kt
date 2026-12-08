package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

object AppVerificationHelper {
    const val ADMIN_EMAIL = "mrjaat88750@gmail.com"
    const val ADMIN_UNLIMITED_COINS = 999_999_999
    const val HOME_LISTING_COINS_COST = 220
    const val GROUP_ENTRY_COINS_COST = 80
    const val HOME_TEST_REWARD_COINS = 20
    const val ACTIVE_TEST_SECONDS_REQUIRED = 30
    const val GROUP_DURATION_DAYS = 14
    const val EARLY_BIRD_USER_LIMIT = 500
    const val EARLY_BIRD_BONUS_COINS = 300
    const val GROUP_COMPLETE_REWARD_COINS = 100
    const val GROUP_MISS_DAY_PENALTY_COINS = 20
    const val GROUP_LEAVE_PENALTY_COINS = 100

    fun isAdminEmail(email: String?): Boolean {
        return email?.trim().equals(ADMIN_EMAIL, ignoreCase = true)
    }

    fun formatCoinsDisplay(balance: Int, email: String?): String {
        return if (isAdminEmail(email)) "Unlimited ⚡" else "$balance ⚡"
    }

    fun formatCoinsText(balance: Int, email: String?): String {
        return if (isAdminEmail(email)) "Unlimited" else "$balance"
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank()) return false
        val pm = context.packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(cleanPkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(cleanPkg, 0)
            }
            true
        } catch (_: Exception) {
            runCatching { pm.getLaunchIntentForPackage(cleanPkg) != null }.getOrDefault(false)
        }
    }

    fun openPlayStore(context: Context, playStoreUrl: String): Boolean {
        val cleanUrl = playStoreUrl.trim()
        if (cleanUrl.isBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchInstalledApp(context: Context, packageName: String): Boolean {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isBlank()) return false
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(cleanPkg)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }
}
