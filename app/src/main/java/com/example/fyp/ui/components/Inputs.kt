package com.example.fyp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.fyp.ui.theme.Radius
import com.example.fyp.ui.theme.SunColors
import com.example.fyp.ui.theme.SunIcons
import com.example.fyp.ui.theme.SunTheme

/**
 * Figma "Input field": label always visible above, 56dp field (radius 16), helper/error below.
 * States: Default (1dp strong border), Focused (2dp ink), Error (danger-soft fill, 2dp danger), Disabled.
 */
@Composable
fun SunTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    helper: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val isError = error != null
    val borderColor = when {
        !enabled -> SunColors.borderDefault
        isError -> SunColors.borderDanger
        focused -> SunColors.borderFocus
        else -> SunColors.borderStrong
    }
    val borderWidth = if ((focused || isError) && enabled) 2.dp else 1.dp
    val fill = when {
        !enabled -> SunColors.bgSubtle
        isError -> SunColors.bgDangerSoft
        else -> SunColors.bgSurface
    }
    val shape = RoundedCornerShape(Radius.md)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label.isNotEmpty()) {
            Text(label, style = SunTheme.type.label, color = if (enabled) SunColors.textPrimary else SunColors.textDisabled)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = SunTheme.type.bodyLarge.copy(color = if (enabled) SunColors.textPrimary else SunColors.textDisabled),
            cursorBrush = SolidColor(SunColors.textPrimary),
            visualTransformation = visualTransformation ?: if (password) PasswordVisualTransformation('•') else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
            interactionSource = interaction,
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(shape)
                        .background(fill)
                        .border(borderWidth, borderColor, shape)
                        .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 14.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(placeholder, style = SunTheme.type.bodyLarge, color = SunColors.textSecondary)
                        }
                        inner()
                    }
                    trailing?.invoke()
                }
            }
        )
        val bottom = error ?: helper
        if (bottom != null) {
            Text(bottom, style = SunTheme.type.caption, color = if (isError) SunColors.textDanger else SunColors.textSecondary)
        }
    }
}

/** A field that opens a picker instead of the keyboard (date, room, month). */
@Composable
fun SunPickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Chọn",
    icon: ImageVector = SunIcons.ChevronDown,
    helper: String? = null,
) {
    val shape = RoundedCornerShape(Radius.md)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label.isNotEmpty()) Text(label, style = SunTheme.type.label)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(shape)
                .background(SunColors.bgSurface)
                .border(1.dp, SunColors.borderStrong, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                value.ifEmpty { placeholder },
                style = SunTheme.type.bodyLarge,
                color = if (value.isEmpty()) SunColors.textSecondary else SunColors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(icon, contentDescription = null, tint = SunColors.textPrimary)
        }
        if (helper != null) Text(helper, style = SunTheme.type.caption, color = SunColors.textSecondary)
    }
}

/** Number stepper ( − [ 3 ] + ) used for "Số người tối đa". */
@Composable
fun SunStepper(label: String, value: Int, onChange: (Int) -> Unit, min: Int = 1, max: Int = 20, helper: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = SunTheme.type.label)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SunIconButton(SunIcons.Minus, "Giảm", { if (value > min) onChange(value - 1) }, size = 56.dp, bordered = true)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(Radius.md))
                    .background(SunColors.bgSurface)
                    .border(1.dp, SunColors.borderStrong, RoundedCornerShape(Radius.md)),
                contentAlignment = Alignment.Center
            ) { Text("$value", style = SunTheme.type.heading) }
            SunIconButton(SunIcons.Plus, "Tăng", { if (value < max) onChange(value + 1) }, size = 56.dp, bordered = true)
        }
        if (helper != null) Text(helper, style = SunTheme.type.caption, color = SunColors.textSecondary)
    }
}

/** Radio dot (28dp): filled ink with a check when selected. */
@Composable
fun SunRadio(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) SunColors.actionPrimary else SunColors.bgSurface)
            .then(if (selected) Modifier else Modifier.border(2.dp, SunColors.borderStrong, CircleShape)),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Icon(SunIcons.Check, null, tint = SunColors.textOnInverse, modifier = Modifier.size(18.dp))
    }
}

/** Square checkbox with label (multi-select lists). */
@Composable
fun SunCheckRow(text: String, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (checked) SunColors.actionPrimary else SunColors.bgSurface)
                .then(if (checked) Modifier else Modifier.border(2.dp, SunColors.borderStrong, RoundedCornerShape(8.dp))),
            contentAlignment = Alignment.Center
        ) { if (checked) Icon(SunIcons.Check, null, tint = SunColors.textOnInverse, modifier = Modifier.size(18.dp)) }
        Text(text, style = SunTheme.type.bodyLarge, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun Spacer4() = androidx.compose.foundation.layout.Spacer(Modifier.width(4.dp))


/** Shows raw digits as "2.000.000 đ" while the value stays plain digits. */
object MoneyTransformation : VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val digits = text.text
        if (digits.isEmpty()) return androidx.compose.ui.text.input.TransformedText(text, androidx.compose.ui.text.input.OffsetMapping.Identity)
        val sb = StringBuilder()
        val map = IntArray(digits.length + 1)
        digits.forEachIndexed { i, c ->
            val fromEnd = digits.length - i
            if (i > 0 && fromEnd % 3 == 0) sb.append('.')
            map[i] = sb.length
            sb.append(c)
        }
        map[digits.length] = sb.length
        val out = sb.toString() + " đ"
        val mapping = object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int) = map[offset.coerceIn(0, digits.length)]
            override fun transformedToOriginal(offset: Int): Int {
                val o = map.indexOfFirst { it >= offset }
                return if (o < 0) digits.length else o
            }
        }
        return androidx.compose.ui.text.input.TransformedText(androidx.compose.ui.text.AnnotatedString(out), mapping)
    }
}

/** Number-only money input ("Tiền phòng mỗi tháng"). */
@Composable
fun MoneyField(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, helper: String? = null, error: String? = null) =
    SunTextField(
        label, value, { onValueChange(it.filter(Char::isDigit).take(12)) }, modifier,
        helper = helper, error = error, keyboardType = KeyboardType.Number, visualTransformation = MoneyTransformation
    )
