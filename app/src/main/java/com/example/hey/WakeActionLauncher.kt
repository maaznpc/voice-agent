package com.example.heykali

import android.content.Context
import android.content.Intent

/**
 * Turns a wake-word hit into an action: launch ChatGPT first — its voice mode has
 * no supported public deep link, so opening the app is as far as Android allows —
 * then fall back to the voice assistant the user selected on the device.
 */
object WakeActionLauncher {
    private const val CHATGPT_PACKAGE = "com.openai.chatgpt"

    sealed interface WakeAction {
        data object OpenedChatGpt : WakeAction
        data object OpenedAssistant : WakeAction
        data class TapToOpen(val launchIntent: Intent) : WakeAction
        data object Unavailable : WakeAction
    }

    fun launchWakeTarget(context: Context): WakeAction {
        chatGptIntent(context)?.let { intent ->
            if (startFromBackground(context, intent)) return WakeAction.OpenedChatGpt
            return WakeAction.TapToOpen(intent)
        }
        assistantIntent(context)?.let { intent ->
            if (startFromBackground(context, intent)) return WakeAction.OpenedAssistant
            return WakeAction.TapToOpen(intent)
        }
        return WakeAction.Unavailable
    }

    private fun chatGptIntent(context: Context): Intent? =
        context.packageManager.getLaunchIntentForPackage(CHATGPT_PACKAGE)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun assistantIntent(context: Context): Intent? {
        val pm = context.packageManager
        val hasAssistantHandler =
            pm.resolveActivity(Intent(Intent.ACTION_VOICE_COMMAND), 0) != null ||
                pm.resolveActivity(Intent(Intent.ACTION_ASSIST), 0) != null
        if (!hasAssistantHandler) return null
        return Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun startFromBackground(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        // Android 10+ blocks background activity starts; the service then
        // surfaces the same launch as a tap-to-open notification.
        false
    }
}
