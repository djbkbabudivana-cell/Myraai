package com.myra.ai

import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.util.Locale

class MyraDeviceController(private val context: Context) {

    fun execute(command: String): String? {
        val text = command.trim().lowercase(Locale.ROOT)

        val settingsAction = if (
            listOf("settings", "setting", "सेटिंग", "खोलो", "खोल", "open", "खोल दो")
                .none { text.contains(it) }
        ) null else when {
            text.contains("wifi") ||
            text.contains("वाईफाई") ||
            text.contains("वाई-फाई") ->
                Settings.ACTION_WIFI_SETTINGS

            text.contains("bluetooth") ||
            text.contains("ब्लूटूथ") ->
                Settings.ACTION_BLUETOOTH_SETTINGS

            text.contains("location settings") ||
            text.contains("लोकेशन सेटिंग") ||
            text.contains("स्थान सेटिंग") ->
                Settings.ACTION_LOCATION_SOURCE_SETTINGS

            text.contains("sound settings") ||
            text.contains("आवाज की सेटिंग") ||
            text.contains("साउंड सेटिंग") ->
                Settings.ACTION_SOUND_SETTINGS

            text.contains("display settings") ||
            text.contains("डिस्प्ले सेटिंग") ->
                Settings.ACTION_DISPLAY_SETTINGS

            text.contains("airplane settings") ||
            text.contains("एयरप्लेन सेटिंग") ->
                Settings.ACTION_AIRPLANE_MODE_SETTINGS

            else -> null
        }

        if (settingsAction != null) {
            return try {
                context.startActivity(
                    Intent(settingsAction).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK
                    )
                )
                "आपकी मांगी गई Settings खोल दी गई हैं।"
            } catch (e: Exception) {
                "Settings नहीं खुल सकीं: ${e.message}"
            }
        }

        val triggers = listOf(
            "खोलो", "खोल", "open", "start", "launch",
            "चलाओ", "chalao"
        )

        if (triggers.none { text.contains(it) }) return null

        val appName = text
            .replace("खोलो", "")
            .replace("खोल", "")
            .replace("open", "")
            .replace("start", "")
            .replace("launch", "")
            .replace("चलाओ", "")
            .replace("chalao", "")
            .replace("myra", "")
            .trim()

        if (appName.isBlank()) return null

        val aliases = when {
            appName.contains("कैमरा") ||
            appName.contains("camera") ->
                listOf("camera", "कैमरा")

            appName.contains("कैलकुलेटर") ||
            appName.contains("calculator") ->
                listOf("calculator", "कैलकुलेटर")

            appName.contains("यूट्यूब") ||
            appName.contains("youtube") ->
                listOf("youtube", "यूट्यूब")

            appName.contains("व्हाट्सएप") ||
            appName.contains("whatsapp") ->
                listOf("whatsapp", "व्हाट्सएप")

            else -> listOf(appName)
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val match = context.packageManager
            .queryIntentActivities(launcherIntent, 0)
            .firstOrNull { info ->
                val label = info.loadLabel(context.packageManager)
                    .toString()
                    .lowercase(Locale.ROOT)

                aliases.any { alias ->
                    label.contains(alias)
                }
            } ?: return "माफ़ कीजिए, यह ऐप नहीं मिला।"

        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return "इस ऐप को खोलना संभव नहीं है।"

        return try {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            "आपका ऐप खोल दिया गया है।"
        } catch (e: Exception) {
            "ऐप नहीं खुल सका: ${e.message}"
        }
    }
}
