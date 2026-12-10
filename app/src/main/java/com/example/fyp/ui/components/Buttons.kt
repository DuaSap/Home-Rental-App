package com.example.fyp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunTheme

enum class ButtonVariant { Primary, Secondary, Accent, Danger, Ghost }
enum class ButtonSize { Large, Medium }

private data class ButtonColors(val bg: Color, val pressed: Color, val fg: Color, val border: BorderStroke?)

private fun colorsFor(variant: ButtonVariant) = when (variant) {
    ButtonVariant.Primary -> ButtonColors(SunColors.actionPrimary, SunColors.actionPrimaryPressed, SunColors.textOnInverse, null)
    ButtonVariant.Secondary -> ButtonColors(SunColors.bgSurface, SunColors.bgSubtle, SunColors.textPrimary, BorderStroke(1.5.dp, SunColors.borderStrong))
    ButtonVariant.Accent -> ButtonColors(SunColors.actionAccent, SunColors.actionAccentPressed, SunColors.textOnAccent, null)
    ButtonVariant.Danger -> ButtonColors(SunColors.bgDanger, Color(0xFF8E1E17), SunColors.textOnDanger, null)
    ButtonVariant.Ghost -> ButtonColors(Color.Transparent, SunColors.bgSubtle, SunColors.textPrimary, null)
}

/**
 * Figma "Button": pill, 56dp (Large, 32dp side padding, Body/Large Strong)
 * or 48dp (Medium, 24dp side padding, Label).
 */
@Composable
fun SunButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Large,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val c = colorsFor(variant)
    val active = enabled && !loading
    val bg = when {
        !enabled && variant != ButtonVariant.Ghost -> SunColors.actionDisabled
        pressed -> c.pressed
        else -> c.bg
    }
    val fg = if (!enabled) SunColors.textDisabled else c.fg
    val height = if (size == ButtonSize.Large) 56.dp else 48.dp
    val hPad = if (size == ButtonSize.Large) 32.dp else 24.dp
    val style: TextStyle = if (size == ButtonSize.Large) SunTheme.type.bodyLargeStrong else SunTheme.type.label

    Row(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .defaultMinSize(minHeight = height)
            .clip(CircleShape)
            .background(bg)
            .then(if (c.border != null && enabled) Modifier.border(c.border, CircleShape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = fg),
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = hPad, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        }
        Text(text, style = style, color = fg, textAlign = TextAlign.Center)
    }
}

/** Underlined inline link ("Đăng ký", "Quên mật khẩu?"). Keeps a 48dp touch target. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, style: TextStyle = SunTheme.type.bodyLargeStrong) {
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = style.copy(textDecoration = TextDecoration.Underline), color = SunColors.textPrimary)
    }
}

/** Round 48–56dp icon button (bell, back arrow on dark headers…). */
@Composable
fun SunIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    background: Color = SunColors.bgSurface,
    tint: Color = SunColors.textPrimary,
    bordered: Boolean = true,
    badge: Boolean = false,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .then(if (bordered) Modifier.border(1.dp, SunColors.borderDefault, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint)
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = size * 0.17f, end = size * 0.2f)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(SunColors.bgSurface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(SunColors.bgDanger)
            )
        }
    }
}
