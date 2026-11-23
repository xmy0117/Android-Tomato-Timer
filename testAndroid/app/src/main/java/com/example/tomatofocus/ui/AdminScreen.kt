package com.example.tomatofocus.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.data.AuthManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 管理面板：仅管理员可见。
 * 展示所有用户的注册信息与数据统计（仅数量，不展示便利签内容等隐私数据）。
 */
@Composable
fun AdminScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val users = remember { AuthManager.users.sortedBy { it.createdAt } }
    val stats = remember { users.associate { it.userId to AuthManager.statsFor(it.userId) } }
    val totalSessions = stats.values.sumOf { it.sessions }
    val totalMinutes = stats.values.sumOf { it.focusMinutes }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "←",
                fontSize = 24.sp,
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(end = 12.dp)
            )
            Text("管理面板", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // 全局汇总
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SummaryItem("用户", "${users.size}")
                SummaryItem("番茄", "$totalSessions")
                SummaryItem("专注分钟", "$totalMinutes")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(users) { u ->
                val s = stats[u.userId] ?: return@items
                val date = remember(u.userId) {
                    SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(u.createdAt))
                }
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (u.isAdmin) "🛠" else "👤", fontSize = 22.sp)
                            Spacer(Modifier.padding(end = 8.dp))
                            Text(u.username, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (u.isAdmin) {
                                Spacer(Modifier.padding(end = 8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        "管理员",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "注册于 $date · ID ${u.userId.take(8)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("🍅 ${s.sessions} 番茄", fontSize = 13.sp)
                            Text("⏱ ${s.focusMinutes} 分钟", fontSize = 13.sp)
                            Text("📝 ${s.notes} 便利签", fontSize = 13.sp)
                            Text("🛡 ${s.blocks} 拦截", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
    }
}
