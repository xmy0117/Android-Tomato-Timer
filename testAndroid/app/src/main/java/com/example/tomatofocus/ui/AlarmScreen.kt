@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.tomatofocus.ui

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.alarm.AlarmScheduler
import com.example.tomatofocus.data.AlarmItem
import com.example.tomatofocus.data.Store
import com.example.tomatofocus.data.mmddhhmm

/** 学习闹钟界面 */
@Composable
fun AlarmScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var alarms by remember { mutableStateOf(Store.alarms) }
    var showAdd by remember { mutableStateOf(false) }

    val am = context.getSystemService(AlarmManager::class.java)
    val canExact = remember {
        if (Build.VERSION.SDK_INT >= 31) am?.canScheduleExactAlarms() ?: false else true
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("学习闹钟", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "每天到点提醒你开始专注，通过通知铃声响起。",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            if (!canExact) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "⚠️ 未授予「闹钟和提醒」权限，闹钟可能延迟",
                            Modifier.weight(1f),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }) { Text("去授权") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (alarms.isEmpty()) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("⏰", fontSize = 40.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("还没有闹钟", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "点击右下角 ➕ 添加每日学习提醒",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                alarms.forEach { a ->
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "%02d:%02d".format(a.hour, a.minute),
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    a.label.ifBlank { "每日提醒" },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (a.enabled) {
                                    Text(
                                        "下次响铃：${mmddhhmm(AlarmScheduler.nextTriggerAt(a.hour, a.minute))}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Switch(
                                checked = a.enabled,
                                onCheckedChange = { on ->
                                    val u = a.copy(enabled = on)
                                    Store.updateAlarm(u)
                                    if (on) AlarmScheduler.schedule(context, u)
                                    else AlarmScheduler.cancel(context, a.id)
                                    alarms = Store.alarms
                                }
                            )
                            TextButton(onClick = {
                                Store.deleteAlarm(a.id)
                                AlarmScheduler.cancel(context, a.id)
                                alarms = Store.alarms
                            }) { Text("🗑", fontSize = 16.sp) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(80.dp))
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Text("➕", fontSize = 22.sp)
        }
    }

    if (showAdd) {
        AddAlarmDialog(
            onDismiss = { showAdd = false },
            onAdd = { item ->
                Store.addAlarm(item)
                AlarmScheduler.schedule(context, item)
                alarms = Store.alarms
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddAlarmDialog(onDismiss: () -> Unit, onAdd: (AlarmItem) -> Unit) {
    val tp = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = true)
    var label by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建学习闹钟") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimePicker(state = tp)
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("备注（如：早晨背单词）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onAdd(
                    AlarmItem(
                        id = System.currentTimeMillis(),
                        hour = tp.hour,
                        minute = tp.minute,
                        label = label.trim(),
                        enabled = true
                    )
                )
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
