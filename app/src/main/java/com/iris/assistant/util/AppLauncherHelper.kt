package com.iris.assistant.util

import android.content.Context
import android.content.Intent

object AppLauncherHelper {
    private val aliases = mapOf(
        "تقویم" to "calendar", "واتساپ" to "whatsapp", "وا تس اپ" to "whatsapp",
        "اینستاگرام" to "instagram", "اینستا" to "instagram", "تلگرام" to "telegram",
        "یوتیوب" to "youtube", "گوگل مپ" to "maps", "نقشه" to "maps",
        "دوربین" to "camera", "گالری" to "gallery", "عکس" to "gallery",
        "مخاطبین" to "contacts", "مرورگر" to "chrome", "کروم" to "chrome",
        "تنظیمات" to "settings", "ساعت" to "clock", "ماشین حساب" to "calculator",
        "پیامک" to "messaging"
    )

    private val knownPackages = mapOf(
        "whatsapp" to "com.whatsapp",
        "instagram" to "com.instagram.android",
        "telegram" to "org.telegram.messenger",
        "youtube" to "com.google.android.youtube",
        "maps" to "com.google.android.apps.maps",
        "chrome" to "com.android.chrome",
        "settings" to "com.android.settings",
        "calculator" to "com.google.android.calculator",
        "messaging" to "com.google.android.apps.messaging"
    )

    /** Returns true only when one unambiguous launcher activity is found and launched. */
    fun open(context: Context, appNameRaw: String): Boolean {
        val pm = context.packageManager
        val appName = normalize(appNameRaw)
        if (appName.isBlank()) return false

        val aliasEntry = aliases.entries.firstOrNull { normalize(it.key) == appName }
            ?: aliases.entries.firstOrNull { appName.contains(normalize(it.key)) }
        val alias = aliasEntry?.value

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val candidates = pm.queryIntentActivities(launcherIntent, 0)
        if (candidates.isEmpty()) return false

        val exactKnownPackage = alias?.let { knownPackages[it] }
            ?.let { pkg -> candidates.firstOrNull { it.activityInfo.packageName == pkg } }
        val exactLabelMatches = candidates.filter { normalize(it.loadLabel(pm).toString()) == appName }
        val aliasMatches = if (alias == null) emptyList() else candidates.filter { info ->
            normalize(info.loadLabel(pm).toString()).contains(normalize(alias)) ||
                info.activityInfo.packageName.contains(alias, ignoreCase = true)
        }
        val partialMatches = candidates.filter { info ->
            normalize(info.loadLabel(pm).toString()).contains(appName) ||
                info.activityInfo.packageName.contains(appName, ignoreCase = true)
        }

        val selected = exactKnownPackage
            ?: exactLabelMatches.distinctBy { it.activityInfo.packageName }.singleOrNull()
            ?: (if (aliasMatches.isNotEmpty()) aliasMatches else partialMatches)
                .distinctBy { it.activityInfo.packageName }.singleOrNull()
            ?: return false

        val launchIntent = pm.getLaunchIntentForPackage(selected.activityInfo.packageName)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return false
        context.startActivity(launchIntent)
        return true
    }

    private fun normalize(value: String): String = value.trim().lowercase()
        .replace('ي', 'ی').replace('ك', 'ک')
        .replace(Regex("\\s+"), " ")
}
