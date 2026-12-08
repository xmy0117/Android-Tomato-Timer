package com.example.tomatofocus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * Zine 纸感设计令牌：暖象牙纸场 + 墨黑文字 + 唯一高饱和番茄红强调。
 */
object Calm {
    val CreamBg = Color(0xFFF1EBDD)
    val CreamSurface = Color(0xFFF6F1E6)
    val Card = Color(0xFFF7F2E8)
    val CardBorder = Color(0xFFD6CBB7)
    val Ink = Color(0xFF1E1A15)
    val Muted = Color(0xFF6F6557)
    val Tomato = Color(0xFFC23B22)
    val TomatoDeep = Color(0xFF9E2E19)
    val TomatoSoft = Color(0xFFEED8CF)
    val SageSoft = Color(0xFFE1E2D3)
}

/** 衬线优雅大标题样式，呼应参考图 "Let's slow things down." 的编辑感 */
val CalmSerifHeadline: TextStyle
    @Composable get() = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Light,
        letterSpacing = 0.5.sp,
        color = Calm.Ink
    )

/** 衬线副文案，呼应参考图的杂志感短句（按 ai-design 规则不使用斜体） */
val CalmSerifItalic: TextStyle
    @Composable get() = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        color = Calm.Muted
    )

/** 圆角卡片：平贴纸面的纸块，极细装订线描边，无投影、无玻璃 */
@Composable
fun CalmCard(
    modifier: Modifier = Modifier,
    color: Color = Calm.Card,
    borderColor: Color = Calm.CardBorder,
    shadowElevation: Dp = 0.dp,
    cornerRadius: Dp = 3.dp,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = color,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
    ) { content() }
}

/** 纸感弹窗：平贴纸面的纸块 + 1dp 细描边 + 小圆角，无投影，内容区可纵向滚动 */
@Composable
fun CalmDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = "取消",
    confirmEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(3.dp),
            color = Calm.CreamSurface,
            border = BorderStroke(1.dp, Calm.CardBorder),
            shadowElevation = 0.dp
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(title, style = CalmSerifHeadline, fontSize = 20.sp)
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    content = content
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CalmTextButton(
                        text = dismissText,
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f)
                    )
                    CalmPrimaryButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        enabled = confirmEnabled
                    )
                }
            }
        }
    }
}

/** 圆角图标按钮：奶油底 + 细描边，用于顶部操作 */
@Composable
fun CalmIconButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Calm.Muted,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = Calm.CreamSurface,
        contentColor = tint,
        border = BorderStroke(1.dp, Calm.CardBorder),
        shadowElevation = 2.dp,
        modifier = modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp), tint = tint)
        }
    }
}

/** 通用输入框：圆角 + 可选前导图标，聚焦时番茄红描边 + 柔和光晕 */
@Composable
fun CalmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    singleLine: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(8.dp)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 14.sp) },
        singleLine = singleLine,
        modifier = modifier
            .fillMaxWidth()
            .then(if (focused && !isError) Modifier.shadow(10.dp, shape, clip = false) else Modifier),
        shape = shape,
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = if (focused) Calm.Tomato else Calm.Muted) }
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        isError = isError,
        interactionSource = interaction,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Calm.CreamSurface,
            focusedBorderColor = Calm.Tomato,
            unfocusedBorderColor = Calm.CardBorder,
            errorBorderColor = Color(0xFFB3261E),
            focusedLabelColor = Calm.Tomato,
            unfocusedLabelColor = Calm.Muted,
            errorLabelColor = Color(0xFFB3261E),
            focusedTextColor = Calm.Ink,
            unfocusedTextColor = Calm.Ink,
            cursorColor = Calm.Tomato
        )
    )
}

/** 密码输入框：带显示 / 隐藏切换的眼睛图标 */
@Composable
fun CalmPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(8.dp)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 14.sp) },
        singleLine = true,
        modifier = modifier
            .fillMaxWidth()
            .then(if (focused && !isError) Modifier.shadow(10.dp, shape, clip = false) else Modifier),
        shape = shape,
        leadingIcon = {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = if (focused) Calm.Tomato else Calm.Muted)
        },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "隐藏密码" else "显示密码",
                    tint = Calm.Muted
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        isError = isError,
        interactionSource = interaction,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Calm.CreamSurface,
            focusedBorderColor = Calm.Tomato,
            unfocusedBorderColor = Calm.CardBorder,
            errorBorderColor = Color(0xFFB3261E),
            focusedLabelColor = Calm.Tomato,
            unfocusedLabelColor = Calm.Muted,
            errorLabelColor = Color(0xFFB3261E),
            focusedTextColor = Calm.Ink,
            unfocusedTextColor = Calm.Ink,
            cursorColor = Calm.Tomato
        )
    )
}

/** 主按钮：番茄红药丸 + 柔和投影 */
@Composable
fun CalmPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = Calm.Tomato,
        contentColor = Color.White,
        shadowElevation = if (enabled) 12.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.5.sp
            )
        }
    }
}

/** 次要文字按钮：无底色，番茄红文字，可点击（带水波纹） */
@Composable
fun CalmTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        contentColor = Calm.Tomato,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text,
                fontSize = 14.sp,
                color = Calm.Tomato,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp
            )
        }
    }
}

/** 小药丸标签（用于状态、统计等） */
@Composable
fun CalmPill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = Calm.CreamSurface,
    content: Color = Calm.Ink,
    borderColor: Color = Calm.CardBorder
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = container,
        contentColor = content,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
