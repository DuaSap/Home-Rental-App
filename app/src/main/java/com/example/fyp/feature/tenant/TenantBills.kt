package com.example.fyp.feature.tenant

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.example.fyp.ui.components.saveQrImage
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.toast
import com.example.fyp.data.Bill
import com.example.fyp.data.BillRepo
import com.example.fyp.data.BillStatus
import com.example.fyp.data.Fmt
import com.example.fyp.data.Room
import com.example.fyp.data.RoomRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.data.YearMonth
import com.example.fyp.data.usages
import com.example.fyp.feature.auth.SuccessBox
import com.example.fyp.ui.components.Bar
import com.example.fyp.ui.components.BarChart
import com.example.fyp.ui.components.BillLine
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.InfoBox
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.KeyValue
import com.example.fyp.ui.components.MoneyHero
import com.example.fyp.ui.components.MonthSwitcher
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.PhotoBox
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.SectionTitle
import com.example.fyp.ui.components.StatTile
import com.example.fyp.ui.components.StateBlock
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.TextLink
import com.example.fyp.ui.components.VSpace
import com.example.fyp.ui.components.billChip
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch

fun Context.copyText(label: String, text: String) {
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, text))
    toast("Đã sao chép")
}

/** "Nội dung chuyển khoản" the tenant should type: "P101 T12". */
fun transferNote(room: Room?, bill: Bill) = "P${room?.roomNumber.orEmpty().removePrefix("P.").removePrefix("P")} T${YearMonth.monthNumberOf(bill.month)}"

// ------------------------------------------------------------------ T12 Bill detail

@Composable
fun TenantBillScreen(billId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sampleMode = com.example.fyp.app.isSampleMode()
    val bill by rememberFlow(billId, com.example.fyp.app.sample { bill(billId) }) { BillRepo.observe(billId) }
    val room by produceState<Room?>(com.example.fyp.app.sample { room(bill(billId)?.roomId) }, bill?.roomId) { if (!sampleMode) value = bill?.roomId?.let { runCatching { RoomRepo.get(it) }.getOrNull() } }
    val owner by produceState<UserProfile?>(com.example.fyp.app.sample { owner }, room?.ownerId) { if (!sampleMode) value = room?.ownerId?.let { runCatching { UserRepo.get(it) }.getOrNull() } }
    var busy by remember { mutableStateOf(false) }

    val b = bill
    SunScreen(title = if (b == null) "Hoá đơn" else "Hoá đơn tháng ${YearMonth.monthNumberOf(b.month)}", onBack = { nav.popBackStack() }) {
        if (b == null) return@SunScreen
        val plate = plateText(room?.roomNumber.orEmpty())
        val (chip, tone) = billChip(b)
        InverseCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Overline("Tổng cộng · $plate", color = SunColors.textOnInverseMuted, modifier = Modifier.weight(1f))
                StatusChip(chip, tone)
            }
            MoneyHero(b.total)
            if (b.dueDate > 0) Text("Hạn đóng ${Fmt.date(b.dueDate)}", style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
        }
        RowGroup {
            val ym = YearMonth.parse(b.month)
            BillLine(SunIcons.Home, "Tiền phòng", ym?.let { "01/%02d – cuối tháng".format(it.month) } ?: "", b.roomFee)
            RowDivider()
            BillLine(SunIcons.Zap, "Điện", "${Fmt.money(b.electricUsage)} kWh × ${Fmt.vnd(b.electricPrice)}", b.electricCost)
            RowDivider()
            BillLine(SunIcons.Droplet, "Nước", "${Fmt.money(b.waterUsage)} m³ × ${Fmt.vnd(b.waterPrice)}", b.waterCost)
            b.fees.forEach { f -> RowDivider(); BillLine(SunIcons.File, f.name, "Cố định", f.amount) }
        }
        if (b.note.isNotEmpty()) InfoBox(background = SunColors.bgInfoSoft) {
            Text("Hoá đơn đã được cập nhật", style = SunTheme.type.bodyLargeStrong, color = SunColors.textInfo)
            Text(b.note, style = SunTheme.type.bodyMedium, color = SunColors.textInfo)
        }

        when (b.status) {
            BillStatus.PAID -> SuccessBox("Đã thanh toán", "Chủ trọ xác nhận đã nhận tiền ngày ${Fmt.date(b.paidAt)}.")
            BillStatus.CANCELLED -> InfoBox { Text("Hoá đơn này đã bị huỷ.", style = SunTheme.type.bodyLarge) }
            else -> {
                TransferBox(owner, transferNote(room, b), Math.round(b.total), onCopy = { context.copyText("STK", it) })
                if (b.status == BillStatus.REPORTED) {
                    InfoBox(background = SunColors.bgAccentSoft) {
                        Text("Đã báo chuyển khoản lúc ${Fmt.dateTime(b.reportedAt)}", style = SunTheme.type.bodyLargeStrong)
                        Text("Chủ trọ sẽ kiểm tra tài khoản và xác nhận.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
                    }
                } else {
                    SunButton("Tôi đã chuyển khoản", {
                        scope.launch {
                            busy = true
                            runCatching { BillRepo.setStatus(b.id, BillStatus.REPORTED) }
                                .onSuccess { nav.navigate(Routes.tPaid(b.id)) { popUpTo(Routes.T_MAIN) } }
                                .onFailure { context.toast(it.friendly()) }
                            busy = false
                        }
                    }, variant = ButtonVariant.Accent, loading = busy)
                }
            }
        }
        SunButton("Nhắn chủ trọ", { nav.navigate(Routes.chat(b.roomId)) }, variant = ButtonVariant.Secondary)
    }
}

@Composable
private fun TransferBox(owner: UserProfile?, note: String, amount: Long, onCopy: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val qr = remember(owner, note, amount) { com.example.fyp.data.VietQr.forOwner(owner, amount, note) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgAccentSoft).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Overline("Chuyển khoản", color = SunColors.textAccentStrong)
        if (owner == null || owner.bankAccount.isEmpty()) {
            Text("Chủ trọ chưa thêm số tài khoản", style = SunTheme.type.bodyLargeStrong)
            Text("Nhắn chủ trọ để hỏi cách thanh toán. Nội dung: $note", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        } else {
            if (qr != null) {
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    com.example.fyp.ui.components.QrImage(qr, "Mã VietQR chuyển ${Fmt.vnd(amount)} cho chủ trọ", size = 200.dp)
                }
                Text(
                    "Mở app ngân hàng → Quét QR → chọn ảnh vừa lưu. Số tiền và nội dung đã điền sẵn.",
                    style = SunTheme.type.bodyMedium, color = SunColors.textSecondary
                )
                com.example.fyp.ui.components.SunButton("Lưu ảnh QR vào máy", {
                    val ok = context.saveQrImage(qr, "VietQR-" + note.replace(" ", "-"))
                    context.toast(if (ok) "Đã lưu ảnh QR vào máy, mở trong app Ảnh" else "Không lưu được ảnh")
                }, variant = com.example.fyp.ui.components.ButtonVariant.Secondary, size = com.example.fyp.ui.components.ButtonSize.Medium, leadingIcon = SunIcons.Download)
                VSpace(4.dp)
            }
            val bankShort = com.example.fyp.data.Banks.find(owner.bankName)?.short ?: owner.bankName
            Text("$bankShort · ${owner.bankHolder.ifEmpty { owner.name }}", style = SunTheme.type.bodyLargeStrong)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("STK: ${owner.bankAccount}", style = SunTheme.type.bodyLarge, modifier = Modifier.weight(1f))
                TextLink("Sao chép", { onCopy(owner.bankAccount) }, style = SunTheme.type.label)
            }
            Text("Nội dung: $note", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
    }
}

// ------------------------------------------------------------------ T13 Reported

@Composable
fun PaidReportedScreen(billId: String) {
    val nav = LocalNav.current
    val sampleMode = com.example.fyp.app.isSampleMode()
    val bill by rememberFlow(billId, com.example.fyp.app.sample { bill(billId) }) { BillRepo.observe(billId) }
    val room by produceState<Room?>(com.example.fyp.app.sample { room(bill(billId)?.roomId) }, bill?.roomId) { if (!sampleMode) value = bill?.roomId?.let { runCatching { RoomRepo.get(it) }.getOrNull() } }
    SunScreen(spacing = 16.dp) {
        VSpace(24.dp)
        IconBadge(SunIcons.Check, size = 96.dp, background = SunColors.bgSuccessSoft, tint = SunColors.textSuccess)
        Text("Đã báo cho chủ trọ", style = SunTheme.type.titleLarge)
        Text("Chủ trọ sẽ kiểm tra tài khoản và xác nhận. Bạn sẽ nhận thông báo khi xong.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        val b = bill ?: return@SunScreen
        SunCard {
            KeyValue("Hoá đơn", "Tháng ${YearMonth.monthNumberOf(b.month)} · ${plateText(room?.roomNumber.orEmpty())}")
            KeyValue("Số tiền", Fmt.vnd(b.total), strong = true)
            KeyValue("Báo lúc", Fmt.dateTime(b.reportedAt))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Trạng thái", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, modifier = Modifier.weight(1f))
                val (c, t) = billChip(b)
                StatusChip(c, t)
            }
        }
        SunButton("Về trang chủ", { nav.popBackStack(Routes.T_MAIN, inclusive = false) })
        SunButton("Xem hoá đơn", { nav.navigate(Routes.tBill(b.id)) { popUpTo(Routes.T_MAIN) } }, variant = ButtonVariant.Secondary)
    }
}

// ------------------------------------------------------------------ T10 Electricity & water

@Composable
fun MetersScreen() {
    val nav = LocalNav.current
    val d = rememberTenantData()
    val list = usages(d.readings)
    var index by remember(list.size) { mutableIntStateOf(list.lastIndex) }

    SunScreen(title = "Điện nước", onBack = { nav.popBackStack() }) {
        if (list.isEmpty()) {
            StateBlock(
                SunIcons.Zap, "Chưa có chỉ số",
                "Chủ trọ ghi số điện nước vào cuối tháng. Bạn sẽ thấy số và ảnh công tơ ở đây.",
                badgeBg = SunColors.bgSubtle, badgeTint = SunColors.textPrimary
            )
            return@SunScreen
        }
        val cur = list[index.coerceIn(0, list.lastIndex)]
        MonthSwitcher(
            YearMonth.labelOf(cur.month),
            onPrev = { if (index > 0) index-- }, onNext = { if (index < list.lastIndex) index++ },
            nextEnabled = index < list.lastIndex
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(
                "Điện", cur.electric?.toString() ?: "—", Modifier.weight(1f), unit = "kWh",
                caption = cur.prev?.let { "${Fmt.money(it.electric)} – ${Fmt.money(cur.reading.electric)}" } ?: "Số: ${Fmt.money(cur.reading.electric)}"
            )
            StatTile(
                "Nước", cur.water?.toString() ?: "—", Modifier.weight(1f), unit = "m³",
                caption = cur.prev?.let { "${Fmt.money(it.water)} – ${Fmt.money(cur.reading.water)}" } ?: "Số: ${Fmt.money(cur.reading.water)}"
            )
        }
        val recent = list.takeLast(6).filter { it.electric != null }
        if (recent.isNotEmpty()) SunCard(spacing = 16.dp) {
            Text("Điện ${recent.size} tháng gần đây (kWh)", style = SunTheme.type.bodyLargeStrong)
            BarChart(recent.map {
                Bar("T${YearMonth.monthNumberOf(it.month)}", (it.electric ?: 0).toDouble(), "${it.electric}", highlight = it.month == cur.month)
            })
        }
        SectionTitle("Ảnh công tơ · chủ trọ chụp ${Fmt.dayMonth(cur.reading.timestamp)}")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PhotoBox(cur.reading.electricImageUrl, cur.reading.legacyElectricImage, "Công tơ điện", Modifier.weight(1f).aspectRatio(1.4f))
            PhotoBox(cur.reading.waterImageUrl, cur.reading.legacyWaterImage, "Công tơ nước", Modifier.weight(1f).aspectRatio(1.4f))
        }
    }
}
