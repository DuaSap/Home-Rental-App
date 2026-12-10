package com.example.fyp.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.example.fyp.ui.theme.TextScale
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File

/** Device-only settings: text size, plus "last seen" marks for unread badges. */
class Settings private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("sunlit_settings", Context.MODE_PRIVATE)

    companion object {
        @Volatile private var instance: Settings? = null
        fun get(context: Context) = instance ?: synchronized(this) { instance ?: Settings(context.applicationContext).also { instance = it } }
    }

    private val _marks = MutableStateFlow(0)
    /** Bumps whenever a mark changes, so badges recompute. */
    val marks: StateFlow<Int> = _marks
    fun mark(key: String): Long = prefs.getLong("mark_$key", 0L)
    fun setMark(key: String, value: Long = System.currentTimeMillis()) {
        prefs.edit().putLong("mark_$key", value).apply(); _marks.value++
    }
    private val _textScale = MutableStateFlow(
        runCatching { TextScale.valueOf(prefs.getString("textScale", TextScale.Large.name)!!) }.getOrDefault(TextScale.Large)
    )
    val textScale: StateFlow<TextScale> = _textScale

    fun setTextScale(s: TextScale) {
        prefs.edit().putString("textScale", s.name).apply()
        _textScale.value = s
    }
}

/** true while the device has a validated internet connection. */
fun Context.networkStatus(): Flow<Boolean> = callbackFlow {
    val cm = getSystemService(ConnectivityManager::class.java)
    fun online() = cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val cb = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { trySend(online()) }
        override fun onLost(network: Network) { trySend(online()) }
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(online()) }
    }
    trySend(online())
    cm.registerNetworkCallback(NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), cb)
    awaitClose { cm.unregisterNetworkCallback(cb) }
}.distinctUntilChanged()

fun Context.toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

/** Friendly Vietnamese message for common Firebase errors. */
fun Throwable.friendly(): String {
    val m = message.orEmpty()
    return when {
        "network" in m.lowercase() || "unavailable" in m.lowercase() -> "Không có mạng. Thử lại khi có mạng nhé."
        "password is invalid" in m || "INVALID_LOGIN_CREDENTIALS" in m || "credential is incorrect" in m -> "Email hoặc mật khẩu chưa đúng."
        "no user record" in m -> "Chưa có tài khoản với email này."
        "already in use" in m -> "Email này đã có tài khoản."
        "badly formatted" in m -> "Email chưa đúng định dạng."
        "requires recent authentication" in m -> "Vì lý do bảo mật, hãy đăng xuất rồi đăng nhập lại và thử lần nữa."
        "PERMISSION_DENIED" in m || "permission" in m.lowercase() -> "Bạn không có quyền làm việc này. Thử tải lại hoặc đăng nhập lại."
        m.isBlank() -> "Có lỗi xảy ra, thử lại nhé."
        else -> m
    }
}

/** Decodes a picked image, downsampled so long side ≤ 1600px (saves memory before upload). */
fun Context.loadBitmap(uri: Uri): Bitmap? = runCatching {
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
        val longSide = maxOf(info.size.width, info.size.height)
        if (longSide > 1600) {
            val scale = 1600f / longSide
            decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
        }
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
}.getOrNull()

/** Camera (full-size, via FileProvider) + photo picker, returning a Bitmap. */
class PhotoPicker(val takePhoto: () -> Unit, val pickPhoto: () -> Unit)

@Composable
fun rememberPhotoPicker(onPicked: (Bitmap) -> Unit): PhotoPicker {
    val context = LocalContext.current
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingUri
        if (ok && uri != null) context.loadBitmap(uri)?.let(onPicked)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) context.loadBitmap(uri)?.let(onPicked) ?: context.toast("Không mở được ảnh này")
    }
    return remember {
        PhotoPicker(
            takePhoto = {
                val dir = File(context.cacheDir, "photos").apply { mkdirs() }
                val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                pendingUri = uri
                runCatching { camera.launch(uri) }.onFailure { context.toast("Không mở được máy ảnh") }
            },
            pickPhoto = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
        )
    }
}

/** Uploads a photo to Cloudinary; fails with a clear message when Cloudinary is not set up. */
suspend fun uploadPhoto(bitmap: Bitmap, folder: String): com.example.fyp.common.UploadedImage =
    kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        if (!com.example.fyp.common.CloudinaryUploader.isConfigured) {
            cont.resumeWith(Result.failure(IllegalStateException("Chưa cấu hình Cloudinary nên chưa gửi được ảnh")))
            return@suspendCancellableCoroutine
        }
        com.example.fyp.common.CloudinaryUploader.upload(bitmap, folder) { r -> if (cont.isActive) cont.resumeWith(r) }
    }

/** Work that must outlive a screen (e.g. a bill saved offline that syncs later). */
val appScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
