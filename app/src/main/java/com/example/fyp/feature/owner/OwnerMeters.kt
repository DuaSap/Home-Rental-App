package com.example.fyp.feature.owner

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberPhotoPicker
import com.example.fyp.app.toast
import com.example.fyp.app.uploadPhoto
import com.example.fyp.common.CloudinaryUploader
import com.example.fyp.data.Fmt
import com.example.fyp.data.MeterReading
import com.example.fyp.data.MeterRepo
import com.example.fyp.data.Room
import com.example.fyp.data.YearMonth
import com.example.fyp.feature.common.PhotoSourceSheet
import com.example.fyp.ui.components.ButtonPair
import com.example.fyp.ui.components.ButtonSize
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.StateBlock
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunPickerField
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.dashedBorder
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch

/** Latest reading strictly before [month] — the "tháng trước" number. */
fun OwnerData.previousReading(roomId: String, month: String): MeterReading? =
    readings.filter { it.roomId == roomId && it.month < month }.maxWithOrNull(compareBy({ it.month }, { it.timestamp }))

/** Uploads any new photos and saves the month's reading. */
suspend fun saveReading(roomId: String, month: String, e: Long, w: Long, ePhoto: Bitmap?, wPhoto: Bitmap?, existing: MeterReading?) {
    val eUrl = ePhoto?.let { uploadPhoto(it, "meters").url } ?: existing?.electricImageUrl.orEmpty()
    val wUrl = wPhoto?.let { uploadPhoto(it, "meters").url } ?: existing?.waterImageUrl.orEmpty()
    MeterRepo.save(roomId, month, e, w, eUrl, wUrl)
}

private fun validate(value: String, prev: Long?, unit: String): String? {
    val v = value.toLongOrNull() ?: return "Nhập chỉ số"
    if (prev != null && v < prev) return "Nhỏ hơn tháng trước (${Fmt.money(prev)} $unit)"
    return null
}

// ------------------------------------------------------------------ O13 Record one room

@Composable
fun MeterScreen(roomIdArg: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val month = YearMonth.now().key
    val occupied = d.roomList.filter { !it.isEmpty }
    var roomId by rememberSaveable { mutableStateOf(roomIdArg) }
    var menu by remember { mutableStateOf(false) }
    var e by rememberSaveable { mutableStateOf("") }
    var w by rememberSaveable { mutableStateOf("") }
    var ePhoto by remember { mutableStateOf<Bitmap?>(null) }
    var wPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var busy by remember { mutableStateOf(false) }
    var prefilled by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(occupied.size) { if (roomId.isEmpty()) occupied.firstOrNull { d.readingFor(it.id, month) == null }?.let { roomId = it.id } ?: occupied.firstOrNull()?.let { roomId = it.id } }
    val existing = d.readingFor(roomId, month)
    val prev = d.previousReading(roomId, month)
    LaunchedEffect(roomId, existing) {
        if (prefilled != roomId && d.rooms != null) {
            e = existing?.electric?.toString().orEmpty(); w = existing?.water?.toString().orEmpty()
            ePhoto = null; wPhoto = null; prefilled = roomId
        }
    }
    val needPhotos = CloudinaryUploader.isConfigured
    val hasE = ePhoto != null || !existing?.electricImageUrl.isNullOrEmpty()
    val hasW = wPhoto != null || !existing?.waterImageUrl.isNullOrEmpty()
    val ready = e.isNotEmpty() && w.isNotEmpty() && roomId.isNotEmpty() && (!needPhotos || (hasE && hasW))

    SunScreen(title = "Ghi chỉ số", onBack = { nav.popBackStack() }) {
        Text("Ghi số trên công tơ và chụp ảnh làm bằng chứng cho người thuê.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) {
                SunPickerField("Phòng", plateText(d.room(roomId)?.roomNumber.orEmpty()).takeIf { roomId.isNotEmpty() }.orEmpty(), { menu = true })
                DropdownMenu(menu, { menu = false }) {
                    occupied.forEach { r ->
                        DropdownMenuItem(
                            text = { Text(plateText(r.roomNumber) + if (d.readingFor(r.id, month) != null) " · đã ghi" else "", style = SunTheme.type.bodyLarge) },
                            onClick = { roomId = r.id; menu = false }
                        )
                    }
                }
            }
            SunPickerField("Ngày ghi", Fmt.date(System.currentTimeMillis()), {}, Modifier.weight(1f), icon = SunIcons.Calendar)
        }
        MeterCard(SunIcons.Zap, "Điện", SunColors.bgAccent, "Chỉ số mới (kWh)", e, { e = it; errors = errors - "e" }, errors["e"],
            prev?.let { p -> "Tháng trước ${Fmt.money(p.electric)}" + (e.toLongOrNull()?.let { " · dùng ${it - p.electric} kWh" } ?: "") } ?: "Tháng đầu: chỉ cần ghi số hiện tại",
            "Ảnh công tơ điện", ePhoto, existing?.electricImageUrl.orEmpty()) { ePhoto = it }
        MeterCard(SunIcons.Droplet, "Nước", SunColors.bgInfoSoft, "Chỉ số mới (m³)", w, { w = it; errors = errors - "w" }, errors["w"],
            prev?.let { p -> "Tháng trước ${Fmt.money(p.water)}" + (w.toLongOrNull()?.let { " · dùng ${it - p.water} m³" } ?: "") } ?: "Tháng đầu: chỉ cần ghi số hiện tại",
            "Ảnh công tơ nước", wPhoto, existing?.waterImageUrl.orEmpty()) { wPhoto = it }
        SunButton(if (existing != null) "Cập nhật chỉ số" else "Gửi cho người thuê", {
            val er = mutableMapOf<String, String>()
            validate(e, prev?.electric, "kWh")?.let { er["e"] = it }
            validate(w, prev?.water, "m³")?.let { er["w"] = it }
            errors = er
            if (er.isNotEmpty()) return@SunButton
            scope.launch {
                busy = true
                runCatching { saveReading(roomId, month, e.toLong(), w.toLong(), ePhoto, wPhoto, existing) }
                    .onSuccess { context.toast("Đã lưu chỉ số ${plateText(d.room(roomId)?.roomNumber.orEmpty())}"); nav.popBackStack() }
                    .onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, enabled = ready, loading = busy)
        Text(
            if (needPhotos) "Cần đủ 2 ảnh công tơ trước khi gửi." else "Chưa cấu hình Cloudinary nên chưa gửi kèm ảnh được.",
            style = SunTheme.type.caption, color = SunColors.textSecondary
        )
    }
}

@Composable
private fun MeterCard(
    icon: ImageVector, title: String, iconBg: androidx.compose.ui.graphics.Color, label: String,
    value: String, onValue: (String) -> Unit, error: String?, helper: String,
    photoLabel: String, photo: Bitmap?, existingUrl: String, onPhoto: (Bitmap) -> Unit,
) {
    var chooser by remember { mutableStateOf(false) }
    val picker = rememberPhotoPicker(onPhoto)
    SunCard(spacing = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(icon, size = 40.dp, background = iconBg)
            Text(title, style = SunTheme.type.heading)
        }
        SunTextField(label, value, { onValue(it.filter(Char::isDigit).take(9)) }, keyboardType = KeyboardType.Number, helper = helper, error = error)
        val done = photo != null || existingUrl.isNotEmpty()
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.md))
                .background(if (done) SunColors.bgSuccessSoft else SunColors.bgSubtle)
                .clickable(role = Role.Button) { chooser = true }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(Radius.sm)).background(if (done) SunColors.bgSunken else SunColors.bgSurface), contentAlignment = Alignment.Center) {
                when {
                    photo != null -> Image(photo.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else -> Icon(if (done) SunIcons.Check else SunIcons.Camera, null, tint = if (done) SunColors.textSuccess else SunColors.textPrimary)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(photoLabel, style = SunTheme.type.bodyLargeStrong)
                Text(
                    if (done) "Đã chụp · chạm để chụp lại" else "Chưa có ảnh",
                    style = SunTheme.type.caption, color = if (done) SunColors.textSuccess else SunColors.textSecondary
                )
            }
            if (!done) SunButton("Chụp", { picker.takePhoto() }, size = ButtonSize.Medium, fullWidth = false)
        }
    }
    if (chooser) PhotoSourceSheet(onCamera = { chooser = false; picker.takePhoto() }, onGallery = { chooser = false; picker.pickPhoto() }, onDismiss = { chooser = false })
}

// ------------------------------------------------------------------ O27 Record the whole house

@Composable
fun MeterWalkScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val month = YearMonth.now().key
    val occupied = d.roomList.filter { !it.isEmpty }
    // Queue is fixed when the screen opens: rooms still missing this month's reading.
    var queue by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(d.rooms, d.readings) {
        if (queue == null && d.rooms != null) queue = occupied.filter { d.readingFor(it.id, month) == null }.map { it.id }
    }
    var pos by rememberSaveable { mutableIntStateOf(0) }
    var e by rememberSaveable { mutableStateOf("") }
    var w by rememberSaveable { mutableStateOf("") }
    var ePhoto by remember { mutableStateOf<Bitmap?>(null) }
    var wPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var chooserFor by remember { mutableStateOf(0) }
    val ePicker = rememberPhotoPicker { ePhoto = it }
    val wPicker = rememberPhotoPicker { wPhoto = it }

    val q = queue ?: emptyList()
    val doneCount = occupied.count { d.readingFor(it.id, month) != null }
    val roomId = q.getOrNull(pos)
    val ym = YearMonth.now()

    fun next() { pos++; e = ""; w = ""; ePhoto = null; wPhoto = null; error = null }

    SunScreen(title = "Ghi chỉ số tháng ${ym.month}", onBack = { nav.popBackStack() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Đã ghi $doneCount/${occupied.size} phòng", style = SunTheme.type.bodyLargeStrong, modifier = Modifier.weight(1f))
            Text("Còn ${occupied.size - doneCount}", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            occupied.forEach { r ->
                val color = when {
                    d.readingFor(r.id, month) != null -> SunColors.bgSuccess
                    r.id == roomId -> SunColors.bgAccent
                    else -> SunColors.bgSunken
                }
                Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(color))
            }
        }
        if (roomId == null) {
            StateBlock(SunIcons.Check, "Đã ghi xong", "Tất cả phòng đang ở đã có chỉ số tháng ${ym.month}. Bạn có thể lập hoá đơn ngay.")
            SunButton("Về màn Thu tiền", { nav.popBackStack() })
            return@SunScreen
        }
        val room = d.room(roomId) ?: return@SunScreen
        val prev = d.previousReading(roomId, month)
        InverseCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Overline("Phòng đang ghi", color = SunColors.textOnInverseMuted, modifier = Modifier.weight(1f))
                RoomPlate(plateText(room.roomNumber))
            }
            Text(
                d.tenantNames(roomId).ifEmpty { "Người thuê" } + (prev?.let { " · tháng trước ${Fmt.money(it.electric)} kWh · ${Fmt.money(it.water)} m³" } ?: " · tháng đầu"),
                style = SunTheme.type.bodyLarge, color = SunColors.textOnInverseMuted
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SunTextField("Điện (kWh)", e, { e = it.filter(Char::isDigit) }, Modifier.weight(1f), keyboardType = KeyboardType.Number,
                helper = e.toLongOrNull()?.let { v -> prev?.let { "Dùng ${v - it.electric}" } } ?: "Chưa nhập")
            SunTextField("Nước (m³)", w, { w = it.filter(Char::isDigit) }, Modifier.weight(1f), keyboardType = KeyboardType.Number,
                helper = w.toLongOrNull()?.let { v -> prev?.let { "Dùng ${v - it.water}" } } ?: "Chưa nhập")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PhotoTile("Ảnh điện", ePhoto, Modifier.weight(1f)) { chooserFor = 1 }
            PhotoTile("Ảnh nước", wPhoto, Modifier.weight(1f)) { chooserFor = 2 }
        }
        error?.let { Text(it, style = SunTheme.type.caption, color = SunColors.textDanger) }
        val nextRoom = q.getOrNull(pos + 1)?.let { plateText(d.room(it)?.roomNumber.orEmpty()) }
        ButtonPair(
            { m -> SunButton("Bỏ qua", { next() }, m, variant = ButtonVariant.Secondary) },
            { m ->
                SunButton(if (nextRoom != null) "Lưu & sang $nextRoom" else "Lưu", {
                    error = validate(e, prev?.electric, "kWh") ?: validate(w, prev?.water, "m³")
                    if (error == null && CloudinaryUploader.isConfigured && (ePhoto == null || wPhoto == null)) error = "Chụp đủ 2 ảnh công tơ"
                    if (error != null) return@SunButton
                    scope.launch {
                        busy = true
                        runCatching { saveReading(roomId, month, e.toLong(), w.toLong(), ePhoto, wPhoto, null) }
                            .onSuccess { next() }.onFailure { context.toast(it.friendly()) }
                        busy = false
                    }
                }, m, loading = busy)
            }
        )
        Text("Có thể dừng giữa chừng, lần sau tiếp tục từ phòng còn thiếu.", style = SunTheme.type.caption, color = SunColors.textSecondary)
    }
    if (chooserFor != 0) {
        val p = if (chooserFor == 1) ePicker else wPicker
        PhotoSourceSheet(onCamera = { chooserFor = 0; p.takePhoto() }, onGallery = { chooserFor = 0; p.pickPhoto() }, onDismiss = { chooserFor = 0 })
    }
}

@Composable
private fun PhotoTile(label: String, photo: Bitmap?, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radius.lg)
    Box(
        modifier.aspectRatio(1.3f)
            .then(if (photo != null) Modifier.clip(shape).background(SunColors.bgSuccessSoft).border(1.dp, SunColors.bgSuccess, shape) else Modifier.dashedBorder())
            .clip(shape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (photo != null) SunIcons.Check else SunIcons.Camera, null, tint = if (photo != null) SunColors.textSuccess else SunColors.textPrimary)
            Text(
                if (photo != null) "$label · xong" else "Chạm để chụp", style = SunTheme.type.caption,
                color = if (photo != null) SunColors.textSuccess else SunColors.textPrimary, textAlign = TextAlign.Center
            )
        }
    }
}

