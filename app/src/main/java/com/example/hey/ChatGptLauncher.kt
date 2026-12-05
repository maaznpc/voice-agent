package com.example.heykali

import android.content.Context
import android.content.Intent
import android.net.Uri

object ChatGptLauncher {
    private const val CHATGPT_PACKAGE = "com.openai.chatgpt"

    fun launch(context: Context): Boolean {
        try {
            val assist = Intent(Intent.ACTION_ASSIST).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(assist)
            return true
        } catch (_: Exception) { }

        try {
            val launch = context.packageManager
                .getLaunchIntentForPackage(CHATGPT_PACKAGE)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                } ?: throw IllegalStateException("ChatGPT not installed")
            context.startActivity(launch)
            return true
        } catch (_: Exception) { }

        return try {
            val store = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$CHATGPT_PACKAGE")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(store)
            true
        } catch (_: Exception) {
            false
        }
    }
}
