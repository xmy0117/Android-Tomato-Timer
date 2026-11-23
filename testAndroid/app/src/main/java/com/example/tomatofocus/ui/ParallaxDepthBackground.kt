package com.example.tomatofocus.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.tomatofocus.R
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 认证页开场背景：视差景深 + 双花切换（红=登录 / 青=注册） */
@Composable
fun TomatoGrowthBackground(
    frontIsRed: Boolean,
    onSelectRed: () -> Unit,
    onSelectGreen: () -> Unit
) {
    val ctx = LocalContext.current
    val flowerRedBmp = remember {
        ctx.resources.openRawResource(R.drawable.flower_login).use {
            val bytes = it.readBytes()
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
        }
    }
    val flowerGreenBmp = remember {
        ctx.resources.openRawResource(R.drawable.flower_register).use {
            val bytes = it.readBytes()
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
        }
    }

    val infinite = rememberInfiniteTransition(label = "parallax")
    val far by infinite.animateFloat(initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = 4200
            0f at 0
            1f at 2100
            0f at 4200
        },
        repeatMode = RepeatMode.Restart
    ), label = "far")
    val mid by infinite.animateFloat(initialValue = 0f, targetValue = 1f, animationSpec = infiniteRepeatable(
        animation = keyframes {
            durationMillis = 3800
            0f at 0
            1f at 1900
            0f at 3800
        },
        repeatMode = RepeatMode.Restart
    ), label = "mid")

    Box(Modifier.fillMaxSize()) {
        PaperBackdrop()

        // 远景柔光
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * 0.3f + (far - 0.5f) * 40f
            val cy = size.height * 0.35f + (mid - 0.5f) * 30f
            drawCircle(
                brush = Brush.radialGradient(
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.4f,
                    colorStops = arrayOf(0f to Color(0x66F6C0B0), 1f to Color.Transparent)
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.4f
            )
        }

        // 前景双花
        Box(Modifier.fillMaxSize()) {
            val redScale = if (frontIsRed) 1f else 0.68f
            val greenScale = if (frontIsRed) 0.68f else 1f

            // 后景花
            Box(
                Modifier.align(Alignment.Center)
                    .graphicsLayer {
                        translationX = (if (frontIsRed) 100f else -100f) + (mid - 0.5f) * 100f
                        translationY = 20f + (far - 0.5f) * 60f
                        scaleX = if (frontIsRed) greenScale else redScale
                        scaleY = if (frontIsRed) greenScale else redScale
                        alpha = 0.85f
                    }
            ) {
                Image(
                    bitmap = if (frontIsRed) flowerGreenBmp else flowerRedBmp,
                    contentDescription = null,
                    modifier = Modifier.size(220.dp).clickable { if (frontIsRed) onSelectGreen() else onSelectRed() },
                    contentScale = ContentScale.Fit
                )
            }

            // 前景花
            Box(
                Modifier.align(Alignment.Center)
                    .graphicsLayer {
                        translationX = (if (frontIsRed) -80f else 80f) + (far - 0.5f) * 60f
                        translationY = -10f + (mid - 0.5f) * 40f
                        scaleX = if (frontIsRed) redScale else greenScale
                        scaleY = if (frontIsRed) redScale else greenScale
                    }
            ) {
                Image(
                    bitmap = if (frontIsRed) flowerRedBmp else flowerGreenBmp,
                    contentDescription = null,
                    modifier = Modifier.size(260.dp).clickable { if (frontIsRed) onSelectRed() else onSelectGreen() },
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

/** 预渲染 256x256 颗粒噪点贴图并平铺，只需生成一次，避免每帧画上万个小圆点 */
@Composable
fun rememberGrainBrush(seed: Int = 12345): Brush {
    return remember(seed) {
        val n = 256
        val bmp = android.graphics.Bitmap.createBitmap(
            n, n, android.graphics.Bitmap.Config.ARGB_8888
        )
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint()
        val rnd = Random(seed)
        repeat(1500) {
            val x = rnd.nextFloat() * n
            val y = rnd.nextFloat() * n
            val a = 10 + rnd.nextInt(16)
            paint.color = if (rnd.nextBoolean()) {
                android.graphics.Color.argb(a, 255, 255, 255)
            } else {
                android.graphics.Color.argb(a + 6, 62, 42, 30)
            }
            canvas.drawCircle(x, y, 0.9f, paint)
        }
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

/** 应用背景：有自定义图片时铺图 + 奶油遮罩，否则用默认纸感背景 */
@Composable
fun PaperBackdrop(modifier: Modifier = Modifier, imageUri: String? = null) {
    if (imageUri.isNullOrBlank()) {
        DefaultPaperBackdrop(modifier)
    } else {
        CustomImageBackdrop(modifier, imageUri)
    }
}

/** 自定义相册图片背景 */
@Composable
private fun CustomImageBackdrop(modifier: Modifier = Modifier, imageUri: String) {
    val ctx = LocalContext.current
    // 在 IO 线程解码，避免切换背景时卡住主线程
    val bmp = produceState<ImageBitmap?>(initialValue = null, imageUri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val parsed = android.net.Uri.parse(imageUri)
                // 支持应用私有目录的 file:// 图片与相册的 content:// uri
                val openStream: () -> java.io.InputStream? = {
                    if (parsed.scheme == "file") {
                        parsed.path?.let { path -> runCatching { java.io.File(path).inputStream() }.getOrNull() }
                    } else ctx.contentResolver.openInputStream(parsed)
                }
                // 先读边界算采样率，再单独打开流解码（content:// 流不支持 reset）
                val sample = openStream()?.use { s ->
                    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeStream(s, null, o)
                    (o.outWidth / 1080).coerceAtLeast(1)
                } ?: 1
                openStream()?.use { s ->
                    android.graphics.BitmapFactory.decodeStream(
                        s, null,
                        android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                }?.asImageBitmap()
            }.getOrNull()
        }
    }.value

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(if (bmp != null) Color.Transparent else Color(0xFFFDFCFA))
        ) {
            bmp?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        // 轻遮罩：仅保证文字可读，尽量保留背景图的清透感
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFFFDFCFA).copy(alpha = 0.14f),
                    0.5f to Color(0xFFFDFCFA).copy(alpha = 0.20f),
                    1f to Color(0xFFF1EDE2).copy(alpha = 0.30f)
                )
            )
        }
    }
}

/** 奶油纸感背景 */
@Composable
private fun DefaultPaperBackdrop(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val decoBmp = remember {
        runCatching {
            ctx.resources.openRawResource(R.drawable.tomato_deco).use {
                android.graphics.BitmapFactory.decodeStream(it)?.asImageBitmap()
            }
        }.getOrNull()
    }
    // 颗粒噪点预渲染成 256x256 贴图，平铺绘制；避免每帧画数万个圆点
    val grainBrush = rememberGrainBrush()

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color(0xFFFDFCFA),
                    0.55f to Color(0xFFF7F4EC),
                    1f to Color(0xFFF1EDE2)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.minDimension * 0.75f,
                    colorStops = arrayOf(0f to Color.Transparent, 0.75f to Color.Transparent, 1f to Color(0x143A2E24))
                ),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = size.minDimension * 0.75f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    center = Offset(size.width * 0.25f, size.height * 0.2f),
                    radius = size.minDimension * 0.3f,
                    colorStops = arrayOf(0f to Color(0x55F6C0B0), 1f to Color.Transparent)
                ),
                center = Offset(size.width * 0.25f, size.height * 0.2f),
                radius = size.minDimension * 0.3f
            )
            drawRect(brush = grainBrush)
        }
        // 水印番茄用 Image Composable 叠在右下角，避开 Canvas drawImage 版本差异
        decoBmp?.let { bmp ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    modifier = Modifier
                        .size(110.dp)
                        .graphicsLayer { alpha = 0.10f },
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
