package com.example.fyp.feature.owner

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.toast
import com.example.fyp.data.BillStatus
import com.example.fyp.data.Fmt
import com.example.fyp.data.FormRepo
import com.example.fyp.data.IssueRepo
import com.example.fyp.data.IssueStatus
import com.example.fyp.data.ResidenceForm
import com.example.fyp.data.Xlsx
import com.example.fyp.feature.tenant.FeedItem
import com.example.fyp.ui.components.ButtonPair
import com.example.fyp.ui.components.ButtonSize
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.ChipTone
import com.example.fyp.ui.components.FeedRow
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.PhotoBox
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.Segmented
import com.example.fyp.ui.components.StateBlock
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.TextLink
import com.example.fyp.ui.components.initialsOf
import com.example.fyp.ui.components.issueChip
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ O16 Issues / O32 empty

@Composable
fun IssuesScreen() {
    val nav = LocalNav.current
    val d = rememberOwnerData()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val status = listOf(IssueStatus.NEW, IssueStatus.IN_PROGRESS, IssueStatus.DONE)[tab]
    val list = d.issues.filter { if (status == IssueStatus.DONE) it.status == IssueStatus.DONE || it.status == IssueStatus.REJECTED else it.status == status }
    SunScreen(title = "Sự cố được báo", onBack = { nav.popBackStack() }) {
        Segmented(listOf("Mới", "Đang xử lý", "Đã xong"), tab, { tab = it })
        if (list.isEmpty()) {
            StateBlock(
                SunIcons.Check, if (tab == 0) "Không có sự cố mới" else "Không có sự cố ở mục này",
                "Khi người thuê báo, sự cố sẽ hiện ở đây và bạn nhận thông báo ngay."
            )
            if (tab == 0) SunButton("Xem sự cố đã xong", { tab = 2 }, variant = ButtonVariant.Secondary)
        }
        list.forEach { i ->
            SunCard(padding = 16.dp, onClick = { nav.navigate(Routes.oIssue(i.id)) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PhotoBox(i.imageUrl, i.legacyImage, modifier = Modifier.size(72.dp), radius = Radius.md, zoomable = false)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(i.description.lineSequence().first(), style = SunTheme.type.bodyLargeStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RoomPlate(d.plate(i.roomId).takeIf { it != "P.—" } ?: i.roomName.ifEmpty { "P.—" }, small = true)
                            Text("${firstName(d.people[i.uid]?.name.orEmpty())} · ${Fmt.dayMonth(i.timestamp)} ${Fmt.time(i.timestamp)}", style = SunTheme.type.caption, color = SunColors.textSecondary)
                        }
                        val (c, t) = if (i.status == IssueStatus.NEW) "Mới" to ChipTone.Warning else issueChip(i.status)
                        StatusChip(c, t)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ O17 Issue detail

@Composable
fun IssueDetailScreen(id: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val issue by rememberFlow(id, com.example.fyp.app.sample { issue(id) }) { IssueRepo.observe(id) }
    var status by rememberSaveable { mutableIntStateOf(-1) }
    var note by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val statuses = listOf(IssueStatus.NEW, IssueStatus.IN_PROGRESS, IssueStatus.DONE)

    LaunchedEffect(issue) {
        val i = issue ?: return@LaunchedEffect
        if (status == -1) { status = statuses.indexOf(i.status).let { if (it < 0) 2 else it }.let { if (it == 0) 1 else it }; note = i.ownerNote }
    }
    val i = issue
    SunScreen(title = "Chi tiết sự cố", onBack = { nav.popBackStack() }) {
        if (i == null) return@SunScreen
        val reporter = d.people[i.uid]
        PhotoBox(i.imageUrl, i.legacyImage, "Ảnh người thuê gửi · chạm để phóng to", Modifier.fillMaxWidth().aspectRatio(1.9f))
        Text(i.description.lineSequence().first(), style = SunTheme.type.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RoomPlate(d.plate(i.roomId), small = true)
            Text("${reporter?.name ?: "Người thuê"} · ${Fmt.dayMonth(i.timestamp)} ${Fmt.time(i.timestamp)}", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgSubtle).padding(16.dp)) {
            Text("“${i.description}”" + if (i.category.isNotEmpty()) "\n· ${i.category}" else "", style = SunTheme.type.bodyLarge)
        }
        Text("Trạng thái", style = SunTheme.type.label)
        Segmented(listOf("Mới", "Đang xử lý", "Đã xong"), status.coerceAtLeast(0), { status = it })
        SunTextField("Lời nhắn cho người thuê", note, { note = it }, placeholder = "VD: Thợ qua sửa lúc 16h chiều nay", helper = "Người thuê sẽ nhận thông báo", singleLine = false)
        SunButton("Cập nhật & báo người thuê", {
            scope.launch {
                busy = true
                runCatching { IssueRepo.update(i.id, statuses[status.coerceIn(0, 2)], note.trim()) }
                    .onSuccess { context.toast("Đã cập nhật"); nav.popBackStack() }
                    .onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, loading = busy)
        ButtonPair(
            { m -> SunButton("Nhắn tin", { nav.navigate(Routes.chat(i.roomId)) }, m, variant = ButtonVariant.Secondary) },
            { m ->
                SunButton("Gọi ${firstName(reporter?.name.orEmpty())}".trim(), {
                    reporter?.phone?.takeIf { it.isNotEmpty() }?.let { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$it"))) } }
                        ?: context.toast("Người thuê chưa có số điện thoại")
                }, m, variant = ButtonVariant.Secondary)
            }
        )
    }
}

// ------------------------------------------------------------------ O18 Residence forms

private fun formRows(forms: List<ResidenceForm>): List<List<Any?>> =
    listOf(listOf("Họ và tên", "Ngày sinh", "Giới tính", "Số CCCD", "Điện thoại", "Email", "Địa chỉ thường trú", "Địa chỉ hiện tại", "Nghề nghiệp", "Phòng", "Ngày gửi")) +
        forms.map { listOf(it.name, it.dob, it.gender, it.cccd, it.phone, it.email, it.permanentAddress, it.currentAddress, it.occupation, it.roomName, Fmt.date(it.timestamp)) }

private fun exportForms(context: android.content.Context, forms: List<ResidenceForm>, name: String): Result<String> = runCatching {
    Xlsx.saveToDownloads(context, name, "Phiếu tạm trú", formRows(forms)); name
}

private fun safeName(s: String) = s.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "phieu" }

@Composable
fun FormsScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()

    fun save(list: List<ResidenceForm>, name: String) {
        exportForms(context, list, name)
            .onSuccess { scope.launch { runCatching { FormRepo.markExported(list.map { f -> f.id }) } }; context.toast("Đã lưu vào Tải xuống: $it") }
            .onFailure { context.toast(it.friendly()) }
    }

    SunScreen(title = "Phiếu tạm trú", onBack = { nav.popBackStack() }) {
        Text("Phiếu người thuê đã gửi. Lưu file để khai báo tạm trú với công an phường.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        if (d.forms.isEmpty()) StateBlock(SunIcons.File, "Chưa có phiếu nào", "Người thuê gửi phiếu tạm trú từ ứng dụng, phiếu sẽ hiện ở đây.", badgeBg = SunColors.bgSubtle, badgeTint = SunColors.textPrimary)
        d.forms.forEach { f ->
            SunCard(spacing = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    InitialsAvatar(initialsOf(f.name))
                    Column {
                        Text(f.name, style = SunTheme.type.bodyLargeStrong)
                        Text("CCCD ${f.cccd}", style = SunTheme.type.caption, color = SunColors.textSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoomPlate(d.plate(f.roomId).takeIf { it != "P.—" } ?: f.roomName.ifEmpty { "P.—" }, small = true)
                    Text("Gửi ${Fmt.dayMonth(f.timestamp)}", style = SunTheme.type.caption, color = SunColors.textSecondary, modifier = Modifier.weight(1f))
                    if (f.exported) StatusChip("Đã lưu file", ChipTone.Success) else StatusChip("Chưa lưu", ChipTone.Warning)
                }
                ButtonPair(
                    { m -> SunButton("Xem", { nav.navigate(Routes.oForm(f.id)) }, m, variant = ButtonVariant.Secondary, size = ButtonSize.Medium) },
                    { m -> SunButton("Lưu file Excel", { save(listOf(f), "tam-tru-${safeName(f.name)}.xlsx") }, m, size = ButtonSize.Medium) }
                )
            }
        }
        if (d.forms.size > 1) SunButton("Lưu tất cả thành 1 file", { save(d.forms, "tam-tru-tat-ca-${System.currentTimeMillis() / 1000}.xlsx") }, variant = ButtonVariant.Accent)
    }
}

@Composable
fun FormDetailScreen(id: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val form by rememberFlow(id, com.example.fyp.app.sample { form(id) }) { FormRepo.observe(id) }
    var confirm by remember { mutableStateOf(false) }
    val f = form
    SunScreen(title = "Phiếu tạm trú", onBack = { nav.popBackStack() }) {
        if (f == null) return@SunScreen
        SunCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                InitialsAvatar(initialsOf(f.name), size = 56.dp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(f.name, style = SunTheme.type.heading)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoomPlate(d.plate(f.roomId).takeIf { it != "P.—" } ?: f.roomName.ifEmpty { "P.—" }, small = true)
                        if (f.exported) StatusChip("Đã lưu file", ChipTone.Success) else StatusChip("Chưa lưu", ChipTone.Warning)
                    }
                }
            }
        }
        RowGroup {
            listOf(
                "Ngày sinh · Giới tính" to "${f.dob} · ${f.gender}",
                "Số CCCD" to f.cccd,
                "Điện thoại · Email" to "${f.phone} · ${f.email}",
                "Địa chỉ thường trú" to f.permanentAddress,
                "Địa chỉ hiện tại" to f.currentAddress.ifEmpty { f.temporaryAddress },
                "Nghề nghiệp, nơi làm việc" to f.occupation,
            ).forEachIndexed { i, (k, v) ->
                if (i > 0) RowDivider()
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(k, style = SunTheme.type.caption, color = SunColors.textSecondary)
                    Text(v.ifEmpty { "—" }, style = SunTheme.type.bodyLarge)
                }
            }
        }
        SunButton("Lưu file Excel (.xlsx)", {
            exportForms(context, listOf(f), "tam-tru-${safeName(f.name)}.xlsx")
                .onSuccess { scope.launch { runCatching { FormRepo.markExported(listOf(f.id)) } }; context.toast("Đã lưu vào Tải xuống: $it") }
                .onFailure { context.toast(it.friendly()) }
        }, variant = ButtonVariant.Accent, leadingIcon = SunIcons.Download)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextLink("Xoá phiếu", { confirm = true }, style = SunTheme.type.bodyLargeStrong.copy(color = SunColors.textDanger))
        }
    }
    if (confirm && f != null) ConfirmDialog(
        avatar = null, title = "Xoá phiếu của ${f.name}?", text = "Người thuê sẽ phải gửi lại nếu cần. Không thể hoàn tác.",
        confirm = "Xoá phiếu",
        onConfirm = { scope.launch { runCatching { FormRepo.delete(f.id) }; confirm = false; nav.popBackStack() } },
        onDismiss = { confirm = false }
    )
}

// ------------------------------------------------------------------ O22 Notifications

private data class OwnerFeedItem(val item: FeedItem, val action: String? = null, val actionRoute: String? = null)

fun ownerFeed(d: OwnerData): List<FeedItem> = ownerFeedItems(d).map { it.item }

private fun ownerFeedItems(d: OwnerData): List<OwnerFeedItem> {
    val out = mutableListOf<OwnerFeedItem>()
    d.pending.forEach { r ->
        out += OwnerFeedItem(
            FeedItem(SunIcons.User, "${d.people[r.tenantId]?.name ?: "Người thuê"} xin vào ${d.plate(r.roomId)}", r.timestamp, Routes.O_REQUESTS, SunColors.bgAccent),
            "Xem yêu cầu", Routes.O_REQUESTS
        )
    }
    d.liveBills.filter { it.status == BillStatus.REPORTED }.forEach { b ->
        out += OwnerFeedItem(
            FeedItem(SunIcons.Receipt, "${d.tenantNames(b.roomId).ifEmpty { "Người thuê" }} (${d.plate(b.roomId)}) báo đã chuyển ${Fmt.vnd(b.total)}", b.reportedAt, Routes.oConfirm(b.id), SunColors.bgInverse, SunColors.textOnInverse),
            "Xác nhận", Routes.oConfirm(b.id)
        )
    }
    d.issues.filter { it.status == IssueStatus.NEW }.forEach { i ->
        out += OwnerFeedItem(FeedItem(SunIcons.Alert, "Sự cố mới ở ${d.plate(i.roomId)}: ${i.description.take(40)}", i.timestamp, Routes.oIssue(i.id), SunColors.bgDangerSoft, SunColors.textDanger))
    }
    d.forms.forEach { f ->
        out += OwnerFeedItem(FeedItem(SunIcons.File, "${firstName(f.name)} (${d.plate(f.roomId)}) gửi phiếu tạm trú", f.timestamp, Routes.oForm(f.id)))
    }
    d.liveBills.filter { it.isOverdue && it.status == BillStatus.UNPAID }.forEach { b ->
        out += OwnerFeedItem(FeedItem(SunIcons.Alert, "Hoá đơn ${d.plate(b.roomId)} đã quá hạn", b.dueDate, Routes.oEditBill(b.id)))
    }
    return out.filter { it.item.time > 0 }.sortedByDescending { it.item.time }
}

@Composable
fun OwnerNotificationsScreen() {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    val d = rememberOwnerData()
    val seenBefore = remember { settings.mark("notify_o") }
    LaunchedEffect(Unit) { settings.setMark("notify_o") }
    val feed = ownerFeedItems(d).take(40)
    SunScreen(title = "Thông báo", onBack = { nav.popBackStack() }) {
        if (feed.isEmpty()) StateBlock(SunIcons.Bell, "Chưa có thông báo", "Yêu cầu vào phòng, báo chuyển khoản và sự cố sẽ hiện ở đây.", badgeBg = SunColors.bgSubtle, badgeTint = SunColors.textPrimary)
        val (today, older) = feed.partition { Fmt.relativeDay(it.item.time) == "Hôm nay" }
        listOf("Hôm nay" to today, "Trước đó" to older).forEach { (label, items) ->
            if (items.isEmpty()) return@forEach
            Overline(label)
            RowGroup {
                items.forEachIndexed { idx, f ->
                    if (idx > 0) RowDivider()
                    FeedRow(
                        f.item.icon, f.item.text,
                        if (label == "Hôm nay") Fmt.ago(f.item.time) else Fmt.dayMonth(f.item.time),
                        highlight = f.item.time > seenBefore || f.action != null,
                        iconBg = f.item.iconBg, iconTint = f.item.iconTint,
                        action = f.action, onAction = f.actionRoute?.let { r -> { nav.navigate(r) } },
                        onClick = f.item.route?.let { r -> { nav.navigate(r) } }
                    )
                }
            }
        }
    }
}
