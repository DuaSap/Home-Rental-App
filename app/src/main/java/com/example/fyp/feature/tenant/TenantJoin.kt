package com.example.fyp.feature.tenant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.rememberMe
import com.example.fyp.app.resetTo
import com.example.fyp.app.signOut
import com.example.fyp.data.Fmt
import com.example.fyp.data.RequestRepo
import com.example.fyp.data.Room
import com.example.fyp.data.RoomRepo
import com.example.fyp.data.currentUid
import com.example.fyp.ui.components.scanRoomCode
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.CheckList
import com.example.fyp.ui.components.ChipTone
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.InfoBox
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.StatusChip
import com.example.fyp.ui.components.StepState
import com.example.fyp.ui.components.StepTracker
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.VSpace
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** Sends the tenant to the main screen as soon as an owner accepts them. */
@Composable
fun GoHomeWhenAccepted() {
    val nav = LocalNav.current
    val me by rememberMe()
    LaunchedEffect(me?.roomId) { if (!me?.roomId.isNullOrEmpty()) nav.resetTo(Routes.T_MAIN) }
}

// ------------------------------------------------------------------ T06 Enter room code

@Composable
fun JoinScreen() {
    GoHomeWhenAccepted()
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    fun submit() {
        if (code.isBlank()) { error = "Nhập mã phòng chủ trọ đưa cho bạn"; return }
        scope.launch {
            loading = true
            runCatching { RequestRepo.send(code) }
                .onSuccess { nav.resetTo(Routes.T_WAITING) }
                .onFailure { error = it.friendly() }
            loading = false
        }
    }

    SunScreen(spacing = 16.dp) {
        VSpace(16.dp)
        Overline("Vào phòng")
        Text("Nhập mã phòng", style = SunTheme.type.titleLarge)
        Text("Hỏi chủ trọ mã phòng rồi nhập vào đây. Chủ trọ sẽ duyệt yêu cầu của bạn.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        SunTextField(
            "Mã phòng", code, { code = it.trim().take(20).let { c -> if (c.length <= 7) c.uppercase() else c }; error = null },
            placeholder = "VD: A123456", helper = "1 chữ cái và 6 số, chủ trọ gửi qua tin nhắn",
            error = error, imeAction = ImeAction.Done, onImeAction = ::submit
        )
        InfoBox {
            Text("Mã phòng ở đâu?", style = SunTheme.type.bodyLargeStrong)
            Text(
                "Chủ trọ mở phòng trong ứng dụng → “Chia sẻ mã” gửi qua Zalo, hoặc “Mã QR” để bạn quét trực tiếp.",
                style = SunTheme.type.bodyMedium, color = SunColors.textSecondary
            )
        }
        SunButton("Gửi yêu cầu", ::submit, loading = loading)
        SunButton("Quét mã QR của phòng", {
            scope.launch {
                runCatching { context.scanRoomCode() }
                    .onSuccess { c -> if (c != null) { code = c; error = null; submit() } }
                    .onFailure { error = "Không mở được trình quét. Hãy nhập mã bằng tay." }
            }
        }, variant = ButtonVariant.Secondary, leadingIcon = SunIcons.Camera)
        SunButton("Đăng xuất", { nav.signOut() }, variant = ButtonVariant.Ghost)
    }
}

// ------------------------------------------------------------------ T07 Waiting / T08 Rejected

@Composable
fun WaitingScreen() {
    GoHomeWhenAccepted()
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val uid = currentUid
    val sampleMode = com.example.fyp.app.isSampleMode()
    val requests by rememberFlow(uid, com.example.fyp.app.sample { listOf(requests.first().copy(tenantId = "t1")) }) { if (uid == null) flowOf(emptyList()) else RequestRepo.observeForTenant(uid) }
    val latest = requests?.maxByOrNull { it.timestamp }
    val room by produceState<Room?>(com.example.fyp.app.sample { room(this.requests.first().roomId) }, latest?.roomId) { if (!sampleMode) value = latest?.roomId?.let { runCatching { RoomRepo.get(it) }.getOrNull() } }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requests) {
        if (requests != null && latest == null) nav.resetTo(Routes.T_JOIN)
    }
    // "accepted": GoHomeWhenAccepted moves on as soon as the profile gets its roomId.
    if (latest == null || latest.status == "accepted") return
    val plate = plateText(room?.roomNumber.orEmpty())

    if (latest.status == "rejected") {
        SunScreen(spacing = 16.dp) {
            VSpace(16.dp)
            IconBadge(SunIcons.Alert, size = 96.dp, background = SunColors.bgDangerSoft, tint = SunColors.textDanger)
            Text("Yêu cầu chưa được duyệt", style = SunTheme.type.titleLarge)
            Text(
                "Chủ trọ đã từ chối yêu cầu vào $plate. Có thể mã bị nhập nhầm hoặc phòng đã đủ người.",
                style = SunTheme.type.bodyLarge, color = SunColors.textSecondary
            )
            InfoBox {
                Text("Bạn có thể", style = SunTheme.type.bodyLargeStrong)
                CheckList(listOf("Kiểm tra lại mã với chủ trọ", "Gửi lại yêu cầu cho cùng phòng", "Nhập mã của phòng khác"))
            }
            error?.let { Text(it, style = SunTheme.type.caption, color = SunColors.textDanger) }
            SunButton("Gửi lại yêu cầu", {
                scope.launch {
                    busy = true
                    runCatching { RequestRepo.cancel(latest.id); RequestRepo.send(latest.roomId) }.onFailure { error = it.friendly() }
                    busy = false
                }
            }, loading = busy)
            SunButton("Nhập mã khác", {
                scope.launch { runCatching { RequestRepo.cancel(latest.id) }; nav.resetTo(Routes.T_JOIN) }
            }, variant = ButtonVariant.Secondary)
        }
        return
    }

    SunScreen(spacing = 16.dp) {
        VSpace(16.dp)
        IconBadge(SunIcons.Bell, size = 96.dp, background = SunColors.bgAccentSoft, tint = SunColors.textAccentStrong)
        Text("Đang chờ chủ trọ duyệt", style = SunTheme.type.titleLarge)
        Text("Thường mất vài giờ. Chúng tôi sẽ báo ngay khi chủ trọ đồng ý.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        SunCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoomPlate(plate)
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) { StatusChip("Chờ duyệt", ChipTone.Warning) }
            }
            if (!room?.address.isNullOrEmpty()) Text(room!!.address, style = SunTheme.type.bodyLarge)
            Text("Gửi lúc ${Fmt.time(latest.timestamp)} ${Fmt.relativeDay(latest.timestamp).lowercase()}", style = SunTheme.type.caption, color = SunColors.textSecondary)
        }
        SunCard {
            StepTracker(
                listOf(
                    Triple("Gửi yêu cầu", "Xong", StepState.Done),
                    Triple("Chủ trọ duyệt", "Đang chờ", StepState.Current),
                    Triple("Vào phòng", "Xem hoá đơn, báo sự cố, nhắn tin", StepState.Todo),
                )
            )
        }
        SunButton("Huỷ yêu cầu", {
            scope.launch { runCatching { RequestRepo.cancel(latest.id) }; nav.resetTo(Routes.T_JOIN) }
        }, variant = ButtonVariant.Secondary)
        SunButton("Đăng xuất", { nav.signOut() }, variant = ButtonVariant.Ghost)
    }
}
