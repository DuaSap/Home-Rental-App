package com.example.fyp.feature.owner

import androidx.activity.compose.BackHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.example.fyp.ui.components.dashedBorder
import com.example.fyp.ui.components.Segmented
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.Routes
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.rememberMe
import com.example.fyp.app.resetTo
import com.example.fyp.data.AuthRepo
import com.example.fyp.data.Bill
import com.example.fyp.data.BillRepo
import com.example.fyp.data.BillStatus
import com.example.fyp.data.ChatRepo
import com.example.fyp.data.Fmt
import com.example.fyp.data.FormRepo
import com.example.fyp.data.Issue
import com.example.fyp.data.IssueRepo
import com.example.fyp.data.IssueStatus
import com.example.fyp.data.JoinRequest
import com.example.fyp.data.MeterReading
import com.example.fyp.data.MeterRepo
import com.example.fyp.data.RequestRepo
import com.example.fyp.data.ResidenceForm
import com.example.fyp.data.Room
import com.example.fyp.data.RoomRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.data.YearMonth
import com.example.fyp.feature.common.DeleteAccountDialog
import com.example.fyp.feature.common.ProfileCard
import com.example.fyp.ui.components.ActionCard
import com.example.fyp.ui.components.BannerTone
import com.example.fyp.ui.components.BottomNav
import com.example.fyp.ui.components.ButtonSize
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.CardTone
import com.example.fyp.ui.components.ChipTone
import com.example.fyp.ui.components.FilterChip
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.ListRow
import com.example.fyp.ui.components.MenuRow
import com.example.fyp.ui.components.MonthSwitcher
import com.example.fyp.ui.components.NavTab
import com.example.fyp.ui.components.NoticeBanner
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.PageTitle
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.SectionTitle
import com.example.fyp.ui.components.StatTile
import com.example.fyp.ui.components.StatTone
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.StepState
import com.example.fyp.ui.components.StepTracker
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunIconButton
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.TextLink
import com.example.fyp.ui.components.billChip
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.flow.flowOf

/** Everything the owner screens show, kept live across all their rooms. */
data class OwnerData(
    val me: UserProfile?,
    val rooms: List<Room>?,
    val bills: List<Bill>,
    val readings: List<MeterReading>,
    val requests: List<JoinRequest>,
    val issues: List<Issue>,
    val forms: List<ResidenceForm>,
    val people: Map<String, UserProfile>,
) {
    val roomList get() = rooms.orEmpty()
    fun room(id: String) = roomList.firstOrNull { it.id == id }
    fun plate(roomId: String) = plateText(room(roomId)?.roomNumber.orEmpty())
    val pending get() = requests.filter { it.status == "pending" }
    val liveBills get() = bills.filter { it.status != BillStatus.CANCELLED }
    fun billFor(roomId: String, month: String) = liveBills.filter { it.roomId == roomId && it.month == month }.maxByOrNull { it.timestamp }
    fun readingFor(roomId: String, month: String) = readings.filter { it.roomId == roomId && it.month == month }.maxByOrNull { it.timestamp }
    fun tenantsOf(roomId: String) = room(roomId)?.tenants.orEmpty().mapNotNull { people[it] }
    fun tenantNames(roomId: String) = tenantsOf(roomId).joinToString(", ") { firstName(it.name) }
    val newIssues get() = issues.count { it.status == IssueStatus.NEW }
    val unsavedForms get() = forms.count { !it.exported }
}

fun firstName(full: String) = full.trim().split(" ").lastOrNull().orEmpty()

@Composable
fun rememberOwnerData(): OwnerData {
    com.example.fyp.app.LocalSample.current?.let { return it.ownerData }
    val me by rememberMe()
    val uid = me?.id.orEmpty()
    val rooms by rememberFlow(uid, null) { if (uid.isEmpty()) flowOf(null) else RoomRepo.observeOwned(uid) }
    val ids = rooms.orEmpty().map { it.id }
    val bills by rememberFlow(ids, emptyList()) { BillRepo.observeForRooms(ids) }
    val readings by rememberFlow(ids, emptyList()) { MeterRepo.observeForRooms(ids) }
    val requests by rememberFlow(ids, emptyList()) { RequestRepo.observeForRooms(ids) }
    val issues by rememberFlow(ids, emptyList()) { IssueRepo.observeForRooms(ids) }
    val forms by rememberFlow(ids, emptyList()) { FormRepo.observeForRooms(ids) }
    val personIds = (rooms.orEmpty().flatMap { it.tenants } + requests.map { it.tenantId } + issues.map { it.uid }).distinct().sorted()
    val loaded by produceState<Map<String, UserProfile>>(emptyMap(), personIds) {
        value = UserRepo.getMany(personIds).associateBy { it.id }
    }
    // People who only sent a request are not readable yet: use the name they sent with it.
    val people = requests.filter { it.tenantId !in loaded && it.tenantName.isNotEmpty() }
        .associate { it.tenantId to UserProfile(id = it.tenantId, name = it.tenantName, phone = it.tenantPhone) } + loaded
    return OwnerData(me, rooms, bills, readings, requests, issues, forms, people)
}

private val ownerTabs = listOf(
    NavTab("Phòng", SunIcons.Home), NavTab("Thu tiền", SunIcons.Receipt),
    NavTab("Tin nhắn", SunIcons.Message), NavTab("Hồ sơ", SunIcons.User),
)

@Composable
fun OwnerMain(startTab: Int = 0) {
    val data = rememberOwnerData()
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    BackHandler(tab != 0) { tab = 0 }
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            0 -> RoomsTab(data)
            1 -> BillingTab(data)
            2 -> OwnerChatsTab(data)
            else -> OwnerProfileTab(data)
        }
        BottomNav(ownerTabs, tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
    }
}

/** Status chip for a room card: empty, or the state of this month's (or the latest open) bill. */
fun roomChip(d: OwnerData, room: Room, month: String): Pair<String, ChipTone> {
    if (room.isEmpty) return "Còn trống" to ChipTone.Inverse
    val bill = d.billFor(room.id, month) ?: d.liveBills.filter { it.roomId == room.id && it.isOpen }.maxByOrNull { it.month }
    return if (bill == null) "Chưa có hoá đơn" to ChipTone.Neutral else billChip(bill, tenantView = false)
}

// ------------------------------------------------------------------ O06 Rooms / O05 first room / O28 search

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomsTab(d: OwnerData) {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    var query by rememberSaveable { mutableStateOf("") }
    var showFilter by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var view by rememberSaveable { mutableIntStateOf(0) } // 0 = room map, 1 = list
    val month = YearMonth.now().key
    val hello = "Xin chào, " + firstName(d.me?.name.orEmpty())

    if (d.rooms != null && d.rooms.isEmpty()) {
        SunScreen(hasBottomNav = true) {
            PageTitle("Bắt đầu với phòng đầu tiên", overline = hello)
            Text("Chỉ cần 3 bước để người thuê vào ở và nhận hoá đơn qua ứng dụng.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
            SunCard {
                StepTracker(
                    listOf(
                        Triple("Thêm phòng", "Số phòng, số người, tiền phòng", StepState.Current),
                        Triple("Chia sẻ mã phòng", "Gửi mã cho người thuê qua Zalo", StepState.Todo),
                        Triple("Duyệt người thuê", "Họ gửi yêu cầu, bạn bấm Đồng ý", StepState.Todo),
                    )
                )
            }
            SunButton("Thêm phòng đầu tiên", { nav.navigate(Routes.O_ADD_ROOM) }, variant = ButtonVariant.Accent, leadingIcon = SunIcons.Plus)
        }
        return
    }

    val rooms = d.roomList
    val q = query.trim().lowercase()
    val filters = listOf<(Room) -> Boolean>(
        { true },
        { mapState(d, it) == MapState.Empty },
        { mapState(d, it) == MapState.Debt },
        { r -> d.issues.any { it.roomId == r.id && it.isOpen } },
        { !it.isEmpty && !it.maintenance && d.readingFor(it.id, month) == null },
        { it.maintenance },
    )
    val filterNames = listOf("Tất cả", "Trống", "Còn nợ", "Có sự cố", "Chưa ghi số", "Bảo trì")
    val counts = filters.map { f -> rooms.count(f) }
    val shown = rooms.filter { r ->
        val matchQ = q.isEmpty() || r.roomNumber.lowercase().contains(q) || d.tenantNames(r.id).lowercase().contains(q) ||
            d.tenantsOf(r.id).any { it.name.lowercase().contains(q) }
        matchQ && filters[filter](r)
    }
    val searching = q.isNotEmpty() || filter != 0
    val feedNew = ownerFeed(d).any { it.time > settings.mark("notify_o") }

    SunScreen(hasBottomNav = true) {
        PageTitle("Phòng của bạn", overline = hello) {
            SunIconButton(SunIcons.Bell, "Thông báo", { nav.navigate(Routes.O_NOTIFY) }, badge = feedNew)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchField(query, { query = it }, Modifier.weight(1f))
            Box(
                Modifier.height(52.dp).clip(CircleShape)
                    .background(if (showFilter || filter != 0) SunColors.actionPrimary else SunColors.bgSubtle)
                    .clickable { showFilter = !showFilter }.padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) { Text("Lọc", style = SunTheme.type.label, color = if (showFilter || filter != 0) SunColors.textOnInverse else SunColors.textPrimary) }
        }
        if (showFilter) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filterNames.forEachIndexed { i, label -> FilterChip("$label · ${counts[i]}", filter == i, { filter = i }) }
        }

        if (!searching) {
            val monthBills = rooms.mapNotNull { d.billFor(it.id, month) }
            val paid = monthBills.filter { it.status == BillStatus.PAID }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    "Thu tháng ${YearMonth.now().month}", Fmt.millions(paid.sumOf { it.total }), Modifier.weight(1f), unit = "tr",
                    caption = "${paid.size}/${rooms.count { !it.isEmpty }} phòng đã trả", tone = StatTone.Inverse,
                    onClick = null
                )
                StatTile(
                    "Phòng trống", "${counts[1]}", Modifier.weight(1f), unit = "/${rooms.size}",
                    caption = "${d.pending.size} yêu cầu chờ duyệt"
                )
            }
            if (d.pending.isNotEmpty()) NoticeBanner(
                "${d.pending.size} yêu cầu vào phòng chờ duyệt", tone = BannerTone.Inverse,
                shape = RoundedCornerShape(Radius.md), onClick = { nav.navigate(Routes.O_REQUESTS) }
            )
            ActionCard("Gửi thông báo chung", "Báo cúp điện nước, nhắc nội quy", SunIcons.Send, { nav.navigate(Routes.O_ANNOUNCE) })
            SectionTitle("Tất cả phòng") {
                SunButton("Thêm phòng", { nav.navigate(Routes.O_ADD_ROOM) }, size = ButtonSize.Medium, fullWidth = false, leadingIcon = SunIcons.Plus)
            }
        } else {
            Text("${shown.size} phòng phù hợp", style = SunTheme.type.bodyLargeStrong)
        }

        Segmented(listOf("Sơ đồ phòng", "Danh sách"), view, { view = it })
        if (view == 0) {
            if (!showFilter) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filterNames.forEachIndexed { i, label ->
                    if (i == 0 || counts[i] > 0 || filter == i) FilterChip("$label ${counts[i]}", filter == i, { filter = i })
                }
            }
            RoomMap(d, shown) { nav.navigate(Routes.oRoom(it.id)) }
        } else shown.forEach { r -> RoomCard(d, r, month) { nav.navigate(Routes.oRoom(r.id)) } }
        if (searching) com.example.fyp.ui.components.InfoBox {
            Text("Tìm theo số phòng hoặc tên người thuê. Bộ lọc giữ nguyên khi bạn quay lại.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(52.dp).clip(CircleShape).background(SunColors.bgSurface)
            .border(if (value.isEmpty()) 1.5.dp else 2.dp, if (value.isEmpty()) SunColors.borderStrong else SunColors.borderFocus, CircleShape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(SunIcons.Search, null, tint = SunColors.textSecondary, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Tìm số phòng hoặc tên", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary, maxLines = 1)
            BasicTextField(value, onChange, singleLine = true, textStyle = SunTheme.type.bodyLarge.copy(color = SunColors.textPrimary), cursorBrush = SolidColor(SunColors.textPrimary), modifier = Modifier.fillMaxWidth())
        }
        if (value.isNotEmpty()) TextLink("Xoá", { onChange("") }, style = SunTheme.type.label)
    }
}

// ------------------------------------------------------------------ Room map (rooms grouped by block)

enum class MapState(val label: String) { Rented("Đang thuê"), Empty("Trống"), Debt("Còn nợ"), Maintenance("Bảo trì") }

/** Bảo trì > Còn nợ (an overdue bill) > Trống > Đang thuê. */
fun mapState(d: OwnerData, r: Room): MapState = when {
    r.maintenance -> MapState.Maintenance
    d.liveBills.any { it.roomId == r.id && it.isOverdue } -> MapState.Debt
    r.isEmpty -> MapState.Empty
    else -> MapState.Rented
}

/** Block order: "Dãy 1", "Dãy 2", … by number, then other names, "Khác" last. */
private val blockOrder = compareBy<String>({ it == "Khác" }, { it.filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE }, { it })

@Composable
fun RoomMap(d: OwnerData, rooms: List<Room>, onOpen: (Room) -> Unit) {
    if (rooms.isEmpty()) {
        com.example.fyp.ui.components.InfoBox { Text("Không có phòng nào ở mục này.", style = SunTheme.type.bodyMedium, color = SunColors.textSecondary) }
        return
    }
    rooms.groupBy { it.blockName }.toSortedMap(blockOrder).forEach { (block, list) ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("$block · ${list.size} phòng", style = SunTheme.type.bodyLargeStrong)
            list.sortedBy { it.roomNumber.padStart(6, '0') }.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { r -> RoomTile(d, r, Modifier.weight(1f)) { onOpen(r) } }
                    repeat(4 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun RoomTile(d: OwnerData, r: Room, modifier: Modifier, onClick: () -> Unit) {
    val state = mapState(d, r)
    val shape = RoundedCornerShape(14.dp)
    val (bg, fg, sub) = when (state) {
        MapState.Rented -> Triple(SunColors.bgInverse, SunColors.textOnInverse, SunColors.textOnInverseMuted)
        MapState.Empty -> Triple(SunColors.bgSurface, SunColors.textPrimary, SunColors.textSecondary)
        MapState.Debt -> Triple(SunColors.bgDangerSoft, SunColors.textDanger, SunColors.textDanger)
        MapState.Maintenance -> Triple(SunColors.bgSubtle, SunColors.textSecondary, SunColors.textSecondary)
    }
    val issue = d.issues.any { it.roomId == r.id && it.isOpen }
    Box(
        modifier.height(76.dp).clip(shape).background(bg)
            .then(
                when (state) {
                    MapState.Empty -> Modifier.dashedBorder(SunColors.borderStrong, 14.dp)
                    MapState.Debt -> Modifier.border(1.5.dp, SunColors.textDanger, shape)
                    else -> Modifier
                }
            )
            .clickable(onClickLabel = "Mở ${plateText(r.roomNumber)}", onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(Modifier.align(Alignment.TopStart)) {
            Text(r.roomNumber, style = SunTheme.type.bodyLargeStrong, color = fg, maxLines = 1)
            Text(state.label, style = SunTheme.type.caption, color = sub, maxLines = 1)
        }
        // Yellow dot: an open issue in this room.
        if (issue) Box(Modifier.align(Alignment.TopEnd).size(10.dp).clip(CircleShape).background(SunColors.bgAccent).semantics { contentDescription = "Có sự cố" })
    }
}

@Composable
fun RoomCard(d: OwnerData, r: Room, month: String, onClick: () -> Unit) {
    val (chip, tone) = roomChip(d, r, month)
    val bill = d.billFor(r.id, month)
    SunCard(onClick = onClick, spacing = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoomPlate(plateText(r.roomNumber), small = true)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { StatusChip(chip, tone) }
        }
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Số người", style = SunTheme.type.caption, color = SunColors.textSecondary)
                Text("${r.people}/${r.maxPeople} người", style = SunTheme.type.bodyLargeStrong)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Tiền tháng ${YearMonth.monthNumberOf(month)}", style = SunTheme.type.caption, color = SunColors.textSecondary)
                Text(bill?.let { Fmt.vnd(it.total) } ?: "—", style = SunTheme.type.bodyLargeStrong)
            }
        }
    }
}

// ------------------------------------------------------------------ O11 Billing tab

@Composable
private fun BillingTab(d: OwnerData) {
    val nav = LocalNav.current
    var ym by remember { mutableStateOf(YearMonth.now()) }
    val month = ym.key
    val occupied = d.roomList.filter { !it.isEmpty }
    val bills = d.roomList.mapNotNull { d.billFor(it.id, month) }
    val paid = bills.filter { it.isPaid }
    val open = bills.filter { it.isOpen }
    val notRead = occupied.count { d.readingFor(it.id, month) == null }
    val readyForBill = occupied.count { d.readingFor(it.id, month) != null && d.billFor(it.id, month) == null }
    val attention = open.sortedBy { when { it.status == BillStatus.REPORTED -> 0; it.isOverdue -> 1; else -> 2 } }

    SunScreen(hasBottomNav = true) {
        PageTitle("Thu tiền")
        MonthSwitcher(ym.label, { ym = ym.prev() }, { ym = ym.next() }, nextEnabled = ym < YearMonth.now())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Đã thu", Fmt.millions(paid.sumOf { it.total }), Modifier.weight(1f), unit = "tr", caption = "${paid.size}/${occupied.size} phòng", tone = StatTone.Inverse)
            StatTile("Còn thiếu", Fmt.millions(open.sumOf { it.total }), Modifier.weight(1f), unit = "tr", caption = "${open.size} phòng")
        }
        SunButton("Xem báo cáo doanh thu", { nav.navigate(Routes.O_REVENUE) }, variant = ButtonVariant.Ghost)
        ActionCard(
            "Ghi chỉ số cả nhà",
            if (notRead > 0) "Còn $notRead phòng chưa ghi" else "Đã ghi đủ ${occupied.size} phòng",
            SunIcons.Zap, { nav.navigate(Routes.O_METER_WALK) }, tone = CardTone.Inverse
        )
        ActionCard("Lập hoá đơn", "$readyForBill phòng đã đủ chỉ số", SunIcons.Receipt, { nav.navigate(Routes.oPickRoom(month)) })
        if (attention.isNotEmpty()) {
            SectionTitle("Cần chú ý")
            RowGroup {
                attention.forEachIndexed { i, b ->
                    if (i > 0) RowDivider()
                    val (chip, tone) = billChip(b, tenantView = false)
                    val title = when {
                        b.status == BillStatus.REPORTED -> "${d.tenantNames(b.roomId).ifEmpty { "Người thuê" }} báo đã trả"
                        b.isOverdue -> "Quá hạn ${-Fmt.daysUntil(b.dueDate)} ngày"
                        else -> "Chưa trả"
                    }
                    ListRow(
                        title, "${d.plate(b.roomId)} · ${Fmt.vnd(b.total)}",
                        leading = { InitialsAvatar(d.room(b.roomId)?.roomNumber.orEmpty()) },
                        trailing = { StatusChip(chip, tone) },
                        onClick = { nav.navigate(if (b.status == BillStatus.REPORTED) Routes.oConfirm(b.id) else Routes.oEditBill(b.id)) }
                    )
                }
            }
            val unpaid = open.count { it.status != BillStatus.REPORTED }
            if (unpaid > 0) SunButton("Nhắc $unpaid phòng chưa trả", { nav.navigate(Routes.oRemind(month)) }, variant = ButtonVariant.Secondary)
        }
    }
}

// ------------------------------------------------------------------ O19 Chats tab

@Composable
private fun OwnerChatsTab(d: OwnerData) {
    val rooms = d.roomList.filter { it.tenants.isNotEmpty() }
    SunScreen(hasBottomNav = true) {
        PageTitle("Tin nhắn")
        Text("Chọn phòng để nói chuyện với người thuê.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        if (rooms.isEmpty()) com.example.fyp.ui.components.StateBlock(
            SunIcons.Message, "Chưa có cuộc trò chuyện", "Khi có người thuê vào phòng, bạn nhắn tin với họ ở đây.",
            badgeBg = SunColors.bgSubtle, badgeTint = SunColors.textPrimary
        ) else RowGroup {
            rooms.forEachIndexed { i, r ->
                if (i > 0) RowDivider()
                ChatRow(d, r)
            }
        }
    }
}

@Composable
private fun ChatRow(d: OwnerData, r: Room) {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    val marks by settings.marks.collectAsState()
    val last by rememberFlow(r.id, com.example.fyp.app.sample { chat(r.id).lastOrNull() }) { ChatRepo.observeLast(r.id) }
    val unread by rememberFlow(r.id to marks, 0) { ChatRepo.observeUnread(r.id, settings.mark("chat_${r.id}"), d.me?.id.orEmpty()) }
    Row(
        Modifier.fillMaxWidth().background(if (unread > 0) SunColors.bgAccentSoft else SunColors.bgSurface)
            .clickable { nav.navigate(Routes.chat(r.id)) }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        RoomPlate(plateText(r.roomNumber), small = true)
        Column(Modifier.weight(1f)) {
            Text(d.tenantNames(r.id).ifEmpty { "Người thuê" }, style = SunTheme.type.bodyLargeStrong, maxLines = 1)
            val l = last
            val preview = when {
                l == null -> "Chưa có tin nhắn"
                l.senderId == d.me?.id -> "Bạn: " + l.content.ifEmpty { "[Ảnh]" }
                else -> firstName(d.people[l.senderId]?.name.orEmpty()).ifEmpty { "Người thuê" } + ": " + l.content.ifEmpty { "[Ảnh]" }
            }
            Text(preview, style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            last?.let { Text(Fmt.listTime(it.timestamp), style = SunTheme.type.caption, color = SunColors.textSecondary) }
            if (unread > 0) Box(Modifier.size(24.dp).clip(CircleShape).background(SunColors.bgInverse), contentAlignment = Alignment.Center) {
                Text("$unread", style = SunTheme.type.caption, color = SunColors.textOnInverse)
            }
        }
    }
}

// ------------------------------------------------------------------ O21 Profile tab

@Composable
private fun OwnerProfileTab(d: OwnerData) {
    val nav = LocalNav.current
    val settings = LocalSettings.current
    val scale by settings.textScale.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    val tenants = d.roomList.sumOf { it.tenants.size }
    SunScreen(hasBottomNav = true) {
        PageTitle("Hồ sơ")
        ProfileCard(d.me)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Phòng", "${d.roomList.size}", Modifier.weight(1f), caption = "${d.roomList.count { it.isEmpty }} còn trống")
            StatTile("Người thuê", "$tenants", Modifier.weight(1f), caption = "${d.pending.size} chờ duyệt")
        }
        RowGroup {
            MenuRow("Sửa thông tin tài khoản", SunIcons.User, { nav.navigate(Routes.ACCOUNT) })
            RowDivider()
            MenuRow("Phiếu tạm trú", SunIcons.File, { nav.navigate(Routes.O_FORMS) }, trailingText = if (d.unsavedForms > 0) "${d.unsavedForms} chưa lưu" else null)
            RowDivider()
            MenuRow("Sự cố được báo", SunIcons.Alert, { nav.navigate(Routes.O_ISSUES) }, trailingText = if (d.newIssues > 0) "${d.newIssues} mới" else null)
            RowDivider()
            MenuRow("Tài khoản nhận tiền", SunIcons.Receipt, { nav.navigate(Routes.O_PRICES) })
            RowDivider()
            MenuRow("Cỡ chữ", SunIcons.Type, { nav.navigate(Routes.TEXT_SIZE) }, trailingText = scale.label)
        }
        SunButton("Đăng xuất", { nav.resetTo(Routes.WELCOME); AuthRepo.signOut() }, variant = ButtonVariant.Secondary)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextLink("Xoá tài khoản", { confirmDelete = true }, style = SunTheme.type.bodyLargeStrong.copy(color = SunColors.textDanger))
        }
    }
    if (confirmDelete) DeleteAccountDialog(
        owner = true,
        message = "${d.roomList.size} phòng, hoá đơn và phiếu tạm trú sẽ bị xoá. $tenants người thuê sẽ không vào được phòng nữa. Không thể hoàn tác.",
        onDismiss = { confirmDelete = false }
    )
}

