package com.example.fyp.feature.tenant

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.Routes
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.rememberMe
import com.example.fyp.app.resetTo
import com.example.fyp.app.toast
import com.example.fyp.data.Announcement
import com.example.fyp.data.AnnouncementRepo
import com.example.fyp.data.Bill
import com.example.fyp.data.BillRepo
import com.example.fyp.data.BillStatus
import com.example.fyp.data.ChatRepo
import com.example.fyp.data.Fmt
import com.example.fyp.data.FormRepo
import com.example.fyp.data.Issue
import com.example.fyp.data.IssueRepo
import com.example.fyp.data.MeterReading
import com.example.fyp.data.MeterRepo
import com.example.fyp.data.ResidenceForm
import com.example.fyp.data.Room
import com.example.fyp.data.RoomRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.data.YearMonth
import com.example.fyp.data.usages
import com.example.fyp.ui.components.ActionCard
import com.example.fyp.ui.components.BannerTone
import com.example.fyp.ui.components.BottomNav
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.CardTone
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.ListRow
import com.example.fyp.ui.components.MoneyHero
import com.example.fyp.ui.components.NavTab
import com.example.fyp.ui.components.NoticeBanner
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.PageTitle
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.SectionTitle
import com.example.fyp.ui.components.Skeleton
import com.example.fyp.ui.components.StatTile
import com.example.fyp.ui.components.StateBlock
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunIconButton
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunSheet
import com.example.fyp.ui.components.VSpace
import com.example.fyp.ui.components.billChip
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.flow.flowOf
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything the tenant screens show, kept live. */
data class TenantData(
    val me: UserProfile?,
    val room: Room?,
    val owner: UserProfile?,
    val bills: List<Bill>?,
    val readings: List<MeterReading>,
    val issues: List<Issue>,
    val notices: List<Announcement>,
    val form: ResidenceForm?,
) {
    val plate get() = plateText(room?.roomNumber.orEmpty())
    val visibleBills get() = bills.orEmpty().filter { it.status != BillStatus.CANCELLED }
    val openBill get() = visibleBills.firstOrNull { it.isOpen }
}

@Composable
fun rememberTenantData(): TenantData {
    com.example.fyp.app.LocalSample.current?.let { return it.tenantData }
    val me by rememberMe()
    val roomId = me?.roomId.orEmpty()
    val uid = me?.id.orEmpty()
    val room by rememberFlow(roomId, null) { RoomRepo.observe(roomId) }
    val owner by produceState<UserProfile?>(null, room?.ownerId) { value = room?.ownerId?.let { runCatching { UserRepo.get(it) }.getOrNull() } }
    val bills by rememberFlow(roomId, null) { if (roomId.isEmpty()) flowOf(null) else BillRepo.observeForRoom(roomId) }
    val readings by rememberFlow(roomId, emptyList()) { if (roomId.isEmpty()) flowOf(emptyList()) else MeterRepo.observeForRoom(roomId) }
    val issues by rememberFlow(uid, emptyList()) { if (uid.isEmpty()) flowOf(emptyList()) else IssueRepo.observeForTenant(uid) }
    val notices by rememberFlow(roomId, emptyList()) { AnnouncementRepo.observeForRoom(roomId) }
    val form by produceState<ResidenceForm?>(null, uid) { value = if (uid.isEmpty()) null else runCatching { FormRepo.get(uid) }.getOrNull() }
    return TenantData(me, room, owner, bills, readings, issues.filter { it.roomId == roomId || roomId.isEmpty() }, notices, form)
}

private val tenantTabs = listOf(
    NavTab("Trang chủ", SunIcons.Home), NavTab("Hoá đơn", SunIcons.Receipt),
    NavTab("Tin nhắn", SunIcons.Message), NavTab("Hồ sơ", SunIcons.User),
)

@Composable
fun TenantMain(startTab: Int = 0) {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    val data = rememberTenantData()
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    val roomId = data.me?.roomId.orEmpty()

    // Removed from the room by the owner → back to "enter code".
    LaunchedEffect(data.me) { if (data.me != null && data.me.roomId.isEmpty()) nav.resetTo(Routes.T_JOIN) }
    BackHandler(tab != 0) { tab = 0 }

    val marks by settings.marks.collectAsState()
    val unread by rememberFlow(roomId to marks, 0) {
        if (roomId.isEmpty()) flowOf(0) else ChatRepo.observeUnread(roomId, settings.mark("chat_$roomId"), data.me?.id.orEmpty())
    }

    Box(Modifier.fillMaxSize()) {
        when (tab) {
            0 -> TenantHomeTab(data)
            1 -> TenantBillsTab(data)
            else -> TenantProfileTab(data)
        }
        BottomNav(
            tenantTabs, selected = if (tab == 2) 3 else tab,
            onSelect = { i -> if (i == 2) { if (roomId.isNotEmpty()) nav.navigate(Routes.chat(roomId)) } else tab = if (i == 3) 2 else i },
            modifier = Modifier.align(Alignment.BottomCenter),
            badges = if (unread > 0) setOf(2) else emptySet()
        )
    }
}

// ------------------------------------------------------------------ T09 Home

@Composable
private fun TenantHomeTab(d: TenantData) {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    var sos by remember { mutableStateOf(false) }
    val marks by settings.marks.collectAsState()
    val bill = d.openBill
    val loading = d.me == null || d.bills == null

    if (loading) { LoadingHome(); return }

    val showBanner = bill != null && bill.status == BillStatus.UNPAID && settings.mark("bill_${bill.id}") == 0L && marks >= 0
    val feedNew = tenantFeed(d).any { it.time > settings.mark("notify_t") }
    val firstName = d.me?.name?.trim()?.split(" ")?.lastOrNull().orEmpty()

    SunScreen(
        hasBottomNav = true,
        header = {
            if (showBanner) NoticeBanner(
                "Hoá đơn tháng ${YearMonth.monthNumberOf(bill!!.month)} đã có — xem ngay",
                icon = SunIcons.Receipt, tone = BannerTone.Accent,
                onClick = { settings.setMark("bill_${bill.id}"); nav.navigate(Routes.tBill(bill.id)) }
            )
        }
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Overline("Xin chào, $firstName")
                    RoomPlate(d.plate, small = true)
                }
                Text("Phòng của bạn", style = SunTheme.type.titleLarge)
            }
            SunIconButton(SunIcons.Bell, "Thông báo", { nav.navigate(Routes.T_NOTIFY) }, badge = feedNew)
        }

        if (bill != null) {
            val (chip, tone) = billChip(bill)
            InverseCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Overline("Cần thanh toán · T${YearMonth.monthNumberOf(bill.month)}", color = SunColors.textOnInverseMuted, modifier = Modifier.weight(1f))
                    StatusChip(chip, tone)
                }
                MoneyHero(bill.total)
                Text(dueText(bill), style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
                VSpace(6.dp)
                SunButton(
                    if (bill.status == BillStatus.REPORTED) "Xem hoá đơn" else "Xem & thanh toán",
                    { settings.setMark("bill_${bill.id}"); nav.navigate(Routes.tBill(bill.id)) },
                    variant = ButtonVariant.Accent
                )
            }
        } else {
            InverseCard {
                Overline("Hoá đơn", color = SunColors.textOnInverseMuted)
                Text(
                    if (d.visibleBills.isEmpty()) "Chưa có hoá đơn nào" else "Bạn đã trả hết hoá đơn",
                    style = SunTheme.type.titleMedium, color = SunColors.textOnInverse
                )
                Text("Chủ trọ gửi hoá đơn vào đầu tháng. Bạn sẽ thấy ở đây ngay khi có.", style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
            }
        }

        val u = usages(d.readings)
        val last = u.lastOrNull()
        val before = u.getOrNull(u.size - 2)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                "Điện", last?.electric?.toString() ?: "—", Modifier.weight(1f), unit = "kWh",
                caption = compare(last?.electric, before?.electric), onClick = { nav.navigate(Routes.T_METERS) }
            )
            StatTile(
                "Nước", last?.water?.toString() ?: "—", Modifier.weight(1f), unit = "m³",
                caption = compare(last?.water, before?.water), onClick = { nav.navigate(Routes.T_METERS) }
            )
        }

        SectionTitle("Việc cần làm")
        if (d.form == null) ActionCard("Đăng ký tạm trú", "Gửi thông tin cá nhân cho chủ trọ.", SunIcons.File, { nav.navigate(Routes.T_FORM) })
        ActionCard("Báo sự cố", "Hỏng gì? Gửi ảnh và mô tả ngắn.", SunIcons.Alert, { nav.navigate(Routes.T_REPORT) })
        if (d.form != null) ActionCard("Phiếu tạm trú đã gửi", "Bấm để xem hoặc sửa thông tin.", SunIcons.File, { nav.navigate(Routes.T_FORM) })
        ActionCard("SOS — Gọi chủ trọ", "Cháy, rò điện, ngập nước hoặc cần giúp gấp.", SunIcons.Phone, { sos = true }, tone = CardTone.Danger)
    }

    if (sos) SosSheet(d.owner, onDismiss = { sos = false })
}

fun dueText(b: Bill): String {
    if (b.dueDate <= 0) return "Tháng ${YearMonth.labelOf(b.month)}"
    val days = Fmt.daysUntil(b.dueDate)
    val tail = when {
        b.status == BillStatus.REPORTED -> "đã báo chuyển khoản"
        days > 0 -> "còn $days ngày"
        days == 0 -> "hạn hôm nay"
        else -> "quá hạn ${-days} ngày"
    }
    return "Hạn đóng ${Fmt.date(b.dueDate)} · $tail"
}

private fun compare(now: Long?, before: Long?): String = when {
    now == null -> "Chưa có số tháng này"
    before == null || before == 0L -> "Tháng đầu tiên"
    now == before -> "Bằng tháng trước"
    else -> {
        val pct = (abs(now - before) * 100.0 / before).roundToInt()
        (if (now < before) "↓ " else "↑ ") + "$pct% tháng trước"
    }
}

/** T24: skeleton while the room loads. */
@Composable
private fun LoadingHome() {
    SunScreen(hasBottomNav = true, spacing = 16.dp) {
        VSpace(20.dp)
        Skeleton(Modifier.fillMaxWidth(0.3f), height = 16.dp)
        Skeleton(Modifier.fillMaxWidth(0.6f), height = 32.dp)
        Skeleton(Modifier.fillMaxWidth(), height = 210.dp, radius = 24.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Skeleton(Modifier.weight(1f), height = 120.dp, radius = 24.dp)
            Skeleton(Modifier.weight(1f), height = 120.dp, radius = 24.dp)
        }
        Skeleton(Modifier.fillMaxWidth(0.3f), height = 20.dp)
        repeat(3) { Skeleton(Modifier.fillMaxWidth(), height = 88.dp, radius = 24.dp) }
        Text("Đang tải thông tin phòng…", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

// ------------------------------------------------------------------ T17 SOS

@Composable
fun SosSheet(owner: UserProfile?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    fun dial(number: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
            .onFailure { context.toast("Không mở được ứng dụng gọi điện") }
    }
    SunSheet(onDismiss) {
        com.example.fyp.ui.components.IconBadge(SunIcons.Phone, size = 80.dp, background = SunColors.bgDangerSoft, tint = SunColors.textDanger)
        Text("Gọi chủ trọ ngay?", style = SunTheme.type.titleMedium)
        Text(
            "Dùng khi cháy, rò điện, ngập nước hoặc có người cần giúp. Cuộc gọi sẽ mở ngay.",
            style = SunTheme.type.bodyLarge, color = SunColors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        val phone = owner?.phone.orEmpty()
        if (phone.isNotEmpty()) SunButton("Gọi ${owner?.name.orEmpty()} · $phone", { dial(phone); onDismiss() }, variant = ButtonVariant.Danger)
        else Text("Chủ trọ chưa có số điện thoại trong ứng dụng.", style = SunTheme.type.bodyMedium, color = SunColors.textDanger)
        SunButton("Gọi cứu hoả 114", { dial("114"); onDismiss() }, variant = ButtonVariant.Secondary)
        SunButton("Huỷ", onDismiss, variant = ButtonVariant.Ghost)
    }
}

// ------------------------------------------------------------------ T11 Bills tab / T26 empty

@Composable
private fun TenantBillsTab(d: TenantData) {
    val nav = LocalNav.current
    val bills = d.visibleBills
    SunScreen(hasBottomNav = true) {
        PageTitle("Hoá đơn", overline = d.plate)
        if (d.bills != null && bills.isEmpty()) {
            StateBlock(
                SunIcons.Receipt, "Chưa có hoá đơn",
                "Chủ trọ thường gửi hoá đơn vào đầu tháng. Bạn sẽ nhận thông báo ngay khi có.",
                badgeBg = SunColors.bgSubtle, badgeTint = SunColors.textPrimary
            )
            SunButton("Nhắn hỏi chủ trọ", { d.me?.roomId?.let { nav.navigate(Routes.chat(it)) } }, variant = ButtonVariant.Secondary)
            return@SunScreen
        }
        val head = bills.firstOrNull() ?: return@SunScreen
        val (chip, _) = billChip(head)
        InverseCard(onClick = { nav.navigate(Routes.tBill(head.id)) }) {
            Overline("Tháng ${YearMonth.monthNumberOf(head.month)} · $chip", color = SunColors.textOnInverseMuted)
            MoneyHero(head.total)
            Text(
                (if (head.dueDate > 0) "Hạn ${Fmt.date(head.dueDate)} · " else "") + "bấm để xem chi tiết",
                style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted
            )
        }
        if (bills.size > 1) {
            SectionTitle("Các tháng trước")
            RowGroup {
                bills.drop(1).forEachIndexed { i, b ->
                    if (i > 0) RowDivider()
                    val (c, tone) = billChip(b)
                    ListRow(
                        "Tháng ${YearMonth.monthNumberOf(b.month)}",
                        Fmt.vnd(b.total) + if (b.paidAt > 0) " · trả ${Fmt.dayMonth(b.paidAt)}" else "",
                        leading = { InitialsAvatar("T${YearMonth.monthNumberOf(b.month)}") },
                        trailing = { StatusChip(c, tone) },
                        onClick = { nav.navigate(Routes.tBill(b.id)) }
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ T20 Profile

@Composable
private fun TenantProfileTab(d: TenantData) {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    val scale by settings.textScale.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    val me = d.me
    val openIssues = d.issues.count { it.isOpen }

    SunScreen(hasBottomNav = true) {
        PageTitle("Hồ sơ")
        com.example.fyp.feature.common.ProfileCard(me)
        InverseCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Overline("Phòng đang ở", color = SunColors.textOnInverseMuted, modifier = Modifier.weight(1f))
                RoomPlate(d.plate, small = true)
            }
            Text(d.room?.address.orEmpty().ifEmpty { "Chưa có địa chỉ" }, style = SunTheme.type.bodyLarge, color = SunColors.textOnInverse)
            Text(
                "Chủ trọ: " + (d.owner?.name ?: "—") + (d.owner?.phone?.takeIf { it.isNotEmpty() }?.let { " · $it" } ?: ""),
                style = SunTheme.type.caption, color = SunColors.textOnInverseMuted
            )
        }
        RowGroup {
            com.example.fyp.ui.components.MenuRow("Sửa thông tin tài khoản", SunIcons.User, { nav.navigate(Routes.ACCOUNT) })
            RowDivider()
            com.example.fyp.ui.components.MenuRow(if (d.form == null) "Đăng ký tạm trú" else "Phiếu tạm trú đã gửi", SunIcons.File, { nav.navigate(Routes.T_FORM) })
            RowDivider()
            com.example.fyp.ui.components.MenuRow("Sự cố đã báo", SunIcons.Alert, { nav.navigate(Routes.T_ISSUES) }, trailingText = if (openIssues > 0) "$openIssues đang mở" else null)
            RowDivider()
            com.example.fyp.ui.components.MenuRow("Cỡ chữ", SunIcons.Type, { nav.navigate(Routes.TEXT_SIZE) }, trailingText = scale.label)
        }
        SunButton("Đăng xuất", { nav.resetTo(Routes.WELCOME); com.example.fyp.data.AuthRepo.signOut() }, variant = ButtonVariant.Secondary)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            com.example.fyp.ui.components.TextLink(
                "Xoá tài khoản", { confirmDelete = true },
                style = SunTheme.type.bodyLargeStrong.copy(color = SunColors.textDanger)
            )
        }
    }
    if (confirmDelete) com.example.fyp.feature.common.DeleteAccountDialog(
        owner = false,
        message = "Bạn sẽ rời ${d.plate} và mất lịch sử hoá đơn, tin nhắn. Không thể hoàn tác.",
        onDismiss = { confirmDelete = false }
    )
}
