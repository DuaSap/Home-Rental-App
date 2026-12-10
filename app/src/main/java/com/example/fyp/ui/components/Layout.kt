package com.example.fyp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.Size
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme

// ---------------------------------------------------------------- Top bar

/** Figma "Top bar": "‹ Quay lại" text button, then a Title/Large heading. */
@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier, overline: String? = null) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = Size.pagePadding).padding(top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onBack != null) BackButton(onBack)
        if (overline != null) Overline(overline)
        Text(title, style = SunTheme.type.titleLarge)
    }
}

@Composable
fun BackButton(onBack: () -> Unit, color: Color = SunColors.textPrimary) {
    Row(
        Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onBack)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(SunIcons.ChevronLeft, null, tint = color)
        Text("Quay lại", style = SunTheme.type.bodyLargeStrong, color = color)
    }
}

// ---------------------------------------------------------------- Screen scaffolds

/**
 * Standard scrolling page: canvas background, status-bar inset, optional top bar,
 * 20dp side padding, and room at the bottom for the floating nav when [hasBottomNav].
 */
@Composable
fun SunScreen(
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    overline: String? = null,
    background: Color = SunColors.bgCanvas,
    hasBottomNav: Boolean = false,
    spacing: Dp = 16.dp,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(background)) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .then(if (bottomBar == null) Modifier.imePadding() else Modifier)
            ) {
                header?.invoke(this)
                if (title != null) TopBar(title, onBack, overline = overline, modifier = Modifier.padding(top = 16.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Size.pagePadding)
                        .padding(top = if (title != null) 8.dp else 0.dp, bottom = if (hasBottomNav) 124.dp else 32.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                    content = content
                )
                if (bottomBar == null && !hasBottomNav) Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
            if (bottomBar != null) {
                Box(Modifier.fillMaxWidth().imePadding()) { bottomBar() }
            }
        }
        overlay?.invoke(this)
    }
}

/** Page heading without a back button (tab roots): optional overline then Title/Large. */
@Composable
fun PageTitle(title: String, overline: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (overline != null) Overline(overline)
            Text(title, style = SunTheme.type.titleLarge)
        }
        trailing?.invoke()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = SunTheme.type.heading, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- Bottom navigation

data class NavTab(val label: String, val icon: ImageVector)

/** Figma "Bottom nav": floating white pill (radius 32), active item has an ink indicator. */
@Composable
fun BottomNav(tabs: List<NavTab>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, badges: Set<Int> = emptySet()) {
    val shape = RoundedCornerShape(Radius.xl)
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 26.dp, vertical = 16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .floatShadow(shape)
                .clip(shape)
                .background(SunColors.bgSurface)
                .border(1.dp, SunColors.borderDefault, shape)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tabs.forEachIndexed { i, tab ->
                val active = i == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Tab, onClick = { onSelect(i) })
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        Modifier
                            .width(56.dp).height(32.dp)
                            .clip(CircleShape)
                            .background(if (active) SunColors.actionPrimary else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(tab.icon, tab.label, tint = if (active) SunColors.textOnInverse else SunColors.textSecondary)
                        if (i in badges) Box(
                            Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 12.dp).size(8.dp).clip(CircleShape).background(SunColors.bgDanger)
                        )
                    }
                    Text(
                        tab.label,
                        style = if (active) SunTheme.type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) else SunTheme.type.caption,
                        color = if (active) SunColors.textPrimary else SunColors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Segmented control

@Composable
fun Segmented(items: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(SunColors.bgSubtle)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(if (active) SunColors.actionPrimary else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = SunTheme.type.label, color = if (active) SunColors.textOnInverse else SunColors.textSecondary, maxLines = 1)
            }
        }
    }
}

/** Selectable pill used for filters and quick-pick templates. */
@Composable
fun FilterChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(if (selected) SunColors.actionPrimary else SunColors.bgSurface)
            .then(if (selected) Modifier else Modifier.border(1.dp, SunColors.borderStrong, CircleShape))
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 44.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, style = SunTheme.type.label, color = if (selected) SunColors.textOnInverse else SunColors.textPrimary, maxLines = 1) }
}

// ---------------------------------------------------------------- Step progress

/** "BƯỚC 1/2 · Thông tin cá nhân" + two yellow bars. */
@Composable
fun StepProgress(step: Int, total: Int, label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Overline("Bước $step/$total", modifier = Modifier.weight(1f))
            Text(label, style = SunTheme.type.label)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (i < step) SunColors.bgAccent else SunColors.bgSunken))
            }
        }
    }
}

// ---------------------------------------------------------------- Month switcher

@Composable
fun MonthSwitcher(label: String, onPrev: () -> Unit, onNext: () -> Unit, nextEnabled: Boolean = true) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SunIconButton(SunIcons.ChevronLeft, "Tháng trước", onPrev)
        Text(label, style = SunTheme.type.heading, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        SunIconButton(
            SunIcons.ChevronRight, "Tháng sau", { if (nextEnabled) onNext() },
            tint = if (nextEnabled) SunColors.textPrimary else SunColors.textDisabled
        )
    }
}

// ---------------------------------------------------------------- State blocks

/** Empty / success / error illustration block (96dp badge, title, text). */
@Composable
fun StateBlock(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    badgeBg: Color = SunColors.bgSuccessSoft,
    badgeTint: Color = SunColors.textSuccess,
    centered: Boolean = true,
    boxed: Boolean = true,
) {
    val body: @Composable ColumnScope.() -> Unit = {
        IconBadge(icon, size = 96.dp, background = badgeBg, tint = badgeTint)
        Text(title, style = SunTheme.type.titleMedium, textAlign = if (centered) TextAlign.Center else TextAlign.Start)
        Text(text, style = SunTheme.type.bodyLarge, color = SunColors.textSecondary, textAlign = if (centered) TextAlign.Center else TextAlign.Start)
    }
    if (boxed) {
        SunCard(modifier, padding = 32.dp, spacing = 14.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(14.dp), content = body)
        }
    } else {
        Column(modifier.fillMaxWidth(), horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(14.dp), content = body)
    }
}

/** Grey placeholder block used while loading (T24). */
@Composable
fun Skeleton(modifier: Modifier = Modifier, height: Dp = 20.dp, radius: Dp = 12.dp) {
    Box(modifier.height(height).clip(RoundedCornerShape(radius)).background(SunColors.bgSunken))
}

/** Offline strip shown at the top of any screen when there is no network. */
@Composable
fun OfflineStrip(visible: Boolean) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Row(
            Modifier.fillMaxWidth().background(SunColors.bgInfoSoft).statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(SunIcons.WifiOff, null, tint = SunColors.textInfo)
            Text("Đang mất mạng · dữ liệu vẫn được lưu", style = SunTheme.type.label, color = SunColors.textInfo)
        }
    }
}

// ---------------------------------------------------------------- Dialog & sheet

/** Centered dialog card on a 55% ink scrim (Figma T22 / O10 / O22b). */
@Composable
fun SunDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().clickable(onClick = onDismiss, indication = null, interactionSource = null), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.xl))
                    .background(SunColors.bgSurface)
                    .clickable(enabled = false) {}
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )
        }
    }
}

/** Bottom sheet card (Figma T17 SOS): handle, centered content. */
@Composable
fun SunSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().clickable(onClick = onDismiss, indication = null, interactionSource = null), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl))
                    .background(SunColors.bgSurface)
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(SunColors.bgSunken))
                content()
            }
        }
    }
}

/** Two buttons side by side (Quay lại / Gửi). */
@Composable
fun ButtonPair(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        left(Modifier.weight(1f))
        right(Modifier.weight(1f))
    }
}

/** Fixed footer above the keyboard (chat input, wizard actions). */
@Composable
fun BottomActionBar(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(SunColors.bgCanvas)
            .navigationBarsPadding()
            .padding(horizontal = Size.pagePadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

val PagePadding = PaddingValues(horizontal = Size.pagePadding)
