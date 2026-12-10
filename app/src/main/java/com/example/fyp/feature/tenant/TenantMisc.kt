package com.example.fyp.feature.tenant

import android.app.DatePickerDialog
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberPhotoPicker
import com.example.fyp.app.uploadPhoto
import com.example.fyp.data.BillStatus
import com.example.fyp.data.Fmt
import com.example.fyp.data.FormRepo
import com.example.fyp.data.IssueRepo
import com.example.fyp.data.IssueStatus
import com.example.fyp.data.ResidenceForm
import com.example.fyp.data.YearMonth
import com.example.fyp.feature.common.PhotoSourceSheet
import com.example.fyp.ui.components.ButtonPair
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.FeedRow
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.InfoBox
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.PhotoBox
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.Segmented
import com.example.fyp.ui.components.StateBlock
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.StepProgress
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunPickerField
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.ButtonSize
import com.example.fyp.ui.components.dashedBorder
import com.example.fyp.ui.components.issueChip
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch
import java.util.Calendar

// ------------------------------------------------------------------ T14 Residence form (2 steps)

@Composable
fun ResidenceFormScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberTenantData()
    var step by rememberSaveable { mutableIntStateOf(1) }
    var done by rememberSaveable { mutableStateOf(false) }
    var filled by rememberSaveable { mutableStateOf(false) }

    var name by rememberSaveable { mutableStateOf("") }
    var dob by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("Nam") }
    var cccd by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var permanent by rememberSaveable { mutableStateOf("") }
    var current by rememberSaveable { mutableStateOf("") }
    var job by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var loading by remember { mutableStateOf(false) }

    // Prefill once from the saved form, else from the profile and room.
    LaunchedEffect(d.me, d.room, d.form) {
        if (filled || d.me == null) return@LaunchedEffect
        val f = d.form
        name = f?.name ?: d.me.name
        dob = f?.dob.orEmpty(); gender = f?.gender?.ifEmpty { "Nam" } ?: "Nam"
        cccd = f?.cccd.orEmpty(); phone = f?.phone ?: d.me.phone
        permanent = f?.permanentAddress.orEmpty()
        current = f?.currentAddress?.ifEmpty { null } ?: listOf(d.plate, d.room?.address.orEmpty()).filter { it.isNotBlank() }.joinToString(", ")
        job = f?.occupation.orEmpty()
        filled = d.form != null || d.room != null
    }

    val back = { if (step == 2 && !done) step = 1 else nav.popBackStack() }

    if (done) {
        SunScreen(spacing = 16.dp) {
            androidx.compose.foundation.layout.Spacer(Modifier.size(40.dp))
            StateBlock(SunIcons.Check, "Đã gửi phiếu tạm trú", "Chủ trọ đã nhận thông tin để khai báo tạm trú cho bạn.", boxed = false, centered = false)
            SunButton("Về trang chủ", { nav.popBackStack(Routes.T_MAIN, false) })
        }
        return
    }

    SunScreen(title = "Đăng ký tạm trú", onBack = { back() }) {
        if (step == 1) {
            StepProgress(1, 2, "Thông tin cá nhân")
            SunTextField("Họ và tên", name, { name = it }, helper = "Ghi đúng như trên CCCD", error = errors["name"])
            SunPickerField("Ngày sinh", dob, {
                val c = Calendar.getInstance().apply { add(Calendar.YEAR, -25) }
                runCatching {
                    val p = dob.split("/").map { it.toInt() }
                    c.set(p[2], p[1] - 1, p[0])
                }
                DatePickerDialog(context, { _, y, m, day -> dob = "%02d/%02d/%04d".format(day, m + 1, y) }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
                    .apply { datePicker.maxDate = System.currentTimeMillis() }.show()
            }, placeholder = "Chọn ngày", icon = SunIcons.Calendar, helper = errors["dob"] ?: "Chạm để chọn ngày")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Giới tính", style = SunTheme.type.label)
                val genders = listOf("Nam", "Nữ", "Khác")
                Segmented(genders, genders.indexOf(gender).coerceAtLeast(0), { gender = genders[it] })
            }
            SunTextField("Số CCCD", cccd, { cccd = it.filter(Char::isDigit).take(12) }, keyboardType = KeyboardType.Number, helper = "12 chữ số", error = errors["cccd"])
            SunTextField("Số điện thoại", phone, { phone = it }, keyboardType = KeyboardType.Phone, error = errors["phone"], imeAction = ImeAction.Done)
            SunButton("Tiếp tục", {
                val e = mutableMapOf<String, String>()
                if (name.isBlank()) e["name"] = "Nhập họ và tên"
                if (dob.isBlank()) e["dob"] = "Chọn ngày sinh"
                if (cccd.length != 12) e["cccd"] = "Số CCCD gồm đúng 12 chữ số"
                if (phone.filter(Char::isDigit).length !in 9..11) e["phone"] = "Số điện thoại chưa đúng"
                errors = e
                if (e.isEmpty()) step = 2
            })
        } else {
            StepProgress(2, 2, "Địa chỉ & công việc")
            SunTextField("Địa chỉ thường trú", permanent, { permanent = it }, helper = "Nơi gia đình bạn đăng ký hộ khẩu", error = errors["permanent"], singleLine = false)
            SunTextField("Địa chỉ hiện tại", current, { current = it }, helper = "Đã điền sẵn theo phòng của bạn", singleLine = false)
            SunTextField("Nghề nghiệp, nơi làm việc", job, { job = it }, error = errors["job"], imeAction = ImeAction.Done)
            InfoBox(background = SunColors.bgInfoSoft) {
                Text("Thông tin chỉ gửi cho chủ trọ của bạn để khai báo tạm trú với công an phường.", style = SunTheme.type.bodyMedium, color = SunColors.textInfo)
            }
            errors["send"]?.let { Text(it, style = SunTheme.type.caption, color = SunColors.textDanger) }
            ButtonPair(
                { m -> SunButton("Quay lại", { step = 1 }, m, variant = ButtonVariant.Secondary) },
                { m ->
                    SunButton("Gửi cho chủ trọ", {
                        val e = mutableMapOf<String, String>()
                        if (permanent.isBlank()) e["permanent"] = "Nhập địa chỉ thường trú"
                        if (job.isBlank()) e["job"] = "Nhập nghề nghiệp"
                        errors = e
                        if (e.isNotEmpty()) return@SunButton
                        val me = d.me ?: return@SunButton
                        scope.launch {
                            loading = true
                            runCatching {
                                FormRepo.submit(
                                    ResidenceForm(
                                        uid = me.id, name = name.trim(), dob = dob, gender = gender, cccd = cccd, phone = phone.trim(),
                                        email = me.email, permanentAddress = permanent.trim(), temporaryAddress = current.trim(),
                                        currentAddress = current.trim(), occupation = job.trim(), roomId = me.roomId,
                                        roomName = d.plate, timestamp = System.currentTimeMillis()
                                    )
                                )
                            }.onSuccess { done = true }.onFailure { errors = mapOf("send" to it.friendly()) }
                            loading = false
                        }
                    }, m, loading = loading)
                }
            )
        }
    }
}

// ------------------------------------------------------------------ T15 Report an issue (+T25 failed send)

private val categories = listOf("Nước / Ống nước", "Điện / Ổ cắm", "Đồ đạc trong phòng", "Cửa / Khoá", "Internet / Wifi", "Khác")

@Composable
fun ReportIssueScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val d = rememberTenantData()
    var category by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var desc by rememberSaveable { mutableStateOf("") }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var chooser by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var sending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<String?>(null) }
    val picker = rememberPhotoPicker { photo = it }

    fun send() {
        val e = mutableMapOf<String, String>()
        if (category.isEmpty()) e["cat"] = "Chọn loại sự cố"
        if (desc.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size < 2 || desc.trim().length < 5)
            e["desc"] = "Mô tả cần ít nhất 5 chữ để chủ trọ hiểu rõ"
        errors = e
        if (e.isNotEmpty()) return
        val me = d.me ?: return
        scope.launch {
            sending = true; failed = null
            runCatching {
                val img = photo?.let { uploadPhoto(it, "tenant_reports") }
                IssueRepo.create(me.roomId, d.plate, category, desc.trim(), img?.url, img?.publicId)
            }.onSuccess { nav.navigate(Routes.T_ISSUES) { popUpTo(Routes.T_MAIN) } }
                .onFailure { failed = it.friendly() }
            sending = false
        }
    }

    SunScreen(
        title = "Báo sự cố", onBack = { nav.popBackStack() },
        bottomBar = failed?.let { msg ->
            {
                Box(Modifier.padding(20.dp)) {
                    InverseCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Gửi chưa được", style = SunTheme.type.bodyLargeStrong, color = SunColors.textOnInverse)
                                Text("$msg Nội dung đã được giữ lại.", style = SunTheme.type.caption, color = SunColors.textOnInverseMuted)
                            }
                            SunButton("Thử lại", ::send, variant = ButtonVariant.Accent, size = ButtonSize.Medium, fullWidth = false)
                        }
                    }
                }
            }
        }
    ) {
        Text("Chủ trọ sẽ nhận được ngay. Khẩn cấp thì dùng nút SOS ở trang chủ.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        Box {
            SunPickerField("Loại sự cố", category, { menu = true }, placeholder = "Chọn loại", helper = errors["cat"] ?: "Chọn gần đúng là được")
            DropdownMenu(menu, { menu = false }) {
                categories.forEach { c -> DropdownMenuItem(text = { Text(c, style = SunTheme.type.bodyLarge) }, onClick = { category = c; menu = false }) }
            }
        }
        SunTextField("Mô tả ngắn", desc, { desc = it; errors = errors - "desc" }, placeholder = "VD: Vòi nước bồn rửa bị rò", error = errors["desc"], singleLine = false, minLines = 2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ảnh chụp", style = SunTheme.type.label)
            val p = photo
            if (p == null) {
                Column(
                    Modifier.fillMaxWidth().dashedBorder().clip(RoundedCornerShape(Radius.lg))
                        .clickable(role = Role.Button) { chooser = true }.padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconBadge(SunIcons.Camera, size = 56.dp, background = SunColors.bgAccent)
                    Text("Chạm để chụp hoặc chọn ảnh", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
                }
            } else {
                SunCard(padding = 12.dp, onClick = { chooser = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Image(p.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(Radius.sm)))
                        Column(Modifier.weight(1f)) {
                            Text("Ảnh đã chọn", style = SunTheme.type.bodyLargeStrong)
                            Text("Đã giữ lại, chạm để đổi ảnh khác", style = SunTheme.type.caption, color = SunColors.textSecondary)
                        }
                        com.example.fyp.ui.components.SunIconButton(SunIcons.Close, "Bỏ ảnh", { photo = null }, size = 40.dp)
                    }
                }
            }
        }
        SunButton("Gửi báo cáo", ::send, loading = sending)
    }
    if (chooser) PhotoSourceSheet(onCamera = { chooser = false; picker.takePhoto() }, onGallery = { chooser = false; picker.pickPhoto() }, onDismiss = { chooser = false })
}

// ------------------------------------------------------------------ T16 My issues

@Composable
fun TenantIssuesScreen() {
    val nav = LocalNav.current
    val d = rememberTenantData()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val list = d.issues.filter {
        when (filter) { 1 -> it.isOpen; 2 -> !it.isOpen; else -> true }
    }
    SunScreen(title = "Sự cố đã báo", onBack = { nav.popBackStack() }) {
        Segmented(listOf("Tất cả", "Đang xử lý", "Đã xong"), filter, { filter = it })
        if (list.isEmpty()) StateBlock(
            SunIcons.Check, if (filter == 0) "Chưa báo sự cố nào" else "Không có sự cố ở mục này",
            "Khi có gì hỏng, bấm “Báo sự cố mới” và gửi ảnh cho chủ trọ."
        )
        list.forEach { i ->
            SunCard(padding = 16.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PhotoBox(i.imageUrl, i.legacyImage, modifier = Modifier.size(72.dp), radius = Radius.md)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(i.description.lineSequence().first(), style = SunTheme.type.bodyLargeStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "Gửi ${Fmt.dayMonth(i.timestamp)}" + (if (i.category.isNotEmpty()) " · ${i.category.substringBefore(" /")}" else "") +
                                (if (i.status == IssueStatus.DONE && i.updatedAt > 0) " · Đã sửa ${Fmt.dayMonth(i.updatedAt)}" else ""),
                            style = SunTheme.type.caption, color = SunColors.textSecondary
                        )
                        val (c, t) = issueChip(i.status)
                        StatusChip(c, t)
                        if (i.ownerNote.isNotEmpty()) Text("Chủ trọ: ${i.ownerNote}", style = SunTheme.type.bodyMedium)
                    }
                }
            }
        }
        SunButton("Báo sự cố mới", { nav.navigate(Routes.T_REPORT) }, leadingIcon = SunIcons.Plus)
    }
}

// ------------------------------------------------------------------ T19 Notifications

data class FeedItem(
    val icon: ImageVector, val text: String, val time: Long, val route: String?,
    val iconBg: androidx.compose.ui.graphics.Color = SunColors.bgSubtle,
    val iconTint: androidx.compose.ui.graphics.Color = SunColors.textPrimary,
)

/** Builds the tenant's notification list from live data (no extra collection needed). */
fun tenantFeed(d: TenantData): List<FeedItem> {
    val out = mutableListOf<FeedItem>()
    d.visibleBills.forEach { b ->
        val m = YearMonth.monthNumberOf(b.month)
        out += FeedItem(SunIcons.Receipt, "Hoá đơn tháng $m đã có: ${Fmt.vnd(b.total)}", b.timestamp, Routes.tBill(b.id), SunColors.bgAccent)
        if (b.status == BillStatus.PAID && b.paidAt > 0)
            out += FeedItem(SunIcons.Check, "Chủ trọ xác nhận đã nhận tiền tháng $m", b.paidAt, Routes.tBill(b.id), SunColors.bgSuccessSoft, SunColors.textSuccess)
    }
    d.readings.forEach { r ->
        out += FeedItem(SunIcons.Zap, "Chủ trọ đã ghi chỉ số điện nước tháng ${YearMonth.monthNumberOf(r.month)}", r.timestamp, Routes.T_METERS, SunColors.bgInverse, SunColors.textOnInverse)
    }
    d.issues.filter { it.updatedAt > 0 }.forEach { i ->
        val (c, _) = issueChip(i.status)
        out += FeedItem(SunIcons.Alert, "Sự cố “${i.description.take(30)}” chuyển sang $c", i.updatedAt, Routes.T_ISSUES, SunColors.bgInfoSoft, SunColors.textInfo)
    }
    d.notices.forEach { a ->
        out += FeedItem(SunIcons.Message, "${d.owner?.name ?: "Chủ trọ"}: “${a.message}”", a.timestamp, null)
    }
    return out.filter { it.time > 0 }.sortedByDescending { it.time }
}

@Composable
fun TenantNotificationsScreen() {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    val d = rememberTenantData()
    val seenBefore = remember { settings.mark("notify_t") }
    LaunchedEffect(Unit) { settings.setMark("notify_t") }
    val feed = tenantFeed(d).take(40)

    SunScreen(title = "Thông báo", onBack = { nav.popBackStack() }) {
        if (feed.isEmpty()) StateBlock(SunIcons.Bell, "Chưa có thông báo", "Hoá đơn, chỉ số điện nước và tin của chủ trọ sẽ hiện ở đây.", badgeBg = SunColors.bgSubtle, badgeTint = SunColors.textPrimary)
        val (today, older) = feed.partition { Fmt.relativeDay(it.time) == "Hôm nay" }
        listOf("Hôm nay" to today, "Trước đó" to older).forEach { (label, items) ->
            if (items.isEmpty()) return@forEach
            Overline(label)
            RowGroup {
                items.forEachIndexed { i, f ->
                    if (i > 0) RowDivider()
                    FeedRow(
                        f.icon, f.text,
                        if (label == "Hôm nay") Fmt.time(f.time) else Fmt.listTime(f.time) + " " + Fmt.time(f.time),
                        highlight = f.time > seenBefore, iconBg = f.iconBg, iconTint = f.iconTint,
                        onClick = f.route?.let { r -> { nav.navigate(r) } }
                    )
                }
            }
        }
    }
}
