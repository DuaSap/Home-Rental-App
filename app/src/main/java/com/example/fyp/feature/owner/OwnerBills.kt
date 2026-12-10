package com.example.fyp.feature.owner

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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalOnline
import com.example.fyp.app.Routes
import com.example.fyp.app.appScope
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.toast
import com.example.fyp.data.AnnouncementRepo
import com.example.fyp.data.Bill
import com.example.fyp.data.BillRepo
import com.example.fyp.data.BillStatus
import com.example.fyp.data.ChatRepo
import com.example.fyp.data.Fee
import com.example.fyp.data.Fmt
import com.example.fyp.data.Xlsx
import com.example.fyp.data.YearMonth
import com.example.fyp.ui.components.AmountRow
import com.example.fyp.ui.components.Bar
import com.example.fyp.ui.components.BarChart
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.ChipTone
import com.example.fyp.ui.components.InfoBox
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.ListRow
import com.example.fyp.ui.components.MoneyField
import com.example.fyp.ui.components.MoneyHero
import com.example.fyp.ui.components.MonthSwitcher
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.Segmented
import com.example.fyp.ui.components.StatTile
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunDialog
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.TextLink
import com.example.fyp.ui.components.billChip
import com.example.fyp.ui.components.initialsOf
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch

/** Breakdown card: electricity, water, room, fees, optional total lines. */
@Composable
fun Breakdown(b: Bill, extra: @Composable () -> Unit = {}) {
    SunCard(spacing = 14.dp) {
        AmountRow("Điện · ${Fmt.money(b.electricUsage)} kWh", Fmt.vnd(b.electricCost))
        AmountRow("Nước · ${Fmt.money(b.waterUsage)} m³", Fmt.vnd(b.waterCost))
        AmountRow("Tiền phòng", Fmt.vnd(b.roomFee))
        b.fees.forEach { AmountRow(it.name, Fmt.vnd(it.amount)) }
        extra()
    }
}

fun Bill.recalc(): Bill = copy(total = electricUsage * electricPrice + waterUsage * waterPrice + roomFee + fees.sumOf { it.amount })

// ------------------------------------------------------------------ Pick a room to bill

@Composable
fun PickRoomScreen(month: String) {
    val nav = LocalNav.current
    val d = rememberOwnerData()
    SunScreen(title = "Lập hoá đơn", onBack = { nav.popBackStack() }) {
        Text(YearMonth.labelOf(month) + " · chọn phòng", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        RowGroup {
            d.roomList.filter { !it.isEmpty }.forEachIndexed { i, r ->
                if (i > 0) RowDivider()
                val bill = d.billFor(r.id, month)
                val reading = d.readingFor(r.id, month)
                val (chip, tone) = when {
                    bill != null -> billChip(bill, tenantView = false)
                    reading != null -> "Đủ chỉ số" to ChipTone.Success
                    else -> "Chưa ghi số" to ChipTone.Warning
                }
                ListRow(
                    plateText(r.roomNumber), d.tenantNames(r.id).ifEmpty { "Người thuê" } + if (bill != null) " · ${Fmt.vnd(bill.total)}" else "",
                    leading = { RoomPlate(plateText(r.roomNumber), small = true) },
                    trailing = { StatusChip(chip, tone) },
                    onClick = { nav.navigate(if (bill != null) Routes.oEditBill(bill.id) else Routes.oCreateBill(r.id, month)) }
                )
            }
        }
    }
}

// ------------------------------------------------------------------ O14 Create bill (+O31 saved offline)

@Composable
fun CreateBillScreen(roomId: String, month: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val online = LocalOnline.current
    val d = rememberOwnerData()
    val room = d.room(roomId)
    val cur = d.readingFor(roomId, month)
    val prev = d.previousReading(roomId, month)
    var ePrice by rememberSaveable { mutableStateOf("") }
    var wPrice by rememberSaveable { mutableStateOf("") }
    var roomFee by rememberSaveable { mutableStateOf("") }
    var fees by remember { mutableStateOf<List<Fee>?>(null) }
    var addFee by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var pendingOffline by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(d.me, room) {
        val m = d.me ?: return@LaunchedEffect
        val r = room ?: return@LaunchedEffect
        // Prices come from the room (owner's old shared prices for rooms that have none).
        if (ePrice.isEmpty()) ePrice = r.electricPriceOr(m).toString()
        if (wPrice.isEmpty()) wPrice = r.waterPriceOr(m).toString()
        if (roomFee.isEmpty()) roomFee = r.price.toString()
        if (fees == null) fees = r.feesOr(m)
    }

    val eUse = if (cur != null && prev != null) (cur.electric - prev.electric).coerceAtLeast(0) else 0
    val wUse = if (cur != null && prev != null) (cur.water - prev.water).coerceAtLeast(0) else 0
    val bill = Bill(
        roomId = roomId, month = month,
        electricFrom = prev?.electric ?: 0, electricTo = cur?.electric ?: 0, waterFrom = prev?.water ?: 0, waterTo = cur?.water ?: 0,
        electricUsage = eUse.toDouble(), waterUsage = wUse.toDouble(),
        electricPrice = (ePrice.toLongOrNull() ?: 0).toDouble(), waterPrice = (wPrice.toLongOrNull() ?: 0).toDouble(),
        roomFee = (roomFee.toLongOrNull() ?: 0).toDouble(), fees = fees.orEmpty(),
        status = BillStatus.UNPAID, dueDate = YearMonth.parse(month)?.dueDate() ?: 0,
    ).recalc()
    val plate = plateText(room?.roomNumber.orEmpty())

    SunScreen(title = "Lập hoá đơn", onBack = { nav.popBackStack() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoomPlate(plate)
            Text(YearMonth.labelOf(month), style = SunTheme.type.heading, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        if (pendingOffline) {
            Breakdown(bill) { AmountRow("Tổng cộng", Fmt.vnd(bill.total), strong = true) }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgAccentSoft).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Overline("Trạng thái", color = SunColors.textAccentStrong, modifier = Modifier.weight(1f))
                    StatusChip(if (online) "Đang gửi" else "Chờ gửi", ChipTone.Warning)
                }
                Text("Hoá đơn đã lưu trên máy. Sẽ tự gửi cho người thuê khi có mạng lại, bạn không cần làm gì thêm.", style = SunTheme.type.bodyLarge)
            }
            SunButton("Thử gửi lại ngay", { context.toast(if (online) "Đã có mạng, hoá đơn đang được gửi" else "Vẫn chưa có mạng") }, variant = ButtonVariant.Secondary)
            SunButton("Về màn Thu tiền", { nav.popBackStack(Routes.O_MAIN, false) }, variant = ButtonVariant.Ghost)
            return@SunScreen
        }
        if (cur == null) InfoBox(background = SunColors.bgAccentSoft) {
            Text("Chưa ghi chỉ số tháng này", style = SunTheme.type.bodyLargeStrong)
            Text("Ghi số điện nước trước để tính tiền đúng.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
            SunButton("Ghi chỉ số $plate", { nav.navigate(Routes.oMeter(roomId)) }, size = com.example.fyp.ui.components.ButtonSize.Medium, fullWidth = false)
        } else if (prev == null) InfoBox {
            Text("Tháng đầu tiên của phòng: chưa có số tháng trước nên điện nước tính 0.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MoneyField("Giá điện / kWh", ePrice, { ePrice = it }, Modifier.weight(1f))
            MoneyField("Giá nước / m³", wPrice, { wPrice = it }, Modifier.weight(1f))
        }
        MoneyField("Tiền phòng", roomFee, { roomFee = it })
        Breakdown(bill) {
            Box(Modifier.clickable(role = Role.Button) { addFee = true }.padding(vertical = 4.dp)) {
                Text("+ Thêm khoản phí", style = SunTheme.type.label)
            }
            if (fees.orEmpty().isNotEmpty()) TextLink("Bỏ khoản phí cuối", { fees = fees.orEmpty().dropLast(1) }, style = SunTheme.type.caption)
        }
        InverseCard {
            Overline("Tổng cộng", color = SunColors.textOnInverseMuted)
            MoneyHero(bill.total)
        }
        SunButton("Gửi hoá đơn cho người thuê", {
            if (!online) {
                // Firestore keeps the write locally and syncs it when the phone is back online.
                appScope.launch { runCatching { BillRepo.saveNew(bill) } }
                pendingOffline = true
                return@SunButton
            }
            scope.launch {
                busy = true
                runCatching { BillRepo.saveNew(bill) }
                    .onSuccess { context.toast("Đã gửi hoá đơn $plate"); nav.popBackStack() }
                    .onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, variant = ButtonVariant.Accent, enabled = bill.total > 0, loading = busy)
    }
    if (addFee) FeeDialog(onAdd = { fees = fees.orEmpty() + it; addFee = false }, onDismiss = { addFee = false })
}

@Composable
private fun FeeDialog(onAdd: (Fee) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    SunDialog(onDismiss) {
        Text("Thêm khoản phí", style = SunTheme.type.titleMedium)
        SunTextField("Tên khoản", name, { name = it }, placeholder = "VD: Gửi xe")
        MoneyField("Số tiền", amount, { amount = it })
        SunButton("Thêm", { onAdd(Fee(name.trim(), amount.toLongOrNull() ?: 0)) }, enabled = name.isNotBlank() && (amount.toLongOrNull() ?: 0) > 0)
        SunButton("Huỷ", onDismiss, variant = ButtonVariant.Secondary)
    }
}

// ------------------------------------------------------------------ O15 Confirm payment

@Composable
fun ConfirmPaymentScreen(billId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val bill by rememberFlow(billId, com.example.fyp.app.sample { bill(billId) }) { BillRepo.observe(billId) }
    var busy by remember { mutableStateOf(false) }
    val b = bill
    SunScreen(title = "Xác nhận thanh toán", onBack = { nav.popBackStack() }) {
        if (b == null) return@SunScreen
        val tenants = d.tenantsOf(b.roomId)
        val plate = d.plate(b.roomId)
        SunCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                InitialsAvatar(initialsOf(tenants.firstOrNull()?.name.orEmpty()), size = 56.dp)
                Column {
                    Text(tenants.joinToString(", ") { it.name }.ifEmpty { "Người thuê" }, style = SunTheme.type.heading)
                    Text(
                        if (b.status == BillStatus.REPORTED) "Báo đã chuyển khoản · ${Fmt.time(b.reportedAt)} ${Fmt.relativeDay(b.reportedAt).lowercase()}"
                        else billChip(b, false).first,
                        style = SunTheme.type.bodyMedium, color = SunColors.textSecondary
                    )
                }
            }
        }
        InverseCard {
            Overline("Hoá đơn T${YearMonth.monthNumberOf(b.month)} · $plate", color = SunColors.textOnInverseMuted)
            MoneyHero(b.total)
            if (b.dueDate > 0) Text("Hạn ${Fmt.date(b.dueDate)}", style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgAccentSoft).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Overline("Kiểm tra tài khoản", color = SunColors.textAccentStrong)
            Text(
                "${d.me?.bankName?.ifEmpty { "Tài khoản" } ?: "Tài khoản"} có khoản ${Fmt.vnd(b.total)} với nội dung “${com.example.fyp.feature.tenant.transferNote(d.room(b.roomId), b)}”.",
                style = SunTheme.type.bodyLarge
            )
        }
        if (b.isPaid) InfoBox { Text("Đã xác nhận ngày ${Fmt.date(b.paidAt)}.", style = SunTheme.type.bodyLarge) }
        else {
            SunButton("Đã nhận đủ tiền", {
                scope.launch {
                    busy = true
                    runCatching { BillRepo.setStatus(b.id, BillStatus.PAID) }
                        .onSuccess { context.toast("Đã xác nhận $plate"); nav.popBackStack() }
                        .onFailure { context.toast(it.friendly()) }
                    busy = false
                }
            }, loading = busy)
            SunButton("Chưa thấy tiền · nhắn người thuê", {
                scope.launch {
                    runCatching { BillRepo.setStatus(b.id, BillStatus.UNPAID) }
                    nav.navigate(Routes.chat(b.roomId))
                }
            }, variant = ButtonVariant.Secondary)
        }
    }
}

// ------------------------------------------------------------------ O29 Bills of one room

@Composable
fun RoomBillsScreen(roomId: String) {
    val nav = LocalNav.current
    val d = rememberOwnerData()
    val year = YearMonth.now().year
    val bills = d.liveBills.filter { it.roomId == roomId }.sortedByDescending { it.month }
    val paidYear = bills.filter { it.isPaid && it.month.startsWith("$year") }
    val paidAll = bills.filter { it.isPaid }
    val onTime = paidAll.count { it.dueDate <= 0 || it.paidAt <= it.dueDate }
    val late = paidAll.size - onTime
    SunScreen(title = "Hoá đơn ${d.plate(roomId)}", onBack = { nav.popBackStack() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Đã thu $year", Fmt.millions(paidYear.sumOf { it.total }), Modifier.weight(1f), unit = "tr", caption = "${paidYear.size} hoá đơn")
            StatTile("Đúng hạn", "$onTime", Modifier.weight(1f), unit = "/${paidAll.size}", caption = if (late > 0) "$late lần trễ" else "Chưa trễ lần nào")
        }
        if (bills.isNotEmpty()) RowGroup {
            bills.forEachIndexed { i, b ->
                if (i > 0) RowDivider()
                val (chip, tone) = billChip(b, tenantView = true)
                val sub = when {
                    b.isPaid -> "Trả ${Fmt.dayMonth(b.paidAt)}" + if (b.dueDate in 1 until b.paidAt) " · trễ ${((b.paidAt - b.dueDate) / 86_400_000L).coerceAtLeast(1)} ngày" else ""
                    else -> "Gửi ${Fmt.dayMonth(b.timestamp)}" + if (b.dueDate > 0) " · hạn ${Fmt.dayMonth(b.dueDate)}" else ""
                }
                ListRow(
                    Fmt.vnd(b.total), sub,
                    leading = { InitialsAvatar("T${YearMonth.monthNumberOf(b.month)}", background = SunColors.bgSubtle, color = SunColors.textPrimary) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusChip(chip, tone); Icon(SunIcons.ChevronRight, null, tint = SunColors.textSecondary)
                        }
                    },
                    onClick = { nav.navigate(if (b.status == BillStatus.REPORTED) Routes.oConfirm(b.id) else Routes.oEditBill(b.id)) }
                )
            }
        }
        val nextMonth = generateSequence(YearMonth.now()) { it.prev() }.take(3).firstOrNull { m -> d.billFor(roomId, m.key) == null } ?: YearMonth.now()
        SunButton("Lập hoá đơn tháng mới", { nav.navigate(Routes.oCreateBill(roomId, nextMonth.key)) }, variant = ButtonVariant.Secondary, leadingIcon = SunIcons.Plus)
    }
}

// ------------------------------------------------------------------ O30 Edit bill

@Composable
fun EditBillScreen(billId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val original by rememberFlow(billId, com.example.fyp.app.sample { bill(billId) }) { BillRepo.observe(billId) }
    var eTo by rememberSaveable { mutableStateOf("") }
    var wTo by rememberSaveable { mutableStateOf("") }
    var ePrice by rememberSaveable { mutableStateOf("") }
    var wPrice by rememberSaveable { mutableStateOf("") }
    var roomFee by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var cancel by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val o = original
    // Old bills stored usage only: then the fields edit usage directly.
    val usageMode = o != null && o.electricTo == 0L && o.waterTo == 0L
    LaunchedEffect(o) {
        if (o == null || loaded) return@LaunchedEffect
        eTo = (if (usageMode) o.electricUsage.toLong() else o.electricTo).toString()
        wTo = (if (usageMode) o.waterUsage.toLong() else o.waterTo).toString()
        ePrice = o.electricPrice.toLong().toString(); wPrice = o.waterPrice.toLong().toString()
        roomFee = o.roomFee.toLong().toString(); loaded = true
    }
    SunScreen(title = if (o == null) "Hoá đơn" else "Hoá đơn T${YearMonth.monthNumberOf(o.month)} · ${d.plate(o.roomId)}", onBack = { nav.popBackStack() }) {
        if (o == null) return@SunScreen
        if (o.isPaid || o.status == BillStatus.CANCELLED) {
            val (c, t) = billChip(o)
            Row { StatusChip(c, t) }
            Breakdown(o) { HorizontalDivider(color = SunColors.borderDefault); AmountRow("Tổng cộng", Fmt.vnd(o.total), strong = true) }
            if (o.note.isNotEmpty()) InfoBox { Text("Ghi chú: ${o.note}", style = SunTheme.type.bodyMedium) }
            Text("Hoá đơn đã thanh toán thì không sửa được, chỉ xem.", style = SunTheme.type.caption, color = SunColors.textSecondary)
            return@SunScreen
        }
        val e = eTo.toLongOrNull() ?: 0
        val w = wTo.toLongOrNull() ?: 0
        val edited = o.copy(
            electricTo = if (usageMode) 0 else e, waterTo = if (usageMode) 0 else w,
            electricUsage = (if (usageMode) e else (e - o.electricFrom).coerceAtLeast(0)).toDouble(),
            waterUsage = (if (usageMode) w else (w - o.waterFrom).coerceAtLeast(0)).toDouble(),
            electricPrice = (ePrice.toLongOrNull() ?: 0).toDouble(), waterPrice = (wPrice.toLongOrNull() ?: 0).toDouble(),
            roomFee = (roomFee.toLongOrNull() ?: 0).toDouble(),
        ).recalc()

        InfoBox(background = SunColors.bgInfoSoft) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(SunIcons.Alert, null, tint = SunColors.textInfo)
                Text("Người thuê đã nhận hoá đơn này. Khi lưu, họ sẽ được báo “Hoá đơn đã được cập nhật” kèm lý do.", style = SunTheme.type.bodyMedium, color = SunColors.textInfo)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SunTextField(if (usageMode) "Số điện dùng" else "Chỉ số điện", eTo, { eTo = it.filter(Char::isDigit) }, Modifier.weight(1f),
                keyboardType = KeyboardType.Number, helper = if (usageMode) "kWh" else "Trước: ${Fmt.money(o.electricFrom)}")
            MoneyField("Giá điện / kWh", ePrice, { ePrice = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SunTextField(if (usageMode) "Số nước dùng" else "Chỉ số nước", wTo, { wTo = it.filter(Char::isDigit) }, Modifier.weight(1f),
                keyboardType = KeyboardType.Number, helper = if (usageMode) "m³" else "Trước: ${Fmt.money(o.waterFrom)}")
            MoneyField("Giá nước / m³", wPrice, { wPrice = it }, Modifier.weight(1f))
        }
        MoneyField("Tiền phòng", roomFee, { roomFee = it })
        Breakdown(edited) {
            HorizontalDivider(color = SunColors.borderDefault)
            AmountRow("Tổng mới", Fmt.vnd(edited.total), strong = true)
            AmountRow("Trước khi sửa", Fmt.vnd(o.total), muted = true)
        }
        SunTextField("Lý do sửa", reason, { reason = it; error = null }, placeholder = "VD: Nhập nhầm chỉ số nước", error = error)
        SunButton("Lưu & báo người thuê", {
            if (reason.isBlank()) { error = "Ghi lý do để người thuê hiểu"; return@SunButton }
            if (!usageMode && (e < o.electricFrom || w < o.waterFrom)) { error = "Chỉ số mới không được nhỏ hơn số trước"; return@SunButton }
            scope.launch {
                busy = true
                runCatching {
                    BillRepo.update(edited.copy(note = reason.trim(), status = if (o.status == BillStatus.REPORTED) BillStatus.UNPAID else o.status))
                    AnnouncementRepo.send(listOf(o.roomId), "bill_update", "Hoá đơn", "Hoá đơn tháng ${YearMonth.monthNumberOf(o.month)} đã được cập nhật: ${reason.trim()}")
                }.onSuccess { context.toast("Đã lưu và báo người thuê"); nav.popBackStack() }
                    .onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, loading = busy)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextLink("Huỷ hoá đơn này", { cancel = true }, style = SunTheme.type.bodyLargeStrong.copy(color = SunColors.textDanger))
        }
        Text("Hoá đơn đã thanh toán thì không sửa được, chỉ xem.", style = SunTheme.type.caption, color = SunColors.textSecondary)
    }
    if (cancel && o != null) ConfirmDialog(
        avatar = null, title = "Huỷ hoá đơn T${YearMonth.monthNumberOf(o.month)}?",
        text = "Người thuê sẽ không còn thấy hoá đơn này. Bạn có thể lập hoá đơn mới cho tháng này.",
        confirm = "Huỷ hoá đơn",
        onConfirm = {
            scope.launch {
                runCatching { BillRepo.setStatus(o.id, BillStatus.CANCELLED) }
                cancel = false; nav.popBackStack()
            }
        },
        onDismiss = { cancel = false }
    )
}

// ------------------------------------------------------------------ O26 Payment reminders

@Composable
fun RemindScreen(month: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val open = d.roomList.mapNotNull { d.billFor(it.id, month) }.filter { it.isOpen }
    val remindable = open.filter { it.status == BillStatus.UNPAID }
    var picked by rememberSaveable { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(remindable.size) { if (picked == null && remindable.isNotEmpty()) picked = remindable.map { it.id }.toSet() }
    val m = YearMonth.monthNumberOf(month)
    var message by rememberSaveable { mutableStateOf("Chào {tên}, hoá đơn tháng $m của phòng {phòng} là {số tiền}, hạn {ngày}. Nhờ bạn thanh toán sớm nhé. Cảm ơn!") }
    var busy by remember { mutableStateOf(false) }
    val sel = picked.orEmpty()

    SunScreen(title = "Nhắc tiền", onBack = { nav.popBackStack() }) {
        StatTile(
            "Chưa thu tháng $m", Fmt.millions(open.sumOf { it.total }), Modifier.fillMaxWidth(), unit = "tr",
            caption = "${open.size} phòng · bấm chọn phòng cần nhắc"
        )
        RowGroup {
            open.forEachIndexed { i, b ->
                if (i > 0) RowDivider()
                val enabled = b.status == BillStatus.UNPAID
                val checked = b.id in sel
                val (chip, tone) = billChip(b, tenantView = false)
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (checked) SunColors.bgAccentSoft else SunColors.bgSurface)
                        .clickable(enabled = enabled, role = Role.Checkbox) { picked = if (checked) sel - b.id else sel + b.id }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (checked) SunColors.actionPrimary else SunColors.bgSubtle),
                        contentAlignment = Alignment.Center
                    ) { if (checked) Icon(SunIcons.Check, null, tint = SunColors.textOnInverse, modifier = Modifier.size(18.dp)) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RoomPlate(d.plate(b.roomId), small = true)
                            StatusChip(if (b.isOverdue) "Quá hạn ${-Fmt.daysUntil(b.dueDate)} ngày" else chip, tone)
                        }
                        Text(
                            d.tenantNames(b.roomId).ifEmpty { "Người thuê" } + if (enabled) " · ${Fmt.vnd(b.total)}" else " · đã báo chuyển khoản",
                            style = SunTheme.type.bodyMedium, color = if (enabled) SunColors.textSecondary else SunColors.textDisabled
                        )
                    }
                }
            }
        }
        SunTextField("Lời nhắn", message, { message = it }, singleLine = false, minLines = 3, helper = "{tên}, {phòng}… sẽ tự điền cho từng người")
        SunButton("Gửi nhắc ${sel.size} phòng", {
            scope.launch {
                busy = true
                runCatching {
                    remindable.filter { it.id in sel }.forEach { b ->
                        val text = message
                            .replace("{tên}", d.tenantNames(b.roomId).ifEmpty { "bạn" })
                            .replace("{phòng}", d.plate(b.roomId))
                            .replace("{số tiền}", Fmt.vnd(b.total))
                            .replace("{ngày}", Fmt.date(b.dueDate))
                        ChatRepo.send(b.roomId, text)
                        AnnouncementRepo.send(listOf(b.roomId), "reminder", "Nhắc tiền", text)
                    }
                }.onSuccess { context.toast("Đã gửi nhắc"); nav.popBackStack() }.onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, enabled = sel.isNotEmpty(), loading = busy)
    }
}

// ------------------------------------------------------------------ O28 Revenue report

@Composable
fun RevenueScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val d = rememberOwnerData()
    var mode by rememberSaveable { mutableIntStateOf(1) }
    var year by rememberSaveable { mutableIntStateOf(YearMonth.now().year) }
    var ym by remember { mutableStateOf(YearMonth.now()) }
    val paid = d.liveBills.filter { it.isPaid }

    SunScreen(title = "Báo cáo", onBack = { nav.popBackStack() }) {
        Segmented(listOf("Theo tháng", "Theo năm"), mode, { mode = it })
        val scope: List<Bill>
        if (mode == 1) {
            MonthSwitcher("Năm $year", { year-- }, { year++ }, nextEnabled = year < YearMonth.now().year)
            scope = paid.filter { it.month.startsWith("$year-") }
            val last = paid.filter { it.month.startsWith("${year - 1}-") }.sumOf { it.total }
            val total = scope.sumOf { it.total }
            InverseCard {
                Overline("Tổng thu $year", color = SunColors.textOnInverseMuted)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Fmt.millions(total), style = SunTheme.type.display, color = SunColors.textOnInverse)
                    Text("triệu", style = SunTheme.type.heading, color = SunColors.textOnInverse, modifier = Modifier.padding(bottom = 6.dp))
                }
                if (last > 0) {
                    val pct = ((total - last) * 100 / last).toInt()
                    Text("${if (pct >= 0) "Tăng" else "Giảm"} ${kotlin.math.abs(pct)}% so với ${year - 1}", style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
                }
            }
            SunCard(spacing = 16.dp) {
                Text("Thu theo tháng (triệu đồng)", style = SunTheme.type.bodyLargeStrong)
                val now = YearMonth.now()
                BarChart((1..12).map { mo ->
                    val v = scope.filter { YearMonth.monthNumberOf(it.month) == mo }.sumOf { it.total }
                    Bar("$mo", v, "", highlight = year == now.year && mo == now.month)
                }, showValues = false)
                if (year == now.year) {
                    val expected = d.roomList.mapNotNull { d.billFor(it.id, now.key) }.sumOf { it.total }
                    val got = scope.filter { it.month == now.key }.sumOf { it.total }
                    Text("Tháng ${now.month} đang thu (${Fmt.millions(got)} / ${Fmt.millions(expected)} triệu)", style = SunTheme.type.caption, color = SunColors.textSecondary)
                }
            }
        } else {
            MonthSwitcher(ym.label, { ym = ym.prev() }, { ym = ym.next() }, nextEnabled = ym < YearMonth.now())
            scope = paid.filter { it.month == ym.key }
            InverseCard {
                Overline("Tổng thu tháng ${ym.month}", color = SunColors.textOnInverseMuted)
                MoneyHero(scope.sumOf { it.total })
                Text("${scope.size} phòng đã trả", style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
            }
            if (scope.isNotEmpty()) SunCard(spacing = 16.dp) {
                Text("Theo phòng (triệu đồng)", style = SunTheme.type.bodyLargeStrong)
                BarChart(scope.sortedBy { d.room(it.roomId)?.roomNumber }.map { Bar(d.room(it.roomId)?.roomNumber.orEmpty(), it.total, Fmt.millions(it.total)) })
            }
        }
        SunCard(spacing = 12.dp) {
            Text("Cơ cấu", style = SunTheme.type.bodyLargeStrong)
            AmountRow("Tiền phòng", Fmt.millions(scope.sumOf { it.roomFee }) + " tr")
            AmountRow("Điện", Fmt.millions(scope.sumOf { it.electricCost }) + " tr")
            AmountRow("Nước", Fmt.millions(scope.sumOf { it.waterCost }) + " tr")
            AmountRow("Phí khác", Fmt.millions(scope.sumOf { b -> b.fees.sumOf { it.amount } }) + " tr")
        }
        SunButton("Xuất file Excel", {
            runCatching {
                val rows = mutableListOf<List<Any?>>(listOf("Tháng", "Phòng", "Người thuê", "Tiền phòng", "Điện (kWh)", "Tiền điện", "Nước (m³)", "Tiền nước", "Phí khác", "Tổng", "Ngày trả"))
                scope.sortedWith(compareBy({ it.month }, { d.room(it.roomId)?.roomNumber })).forEach { b ->
                    rows += listOf(
                        b.month, d.plate(b.roomId), d.tenantNames(b.roomId), b.roomFee.toLong(), b.electricUsage.toLong(), b.electricCost.toLong(),
                        b.waterUsage.toLong(), b.waterCost.toLong(), b.fees.sumOf { it.amount }, b.total.toLong(), Fmt.date(b.paidAt)
                    )
                }
                val name = if (mode == 1) "doanh-thu-$year.xlsx" else "doanh-thu-${ym.key}.xlsx"
                Xlsx.saveToDownloads(context, name, "Doanh thu", rows)
                name
            }.onSuccess { context.toast("Đã lưu vào Tải xuống: $it") }.onFailure { context.toast(it.friendly()) }
        }, variant = ButtonVariant.Secondary, leadingIcon = SunIcons.Download)
    }
}
