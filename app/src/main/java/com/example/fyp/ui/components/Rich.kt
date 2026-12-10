package com.example.fyp.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.fyp.common.CloudinaryUploader
import com.example.fyp.data.Bill
import com.example.fyp.data.BillStatus
import com.example.fyp.data.Fmt
import com.example.fyp.data.IssueStatus
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme

// ---------------------------------------------------------------- Money

/** "2.450.000 đ" hero number used on dark bill cards. */
@Composable
fun MoneyHero(amount: Number, color: Color = SunColors.textOnInverse, big: Boolean = true) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(Fmt.money(amount), style = if (big) SunTheme.type.display else SunTheme.type.stat, color = color, maxLines = 1)
        Text("đ", style = SunTheme.type.heading, color = color, modifier = Modifier.padding(bottom = 6.dp))
    }
}

/** Inverse (dark) card used for bill heroes and the room code card. */
@Composable
fun InverseCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) =
    SunCard(modifier, background = SunColors.bgInverse, bordered = false, spacing = 10.dp, padding = 24.dp, onClick = onClick, content = content)

/** Status chip text/tone for a bill. [tenantView] shows unpaid in warm yellow, owner list in neutral. */
fun billChip(b: Bill, tenantView: Boolean = true): Pair<String, ChipTone> = when {
    b.status == BillStatus.PAID -> "Đã trả" to ChipTone.Success
    b.status == BillStatus.CANCELLED -> "Đã huỷ" to ChipTone.Neutral
    b.status == BillStatus.REPORTED -> "Chờ xác nhận" to ChipTone.Warning
    b.isOverdue -> "Quá hạn" to ChipTone.Danger
    else -> "Chưa trả" to (if (tenantView) ChipTone.Warning else ChipTone.Neutral)
}

fun issueChip(status: String): Pair<String, ChipTone> = when (status) {
    IssueStatus.IN_PROGRESS -> "Đang xử lý" to ChipTone.Info
    IssueStatus.DONE -> "Đã xong" to ChipTone.Success
    IssueStatus.REJECTED -> "Không xử lý" to ChipTone.Danger
    else -> "Chờ xem" to ChipTone.Warning
}

/** A bill line: icon badge, title + detail, amount. */
@Composable
fun BillLine(icon: ImageVector, title: String, detail: String, amount: Number) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconBadge(icon, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = SunTheme.type.bodyLargeStrong)
            if (detail.isNotEmpty()) Text(detail, style = SunTheme.type.caption, color = SunColors.textSecondary)
        }
        Text(Fmt.vnd(amount), style = SunTheme.type.bodyLargeStrong)
    }
}

/** Plain "label ........ amount" row inside breakdown cards. */
@Composable
fun AmountRow(label: String, amount: String, strong: Boolean = false, muted: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, modifier = Modifier.weight(1f))
        Text(
            amount,
            style = if (strong) SunTheme.type.bodyLargeStrong else SunTheme.type.bodyLarge,
            color = if (muted) SunColors.textSecondary else SunColors.textPrimary
        )
    }
}

// ---------------------------------------------------------------- Bar chart

data class Bar(val label: String, val value: Double, val valueLabel: String = "", val highlight: Boolean = false)

/** Simple vertical bars (T10 electricity, O28 revenue). Highlighted bar is yellow. */
@Composable
fun BarChart(bars: List<Bar>, modifier: Modifier = Modifier, height: Dp = 140.dp, showValues: Boolean = true) {
    val max = (bars.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        bars.forEach { b ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showValues) Text(b.valueLabel, style = SunTheme.type.caption, color = SunColors.textSecondary, maxLines = 1)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((height * (b.value / max).toFloat()).coerceAtLeast(4.dp))
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                        .background(if (b.highlight) SunColors.bgAccent else SunColors.bgSunken)
                )
                Text(
                    b.label, style = if (b.highlight) SunTheme.type.label else SunTheme.type.caption,
                    color = if (b.highlight) SunColors.textPrimary else SunColors.textSecondary, maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Photos

fun Modifier.dashedBorder(color: Color = SunColors.borderStrong, radius: Dp = Radius.lg) = drawBehind {
    drawRoundRect(
        color = color,
        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))),
        cornerRadius = CornerRadius(radius.toPx())
    )
}

/** Remote (Cloudinary) image with a fallback for old Base64 photos, or a placeholder tile. */
@Composable
fun PhotoBox(
    url: String,
    legacyBase64: String = "",
    label: String = "",
    modifier: Modifier = Modifier,
    radius: Dp = Radius.lg,
    zoomable: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    val legacy = remember(legacyBase64) {
        if (legacyBase64.isEmpty()) null else runCatching {
            val bytes = Base64.decode(legacyBase64.substringAfter("base64,"), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    val has = url.isNotEmpty() || legacy != null
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(SunColors.bgSunken)
            .then(if (has && zoomable) Modifier.clickable(role = Role.Image) { open = true } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        when {
            url.isNotEmpty() -> AsyncImage(
                model = CloudinaryUploader.thumbnail(url, 800), contentDescription = label,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
            legacy != null -> Image(legacy, label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(SunIcons.Camera, null, tint = SunColors.textSecondary)
                if (label.isNotEmpty()) Text(label, style = SunTheme.type.caption, color = SunColors.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
    if (open) ImageViewer(url, legacy, onClose = { open = false })
}

@Composable
private fun ImageViewer(url: String, legacy: androidx.compose.ui.graphics.ImageBitmap?, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(SunColors.bgInverse).clickable(onClick = onClose)) {
            if (url.isNotEmpty()) AsyncImage(url, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            else if (legacy != null) Image(legacy, null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            SunIconButton(
                SunIcons.Close, "Đóng", onClose,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
                background = SunColors.bgInverseRaised, tint = SunColors.textOnInverse, bordered = false
            )
        }
    }
}

// ---------------------------------------------------------------- Step tracker

enum class StepState { Done, Current, Todo }

/** Vertical 3-step tracker (T07 waiting, O01 onboarding). */
@Composable
fun StepTracker(steps: List<Triple<String, String, StepState>>) {
    Column {
        steps.forEachIndexed { i, (title, sub, state) ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val (bg, fg) = when (state) {
                        StepState.Done -> SunColors.bgSuccess to SunColors.textOnDanger
                        StepState.Current -> SunColors.bgAccent to SunColors.textOnAccent
                        StepState.Todo -> SunColors.bgSubtle to SunColors.textSecondary
                    }
                    Box(Modifier.size(28.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                        if (state == StepState.Done) Icon(SunIcons.Check, null, tint = fg, modifier = Modifier.size(16.dp))
                        else Text("${i + 1}", style = SunTheme.type.caption, color = fg)
                    }
                    if (i < steps.lastIndex) Box(
                        Modifier.width(2.dp).height(30.dp)
                            .background(if (state == StepState.Done) SunColors.bgSuccess else SunColors.borderDefault)
                    )
                }
                Column(Modifier.padding(top = 2.dp, bottom = 10.dp)) {
                    Text(title, style = SunTheme.type.bodyLargeStrong, color = if (state == StepState.Todo) SunColors.textSecondary else SunColors.textPrimary)
                    Text(sub, style = SunTheme.type.caption, color = SunColors.textSecondary)
                }
            }
        }
    }
}

/** Check-mark list used in "Bạn có thể" boxes. */
@Composable
fun CheckList(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(SunIcons.Check, null, tint = SunColors.textSuccess, modifier = Modifier.size(20.dp))
                Text(it, style = SunTheme.type.bodyLarge)
            }
        }
    }
}

/** Feed row used by both notification screens. */
@Composable
fun FeedRow(
    icon: ImageVector,
    text: String,
    time: String,
    highlight: Boolean,
    iconBg: Color = SunColors.bgSubtle,
    iconTint: Color = SunColors.textPrimary,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (highlight) SunColors.bgAccentSoft else SunColors.bgSurface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconBadge(icon, size = 44.dp, background = iconBg, tint = iconTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text, style = SunTheme.type.bodyLargeStrong)
            Text(time, style = SunTheme.type.caption, color = SunColors.textSecondary)
            if (action != null && onAction != null) {
                androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
                SunButton(action, onAction, size = ButtonSize.Medium, fullWidth = false)
            }
        }
    }
}
