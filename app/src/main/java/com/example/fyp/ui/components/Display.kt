package com.example.fyp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme

/** Elevation/Card from Figma: two soft ink shadows. */
fun Modifier.cardShadow(shape: Shape = RoundedCornerShape(Radius.lg)) = this.shadow(
    elevation = 8.dp, shape = shape,
    ambientColor = SunColors.textPrimary.copy(alpha = 0.05f),
    spotColor = SunColors.textPrimary.copy(alpha = 0.10f),
)

/** Elevation/Float (bottom nav, floating bars). */
fun Modifier.floatShadow(shape: Shape) = this.shadow(
    elevation = 16.dp, shape = shape,
    ambientColor = SunColors.textPrimary.copy(alpha = 0.08f),
    spotColor = SunColors.textPrimary.copy(alpha = 0.18f),
)

// ---------------------------------------------------------------- Chip

enum class ChipTone { Neutral, Success, Warning, Danger, Info, Inverse }

private fun chipColors(t: ChipTone): Pair<Color, Color> = when (t) {
    ChipTone.Neutral -> SunColors.bgSubtle to SunColors.textSecondary
    ChipTone.Success -> SunColors.bgSuccessSoft to SunColors.textSuccess
    ChipTone.Warning -> SunColors.bgAccentSoft to SunColors.textAccentStrong
    ChipTone.Danger -> SunColors.bgDangerSoft to SunColors.textDanger
    ChipTone.Info -> SunColors.bgInfoSoft to SunColors.textInfo
    ChipTone.Inverse -> SunColors.bgInverse to SunColors.textOnInverse
}

/** Figma "Status chip": pill, dot + Label text. Status is never colour-only. */
@Composable
fun StatusChip(text: String, tone: ChipTone, modifier: Modifier = Modifier) {
    val (bg, fg) = chipColors(tone)
    Row(
        modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
        Text(text, style = SunTheme.type.label, color = fg, maxLines = 1)
    }
}

// ---------------------------------------------------------------- Room plate

/** Figma "Room plate": yellow house-number plate with ink border, Geist Mono. */
@Composable
fun RoomPlate(room: String, modifier: Modifier = Modifier, small: Boolean = false) {
    val shape = RoundedCornerShape(Radius.sm)
    Box(
        modifier
            .clip(shape)
            .background(SunColors.bgAccent)
            .border(if (small) 1.5.dp else 2.dp, SunColors.borderFocus, shape)
            .padding(horizontal = if (small) 12.dp else 20.dp, vertical = if (small) 4.dp else 8.dp)
    ) {
        Text(
            room.uppercase(),
            style = if (small) SunTheme.type.plateSmall else SunTheme.type.plate,
            color = SunColors.textOnAccent,
            maxLines = 1
        )
    }
}

/** "P.101" style label from a raw room number ("101" -> "P.101"). */
fun plateText(roomNumber: String): String {
    val r = roomNumber.trim()
    return if (r.isEmpty()) "P.—" else if (r.startsWith("P.", ignoreCase = true)) r else "P.$r"
}

// ---------------------------------------------------------------- Notice banner

enum class BannerTone { Accent, Danger, Inverse, Info }

/** Figma "Notice banner": full-width strip, icon + message + chevron. */
@Composable
fun NoticeBanner(
    message: String,
    modifier: Modifier = Modifier,
    tone: BannerTone = BannerTone.Accent,
    icon: ImageVector = SunIcons.Bell,
    shape: Shape = RoundedCornerShape(0.dp),
    onClick: (() -> Unit)? = null,
) {
    val (bg, fg) = when (tone) {
        BannerTone.Accent -> SunColors.bgAccent to SunColors.textOnAccent
        BannerTone.Danger -> SunColors.bgDanger to SunColors.textOnDanger
        BannerTone.Inverse -> SunColors.bgInverse to SunColors.textOnInverse
        BannerTone.Info -> SunColors.bgInfoSoft to SunColors.textInfo
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = fg)
        Text(message, style = SunTheme.type.label, color = fg, modifier = Modifier.weight(1f))
        if (onClick != null) Icon(SunIcons.ChevronRight, null, tint = fg)
    }
}

// ---------------------------------------------------------------- Cards

/** Plain surface card: white, 1dp border, radius 24, padding 20. */
@Composable
fun SunCard(
    modifier: Modifier = Modifier,
    padding: Dp = 20.dp,
    background: Color = SunColors.bgSurface,
    bordered: Boolean = true,
    spacing: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Radius.lg)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .then(if (bordered) Modifier.border(1.dp, SunColors.borderDefault, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/** Soft info box (bg/subtle) – "Mã phòng ở đâu?", tips. */
@Composable
fun InfoBox(modifier: Modifier = Modifier, background: Color = SunColors.bgSubtle, content: @Composable ColumnScope.() -> Unit) =
    SunCard(modifier, background = background, bordered = false, spacing = 8.dp, content = content)

enum class CardTone { Default, Accent, Inverse, Danger }

/** Figma "Action card": icon circle + title/description + chevron. */
@Composable
fun ActionCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.Default,
) {
    val shape = RoundedCornerShape(Radius.lg)
    data class C(val bg: Color, val iconBg: Color, val icon: Color, val title: Color, val desc: Color)
    val c = when (tone) {
        CardTone.Default -> C(SunColors.bgSurface, SunColors.bgSubtle, SunColors.textPrimary, SunColors.textPrimary, SunColors.textSecondary)
        CardTone.Accent -> C(SunColors.bgAccent, SunColors.bgSurface, SunColors.textPrimary, SunColors.textOnAccent, SunColors.textOnAccent)
        CardTone.Inverse -> C(SunColors.bgInverse, SunColors.bgInverseRaised, SunColors.textOnInverse, SunColors.textOnInverse, SunColors.textOnInverseMuted)
        CardTone.Danger -> C(SunColors.bgDangerSoft, SunColors.bgDanger, SunColors.textOnDanger, SunColors.textDanger, SunColors.textPrimary)
    }
    Row(
        modifier
            .fillMaxWidth()
            .then(if (tone == CardTone.Default) Modifier.cardShadow(shape) else Modifier)
            .clip(shape)
            .background(c.bg)
            .then(if (tone == CardTone.Default) Modifier.border(1.dp, SunColors.borderDefault, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IconBadge(icon, background = c.iconBg, tint = c.icon)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = SunTheme.type.heading, color = c.title)
            if (description.isNotEmpty()) Text(description, style = SunTheme.type.bodyMedium, color = c.desc)
        }
        Icon(SunIcons.ChevronRight, null, tint = c.title)
    }
}

/** Round icon holder (48dp default, 96dp for state illustrations). */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    background: Color = SunColors.bgSubtle,
    tint: Color = SunColors.textPrimary,
    size: Dp = 48.dp,
) {
    Box(modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(if (size >= 80.dp) 42.dp else 24.dp))
    }
}

/** Initials avatar used in list rows. */
@Composable
fun InitialsAvatar(text: String, modifier: Modifier = Modifier, background: Color = SunColors.bgAccentSoft, color: Color = SunColors.textAccentStrong, size: Dp = 48.dp) {
    Box(modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Text(text.take(3).uppercase(), style = SunTheme.type.label, color = color, maxLines = 1)
    }
}

fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2)
        else -> "${parts[parts.size - 2].first()}${parts.last().first()}"
    }.uppercase()
}

// ---------------------------------------------------------------- Stat tile

enum class StatTone { Light, Inverse, Accent }

/** Figma "Stat tile": overline, big value + unit, caption. */
@Composable
fun StatTile(
    overline: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String = "",
    caption: String = "",
    tone: StatTone = StatTone.Light,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(Radius.lg)
    val (bg, main, muted) = when (tone) {
        StatTone.Light -> Triple(SunColors.bgSurface, SunColors.textPrimary, SunColors.textSecondary)
        StatTone.Inverse -> Triple(SunColors.bgInverse, SunColors.textOnInverse, SunColors.textOnInverseMuted)
        StatTone.Accent -> Triple(SunColors.bgAccent, SunColors.textOnAccent, SunColors.textOnAccent)
    }
    Column(
        modifier
            .clip(shape)
            .background(bg)
            .then(if (tone == StatTone.Light) Modifier.border(1.dp, SunColors.borderDefault, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Overline(overline, color = muted)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(value, style = SunTheme.type.stat, color = main, maxLines = 1)
            if (unit.isNotEmpty()) Text(unit, style = SunTheme.type.heading, color = main, modifier = Modifier.padding(bottom = 4.dp))
        }
        if (caption.isNotEmpty()) Text(caption, style = SunTheme.type.caption, color = muted)
    }
}

// ---------------------------------------------------------------- List row

/** Figma "List row": avatar + title/subtitle + trailing (chip or amount). */
@Composable
fun ListRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .defaultMinSize(minHeight = 72.dp)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SunTheme.type.bodyLargeStrong, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) Text(subtitle, style = SunTheme.type.caption, color = SunColors.textSecondary)
        }
        trailing()
    }
}

/** Surface group that stacks rows with hairline dividers (radius 24, 1dp border). */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(Radius.lg)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SunColors.bgSurface)
            .border(1.dp, SunColors.borderDefault, shape),
        content = content
    )
}

@Composable
fun RowDivider() = HorizontalDivider(thickness = 1.dp, color = SunColors.borderDefault)

/** Menu row used on profile screens: icon, label, chevron. */
@Composable
fun MenuRow(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    trailingText: String? = null,
    tint: Color = SunColors.textPrimary,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IconBadge(icon, size = 40.dp, tint = tint)
        Text(text, style = SunTheme.type.bodyLargeStrong, color = tint, modifier = Modifier.weight(1f))
        if (trailingText != null) Text(trailingText, style = SunTheme.type.caption, color = SunColors.textSecondary)
        Icon(SunIcons.ChevronRight, null, tint = SunColors.textSecondary)
    }
}

// ---------------------------------------------------------------- Text helpers

@Composable
fun Overline(text: String, modifier: Modifier = Modifier, color: Color = SunColors.textSecondary) =
    Text(text.uppercase(), style = SunTheme.type.overline, color = color, modifier = modifier)

@Composable
fun KeyValue(key: String, value: String, strong: Boolean = false, valueColor: Color = SunColors.textPrimary) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(key, style = SunTheme.type.bodyMedium, color = SunColors.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = if (strong) SunTheme.type.bodyLargeStrong else SunTheme.type.bodyLarge, color = valueColor)
    }
}

/** "—— hoặc ——" divider between primary and Google sign-in. */
@Composable
fun OrDivider(text: String = "hoặc") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        HorizontalDivider(Modifier.weight(1f), color = SunColors.borderDefault)
        Text(text, style = SunTheme.type.caption, color = SunColors.textSecondary)
        HorizontalDivider(Modifier.weight(1f), color = SunColors.borderDefault)
    }
}

/** Sunlit Home mark: yellow rounded square with the house icon + wordmark. */
/** Logo: sun-and-houses mark + "SunlitHome" wordmark (bold "Sunlit", regular "Home"). */
@Composable
fun BrandMark(modifier: Modifier = Modifier, onDark: Boolean = false, large: Boolean = false) {
    val color = if (onDark) SunColors.textOnInverse else SunColors.textPrimary
    val base = if (large) SunTheme.type.titleLarge else SunTheme.type.heading
    val word = androidx.compose.ui.text.buildAnnotatedString {
        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)); append("Sunlit"); pop()
        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal)); append("Home"); pop()
    }
    val mark = @Composable { size: Dp ->
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(com.example.fyp.R.drawable.ic_logo_mark), null,
            Modifier.size(size)
        )
    }
    if (large) Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        mark(128.dp)
        Text(word, style = base, color = color)
    } else Row(
        modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        mark(40.dp)
        Text(word, style = base, color = color)
    }
}

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))
