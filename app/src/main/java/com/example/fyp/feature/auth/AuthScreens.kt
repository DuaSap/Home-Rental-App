package com.example.fyp.feature.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.fyp.R
import com.example.fyp.app.LocalNav
import com.example.fyp.app.Routes
import com.example.fyp.app.friendly
import com.example.fyp.app.resetTo
import com.example.fyp.data.AuthRepo
import com.example.fyp.data.RequestRepo
import com.example.fyp.data.UserProfile
import com.example.fyp.data.UserRepo
import com.example.fyp.data.currentUid
import com.example.fyp.ui.components.BrandMark
import com.example.fyp.ui.components.ButtonVariant
import com.example.fyp.ui.components.IconBadge
import com.example.fyp.ui.components.OrDivider
import com.example.fyp.ui.components.Overline
import com.example.fyp.ui.components.SunButton
import com.example.fyp.ui.components.SunRadio
import com.example.fyp.ui.components.SunScreen
import com.example.fyp.ui.components.SunTextField
import com.example.fyp.ui.components.TextLink
import com.example.fyp.ui.components.VSpace
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Where a signed-in user belongs, decided from their profile (same rules as the old Login). */
suspend fun homeRouteFor(p: UserProfile?): String = when {
    p == null || p.role.isEmpty() -> Routes.ROLE
    p.isOwner -> Routes.O_MAIN
    p.roomId.isNotEmpty() -> Routes.T_MAIN
    else -> {
        val pending = runCatching { RequestRepo.observeForTenant(p.id).first() }.getOrDefault(emptyList())
            .any { it.status == "pending" || it.status == "rejected" }
        if (pending) Routes.T_WAITING else Routes.T_JOIN
    }
}

// ------------------------------------------------------------------ Splash / T23 offline

@Composable
fun SplashScreen() {
    val nav = LocalNav.current
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var cacheOnly by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        val uid = currentUid
        if (uid == null) { nav.resetTo(Routes.WELCOME); return@LaunchedEffect }
        runCatching { UserRepo.get(uid, cacheOnly) }
            .onSuccess { nav.resetTo(homeRouteFor(it)) }
            .onFailure { failed = true }
    }

    if (!failed) {
        Box(Modifier.fillMaxSize().background(SunColors.bgCanvas), contentAlignment = Alignment.Center) { BrandMark(large = true) }
    } else {
        NoConnection(
            onRetry = { failed = false; cacheOnly = false; attempt++ },
            onCached = { failed = false; cacheOnly = true; attempt++ },
        )
    }
}

/** T23: full-screen "no connection" state. */
@Composable
fun NoConnection(onRetry: () -> Unit, onCached: (() -> Unit)? = null) {
    SunScreen(spacing = 14.dp) {
        VSpace(96.dp)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            IconBadge(SunIcons.Alert, size = 96.dp, background = SunColors.bgInfoSoft, tint = SunColors.textInfo)
            Text("Không có kết nối mạng", style = SunTheme.type.titleMedium, textAlign = TextAlign.Center)
            Text(
                "Kiểm tra Wi-Fi hoặc dữ liệu di động. Thông tin đang hiện là bản đã lưu gần nhất.",
                style = SunTheme.type.bodyLarge, color = SunColors.textSecondary, textAlign = TextAlign.Center
            )
        }
        VSpace(8.dp)
        SunButton("Thử lại", onRetry)
        if (onCached != null) SunButton("Xem thông tin đã lưu", onCached, variant = ButtonVariant.Secondary)
    }
}

// ------------------------------------------------------------------ T01 Welcome

@Composable
fun WelcomeScreen() {
    val nav = LocalNav.current
    SunScreen(background = SunColors.bgInverse, spacing = 0.dp) {
        VSpace(16.dp)
        BrandMark(onDark = true)
        VSpace(40.dp)
        Text("Thuê trọ an tâm,\nnhìn là hiểu.", style = SunTheme.type.display.copy(fontSize = SunTheme.type.titleLarge.fontSize * 1.15f), color = SunColors.textOnInverse)
        VSpace(20.dp)
        Text(
            "Ứng dụng kết nối người thuê và chủ trọ — chữ to, ít bước, ai cũng dùng được.",
            style = SunTheme.type.bodyLarge, color = SunColors.textOnInverseMuted
        )
        VSpace(28.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureRow(SunIcons.Receipt, "Xem hoá đơn, số điện nước mỗi tháng")
            FeatureRow(SunIcons.Camera, "Báo sự cố bằng ảnh, chủ trọ nhận ngay")
            FeatureRow(SunIcons.Message, "Nhắn tin trực tiếp với chủ trọ")
        }
        VSpace(28.dp)
        SunButton("Bắt đầu", { nav.navigate(Routes.SIGNUP) }, variant = ButtonVariant.Accent)
        VSpace(12.dp)
        SunButton("Tôi đã có tài khoản", { nav.navigate(Routes.LOGIN) }, variant = ButtonVariant.Secondary)
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.md)).background(SunColors.bgInverseRaised).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconBadge(icon, size = 44.dp, background = SunColors.bgAccent, tint = SunColors.textOnAccent)
        Text(text, style = SunTheme.type.bodyLargeStrong, color = SunColors.textOnInverse, modifier = Modifier.weight(1f))
    }
}

// ------------------------------------------------------------------ Google sign-in

@Composable
private fun rememberGoogleSignIn(onResult: (Result<String>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode != Activity.RESULT_OK && res.data == null) return@rememberLauncherForActivityResult
        runCatching {
            GoogleSignIn.getSignedInAccountFromIntent(res.data).getResult(ApiException::class.java).idToken
                ?: error("Không lấy được tài khoản Google")
        }.onSuccess { onResult(Result.success(it)) }
            .onFailure { e -> if ((e as? ApiException)?.statusCode != 12501) onResult(Result.failure(e)) }
    }
    return {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(context, gso)
        client.signOut().addOnCompleteListener { launcher.launch(client.signInIntent) }
    }
}

// ------------------------------------------------------------------ T02 Login

@Composable
fun LoginScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    suspend fun afterSignIn() { nav.resetTo(homeRouteFor(currentUid?.let { UserRepo.get(it) })) }

    val google = rememberGoogleSignIn { r ->
        r.onSuccess { token ->
            scope.launch {
                loading = true
                runCatching { AuthRepo.signInWithGoogle(token); afterSignIn() }.onFailure { error = it.friendly() }
                loading = false
            }
        }.onFailure { error = it.friendly() }
    }

    fun submit() {
        emailError = if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) "Email chưa đúng định dạng" else null
        error = if (password.isEmpty()) "Nhập mật khẩu" else null
        if (emailError != null || error != null) return
        scope.launch {
            loading = true
            runCatching { AuthRepo.signIn(email.trim(), password); afterSignIn() }.onFailure { error = it.friendly() }
            loading = false
        }
    }

    SunScreen(spacing = 16.dp) {
        VSpace(16.dp)
        BrandMark()
        VSpace(4.dp)
        Text("Chào mừng trở lại", style = SunTheme.type.titleLarge)
        Text("Đăng nhập để xem phòng, hoá đơn và tin nhắn.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        SunTextField("Email", email, { email = it; emailError = null }, placeholder = "ten@gmail.com", keyboardType = KeyboardType.Email, error = emailError)
        SunTextField("Mật khẩu", password, { password = it; error = null }, password = true, error = error, imeAction = ImeAction.Done, onImeAction = ::submit)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextLink("Quên mật khẩu?", { nav.navigate(Routes.FORGOT) })
        }
        SunButton("Đăng nhập", ::submit, loading = loading)
        OrDivider()
        SunButton("Tiếp tục với Google", google, variant = ButtonVariant.Secondary, enabled = !loading)
        AuthSwitch("Chưa có tài khoản?", "Đăng ký") { nav.navigate(Routes.SIGNUP) { popUpTo(Routes.WELCOME) } }
    }
}

@Composable
private fun AuthSwitch(text: String, link: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text("$text ", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        TextLink(link, onClick)
    }
}

// ------------------------------------------------------------------ T03 Sign up

@Composable
fun SignUpScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    var pw2 by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var loading by remember { mutableStateOf(false) }

    val google = rememberGoogleSignIn { r ->
        r.onSuccess { token ->
            scope.launch {
                loading = true
                runCatching {
                    AuthRepo.signInWithGoogle(token)
                    nav.resetTo(homeRouteFor(currentUid?.let { UserRepo.get(it) }))
                }.onFailure { errors = mapOf("email" to it.friendly()) }
                loading = false
            }
        }.onFailure { errors = mapOf("email" to it.friendly()) }
    }

    fun submit() {
        val e = mutableMapOf<String, String>()
        if (name.isBlank()) e["name"] = "Nhập họ và tên"
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) e["email"] = "Email chưa đúng định dạng"
        if (phone.filter(Char::isDigit).length !in 9..11) e["phone"] = "Số điện thoại gồm 10 chữ số"
        if (pw.length < 6) e["pw"] = "Mật khẩu cần ít nhất 6 ký tự"
        if (pw2 != pw) e["pw2"] = "Hai mật khẩu chưa giống nhau"
        errors = e
        if (e.isNotEmpty()) return
        scope.launch {
            loading = true
            runCatching {
                AuthRepo.signUp(email.trim(), pw)
                val uid = currentUid!!
                UserRepo.update(uid, mapOf("id" to uid, "name" to name.trim(), "email" to email.trim(), "phone" to phone.trim(), "createdAt" to System.currentTimeMillis()))
                nav.resetTo(Routes.ROLE)
            }.onFailure { errors = mapOf("email" to it.friendly()) }
            loading = false
        }
    }

    SunScreen(spacing = 16.dp) {
        VSpace(16.dp)
        BrandMark()
        VSpace(4.dp)
        Text("Tạo tài khoản", style = SunTheme.type.titleLarge)
        Text("Mất khoảng một phút. Bạn có thể là người thuê hoặc chủ trọ.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        SunTextField("Họ và tên", name, { name = it }, error = errors["name"])
        SunTextField("Email", email, { email = it }, keyboardType = KeyboardType.Email, error = errors["email"])
        SunTextField("Số điện thoại", phone, { phone = it }, keyboardType = KeyboardType.Phone, error = errors["phone"])
        SunTextField("Mật khẩu", pw, { pw = it }, password = true, helper = "Ít nhất 6 ký tự", error = errors["pw"])
        SunTextField("Nhập lại mật khẩu", pw2, { pw2 = it }, password = true, error = errors["pw2"], imeAction = ImeAction.Done, onImeAction = ::submit)
        SunButton("Tạo tài khoản", ::submit, loading = loading)
        OrDivider()
        SunButton("Đăng ký với Google", google, variant = ButtonVariant.Secondary, enabled = !loading)
        AuthSwitch("Đã có tài khoản?", "Đăng nhập") { nav.navigate(Routes.LOGIN) { popUpTo(Routes.WELCOME) } }
    }
}

// ------------------------------------------------------------------ T04 Forgot password

@Composable
fun ForgotScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var sentTo by rememberSaveable { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun submit() {
        val e = email.trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) { error = "Email chưa đúng định dạng"; return }
        scope.launch {
            loading = true
            runCatching { AuthRepo.sendPasswordReset(e) }.onSuccess { sentTo = e }.onFailure { error = it.friendly() }
            loading = false
        }
    }

    SunScreen(title = "Quên mật khẩu", onBack = { nav.popBackStack() }, spacing = 16.dp) {
        Text(
            "Nhập email bạn đã dùng để đăng ký. Chúng tôi sẽ gửi đường dẫn đặt lại mật khẩu.",
            style = SunTheme.type.bodyLarge, color = SunColors.textSecondary
        )
        SunTextField("Email", email, { email = it; error = null }, keyboardType = KeyboardType.Email, error = error, imeAction = ImeAction.Done, onImeAction = ::submit)
        SunButton(if (sentTo == null) "Gửi đường dẫn" else "Gửi lại", ::submit, loading = loading)
        sentTo?.let { SuccessBox("Đã gửi email", "Mở hộp thư của $it và bấm vào đường dẫn. Không thấy? Xem thư mục Spam.") }
        AuthSwitch("Nhớ ra rồi?", "Đăng nhập") { nav.popBackStack() }
    }
}

@Composable
fun SuccessBox(title: String, text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(SunColors.bgSuccessSoft).padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(SunIcons.Check, null, tint = SunColors.textSuccess)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = SunTheme.type.bodyLargeStrong, color = SunColors.textSuccess)
            Text(text, style = SunTheme.type.bodyMedium)
        }
    }
}

// ------------------------------------------------------------------ T05 Role

@Composable
fun RoleScreen() {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var role by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    SunScreen(spacing = 16.dp) {
        VSpace(16.dp)
        Overline("Bước cuối")
        Text("Bạn là ai?", style = SunTheme.type.titleLarge)
        Text("Chọn một vai trò để bắt đầu.", style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
        RoleCard(SunIcons.User, "Tôi là người thuê", "Nhập mã phòng chủ trọ đưa để vào phòng.", role == "tenant") { role = "tenant" }
        RoleCard(SunIcons.Home, "Tôi là chủ trọ", "Tạo phòng, ghi điện nước, gửi hoá đơn.", role == "owner") { role = "owner" }
        error?.let { Text(it, style = SunTheme.type.caption, color = SunColors.textDanger) }
        SunButton("Tiếp tục", {
            scope.launch {
                loading = true
                runCatching { UserRepo.saveRole(role, "", "") }
                    .onSuccess { nav.resetTo(if (role == "owner") Routes.O_MAIN else Routes.T_JOIN) }
                    .onFailure { error = it.friendly() }
                loading = false
            }
        }, enabled = role.isNotEmpty(), loading = loading)
    }
}

@Composable
private fun RoleCard(icon: ImageVector, title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radius.lg)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) SunColors.bgAccentSoft else SunColors.bgSurface)
            .border(if (selected) 2.dp else 1.dp, if (selected) SunColors.borderFocus else SunColors.borderDefault, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IconBadge(icon, size = 56.dp, background = if (selected) SunColors.bgAccent else SunColors.bgSubtle)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = SunTheme.type.heading)
            Text(desc, style = SunTheme.type.bodyMedium, color = SunColors.textSecondary)
        }
        SunRadio(selected)
    }
}
