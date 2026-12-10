package com.example.fyp.feature.owner

import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.rememberMe
import com.example.fyp.app.toast
import com.example.fyp.data.Fee
import com.example.fyp.data.AnnouncementRepo
import com.example.fyp.data.Fmt
import com.example.fyp.data.JoinRequest
import com.example.fyp.data.RequestRepo
import com.example.fyp.data.RoomRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.feature.tenant.copyText
import com.example.fyp.ui.components.ActionCard
import com.example.fyp.ui.components.ButtonPair
import com.example.fyp.ui.components.ButtonSize
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.ChipTone
import com.example.fyp.ui.components.FilterChip
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.InfoBox
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.ListRow
import com.example.fyp.ui.components.MoneyField
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.SectionTitle
import com.example.fyp.ui.components.Segmented
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunDialog
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunStepper
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.TextLink
import com.example.fyp.ui.components.VSpace
import com.example.fyp.ui.components.initialsOf
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ O08 Add room

@Composable
fun AddRoomScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    var number by rememberSaveable { mutableStateOf("") }
    var max by rememberSaveable { mutableIntStateOf(2) }
    var price by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var block by rememberSaveable { mutableStateOf("") }
    var ePrice by rememberSaveable { mutableStateOf("") }
    var wPrice by rememberSaveable { mutableStateOf("") }
    var fees by remember { mutableStateOf<List<Fee>?>(null) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var busy by remember { mutableStateOf(false) }

    // Start from the newest room (same building, same prices), else the owner's old shared prices.
    LaunchedEffect(d.me, d.rooms) {
        if (d.rooms == null || fees != null) return@LaunchedEffect
        val last = d.roomList.lastOrNull()
        ePrice = (last?.electricPriceOr(d.me) ?: d.me?.electricPrice ?: 3500).toString()
        wPrice = (last?.waterPriceOr(d.me) ?: d.me?.waterPrice ?: 25000).toString()
        fees = last?.feesOr(d.me) ?: com.example.fyp.data.Room().feesOr(d.me)
        if (address.isEmpty()) address = last?.address.orEmpty()
    }

    SunScreen(title = "Thêm phòng", onBack = { nav.popBackStack() }) {
        Text("Người thuê sẽ dùng mã phòng để xin vào ở.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        SunTextField("Số phòng", number, { number = it.take(10) }, helper = "Ví dụ: 101, 2A", error = errors["number"])
        BlockField(block, { block = it }, number)
        SunStepper("Số người tối đa", max, { max = it }, min = 1, max = 20)
        MoneyField("Tiền phòng mỗi tháng", price, { price = it }, error = errors["price"])
        SunTextField("Địa chỉ", address, { address = it }, error = errors["address"], singleLine = false)
        RoomPricesBox(ePrice, { ePrice = it }, wPrice, { wPrice = it }, fees.orEmpty(), { fees = it })
        SunButton("Tạo phòng", {
            val e = mutableMapOf<String, String>()
            if (number.isBlank()) e["number"] = "Nhập số phòng"
            if ((price.toLongOrNull() ?: 0) <= 0) e["price"] = "Nhập tiền phòng"
            if (address.isBlank()) e["address"] = "Nhập địa chỉ"
            errors = e
            if (e.isNotEmpty()) return@SunButton
            scope.launch {
                busy = true
                runCatching {
                    RoomRepo.create(
                        number.trim(), price.toLong(), address.trim(), max,
                        ePrice.toLongOrNull() ?: 0, wPrice.toLongOrNull() ?: 0, fees.orEmpty(), block.trim(),
                    )
                }.onSuccess { nav.navigate(Routes.oRoomCreated(it.id)) { popUpTo(Routes.O_MAIN) } }
                    .onFailure { errors = mapOf("address" to it.friendly()) }
                busy = false
            }
        }, loading = busy)
    }
}

/** Optional "Dãy" for the room map; shows the guess from the room number as a hint. */
@Composable
fun BlockField(value: String, onChange: (String) -> Unit, roomNumber: String) {
    val guess = com.example.fyp.data.Room(roomNumber = roomNumber).blockName
    SunTextField(
        "Dãy / tầng (không bắt buộc)", value, { onChange(it.take(20)) },
        placeholder = "VD: Dãy A, Tầng 2", helper = "Để trống: xếp vào “$guess” trên sơ đồ phòng"
    )
}

/** Electricity / water prices and monthly fees of one room, filled into every new bill. */
@Composable
fun RoomPricesBox(
    e: String, onE: (String) -> Unit, w: String, onW: (String) -> Unit,
    fees: List<Fee>, onFees: (List<Fee>) -> Unit,
) {
    var feeName by remember { mutableStateOf("") }
    var feeAmount by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgSubtle).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Giá điện nước & phí của phòng", style = SunTheme.type.bodyLargeStrong)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MoneyField("Điện / kWh", e, onE, Modifier.weight(1f))
            MoneyField("Nước / m³", w, onW, Modifier.weight(1f))
        }
        Text("Phí hằng tháng", style = SunTheme.type.label)
        if (fees.isEmpty()) Text("Chưa có khoản phí nào.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        fees.forEachIndexed { i, f ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.md)).background(SunColors.bgSurface).padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(f.name, style = SunTheme.type.bodyLarge, modifier = Modifier.weight(1f))
                Text(Fmt.vnd(f.amount), style = SunTheme.type.bodyLargeStrong)
                com.example.fyp.ui.components.SunIconButton(
                    SunIcons.Trash, "Xoá ${f.name}", { onFees(fees.filterIndexed { j, _ -> j != i }) },
                    background = androidx.compose.ui.graphics.Color.Transparent, tint = SunColors.textSecondary
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            SunTextField("Tên khoản", feeName, { feeName = it }, Modifier.weight(1.2f), placeholder = "VD: Rác & wifi")
            MoneyField("Số tiền", feeAmount, { feeAmount = it }, Modifier.weight(1f))
        }
        SunButton(
            "Thêm khoản phí", {
                onFees(fees + Fee(feeName.trim(), feeAmount.toLong())); feeName = ""; feeAmount = ""
            },
            variant = ButtonVariant.Secondary, size = ButtonSize.Medium, leadingIcon = SunIcons.Plus,
            enabled = feeName.isNotBlank() && (feeAmount.toLongOrNull() ?: 0) > 0
        )
        Text("Tự điền khi lập hoá đơn cho phòng này. Vẫn sửa được trong từng hoá đơn.", style = SunTheme.type.caption, color = SunColors.textSecondary)
    }
}

/** Shares the room code through the system share sheet (Zalo, Messenger, SMS...). */
fun shareRoomCode(context: android.content.Context, plate: String, code: String, address: String) {
    val text = "Mã phòng $plate của bạn là: $code\nTải Sunlit Home → Tôi là người thuê → nhập mã này để vào phòng." +
        (if (address.isNotEmpty()) "\nĐịa chỉ: $address" else "")
    runCatching {
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Chia sẻ mã phòng"))
    }
}

// ------------------------------------------------------------------ O09 Room created

@Composable
fun RoomCreatedScreen(roomId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val room by rememberFlow(roomId, com.example.fyp.app.sample { room(roomId) }) { RoomRepo.observe(roomId) }
    val plate = plateText(room?.roomNumber.orEmpty())
    SunScreen(spacing = 16.dp) {
        VSpace(24.dp)
        IconBadge(SunIcons.Check, size = 96.dp, background = SunColors.bgSuccessSoft, tint = SunColors.textSuccess)
        Text("Đã tạo phòng", style = SunTheme.type.titleLarge)
        Text("Gửi mã bên dưới cho người thuê. Họ nhập mã trong ứng dụng để xin vào phòng.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        InverseCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Overline("Mã phòng", color = SunColors.textOnInverseMuted, modifier = Modifier.weight(1f))
                RoomPlate(plate, small = true)
            }
            Text(roomId, style = SunTheme.type.plate.copy(fontSize = SunTheme.type.titleLarge.fontSize), color = SunColors.textOnInverse)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { com.example.fyp.ui.components.RoomQr(roomId, size = 180.dp) }
            Text("Người thuê bấm “Quét mã QR của phòng” để vào nhanh.", style = SunTheme.type.bodyMedium, color = SunColors.textOnInverseMuted)
            SunButton("Sao chép mã", { context.copyText("Mã phòng", roomId) }, variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
        }
        SunButton("Chia sẻ qua Zalo / tin nhắn", { shareRoomCode(context, plate, roomId, room?.address.orEmpty()) }, variant = ButtonVariant.Accent)
        SunButton("Thêm phòng khác", { nav.navigate(Routes.O_ADD_ROOM) { popUpTo(Routes.O_MAIN) } }, variant = ButtonVariant.Secondary)
        SunButton("Về danh sách phòng", { nav.popBackStack(Routes.O_MAIN, false) }, variant = ButtonVariant.Ghost)
    }
}

// ------------------------------------------------------------------ Bank picker (VietQR needs the bank's code)

@Composable
fun BankPicker(selected: com.example.fyp.data.Bank?, saved: String, onPick: (com.example.fyp.data.Bank) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Ngân hàng", style = SunTheme.type.label)
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(Radius.md)).background(SunColors.bgSurface)
                .border(1.5.dp, if (selected == null && saved.isNotBlank()) SunColors.textDanger else SunColors.borderStrong, RoundedCornerShape(Radius.md))
                .clickable(onClickLabel = "Chọn ngân hàng") { query = ""; open = true }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                selected?.let { "${it.short} · ${it.name}" } ?: "Chọn ngân hàng",
                style = SunTheme.type.bodyLarge, color = if (selected == null) SunColors.textSecondary else SunColors.textPrimary,
                maxLines = 1, modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.Icon(SunIcons.ChevronDown, null, tint = SunColors.textSecondary)
        }
        if (selected == null && saved.isNotBlank()) Text(
            "Chưa nhận ra “$saved”. Chọn lại ngân hàng để người thuê có mã QR.",
            style = SunTheme.type.caption, color = SunColors.textDanger
        )
    }
    if (open) SunDialog({ open = false }) {
        Text("Chọn ngân hàng", style = SunTheme.type.titleMedium)
        SunTextField("Tìm", query, { query = it }, placeholder = "VD: vcb, MB, Á Châu")
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
            items(com.example.fyp.data.Banks.search(query).size) { i ->
                val b = com.example.fyp.data.Banks.search(query)[i]
                Column(
                    Modifier.fillMaxWidth().clickable { onPick(b); open = false }.padding(vertical = 12.dp)
                ) {
                    Text(b.short, style = SunTheme.type.bodyLargeStrong, color = if (b == selected) SunColors.textAccentStrong else SunColors.textPrimary)
                    Text(b.name, style = SunTheme.type.caption, color = SunColors.textSecondary)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ O35 Tenant history

/** "8 tháng", "2 năm 3 tháng", "Dưới 1 tháng". */
fun stayLength(from: Long, to: Long): String {
    val months = ((to - from) / (30.44 * 24 * 3600 * 1000)).toInt()
    return when {
        from <= 0 -> "Chưa rõ ngày vào"
        months < 1 -> "Dưới 1 tháng"
        months < 12 -> "$months tháng"
        months % 12 == 0 -> "${months / 12} năm"
        else -> "${months / 12} năm ${months % 12} tháng"
    }
}

private fun monthText(ms: Long) = if (ms <= 0) "?" else java.text.SimpleDateFormat("MM/yyyy", java.util.Locale.US).format(java.util.Date(ms))

@Composable
fun TenantHistoryScreen(roomId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val d = rememberOwnerData()
    val stays by rememberFlow(roomId, com.example.fyp.app.sample { stays(roomId) }) { com.example.fyp.data.StayRepo.observeForRoom(roomId) }
    val now = System.currentTimeMillis()
    // Tenants who moved in before history existed have no record yet: show them from the room.
    val recorded = stays.orEmpty().filter { it.isCurrent }.map { it.tenantId }.toSet()
    val untracked = d.tenantsOf(roomId).filter { it.id !in recorded }.map { t ->
        val req = d.requests.firstOrNull { it.roomId == roomId && it.tenantId == t.id && it.status == "accepted" }
        com.example.fyp.data.RoomStay(tenantId = t.id, tenantName = t.name, tenantPhone = t.phone.ifEmpty { t.email }, joinedAt = req?.timestamp ?: 0)
    }
    val all = untracked + stays.orEmpty()
    val current = all.filter { it.isCurrent }
    val past = all.filter { !it.isCurrent }.sortedByDescending { it.leftAt }
    val months = past.filter { it.joinedAt > 0 }.map { (it.leftAt - it.joinedAt) / (30.44 * 24 * 3600 * 1000) }

    SunScreen(title = "Lịch sử ${d.plate(roomId)}", onBack = { nav.popBackStack() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            com.example.fyp.ui.components.StatTile("Đã từng ở", "${all.map { it.tenantId }.distinct().size}", Modifier.weight(1f), unit = "người", caption = "${current.size} người đang ở")
            com.example.fyp.ui.components.StatTile(
                "Ở trung bình", if (months.isEmpty()) "—" else "${months.average().toInt().coerceAtLeast(1)}", Modifier.weight(1f),
                unit = if (months.isEmpty()) "" else "tháng", caption = "Tính người đã chuyển đi"
            )
        }
        SectionTitle("Đang ở")
        if (current.isEmpty()) InfoBox { Text("Phòng đang trống.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary) }
        else RowGroup {
            current.forEachIndexed { i, s ->
                if (i > 0) RowDivider()
                ListRow(
                    s.tenantName.ifEmpty { "Người thuê" },
                    "Từ ${monthText(s.joinedAt)} · ${stayLength(s.joinedAt, now)}",
                    leading = { InitialsAvatar(initialsOf(s.tenantName)) },
                    trailing = { StatusChip("Đang ở", ChipTone.Success) }
                )
            }
        }
        SectionTitle("Đã chuyển đi")
        if (past.isEmpty()) InfoBox {
            Text("Chưa có ai chuyển đi. Khi bạn bấm “Mời ra”, người đó sẽ được lưu ở đây.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        } else RowGroup {
            past.forEachIndexed { i, s ->
                if (i > 0) RowDivider()
                ListRow(
                    s.tenantName.ifEmpty { "Người thuê" },
                    "${monthText(s.joinedAt)} → ${monthText(s.leftAt)} · ${stayLength(s.joinedAt, s.leftAt)}" +
                        (if (s.leftReason == "account_deleted") "\nĐã xoá tài khoản" else "") +
                        (if (s.tenantPhone.isNotEmpty()) "\n${s.tenantPhone}" else ""),
                    leading = { InitialsAvatar(initialsOf(s.tenantName)) },
                    trailing = {
                        if (s.tenantPhone.any(Char::isDigit)) com.example.fyp.ui.components.SunIconButton(SunIcons.Phone, "Gọi ${s.tenantName}", {
                            context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + s.tenantPhone.filter { it.isDigit() || it == '+' })))
                        })
                    }
                )
            }
        }
        InfoBox {
            Text("Lịch sử chỉ chủ trọ xem được, và bị xoá cùng phòng khi bạn xoá phòng.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
    }
}

// ------------------------------------------------------------------ O07 Room detail (+O10 remove tenant)

@Composable
fun RoomDetailScreen(roomId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    val room = d.room(roomId)
    var number by rememberSaveable { mutableStateOf("") }
    var max by rememberSaveable { mutableIntStateOf(1) }
    var price by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var block by rememberSaveable { mutableStateOf("") }
    var maintenance by rememberSaveable { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var ePrice by rememberSaveable { mutableStateOf("") }
    var wPrice by rememberSaveable { mutableStateOf("") }
    // Not saveable: reloaded from the room when the screen is recreated.
    var fees by remember { mutableStateOf<List<Fee>?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<UserProfile?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(room) {
        if (room != null && !loaded) {
            number = room.roomNumber; max = room.maxPeople; price = room.price.toString(); address = room.address
            block = room.block; maintenance = room.maintenance
            ePrice = room.electricPriceOr(d.me).toString(); wPrice = room.waterPriceOr(d.me).toString()
            loaded = true
        }
        if (room != null && fees == null) fees = room.feesOr(d.me)
        if (d.rooms != null && room == null) nav.popBackStack()
    }
    val r = room
    SunScreen(title = "Chi tiết phòng", onBack = { nav.popBackStack() }) {
        if (r == null) return@SunScreen
        val plate = plateText(r.roomNumber)
        InverseCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoomPlate(plate)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    StatusChip(
                        when { r.maintenance -> "Bảo trì"; r.isEmpty -> "Còn trống"; else -> "Đang ở ${r.people}/${r.maxPeople}" },
                        if (r.isEmpty || r.maintenance) ChipTone.Neutral else ChipTone.Success
                    )
                }
            }
            VSpace(4.dp)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Overline("Mã phòng", color = SunColors.textOnInverseMuted)
                    Text(r.id, style = SunTheme.type.plateSmall.copy(fontSize = SunTheme.type.heading.fontSize), color = SunColors.textOnInverse)
                }
                SunButton("Chia sẻ mã", { shareRoomCode(context, plate, r.id, r.address) }, variant = ButtonVariant.Accent, size = ButtonSize.Medium, fullWidth = false)
            }
            SunButton("Hiện mã QR để người thuê quét", { showQr = true }, variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
        }

        SectionTitle("Người đang ở")
        val tenants = d.tenantsOf(r.id)
        if (tenants.isEmpty()) InfoBox { Text("Chưa có ai. Gửi mã phòng cho người thuê để họ xin vào.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary) }
        else RowGroup {
            tenants.forEachIndexed { i, t ->
                if (i > 0) RowDivider()
                ListRow(
                    t.name, t.phone.ifEmpty { t.email },
                    leading = { InitialsAvatar(initialsOf(t.name)) },
                    trailing = { SunButton("Mời ra", { removing = t }, variant = ButtonVariant.Secondary, size = ButtonSize.Medium, fullWidth = false) }
                )
            }
        }
        val billCount = d.liveBills.count { it.roomId == r.id }
        val open = d.liveBills.count { it.roomId == r.id && it.isOpen }
        ActionCard("Hoá đơn của phòng", "$billCount hoá đơn" + if (open > 0) " · $open chưa trả" else "", SunIcons.Receipt, { nav.navigate(Routes.oRoomBills(r.id)) })
        ActionCard("Lịch sử người ở", "Ai đã ở phòng này, từ khi nào đến khi nào", SunIcons.Calendar, { nav.navigate(Routes.oRoomHistory(r.id)) })

        SectionTitle("Trạng thái phòng")
        com.example.fyp.ui.components.Segmented(listOf("Cho thuê", "Bảo trì"), if (maintenance) 1 else 0, { maintenance = it == 1 })
        Text(
            if (maintenance) "Phòng hiện xám trên sơ đồ, người thuê không gửi được yêu cầu vào phòng. Người đang ở không bị ảnh hưởng. Bấm “Lưu thay đổi” để áp dụng."
            else "Phòng đang nhận người thuê. Chọn “Bảo trì” khi cần sửa chữa.",
            style = SunTheme.type.bodyMedium, color = SunColors.textSecondary
        )

        SectionTitle("Thông tin phòng")
        SunTextField("Số phòng", number, { number = it.take(10) })
        BlockField(block, { block = it }, number)
        SunStepper(
            "Số người tối đa", max, { max = it }, min = maxOf(1, r.people), max = 20,
            helper = if (r.people > 0) "Đang có ${r.people} người, không thể giảm dưới ${r.people}" else null
        )
        MoneyField("Tiền phòng mỗi tháng", price, { price = it })
        SunTextField("Địa chỉ", address, { address = it }, singleLine = false, error = error)
        RoomPricesBox(ePrice, { ePrice = it }, wPrice, { wPrice = it }, fees.orEmpty(), { fees = it })
        SunButton("Lưu thay đổi", {
            if (number.isBlank()) { error = "Nhập số phòng"; return@SunButton }
            scope.launch {
                busy = true
                runCatching {
                    RoomRepo.update(
                        r.id, number.trim(), price.toLongOrNull() ?: 0, address.trim(), max,
                        ePrice.toLongOrNull() ?: 0, wPrice.toLongOrNull() ?: 0, fees.orEmpty(), block.trim(), maintenance,
                    )
                }
                    .onSuccess { context.toast("Đã lưu thay đổi") }.onFailure { error = it.friendly() }
                busy = false
            }
        }, loading = busy)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextLink("Xoá phòng này", { deleting = true }, style = SunTheme.type.bodyLargeStrong.copy(color = SunColors.textDanger))
        }
    }

    removing?.let { t ->
        ConfirmDialog(
            avatar = initialsOf(t.name),
            title = "Mời ${t.name} ra khỏi ${plateText(r?.roomNumber.orEmpty())}?",
            text = "${firstName(t.name)} sẽ không xem được hoá đơn và tin nhắn của phòng. Phòng được trả lại 1 chỗ trống.",
            confirm = "Mời ra khỏi phòng",
            onConfirm = {
                scope.launch {
                    runCatching { RoomRepo.removeTenant(roomId, t.id) }.onFailure { context.toast(it.friendly()) }
                    removing = null
                }
            },
            onDismiss = { removing = null }
        )
    }
    if (showQr && r != null) com.example.fyp.ui.components.SunDialog({ showQr = false }) {
        Text("Mã QR ${plateText(r.roomNumber)}", style = SunTheme.type.titleMedium)
        Text("Người thuê mở ứng dụng → “Quét mã QR của phòng” → hướng camera vào đây.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { com.example.fyp.ui.components.RoomQr(r.id, size = 240.dp) }
        Text(r.id, style = SunTheme.type.plate, modifier = Modifier.align(Alignment.CenterHorizontally))
        SunButton("Đóng", { showQr = false }, variant = ButtonVariant.Secondary)
    }
    if (deleting) ConfirmDialog(
        avatar = null,
        title = "Xoá ${plateText(r?.roomNumber.orEmpty())}?",
        text = "Hoá đơn, chỉ số, sự cố và tin nhắn của phòng sẽ bị xoá. Người đang ở sẽ phải nhập mã phòng mới. Không thể hoàn tác.",
        confirm = "Xoá phòng",
        onConfirm = {
            scope.launch {
                runCatching { RoomRepo.delete(roomId) }
                    .onSuccess { deleting = false; nav.popBackStack(Routes.O_MAIN, false) }
                    .onFailure { deleting = false; context.toast(it.friendly()) }
            }
        },
        onDismiss = { deleting = false }
    )
}

@Composable
fun ConfirmDialog(avatar: String?, title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, danger: Boolean = true) {
    var busy by remember { mutableStateOf(false) }
    SunDialog(onDismiss) {
        if (avatar != null) InitialsAvatar(avatar, size = 56.dp)
        else IconBadge(SunIcons.Alert, size = 56.dp, background = SunColors.bgDangerSoft, tint = SunColors.textDanger)
        Text(title, style = SunTheme.type.titleMedium)
        Text(text, style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        SunButton(confirm, { busy = true; onConfirm() }, variant = if (danger) ButtonVariant.Danger else ButtonVariant.Primary, loading = busy)
        SunButton("Huỷ", onDismiss, variant = ButtonVariant.Secondary)
    }
}

// ------------------------------------------------------------------ O12 Join requests

@Composable
fun RequestsScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    var busyId by remember { mutableStateOf<String?>(null) }

    fun act(r: JoinRequest, accept: Boolean) {
        scope.launch {
            busyId = r.id
            runCatching { if (accept) RequestRepo.accept(r) else RequestRepo.reject(r) }.onFailure { context.toast(it.friendly()) }
            busyId = null
        }
    }

    SunScreen(title = "Yêu cầu vào phòng", onBack = { nav.popBackStack() }) {
        Text("Kiểm tra tên và số điện thoại trước khi đồng ý.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        if (d.pending.isEmpty()) com.example.fyp.ui.components.StateBlock(
            SunIcons.Check, "Không có yêu cầu mới", "Khi người thuê nhập mã phòng, yêu cầu sẽ hiện ở đây."
        )
        d.pending.forEach { r ->
            val p = d.people[r.tenantId]
            SunCard(spacing = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    InitialsAvatar(initialsOf(p?.name.orEmpty()), size = 56.dp)
                    Column {
                        Text(p?.name ?: "Người thuê", style = SunTheme.type.heading)
                        Text(p?.phone?.ifEmpty { p.email } ?: "", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Xin vào", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
                    RoomPlate(d.plate(r.roomId), small = true)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Text(Fmt.ago(r.timestamp), style = SunTheme.type.caption, color = SunColors.textSecondary)
                    }
                }
                ButtonPair(
                    { m -> SunButton("Từ chối", { act(r, false) }, m, variant = ButtonVariant.Secondary, enabled = busyId == null) },
                    { m -> SunButton("Đồng ý", { act(r, true) }, m, loading = busyId == r.id) }
                )
            }
        }
        val done = d.requests.filter { it.status != "pending" }.take(10)
        if (done.isNotEmpty()) {
            Overline("Đã xử lý")
            RowGroup {
                done.forEachIndexed { i, r ->
                    if (i > 0) RowDivider()
                    val p = d.people[r.tenantId]
                    ListRow(
                        p?.name ?: "Người thuê", "${d.plate(r.roomId)} · ${Fmt.dayMonth(r.timestamp)}",
                        leading = { InitialsAvatar(initialsOf(p?.name.orEmpty())) },
                        trailing = { if (r.status == "accepted") StatusChip("Đã duyệt", ChipTone.Success) else StatusChip("Từ chối", ChipTone.Neutral) }
                    )
                }
            }
        }
    }
}

// ------------------------------------------------------------------ O25 Announcement

private val templates = listOf(
    "Cắt nước" to "Ngày mai sẽ cắt nước từ 8h đến 10h để sửa đường ống. Mọi người nhớ trữ nước trước nhé.",
    "Cắt điện" to "Ngày mai sẽ cắt điện từ 8h đến 11h để bảo trì. Mọi người chú ý sạc điện thoại trước nhé.",
    "Nhắc đóng tiền" to "Nhắc mọi người đóng tiền phòng tháng này trước ngày 5. Cảm ơn mọi người!",
    "Dọn vệ sinh chung" to "Chủ nhật này cả nhà cùng dọn vệ sinh khu vực chung lúc 8h nhé.",
    "Sửa chữa" to "Thợ sẽ đến sửa chữa trong tuần này. Mọi người thông cảm nếu có tiếng ồn.",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnounceScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val d = rememberOwnerData()
    var all by rememberSaveable { mutableIntStateOf(0) }
    var picked by rememberSaveable { mutableStateOf(setOf<String>()) }
    var topic by rememberSaveable { mutableStateOf(templates[0].first) }
    var message by rememberSaveable { mutableStateOf(templates[0].second) }
    var busy by remember { mutableStateOf(false) }

    val targets = if (all == 0) d.roomList.filter { !it.isEmpty } else d.roomList.filter { it.id in picked }
    val people = targets.sumOf { it.tenants.size }

    SunScreen(title = "Thông báo chung", onBack = { nav.popBackStack() }) {
        Text("Gửi tới", style = SunTheme.type.label)
        Segmented(listOf("Tất cả ${d.roomList.count { !it.isEmpty }} phòng", "Chọn phòng"), all, { all = it })
        if (all == 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            d.roomList.filter { !it.isEmpty }.forEach { r ->
                FilterChip(plateText(r.roomNumber), r.id in picked, { picked = if (r.id in picked) picked - r.id else picked + r.id })
            }
        }
        Text("Mẫu có sẵn", style = SunTheme.type.label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            templates.forEach { (name, text) -> FilterChip(name, topic == name, { topic = name; message = text }) }
        }
        SunTextField("Nội dung", message, { message = it }, singleLine = false, minLines = 3, helper = "Sửa thoải mái trước khi gửi")
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgSubtle).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Overline("Người thuê sẽ thấy")
            SunCard(padding = 16.dp, bordered = false) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBadge(SunIcons.Bell, size = 40.dp, background = SunColors.bgAccent)
                    Column {
                        Text(d.me?.name.orEmpty().ifEmpty { "Chủ trọ" }, style = SunTheme.type.bodyLargeStrong)
                        Text(message, style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, maxLines = 2)
                    }
                }
            }
        }
        SunButton("Gửi cho $people người thuê", {
            scope.launch {
                busy = true
                runCatching { AnnouncementRepo.send(targets.map { it.id }, "notice", topic, message.trim()) }
                    .onSuccess { context.toast("Đã gửi thông báo"); nav.popBackStack() }
                    .onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, variant = ButtonVariant.Accent, enabled = targets.isNotEmpty() && message.isNotBlank(), loading = busy)
    }
}

// ------------------------------------------------------------------ Bank account

@Composable
fun PricesScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val me by rememberMe()
    var bank by rememberSaveable { mutableStateOf("") }
    var account by rememberSaveable { mutableStateOf("") }
    var holder by rememberSaveable { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(me) {
        val m = me ?: return@LaunchedEffect
        if (loaded) return@LaunchedEffect
        bank = m.bankName; account = m.bankAccount; holder = m.bankHolder.ifEmpty { m.name }
        loaded = true
    }

    SunScreen(title = "Tài khoản nhận tiền", onBack = { nav.popBackStack() }) {
        Text("Người thuê thấy tài khoản này và mã VietQR trong mọi hoá đơn. Giá điện nước và phí đặt riêng trong từng phòng.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        val found = com.example.fyp.data.Banks.find(bank)
        BankPicker(found, bank) { bank = it.short }
        SunTextField("Số tài khoản", account, { account = it.filter { c -> c.isLetterOrDigit() }.take(19) }, keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
        SunTextField("Chủ tài khoản", holder, { holder = it })
        val preview = found?.let { runCatching { com.example.fyp.data.VietQr.payload(it.bin, account) }.getOrNull() }
        if (preview != null) com.example.fyp.ui.components.InfoBox {
            Text("Mã VietQR của bạn", style = SunTheme.type.bodyLargeStrong)
            Text("Trong mỗi hoá đơn, người thuê thấy mã này kèm sẵn số tiền và nội dung. Họ quét bằng app ngân hàng là chuyển được ngay.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { com.example.fyp.ui.components.QrImage(preview, "Mã VietQR mẫu", size = 160.dp) }
        }
        SunButton("Lưu", {
            val m = me ?: return@SunButton
            if (account.isNotEmpty() && found == null) { context.toast("Chọn ngân hàng trong danh sách"); return@SunButton }
            scope.launch {
                busy = true
                runCatching {
                    UserRepo.update(
                        m.id, mapOf(
                            "bankName" to bank.trim(), "bankAccount" to account.trim(), "bankHolder" to holder.trim(),
                        )
                    )
                }.onSuccess { context.toast("Đã lưu"); nav.popBackStack() }.onFailure { context.toast(it.friendly()) }
                busy = false
            }
        }, loading = busy)
    }
}
