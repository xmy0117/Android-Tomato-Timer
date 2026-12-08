package com.example.tomatofocus.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.data.Guard
import com.example.tomatofocus.data.PomodoroEngine
import com.example.tomatofocus.data.SessionType
import com.example.tomatofocus.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 一个可安装应用的展示信息 */
private data class AppEntry(val pkg: String, val label: String, val icon: ImageBitmap?)

/** 专注守护（白名单模式） */
@Composable
fun GuardScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var guardOn by remember { mutableStateOf(Store.guardEnabled) }
    var refreshTick by remember { mutableStateOf(0) }
    val engine by PomodoroEngine.state.collectAsState()

    val serviceOn = remember(refreshTick) { Guard.isServiceEnabled(context) }
    val whiteList = remember(refreshTick) { Store.whitelist }
    val entries by produceState<List<AppEntry>>(emptyList(), whiteList) {
        value = withContext(Dispatchers.IO) { whiteList.mapNotNull { resolveApp(context, it) } }
    }

    if (picking) {
        AppPickerScreen(
            onBack = { picking = false; refreshTick++ }
        )
        return
    }

    val active = guardOn && serviceOn && engine.running && engine.type == SessionType.FOCUS

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column {
                    Text("专注守护", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "专注计时期间手机会被锁住：只有白名单里的应用可以使用，桌面也会被专注锁屏接管。",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                }
            }

            item {
                CalmCard(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (active) MaterialTheme.colorScheme.secondaryContainer else Calm.Card,
                    cornerRadius = 20.dp
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(if (active) "🛡" else "⏸", fontSize = 20.sp)
                            Spacer(Modifier.size(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stateTitle(guardOn, serviceOn, engine.running, engine.type),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    if (!serviceOn) "需要先开启无障碍服务（守护权限）"
                                    else "白名单内 ${whiteList.size} 个应用可正常使用",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "刷新",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { refreshTick++ }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (!serviceOn) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    Guard.openAccessibilitySettings(context)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("去开启守护权限") }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "在系统「无障碍 → 已下载的应用」中找到「番茄专注 · 白名单守护」并打开（升级后可能被自动关闭，需重新打开）",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "专注开始后手机会锁在专注页，白名单应用可在锁屏里直接点开；若跳不回番茄页，请允许本应用「后台弹出界面」",
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = {
                                Guard.openAppPermissionSettings(context)
                            }) { Text("打开系统权限设置", fontSize = 12.sp) }
                        }
                    }
                }
            }

            item {
                CalmCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("专注时启用白名单", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "开始番茄自动生效，休息或停止后自动解除",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = guardOn, onCheckedChange = {
                            guardOn = it
                            Store.guardEnabled = it
                        })
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("白名单应用（${whiteList.size}）", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { picking = true }) { Text("添加应用") }
                }
            }

            if (entries.isEmpty()) {
                item {
                    CalmCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("📱", fontSize = 34.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("白名单还是空的", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                "不添加的话，专注时所有应用都会被拦截",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(entries, key = { it.pkg }) { entry ->
                    CalmCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Row(
                            Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIcon(entry.icon, 36.dp)
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.label, fontSize = 15.sp)
                                Text(
                                    entry.pkg,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = {
                                Store.setWhitelisted(entry.pkg, false)
                                refreshTick++
                            }) { Text("移除") }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { picking = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Text("➕", fontSize = 22.sp)
        }
    }
}

private fun stateTitle(guardOn: Boolean, serviceOn: Boolean, running: Boolean, type: SessionType): String = when {
    !guardOn -> "白名单已关闭"
    !serviceOn -> "守护权限未开启"
    running && type == SessionType.FOCUS -> "守护生效中 · 专注中"
    else -> "待命中（开始番茄后生效）"
}

/** 应用选择页 */
@Composable
private fun AppPickerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(Store.whitelist) }

    val apps by produceState<List<AppEntry>>(emptyList()) {
        value = withContext(Dispatchers.IO) { loadLaunchableApps(context) }
    }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.label.contains(query, true) || it.pkg.contains(query, true)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Text("选择白名单应用", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("搜索应用名称") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(6.dp))

        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("正在读取应用列表…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(filtered, key = { it.pkg }) { app ->
                    val checked = selected.contains(app.pkg)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = !checked
                                Store.setWhitelisted(app.pkg, next)
                                selected = Store.whitelist
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(app.icon, 34.dp)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                app.pkg,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Checkbox(checked = checked, onCheckedChange = {
                            Store.setWhitelisted(app.pkg, it)
                            selected = Store.whitelist
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(bitmap: ImageBitmap?, sizeDp: androidx.compose.ui.unit.Dp) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(sizeDp)
        )
    } else {
        Surface(
            modifier = Modifier.size(sizeDp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) { Text("📱", fontSize = 16.sp) }
        }
    }
}

// ---------- 系统应用信息读取 ----------

private fun iconPx(context: Context): Int =
    (40 * context.resources.displayMetrics.density).toInt().coerceAtLeast(48)

private fun resolveApp(context: Context, pkg: String): AppEntry? = runCatching {
    val pm = context.packageManager
    val info = pm.getApplicationInfo(pkg, 0)
    val label = pm.getApplicationLabel(info).toString()
    AppEntry(pkg, label, pm.getApplicationIcon(info).toBitmapSafe(iconPx(context)))
}.getOrNull()

private fun loadLaunchableApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val px = iconPx(context)
    val own = context.packageName
    return runCatching {
        pm.queryIntentActivities(intent, 0)
            .mapNotNull { ri ->
                runCatching {
                    val pkg = ri.activityInfo.packageName
                    if (pkg == own) null
                    else AppEntry(
                        pkg,
                        ri.loadLabel(pm).toString(),
                        ri.loadIcon(pm).toBitmapSafe(px)
                    )
                }.getOrNull()
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label }
    }.getOrDefault(emptyList())
}

private fun Drawable.toBitmapSafe(sizePx: Int): ImageBitmap? = runCatching {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, sizePx, sizePx)
    draw(canvas)
    bmp.asImageBitmap()
}.getOrNull()
