package com.example.fyp.feature.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.fyp.app.LocalNav
import com.example.fyp.app.LocalSettings
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.rememberMe
import com.example.fyp.app.resetTo
import com.example.fyp.app.toast
import com.example.fyp.data.AuthRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.InitialsAvatar
import com.example.fyp.ui.components.InverseCard
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.RowDivider
import com.example.fyp.ui.components.RowGroup
import com.example.fyp.ui.components.Segmented
import com.example.fyp.ui.components.SectionTitle
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunCard
import com.example.fyp.ui.components.SunDialog
import com.example.fyp.ui.components.SunRadio
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunSheet
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.initialsOf
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import com.example.fyp.ui.theme.TextScale
import kotlinx.coroutines.launch

/** Name / phone / email card at the top of both profile tabs. */
@Composable
fun ProfileCard(me: UserProfile?) {
    SunCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            InitialsAvatar(initialsOf(me?.name.orEmpty()), size = 64.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(me?.name.orEmpty(), style = SunTheme.type.heading)
                if (!me?.phone.isNullOrEmpty()) Text(me!!.phone, style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
                Text(me?.email.orEmpty(), style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
            }
        }
    }
}

/** "Chụp ảnh / Chọn từ máy" chooser. */
@Composable
fun PhotoSourceSheet(onCamera: () -> Unit, onGallery: () -> Unit, onDismiss: () -> Unit) {
    SunSheet(onDismiss) {
        Text("Thêm ảnh", style = SunTheme.type.heading)
        SunButton("Chụp ảnh", onCamera, leadingIcon = SunIcons.Camera)
        SunButton("Chọn từ máy", onGallery, variant = ButtonVariant.Secondary, leadingIcon = SunIcons.Image)
        SunButton("Huỷ", onDismiss, variant = ButtonVariant.Ghost)
    }
}

// ------------------------------------------------------------------ T22 / O24 delete account

@Composable
fun DeleteAccountDialog(owner: Boolean, message: String, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val needsPassword = AuthRepo.hasPasswordLogin

    SunDialog(onDismiss) {
        IconBadge(SunIcons.Alert, size = 56.dp, background = SunColors.bgDangerSoft, tint = SunColors.textDanger)
        Text(if (owner) "Xoá tài khoản chủ trọ?" else "Xoá tài khoản?", style = SunTheme.type.titleMedium)
        Text(message, style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        if (owner) Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.md)).background(SunColors.bgAccentSoft).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(SunIcons.File, null, tint = SunColors.textAccentStrong)
            Text("Nên lưu file Excel phiếu tạm trú và báo cho người thuê trước khi xoá.", style = SunTheme.type.bodyMedium)
        }
        if (needsPassword) SunTextField("Nhập mật khẩu để xác nhận", pw, { pw = it; error = null }, password = true, error = error)
        else error?.let { Text(it, style = SunTheme.type.caption, color = SunColors.textDanger) }
        SunButton("Xoá vĩnh viễn", {
            if (needsPassword && pw.isEmpty()) { error = "Nhập mật khẩu"; return@SunButton }
            scope.launch {
                busy = true
                runCatching {
                    if (needsPassword) AuthRepo.reauthenticate(pw)
                    if (owner) UserRepo.deleteOwner() else UserRepo.deleteTenant()
                }.onSuccess { nav.resetTo(Routes.WELCOME) }.onFailure { error = it.friendly() }
                busy = false
            }
        }, variant = ButtonVariant.Danger, loading = busy)
        SunButton("Giữ tài khoản", onDismiss, variant = ButtonVariant.Secondary)
    }
}

// ------------------------------------------------------------------ T21 / O23 account info

@Composable
fun AccountScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val me by rememberMe()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var newPw by rememberSaveable { mutableStateOf("") }
    var curPw by remember { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var busy by remember { mutableStateOf(false) }
    val passwordLogin = AuthRepo.hasPasswordLogin

    LaunchedEffect(me) {
        val m = me ?: return@LaunchedEffect
        if (!loaded) { name = m.name; email = AuthRepo.user?.email ?: m.email; phone = m.phone; loaded = true }
    }

    SunScreen(title = "Thông tin tài khoản", onBack = { nav.popBackStack() }) {
        SunTextField("Họ và tên", name, { name = it }, error = errors["name"])
        SunTextField("Email", email, { email = it }, keyboardType = KeyboardType.Email, enabled = passwordLogin, error = errors["email"],
            helper = if (passwordLogin) null else "Tài khoản Google: email theo tài khoản Google")
        SunTextField("Số điện thoại", phone, { phone = it }, keyboardType = KeyboardType.Phone, error = errors["phone"])
        if (passwordLogin) {
            SunTextField("Mật khẩu mới", newPw, { newPw = it }, password = true, helper = "Để trống nếu không muốn đổi", error = errors["newPw"])
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgAccentSoft).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Đổi email hoặc mật khẩu cần nhập mật khẩu hiện tại để bảo vệ tài khoản.", style = SunTheme.type.bodyMedium)
                SunTextField("Mật khẩu hiện tại", curPw, { curPw = it }, password = true, error = errors["curPw"])
            }
        }
        SunButton("Lưu thay đổi", {
            val m = me ?: return@SunButton
            val emailChanged = passwordLogin && email.trim() != (AuthRepo.user?.email ?: m.email)
            val e = mutableMapOf<String, String>()
            if (name.isBlank()) e["name"] = "Nhập họ và tên"
            if (phone.isNotBlank() && phone.filter(Char::isDigit).length !in 9..11) e["phone"] = "Số điện thoại chưa đúng"
            if (emailChanged && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) e["email"] = "Email chưa đúng định dạng"
            if (newPw.isNotEmpty() && newPw.length < 6) e["newPw"] = "Mật khẩu cần ít nhất 6 ký tự"
            if ((emailChanged || newPw.isNotEmpty()) && curPw.isEmpty()) e["curPw"] = "Nhập mật khẩu hiện tại"
            errors = e
            if (e.isNotEmpty()) return@SunButton
            scope.launch {
                busy = true
                runCatching {
                    if (emailChanged || newPw.isNotEmpty()) AuthRepo.reauthenticate(curPw)
                    if (newPw.isNotEmpty()) AuthRepo.updatePassword(newPw)
                    if (emailChanged) AuthRepo.updateEmail(email.trim())
                    UserRepo.update(m.id, mapOf("name" to name.trim(), "phone" to phone.trim()))
                    emailChanged
                }.onSuccess { changed ->
                    context.toast(if (changed) "Đã lưu. Mở email mới để xác nhận đổi email." else "Đã lưu thay đổi")
                    nav.popBackStack()
                }.onFailure { errors = mapOf("curPw" to it.friendly()) }
                busy = false
            }
        }, loading = busy)
    }
}

// ------------------------------------------------------------------ T27 / O33 text size & language

@Composable
fun TextSizeScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val settings = LocalSettings.current
    val saved by settings.textScale.collectAsState()
    var pick by remember { mutableStateOf(saved) }
    val density = LocalDensity.current

    SunScreen(title = "Cỡ chữ & ngôn ngữ", onBack = { nav.popBackStack() }) {
        // Preview renders with the picked size, relative to the saved one.
        CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * pick.factor / saved.factor)) {
            InverseCard {
                Overline("Xem trước", color = SunColors.textOnInverseMuted)
                Text("Hoá đơn tháng 12", style = SunTheme.type.heading, color = SunColors.textOnInverse)
                Text("Hạn đóng 05/01 · 2.450.000đ", style = SunTheme.type.bodyLarge, color = SunColors.textOnInverseMuted)
            }
        }
        SectionTitle("Cỡ chữ")
        RowGroup {
            TextScale.entries.forEachIndexed { i, s ->
                if (i > 0) RowDivider()
                val selected = s == pick
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (selected) SunColors.bgAccentSoft else SunColors.bgSurface)
                        .clickable(role = Role.RadioButton) { pick = s }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text("Aa", style = SunTheme.type.titleMedium.copy(fontSize = SunTheme.type.titleMedium.fontSize * (s.factor / saved.factor)))
                    Column(Modifier.weight(1f)) {
                        Text(s.label, style = SunTheme.type.bodyLargeStrong)
                        Text(s.sample, style = SunTheme.type.caption, color = SunColors.textSecondary)
                    }
                    SunRadio(selected)
                }
            }
        }
        SectionTitle("Ngôn ngữ")
        Segmented(listOf("Tiếng Việt", "English"), 0, { if (it == 1) context.toast("Bản tiếng Anh sắp có") })
        SunButton("Lưu", { settings.setTextScale(pick); nav.popBackStack() })
    }
}

@Composable
internal fun CenteredBox(content: @Composable () -> Unit) = Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
