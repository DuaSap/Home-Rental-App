package com.example.fyp.common

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import com.example.fyp.BuildConfig
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.Executors

/** Image stored on Cloudinary. Only these two strings are saved in Firestore. */
data class UploadedImage(val url: String, val publicId: String)

/**
 * Uploads photos straight from the app to Cloudinary with an unsigned upload preset.
 * Configure cloudinary.cloudName and cloudinary.uploadPreset in local.properties.
 */
object CloudinaryUploader {

    private const val MAX_SIDE = 1280
    private const val JPEG_QUALITY = 80

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    val isConfigured: Boolean
        get() = BuildConfig.CLOUDINARY_CLOUD_NAME.isNotEmpty() &&
                BuildConfig.CLOUDINARY_UPLOAD_PRESET.isNotEmpty()

    /** Resizes, compresses and uploads [bitmap] into [folder]. Callback runs on the main thread. */
    fun upload(bitmap: Bitmap, folder: String, callback: (Result<UploadedImage>) -> Unit) {
        if (!isConfigured) {
            callback(Result.failure(IllegalStateException("Cloudinary is not configured in local.properties")))
            return
        }
        val bytes = compress(bitmap)
        executor.execute {
            val result = runCatching { post(bytes, folder) }
            main.post { callback(result) }
        }
    }

    /** Uploads several bitmaps in order; fails as soon as one fails. */
    fun uploadAll(bitmaps: List<Bitmap>, folder: String, callback: (Result<List<UploadedImage>>) -> Unit) {
        val done = ArrayList<UploadedImage>()
        fun next(i: Int) {
            if (i == bitmaps.size) { callback(Result.success(done)); return }
            upload(bitmaps[i], folder) { r ->
                r.onSuccess { done.add(it); next(i + 1) }
                 .onFailure { callback(Result.failure(it)) }
            }
        }
        next(0)
    }

    /** Smaller, auto-format version of a Cloudinary URL for lists and previews. */
    fun thumbnail(url: String, width: Int = 600): String =
        if (url.contains("/upload/")) url.replaceFirst("/upload/", "/upload/c_limit,w_$width,q_auto,f_auto/")
        else url

    private fun compress(src: Bitmap): ByteArray {
        val scale = MAX_SIDE.toFloat() / maxOf(src.width, src.height)
        val bmp = if (scale < 1f)
            Bitmap.createScaledBitmap(src, (src.width * scale).toInt(), (src.height * scale).toInt(), true)
        else src
        return ByteArrayOutputStream().use {
            bmp.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)
            it.toByteArray()
        }
    }

    private fun post(image: ByteArray, folder: String): UploadedImage {
        val boundary = "----sunlit" + UUID.randomUUID().toString().replace("-", "")
        val url = URL("https://api.cloudinary.com/v1_1/${BuildConfig.CLOUDINARY_CLOUD_NAME}/image/upload")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        try {
            DataOutputStream(conn.outputStream).use { out ->
                fun field(name: String, value: String) {
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
                    out.write(value.toByteArray(Charsets.UTF_8))
                    out.writeBytes("\r\n")
                }
                field("upload_preset", BuildConfig.CLOUDINARY_UPLOAD_PRESET)
                field("folder", folder)
                out.writeBytes("--$boundary\r\n")
                out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"photo.jpg\"\r\n")
                out.writeBytes("Content-Type: image/jpeg\r\n\r\n")
                out.write(image)
                out.writeBytes("\r\n--$boundary--\r\n")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(body).getJSONObject("error").getString("message") }
                    .getOrDefault("HTTP $code")
                throw RuntimeException("Upload failed: $msg")
            }
            val json = JSONObject(body)
            return UploadedImage(json.getString("secure_url"), json.getString("public_id"))
        } finally {
            conn.disconnect()
        }
    }
}
