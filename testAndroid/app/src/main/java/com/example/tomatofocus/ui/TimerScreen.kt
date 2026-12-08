package com.example.tomatofocus.ui

import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.tomatofocus.data.Guard
import com.example.tomatofocus.data.PomodoroEngine
import com.example.tomatofocus.data.SessionType
import com.example.tomatofocus.data.Store
import com.example.tomatofocus.data.todayKey
import com.example.tomatofocus.data.dayKeyOf
import com.example.tomatofocus.service.TimerService
import kotlin.math.roundToInt

/** 番茄计时主界面 */
@Composable
fun TimerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state by PomodoroEngine.state.collectAsState()

    // 计时运行时启动前台服务保持后台运行
    LaunchedEffect(state.running) {
        if (state.running) TimerService.start(context) else TimerService.stop(context)
    }

    var showSettings by remember { mutableStateOf(false) }
    var showGuardTip by remember { mutableStateOf(false) }
    var showClock by rememberSaveable { mutableStateOf(false) }
    val revision by Store.revision.collectAsState()
    val todaySessions = remember(state.version, revision) {
        Store.sessions.filter { dayKeyOf(it.timestamp) == todayKey() }
    }
    val todayMin = todaySessions.sumOf { it.minutes }
    val isFocus = state.type == SessionType.FOCUS
    // 跟随主题（含自定义背景取色）：专注用主色，休息用次色
    val accent = if (isFocus) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    val accentContent = if (isFocus) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary
    // 自定义背景图较花时，给文字加一层柔和白色描边，保证清晰可读
    val legibleText = TextStyle(
        shadow = Shadow(color = Color.White.copy(alpha = 0.75f), blurRadius = 8f)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        // 顶部：衬线问候 + 统计药丸 + 圆角操作图标
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "慢一点，也没关系",
                    style = CalmSerifItalic,
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(4.dp))
                CalmPill(
                    text = "今日 ${todaySessions.size} 个番茄 · $todayMin 分钟",
                    container = Calm.SageSoft,
                    content = Calm.Ink,
                    borderColor = Color.Transparent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalmIconButton(Icons.Outlined.Fullscreen, "全屏时钟") { showClock = true }
                CalmIconButton(Icons.Outlined.Settings, "设置") { showSettings = true }
            }
        }

        // 守护生效提示：只在专注计时且白名单启用时显示
        if (Store.guardEnabled && state.running && state.type == SessionType.FOCUS) {
            Spacer(Modifier.height(12.dp))
            CalmPill(
                text = "白名单守护生效中，其他应用会被拦截",
                container = Calm.TomatoSoft,
                content = Calm.TomatoDeep,
                borderColor = Color.Transparent
            )
        }

        Spacer(Modifier.height(18.dp))

        // 计时舞台：玻璃卡片承托圆环与时间，透出背景柔和色块
        CalmCard(
            modifier = Modifier.fillMaxWidth(),
            color = Calm.Card,
            cornerRadius = 32.dp,
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    TimerRing(
                        progress = state.progress,
                        accent = accent,
                        track = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            state.type.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 3.sp,
                            color = Calm.Muted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            TimerService.fmt(state.remainingSec),
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 3.sp,
                            color = accent,
                            style = legibleText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when {
                                state.running && isFocus -> "保持专注"
                                state.running -> "放松一下"
                                state.remainingSec == state.totalSec -> "点击开始"
                                else -> "已暂停"
                            },
                            style = CalmSerifItalic,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(30.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { PomodoroEngine.reset() },
                modifier = Modifier.size(58.dp),
                shape = RoundedCornerShape(20.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Calm.CreamSurface,
                    contentColor = Calm.Muted
                )
            ) {
                Icon(Icons.Filled.Replay, contentDescription = "重置")
            }
            Spacer(Modifier.size(28.dp))
            FilledIconButton(
                onClick = {
                    if (!state.running && isFocus && Store.guardEnabled &&
                        !Guard.isServiceEnabled(context)
                    ) {
                        showGuardTip = true
                    } else {
                        PomodoroEngine.toggle()
                    }
                },
                modifier = Modifier.size(96.dp),
                shape = RoundedCornerShape(32.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accent,
                    contentColor = accentContent
                )
            ) {
                Icon(
                    if (state.running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.running) "暂停" else "开始",
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(Modifier.size(28.dp))
            FilledTonalIconButton(
                onClick = { PomodoroEngine.skip() },
                modifier = Modifier.size(58.dp),
                shape = RoundedCornerShape(20.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Calm.CreamSurface,
                    contentColor = Calm.Muted
                )
            ) {
                Icon(Icons.Filled.SkipNext, contentDescription = "跳过")
            }
        }

        Spacer(Modifier.height(22.dp))
        Text(
            nextHint(state),
            style = CalmSerifItalic,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "完成 4 个番茄自动进入长休息",
            fontSize = 12.sp,
            color = Calm.Muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
    }

    if (showClock) {
        MinimalClockOverlay(
            remainingSec = state.remainingSec,
            running = state.running,
            type = state.type,
            focusDoneInCycle = state.focusDoneInCycle,
            onExit = { showClock = false }
        )
    }

    if (showSettings) {
        DurationSettingsDialog(onClose = { showSettings = false })
    }

    if (showGuardTip) {
        AlertDialog(
            onDismissRequest = { showGuardTip = false },
            title = { Text("守护权限未开启") },
            text = {
                Text(
                    "系统可能因应用更新或重启关闭了无障碍授权，这段时间打开其他应用不会被拦截。\n" +
                        "建议重新开启「番茄专注 · 白名单守护」。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showGuardTip = false
                    PomodoroEngine.start()
                    Guard.openAccessibilitySettings(context)
                }) { Text("去开启") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showGuardTip = false
                    PomodoroEngine.start()
                }) { Text("仍然开始") }
            }
        )
    }
}

private fun nextHint(state: PomodoroEngine.State): String {
    return if (state.type == SessionType.FOCUS) {
        val done = state.focusDoneInCycle + 1
        if (done % 4 == 0) "完成后休息 ${PomodoroEngine.minutesOf(SessionType.LONG_BREAK)} 分钟（长休息）"
        else "完成后休息 ${PomodoroEngine.minutesOf(SessionType.SHORT_BREAK)} 分钟（短休息）"
    } else {
        "休息后开始新的 ${PomodoroEngine.minutesOf(SessionType.FOCUS)} 分钟专注"
    }
}

/** 圆环倒计时 */
@Composable
fun TimerRing(progress: Float, accent: Color, track: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(280.dp)) {
        val stroke = 12.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = track,
            startAngle = 0f, sweepAngle = 360f, useCenter = false,
            topLeft = topLeft, size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = accent,
            startAngle = -90f,
            sweepAngle = 360f * progress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = topLeft, size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/** 时长设置对话框 */
@Composable
private fun DurationSettingsDialog(onClose: () -> Unit) {
    var focus by remember { mutableFloatStateOf(Store.focusMin.toFloat()) }
    var short by remember { mutableFloatStateOf(Store.shortMin.toFloat()) }
    var long by remember { mutableFloatStateOf(Store.longMin.toFloat()) }
    var ring by remember { mutableStateOf(Store.ringOn) }

    CalmDialog(
        onDismissRequest = onClose,
        title = "时长设置",
        confirmText = "保存",
        onConfirm = {
            Store.setDurations(focus.roundToInt(), short.roundToInt(), long.roundToInt())
            Store.ringOn = ring
            PomodoroEngine.applySettings()
            onClose()
        }
    ) {
        SliderRow("专注", focus, 10f..90f, 5) { focus = it }
        SliderRow("短休息", short, 1f..30f, 1) { short = it }
        SliderRow("长休息", long, 5f..45f, 1) { long = it }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "结束时响铃提醒",
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                color = Calm.Ink
            )
            Switch(
                checked = ring,
                onCheckedChange = { ring = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Calm.CreamSurface,
                    checkedTrackColor = Calm.Tomato,
                    uncheckedThumbColor = Calm.Muted,
                    uncheckedTrackColor = Calm.CardBorder
                )
            )
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Int,
    onChange: (Float) -> Unit
) {
    val steps = (((range.endInclusive - range.start) / step).toInt() - 1).coerceAtLeast(0)
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 15.sp, color = Calm.Ink)
            Text("${value.roundToInt()} 分钟", fontSize = 15.sp, color = Calm.Tomato)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Calm.Tomato,
                activeTrackColor = Calm.Tomato,
                inactiveTrackColor = Calm.CardBorder
            )
        )
    }
}

/**
 * 全屏极简时钟：纯黑底 + 超细白色大字 + 细冒号，
 * 数字上方是沙漏与「第几个番茄」的小标记，轻点任意处返回。
 */
@Composable
private fun MinimalClockOverlay(
    remainingSec: Int,
    running: Boolean,
    type: SessionType,
    focusDoneInCycle: Int,
    onExit: () -> Unit
) {
    Dialog(
        onDismissRequest = onExit,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        // 让弹窗窗口铺满全屏且不压暗背景，状态栏区域也保持纯黑
        LaunchedEffect(Unit) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            val attrs = window.attributes
            attrs.dimAmount = 0f
            window.attributes = attrs
            window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
            // 黑底上把状态栏图标改成浅色
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onExit() }
                .padding(horizontal = 28.dp)
        ) {
            Column(Modifier.align(Alignment.CenterStart)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClockChip(icon = Icons.Outlined.HourglassEmpty, text = null)
                    ClockChip(
                        icon = null,
                        text = if (type == SessionType.FOCUS) "${focusDoneInCycle % 4 + 1}/4" else "休息"
                    )
                }
                Spacer(Modifier.height(20.dp))
                ClockDigits(remainingSec = remainingSec, running = running)
            }
            Text(
                "轻点屏幕返回",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 40.dp),
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                color = Color(0xFF4F4F4F)
            )
        }
    }
}

/** 顶部小标记：圆角深灰底 + 极淡图标/文字 */
@Composable
private fun ClockChip(icon: ImageVector?, text: String?) {
    Row(
        Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF161616))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = Color(0xFF8C8C8C)
            )
        }
        if (icon != null && text != null) Spacer(Modifier.width(4.dp))
        if (text != null) {
            Text(
                text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF8C8C8C)
            )
        }
    }
}

/** 超细大字时间：字号按屏宽自适应，冒号用两枚小方点 */
@Composable
private fun ClockDigits(remainingSec: Int, running: Boolean) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 关闭系统字体缩放影响，保证整行始终能放进屏幕
        val size: TextUnit = (maxWidth.value * 0.30f / density.fontScale)
            .coerceIn(44f, 132f).sp
        val fontPx = with(density) { size.toPx() }
        val gap = with(density) { (fontPx * 0.12f).toDp() }
        val dot = with(density) { (fontPx * 0.05f).toDp() }
        val dotGap = with(density) { (fontPx * 0.14f).toDp() }
        val color = Color(0xFFEDEDED).copy(alpha = if (running) 1f else 0.42f)

        Row(verticalAlignment = Alignment.CenterVertically) {
            ClockNumber("%02d".format(remainingSec / 60), size, color)
            Spacer(Modifier.width(gap))
            Column(verticalArrangement = Arrangement.spacedBy(dotGap)) {
                Box(
                    Modifier
                        .size(dot)
                        .background(color)
                )
                Box(
                    Modifier
                        .size(dot)
                        .background(color)
                )
            }
            Spacer(Modifier.width(gap))
            ClockNumber("%02d".format(remainingSec % 60), size, color)
        }
    }
}

@Composable
private fun ClockNumber(text: String, size: TextUnit, color: Color) {
    Text(
        text = text,
        fontSize = size,
        fontWeight = FontWeight.Thin,
        color = color,
        maxLines = 1
    )
}
