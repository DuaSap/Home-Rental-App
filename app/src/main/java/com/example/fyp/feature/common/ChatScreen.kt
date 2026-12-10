package com.example.fyp.feature.common

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberFlow
import com.example.fyp.app.rememberMe
import com.example.fyp.app.rememberPhotoPicker
import com.example.fyp.app.toast
import com.example.fyp.app.uploadPhoto
import com.example.fyp.data.ChatMessage
import com.example.fyp.data.ChatRepo
import com.example.fyp.data.Fmt
import com.example.fyp.data.Room
import com.example.fyp.data.RoomRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.ui.components.ButtonSize
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.PhotoBox
import com.example.fyp.ui.components.RoomPlate
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunIconButton
import com.example.fyp.ui.components.SunSheet
import com.example.fyp.ui.components.initialsOf
import com.example.fyp.ui.components.plateText
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import kotlinx.coroutines.launch

/** T18 / O20: room chat between the owner and the room's tenants. */
@Composable
fun ChatScreen(roomId: String) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val settings = LocalSettings.current
    val scope = rememberCoroutineScope()
    val me by rememberMe()
    val room by rememberFlow(roomId, com.example.fyp.app.sample { room(roomId) }) { RoomRepo.observe(roomId) }
    val messages by rememberFlow(roomId, com.example.fyp.app.sample { chat(roomId) } ?: emptyList()) { ChatRepo.observe(roomId) }
    val sampleMode = com.example.fyp.app.isSampleMode()
    val people by produceState<Map<String, UserProfile>>(com.example.fyp.app.sample { people } ?: emptyMap(), room?.tenants, room?.ownerId) {
        val r = room ?: return@produceState
        if (sampleMode) return@produceState
        value = UserRepo.getMany(r.tenants + r.ownerId).associateBy { it.id }
    }
    var text by rememberSaveable { mutableStateOf("") }
    var chooser by remember { mutableStateOf(false) }
    var callSheet by remember { mutableStateOf(false) }
    var sendingPhoto by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val isOwner = me?.isOwner == true
    val owner = people[room?.ownerId]
    val tenants = room?.tenants.orEmpty().mapNotNull { people[it] }

    LaunchedEffect(messages.size) {
        settings.setMark("chat_$roomId")
        if (messages.isNotEmpty()) list.animateScrollToItem(list.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
    }

    val picker = rememberPhotoPicker { bmp ->
        scope.launch {
            sendingPhoto = true
            runCatching { ChatRepo.send(roomId, "", uploadPhoto(bmp, "chat").url) }.onFailure { context.toast(it.friendly()) }
            sendingPhoto = false
        }
    }
    fun dial(phone: String) = runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
    fun send() {
        val t = text.trim()
        if (t.isEmpty()) return
        text = ""
        scope.launch { runCatching { ChatRepo.send(roomId, t) }.onFailure { text = t; context.toast(it.friendly()) } }
    }

    Column(Modifier.fillMaxSize().background(SunColors.bgCanvas)) {
        // Header
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SunIconButton(SunIcons.ChevronLeft, "Quay lại", { nav.popBackStack() }, bordered = false, background = SunColors.bgCanvas)
            if (isOwner) RoomPlate(plateText(room?.roomNumber.orEmpty()), small = true)
            else InitialsAvatar(initialsOf(owner?.name.orEmpty()).take(1), size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    if (isOwner) tenants.joinToString(", ") { it.name.trim().split(" ").last() }.ifEmpty { "Chưa có người thuê" } else owner?.name.orEmpty(),
                    style = SunTheme.type.bodyLargeStrong, maxLines = 1
                )
                Text(
                    if (isOwner) "${tenants.size} người thuê" else "Chủ trọ · ${plateText(room?.roomNumber.orEmpty())}",
                    style = SunTheme.type.caption, color = SunColors.textSecondary
                )
            }
            SunIconButton(SunIcons.Phone, "Gọi", {
                if (isOwner) { if (tenants.size == 1) dial(tenants[0].phone) else callSheet = true }
                else owner?.phone?.takeIf { it.isNotEmpty() }?.let { dial(it) } ?: context.toast("Chủ trọ chưa có số điện thoại")
            })
        }
        HorizontalDivider(color = SunColors.borderDefault)

        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) item {
                Text(
                    if (isOwner) "Chưa có tin nhắn. Gửi lời chào tới người thuê nhé." else "Chưa có tin nhắn. Hỏi chủ trọ bất cứ điều gì ở đây.",
                    style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, modifier = Modifier.padding(top = 24.dp)
                )
            }
            var lastDay = ""
            var lastSender = ""
            val rows = messages.map { m ->
                val day = Fmt.relativeDay(m.timestamp)
                val showDay = day != lastDay
                val showName = m.senderId != me?.id && (m.senderId != lastSender || showDay) && isOwner && tenants.size > 1
                lastDay = day; lastSender = m.senderId
                Triple(m, if (showDay) day else null, showName)
            }
            items(rows, key = { it.first.id }) { (m, day, showName) ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (day != null) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            day, style = SunTheme.type.caption, color = SunColors.textSecondary,
                            modifier = Modifier.clip(CircleShape).background(SunColors.bgSubtle).padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    if (showName) Text(people[m.senderId]?.name?.trim()?.split(" ")?.last().orEmpty(), style = SunTheme.type.caption, color = SunColors.textSecondary)
                    Bubble(m, mine = m.senderId == me?.id)
                }
            }
            if (sendingPhoto) item { Text("Đang gửi ảnh…", style = SunTheme.type.caption, color = SunColors.textSecondary) }
        }

        // Input
        HorizontalDivider(color = SunColors.borderDefault)
        Row(
            Modifier.fillMaxWidth().background(SunColors.bgSurface).navigationBarsPadding().imePadding().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SunIconButton(SunIcons.Camera, "Gửi ảnh", { chooser = true }, background = SunColors.bgSubtle, bordered = false)
            Box(
                Modifier.weight(1f).height(48.dp).clip(CircleShape).border(1.5.dp, SunColors.borderStrong, CircleShape).padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (text.isEmpty()) Text("Nhập tin nhắn…", style = SunTheme.type.bodyLarge, color = SunColors.textDisabled)
                BasicTextField(
                    text, { text = it }, Modifier.fillMaxWidth(),
                    textStyle = SunTheme.type.bodyLarge.copy(color = SunColors.textPrimary), maxLines = 4,
                    cursorBrush = SolidColor(SunColors.textPrimary),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSend = { send() })
                )
            }
            SunButton("Gửi", ::send, size = ButtonSize.Medium, fullWidth = false, enabled = text.isNotBlank())
        }
    }

    if (chooser) PhotoSourceSheet(onCamera = { chooser = false; picker.takePhoto() }, onGallery = { chooser = false; picker.pickPhoto() }, onDismiss = { chooser = false })
    if (callSheet) SunSheet({ callSheet = false }) {
        Text("Gọi cho ai?", style = SunTheme.type.heading)
        tenants.filter { it.phone.isNotEmpty() }.forEach { t ->
            SunButton("${t.name} · ${t.phone}", { dial(t.phone); callSheet = false }, variant = ButtonVariant.Secondary)
        }
        SunButton("Huỷ", { callSheet = false }, variant = ButtonVariant.Ghost)
    }
}

@Composable
private fun Bubble(m: ChatMessage, mine: Boolean) {
    val shape = if (mine) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        if (m.imageUrl.isNotEmpty()) {
            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PhotoBox(m.imageUrl, label = "Ảnh", modifier = Modifier.size(220.dp, 160.dp), radius = 20.dp)
                Text(Fmt.time(m.timestamp), style = SunTheme.type.caption, color = SunColors.textSecondary)
            }
        } else {
            Column(
                Modifier.widthIn(max = 300.dp).clip(shape)
                    .background(if (mine) SunColors.bgInverse else SunColors.bgSurface)
                    .then(if (mine) Modifier else Modifier.border(1.dp, SunColors.borderDefault, shape))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(m.content, style = SunTheme.type.bodyLarge, color = if (mine) SunColors.textOnInverse else SunColors.textPrimary)
                Text(Fmt.time(m.timestamp), style = SunTheme.type.caption, color = if (mine) SunColors.textOnInverseMuted else SunColors.textSecondary)
            }
        }
    }
}

