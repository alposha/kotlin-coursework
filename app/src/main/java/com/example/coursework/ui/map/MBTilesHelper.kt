package com.example.coursework.ui.map

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object MBTilesHelper {
    private const val TAG = "MBTilesHelper"
    private const val MBTILES_FILENAME = "moscow.mbtiles"

    fun copyMBTilesToStorage(context: Context): String? {
        try {
            val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
            val outputFile = File(outputDir, MBTILES_FILENAME)

            // Check if file already exists
            if (outputFile.exists()) {
                Log.d(TAG, "MBTiles file already exists at: ${outputFile.absolutePath}")
                return outputFile.absolutePath
            }

            Log.d(TAG, "Copying MBTiles from assets to: ${outputFile.absolutePath}")

            // Copy file from assets
            context.assets.open(MBTILES_FILENAME).use { input ->
                FileOutputStream(outputFile).use { output ->
                    input.copyTo(output)
                }
            }

            Log.d(TAG, "MBTiles file copied successfully. Size: ${outputFile.length()} bytes")
            return outputFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Error copying MBTiles file", e)
            return null
        }
    }

    fun getMBTilesPath(context: Context): String? {
        val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
        val file = File(outputDir, MBTILES_FILENAME)
        return if (file.exists()) file.absolutePath else null
    }
}
