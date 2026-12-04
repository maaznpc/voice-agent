package com.example.heykali

import android.content.Context
import org.vosk.Model
import java.io.File

object WakeWordDetectorFactory {
    private const val MODEL_ASSET_DIRECTORY = "vosk-model"
    private const val MODEL_CACHE_DIRECTORY = "vosk-model"

    fun create(context: Context): WakeWordDetector? = runCatching {
        val modelDirectory = File(context.filesDir, MODEL_CACHE_DIRECTORY)
        if (!File(modelDirectory, "conf/model.conf").exists()) {
            modelDirectory.deleteRecursively()
            copyAssetTree(context, MODEL_ASSET_DIRECTORY, modelDirectory)
        }
        VoskWakeWordDetector(Model(modelDirectory.absolutePath))
    }.getOrNull()

    private fun copyAssetTree(context: Context, assetPath: String, destination: File) {
        destination.mkdirs()
        val children = context.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            context.assets.open(assetPath).use { input ->
                destination.outputStream().use(input::copyTo)
            }
            return
        }
        children.forEach { child ->
            copyAssetTree(context, "$assetPath/$child", File(destination, child))
        }
    }
}
