package com.example.tomatofocus.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.data.PomodoroEngine
import com.example.tomatofocus.data.Store
import com.example.tomatofocus.data.dayKeyOf
import com.example.tomatofocus.data.hhmm
import com.example.tomatofocus.data.mmdd
import com.example.tomatofocus.data.todayKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** 学习时长统计（可视化） */
@Composable
fun StatsScreen(modifier: Modifier = Modifier) {
    val engineState by PomodoroEngine.state.collectAsState()

    val sessions = remember(engineState.version) { Store.sessions }
    val todaySessions = sessions.filter { dayKeyOf(it.timestamp) == todayKey() }
    val todayMin = todaySessions.sumOf { it.minutes }
    val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
    val weekMin = sessions.filter { it.timestamp >= weekAgo }.sumOf { it.minutes }
    val totalMin = sessions.sumOf { it.minutes }

    val weekData = remember(engineState.version) {
        val cal = Calendar.getInstance()
        (6 downTo 0).map { i ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val key = dayKeyOf(cal.timeInMillis)
            val label = if (i == 0) "今天"
            else SimpleDateFormat("E", Locale.CHINA).format(cal.time).replace("周", "")
            label to sessions.filter { dayKeyOf(it.timestamp) == key }.sumOf { it.minutes }
        }
    }

    // 专注守护拦截统计
    val blocks = remember(engineState.version) { Store.blockEvents }
    val todayBlocks = blocks.filter { dayKeyOf(it.timestamp) == todayKey() }
    val topBlocked = todayBlocks
        .groupingBy { it.appLabel }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(4)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("学习统计", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("今日专注", "$todayMin", "分钟", Modifier.weight(1f))
            StatCard("近 7 天", "$weekMin", "分钟", Modifier.weight(1f))
            StatCard("累计专注", formatHours(totalMin), "", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("近 7 天专注时长（分钟）", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("🍅 × ${todaySessions.size}", color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(16.dp))
                BarChart(weekData, Modifier.fillMaxWidth().height(210.dp))
            }
        }
        Spacer(Modifier.height(12.dp))

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("专注守护", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "今日拦截 ${todayBlocks.size} 次",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (topBlocked.isEmpty()) {
                    Text(
                        "今天还没有被拦截的记录，保持住 👍",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "最容易分心的应用",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    topBlocked.forEach { (label, count) ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, fontSize = 14.sp, maxLines = 1)
                            Text(
                                "$count 次",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("最近记录", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (sessions.isEmpty()) {
                    Text(
                        "暂无记录，先完成一个番茄吧 🍅",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    sessions
                        .sortedByDescending { it.timestamp }
                        .take(6)
                        .forEach { s ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${mmdd(s.timestamp)} ${hhmm(s.timestamp)}", fontSize = 14.sp)
                                Text(
                                    "${s.minutes} 分钟",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun StatCard(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 8.dp).fillMaxWidth()) {
            Text(
                title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.padding(start = 3.dp))
                    Text(" $unit", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

/** 近 7 天柱状图 */
@Composable
fun BarChart(data: List<Pair<String, Int>>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val barColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = TextStyle(fontSize = 11.sp, color = labelColor)

    Canvas(modifier) {
        if (data.isEmpty()) return@Canvas
        val maxValue = (data.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30)
        val n = data.size
        val slot = size.width / n
        val barWidth = slot * 0.42f
        val bottomPad = 30.dp.toPx()
        val topPad = 30.dp.toPx()
        val chartH = size.height - bottomPad - topPad

        // 基线
        drawLine(
            color = labelColor.copy(alpha = 0.35f),
            start = Offset(0f, size.height - bottomPad),
            end = Offset(size.width, size.height - bottomPad),
            strokeWidth = 1.dp.toPx()
        )

        data.forEachIndexed { i, (label, v) ->
            val h = chartH * v / maxValue
            val left = slot * i + (slot - barWidth) / 2
            val top = size.height - bottomPad - h
            if (v > 0) {
                drawRoundRect(
                    color = if (i == n - 1) barColor else barColor.copy(alpha = 0.40f),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, h.coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(barWidth / 3)
                )
                val vt = textMeasurer.measure(AnnotatedString("$v"), labelStyle)
                drawText(
                    vt,
                    topLeft = Offset(
                        left + barWidth / 2 - vt.size.width / 2f,
                        (top - vt.size.height - 6f).coerceAtLeast(0f)
                    )
                )
            }
            val lt = textMeasurer.measure(AnnotatedString(label), labelStyle)
            drawText(
                lt,
                topLeft = Offset(slot * i + slot / 2 - lt.size.width / 2f, size.height - 22.dp.toPx())
            )
        }
    }
}

private fun formatHours(min: Int): String =
    if (min >= 60) "${min / 60}h${if (min % 60 > 0) "${min % 60}m" else ""}" else "${min}m"
