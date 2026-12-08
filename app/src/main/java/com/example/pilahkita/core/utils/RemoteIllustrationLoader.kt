package com.example.pilahkita.core.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Loads the app's public 3D PNG illustrations without blocking the UI thread.
 * If the optional local asset exists it is preferred; otherwise the image is downloaded
 * over HTTPS and cached. XML vector illustrations remain as immediate offline fallbacks.
 */
object RemoteIllustrationLoader {
    private val executor = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    fun load(context: Context, imageView: ImageView, url: String, assetName: String) {
        imageView.tag = url
        val appContext = context.applicationContext

        executor.execute {
            try {
                val cacheDirectory = File(appContext.cacheDir, "pilahkita-illustrations")
                    .apply { mkdirs() }
                val cachedFile = File(cacheDirectory, sha256(url) + ".png")

                if (!cachedFile.exists() || cachedFile.length() == 0L) {
                    val copiedFromAssets = copyBundledAssetIfPresent(
                        appContext,
                        assetName,
                        cachedFile
                    )
                    if (!copiedFromAssets) download(url, cachedFile)
                }

                if (cachedFile.exists() && cachedFile.length() > 0L) {
                    val bitmap = decodeForUi(cachedFile)
                    if (bitmap != null) {
                        mainHandler.post {
                            if (imageView.tag == url) imageView.setImageBitmap(bitmap)
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep the local XML drawable as a graceful offline fallback.
            }
        }
    }

    private fun copyBundledAssetIfPresent(
        context: Context,
        assetName: String,
        destination: File
    ): Boolean {
        val temporaryFile = File(destination.parentFile, destination.name + ".asset-part")
        return try {
            context.assets.open("illustrations/$assetName").use { input ->
                FileOutputStream(temporaryFile).use { output -> input.copyTo(output) }
            }
            replaceFile(temporaryFile, destination)
            true
        } catch (_: Exception) {
            if (temporaryFile.exists()) temporaryFile.delete()
            false
        }
    }

    private fun decodeForUi(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = if (bounds.outWidth > 700 || bounds.outHeight > 700) 2 else 1
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    private fun download(url: String, destination: File) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "PilahKita-Android/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val body = response.body ?: return
            val temporaryFile = File(destination.parentFile, destination.name + ".part")
            try {
                body.byteStream().use { input ->
                    FileOutputStream(temporaryFile).use { output -> input.copyTo(output) }
                }
                if (temporaryFile.length() > 0L) replaceFile(temporaryFile, destination)
            } finally {
                if (temporaryFile.exists()) temporaryFile.delete()
            }
        }
    }

    private fun replaceFile(source: File, destination: File) {
        if (destination.exists()) destination.delete()
        if (!source.renameTo(destination)) {
            source.copyTo(destination, overwrite = true)
            source.delete()
        }
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray())
        .joinToString("") { byte -> "%02x".format(byte) }
}
