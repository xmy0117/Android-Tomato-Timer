package com.example.tomatofocus.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tomatofocus.data.Note
import com.example.tomatofocus.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.tomatofocus.data.mmddhhmm

/** 便利签可选的 6 种颜色 */
val NoteColors = listOf(
    Color(0xFFFFF59D),
    Color(0xFFB9F6CA),
    Color(0xFFB3E5FC),
    Color(0xFFF8BBD0),
    Color(0xFFFFE0B2),
    Color(0xFFD1C4E9)
)

/** 大头针的几种颜色 */
private val PinColors = listOf(
    Color(0xFFC23B22),
    Color(0xFFD4A574),
    Color(0xFF8FA57C),
    Color(0xFF6B8E6B),
    Color(0xFFC98A7C)
)

/** 便利签界面：毛毡板墙，便利签像被大头针钉在板上 */
@Composable
fun NotesScreen(modifier: Modifier = Modifier) {
    var notes by remember { mutableStateOf(Store.notes) }
    var editing by remember { mutableStateOf<Note?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    // 毛毡绒面的颗粒噪点：预渲染贴图平铺，避免每帧画数万个小圆点
    val grainBrush = rememberGrainBrush(seed = 7)

    Box(modifier.fillMaxSize()) {
        // 白色毛毡板：奶白绒面 + 顶部实木边框 + 毛绒颗粒
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFFFFFFFF),
                    1f to Color(0xFFF6F5F1)
                )
            )
            drawRect(brush = grainBrush)
            // 顶部实木边框
            drawRect(color = Color(0xFFC9A87C), size = Size(size.width, 14f))
            drawRect(
                color = Color(0xFF9C7A50).copy(alpha = 0.45f),
                topLeft = Offset(0f, 14f),
                size = Size(size.width, 2f)
            )
        }

        Column(Modifier.fillMaxSize()) {
            // 页头
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "我的毛毡板",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2B211C)
                    )
                    Text(
                        if (notes.isEmpty()) "把今天的灵感和任务钉在上面"
                        else "已钉 ${notes.size} 张便利签 · 点一下可编辑",
                        fontSize = 12.sp,
                        color = Color(0xFF6B5B50).copy(alpha = 0.85f)
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (notes.isEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Column(
                            Modifier.fillMaxWidth().padding(top = 60.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier
                                    .graphicsLayer { rotationZ = -2f }
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFFF59D))
                                    .padding(horizontal = 24.dp, vertical = 20.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🧵", fontSize = 30.sp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("毛毡板空空的", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF33302E))
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "点右下角 ➕ 钉一张便利签吧",
                                        fontSize = 12.sp,
                                        color = Color(0xFF4A4543),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
                items(notes, key = { it.id }) { note ->
                    PinnedNoteCard(note = note, onClick = { editing = note; showEditor = true })
                }
            }
        }

        FloatingActionButton(
            onClick = { editing = null; showEditor = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = Color(0xFFC23B22),
            contentColor = Color.White
        ) {
            Icon(Icons.Filled.Add, contentDescription = "新建便利签")
        }
    }

    if (showEditor) {
        NoteEditor(
            note = editing,
            onDismiss = { showEditor = false },
            onSave = { n ->
                if (editing == null) Store.addNote(
                    n.title, n.content, n.colorIndex, n.imageUri, n.imageHeightDp
                )
                else Store.updateNote(n)
                notes = Store.notes
                showEditor = false
            },
            onDelete = editing?.let { n ->
                {
                    Store.deleteNote(n.id)
                    notes = Store.notes
                    showEditor = false
                }
            }
        )
    }
}

/** 毛毡板上的一张便利签（轻微倾斜 + 顶部大头针） */
@Composable
private fun PinnedNoteCard(note: Note, onClick: () -> Unit) {
    val bg = NoteColors[note.colorIndex % NoteColors.size]
    // 用 id 派生固定角度，避免每次重组抖动：约 -4.2° ~ 4.2°
    val rotation = remember(note.id) { ((note.id % 7) - 3) * 1.4f }
    val pinColor = PinColors[(note.id % PinColors.size).toInt()]

    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .graphicsLayer {
                rotationZ = rotation
                shadowElevation = 6f
                shape = RoundedCornerShape(4.dp)
                clip = false
            }
            .clickable(onClick = onClick)
    ) {
        // 大头针：圆头 + 金属针身投影
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-6).dp)
                .size(13.dp)
                .clip(CircleShape)
                .background(pinColor)
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = 4.dp, x = 2.dp)
                .size(3.dp, 12.dp)
                .background(Color(0xFF3A2E24).copy(alpha = 0.45f))
        )

        Card(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = bg),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(Modifier.padding(12.dp)) {
                // 便利签配图
                rememberNoteImage(note.imageUri, 512)?.let { img ->
                    Image(
                        bitmap = img,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(note.imageHeightDp.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (note.title.isNotBlank()) {
                    Text(
                        note.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF33302E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    note.content.ifBlank { "（空白便签）" },
                    fontSize = 13.sp,
                    color = Color(0xFF4A4543),
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    mmddhhmm(note.updatedAt),
                    fontSize = 10.sp,
                    color = Color(0xFF33302E).copy(alpha = 0.45f)
                )
            }
        }
    }
}

/** 便利签配图解码缓存，避免滚动时反复解码拖慢界面 */
private val noteImageCache = LruCache<String, ImageBitmap>(8)

private fun noteImageKey(uri: String, maxPx: Int) = "$uri@$maxPx"

@Composable
private fun rememberNoteImage(uri: String, maxPx: Int): ImageBitmap? {
    val ctx = LocalContext.current
    val state = produceState<ImageBitmap?>(
        initialValue = noteImageCache.get(noteImageKey(uri, maxPx)),
        uri, maxPx
    ) {
        if (uri.isBlank()) {
            value = null
            return@produceState
        }
        val key = noteImageKey(uri, maxPx)
        noteImageCache.get(key)?.let {
            value = it
            return@produceState
        }
        // 解码放到 IO 线程，避免阻塞滚动
        value = withContext(Dispatchers.IO) {
            runCatching {
                val u = android.net.Uri.parse(uri)
                val openStream: () -> java.io.InputStream? = {
                    if (u.scheme == "file") {
                        u.path?.let { p -> runCatching { java.io.File(p).inputStream() }.getOrNull() }
                    } else ctx.contentResolver.openInputStream(u)
                }
                val width = openStream()?.use { s ->
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(s, null, o)
                    o.outWidth
                } ?: 0
                val sample = (width / maxPx).coerceAtLeast(1)
                openStream()?.use { s ->
                    BitmapFactory.decodeStream(
                        s, null,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }?.asImageBitmap()
            }.getOrNull()?.also { noteImageCache.put(key, it) }
        }
    }
    return state.value
}

/** 新建 / 编辑便利签对话框 */
@Composable
private fun NoteEditor(
    note: Note?,
    onDismiss: () -> Unit,
    onSave: (Note) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var content by remember { mutableStateOf(note?.content ?: "") }
    var colorIdx by remember { mutableStateOf(note?.colorIndex ?: 0) }
    var imageUri by remember { mutableStateOf(note?.imageUri ?: "") }
    var imageHeight by remember { mutableStateOf((note?.imageHeightDp ?: 88).toFloat()) }
    val ctx = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            imageUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (note == null) "钉一张新便利签" else "编辑便利签") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("标题") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("内容") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                Text("颜色", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row {
                    NoteColors.forEachIndexed { i, c ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (i == colorIdx) 3.dp else 1.dp,
                                    color = if (i == colorIdx) MaterialTheme.colorScheme.primary
                                    else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { colorIdx = i }
                        )
                        if (i != NoteColors.lastIndex) Spacer(Modifier.size(8.dp))
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("配图", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                val preview = rememberNoteImage(imageUri, 256)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    TextButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) {
                        Text(if (preview == null) "＋ 添加图片" else "更换图片")
                    }
                    if (preview != null) {
                        TextButton(onClick = { imageUri = "" }) { Text("移除") }
                    }
                }
                if (preview != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "图片大小",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = imageHeight,
                            onValueChange = { imageHeight = it },
                            valueRange = 48f..220f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )
                        Text("${imageHeight.toInt()}", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    Note(
                        id = note?.id ?: System.currentTimeMillis(),
                        title = title.trim(),
                        content = content.trim(),
                        colorIndex = colorIdx,
                        updatedAt = System.currentTimeMillis(),
                        imageUri = imageUri,
                        imageHeightDp = imageHeight.toInt()
                    )
                )
            }) { Text("保存") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("删除", color = MaterialTheme.colorScheme.primary)
                    }
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}
