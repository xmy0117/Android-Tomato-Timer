package com.example.tomatofocus.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.data.AuthManager
import com.example.tomatofocus.data.Store
import com.example.tomatofocus.data.dayKeyOf
import com.example.tomatofocus.data.todayKey
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 个人中心 */
@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onOpenAdmin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val user = AuthManager.currentUser ?: return
    val registeredAt = remember(user.userId) {
        SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(user.createdAt))
    }
    val todaySessions = remember {
        Store.sessions.filter { dayKeyOf(it.timestamp) == todayKey() }
    }
    val totalMin = remember { Store.sessions.sumOf { it.minutes } }
    val totalBlocks = remember { Store.blockEvents.size }

    val ctx = LocalContext.current
    val bgUri by Store.backgroundState.collectAsState()
    var showBgDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // 使用系统相册选择器（Android 13+ 直接打开照片选择器）
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    copyBackgroundToFiles(ctx, uri)
                }
                if (saved != null) Store.backgroundPath = saved
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("我的", fontSize = 22.sp, fontWeight = FontWeight.Bold)

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (user.isAdmin) "🛠" else "👤", fontSize = 36.sp)
                    Spacer(Modifier.padding(end = 14.dp))
                    Column {
                        Text(user.username, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (user.isAdmin) "管理员 · 注册于 $registeredAt" else "注册于 $registeredAt",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("数据概览", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                StatRow("今日完成番茄", "${todaySessions.size} 个")
                StatRow("累计专注时长", "${totalMin / 60}小时${totalMin % 60}分")
                StatRow("累计被拦截", "$totalBlocks 次")
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🎨", fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("界面背景", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (bgUri.isNullOrBlank()) "默认奶油纸感背景" else "已使用自定义图片",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { showBgDialog = true }) { Text("设置") }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (user.isAdmin) {
            Button(
                onClick = onOpenAdmin,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("🛠 管理面板", fontSize = 15.sp) }
            Spacer(Modifier.height(4.dp))
        }
        Button(
            onClick = {
                AuthManager.logout()
                onLogout()
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        ) { Text("退出登录", fontSize = 15.sp) }
    }

    if (showBgDialog) {
        AlertDialog(
            onDismissRequest = { showBgDialog = false },
            title = { Text("界面背景") },
            text = { Text("从系统相册选择一张图片作为应用背景，所有界面会铺满显示。") },
            confirmButton = {
                TextButton(onClick = {
                    showBgDialog = false
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }) { Text("📷 从相册选图") }
            },
            dismissButton = {
                Row {
                    if (!bgUri.isNullOrBlank()) {
                        TextButton(onClick = {
                            clearBackgroundFiles(ctx)
                            Store.backgroundPath = null
                            showBgDialog = false
                        }) { Text("恢复默认") }
                    }
                    TextButton(onClick = { showBgDialog = false }) { Text("关闭") }
                }
            }
        )
    }
}

/**
 * 把相册选中的图片等比缩小后复制到应用私有目录。
 * 每次用带时间戳的新文件名，保证 uri 变化能触发界面刷新；
 * 相册返回的临时授权 uri 重启后会失效，复制一份才能长期使用。
 */
private const val BG_FILE_PREFIX = "custom_bg_"

private fun copyBackgroundToFiles(ctx: Context, uri: Uri): String? = runCatching {
    val width = ctx.contentResolver.openInputStream(uri)?.use { s ->
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(s, null, o)
        o.outWidth
    } ?: 0
    val sample = (width / 1080).coerceAtLeast(1)
    val bmp = ctx.contentResolver.openInputStream(uri)?.use { s ->
        BitmapFactory.decodeStream(
            s, null, BitmapFactory.Options().apply { inSampleSize = sample }
        )
    } ?: return@runCatching null

    val file = File(ctx.filesDir, "$BG_FILE_PREFIX${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 88, out) }
    bmp.recycle()
    // 写成功后清理旧背景，避免堆积
    ctx.filesDir.listFiles { f -> f.name.startsWith("custom_bg") && f != file }
        ?.forEach { runCatching { it.delete() } }
    Uri.fromFile(file).toString()
}.getOrNull()

/** 删除所有自定义背景缓存文件 */
private fun clearBackgroundFiles(ctx: Context) {
    ctx.filesDir.listFiles { f -> f.name.startsWith("custom_bg") }
        ?.forEach { runCatching { it.delete() } }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
