package com.barberpro.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/** Copia el logo elegido por el usuario al almacenamiento privado de la app. */
object LogoStore {
    fun import(context: Context, uri: Uri): String {
        val dir = File(context.filesDir, "logos").apply { mkdirs() }
        val dest = File(dir, "logo_${System.currentTimeMillis()}.jpg")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("No se pudo leer la imagen")
        input.use { ins ->
            dest.outputStream().use { out -> ins.copyTo(out) }
        }
        return dest.absolutePath
    }

    /** Carga el logo limitando el tamaño en memoria (para previsualización e impresión). */
    fun loadScaled(path: String?, maxPx: Int = 576): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxPx && bounds.outHeight / (sample * 2) >= maxPx) {
                sample *= 2
            }
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Exception) {
            null
        }
    }
}
