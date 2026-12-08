package com.example.tomatofocus

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.palette.graphics.Palette
import com.example.tomatofocus.data.AuthManager
import com.example.tomatofocus.data.PomodoroEngine
import com.example.tomatofocus.data.Store
import com.example.tomatofocus.service.TimerService
import com.example.tomatofocus.ui.AdminScreen
import com.example.tomatofocus.ui.AlarmScreen
import com.example.tomatofocus.ui.AuthScreen
import com.example.tomatofocus.ui.GuardScreen
import com.example.tomatofocus.ui.NotesScreen
import com.example.tomatofocus.ui.Calm
import com.example.tomatofocus.ui.CalmAppBackdrop
import com.example.tomatofocus.ui.ProfileScreen
import com.example.tomatofocus.ui.StatsScreen
import com.example.tomatofocus.ui.TimerScreen
import com.example.tomatofocus.ui.theme.TomatoTheme
import com.example.tomatofocus.ui.ProfileScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/** 外部（守护服务）请求切换到指定 Tab */
data class TabRequest(val tab: Int, val id: Long)

class MainActivity : ComponentActivity() {

    private val tabRequest = MutableStateFlow<TabRequest?>(null)

    private fun consumeTabIntent(intent: Intent?) {
        val tab = intent?.getIntExtra(EXTRA_TAB, -1) ?: -1
        if (tab in tabs.indices) {
            tabRequest.value = TabRequest(tab, System.currentTimeMillis())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeTabIntent(intent)
        setContent {
            val ctx = LocalContext.current
            val bgUri by Store.backgroundState.collectAsState()

            // 从背景图提取主色 / 次色，让按钮等控件跟随图片配色
            val paletteColors by produceState<Pair<Color, Color>?>(null, bgUri) {
                val current = bgUri
                value = if (current.isNullOrBlank()) null else withContext(Dispatchers.IO) {
                    runCatching {
                        val uri = Uri.parse(current)
                        val openStream: () -> java.io.InputStream? = {
                            if (uri.scheme == "file") {
                                uri.path?.let { p -> runCatching { java.io.File(p).inputStream() }.getOrNull() }
                            } else ctx.contentResolver.openInputStream(uri)
                        }
                        val bitmap = openStream()?.use {
                            BitmapFactory.decodeStream(
                                it, null,
                                BitmapFactory.Options().apply { inSampleSize = 4 }
                            )
                        } ?: return@runCatching null

                        val palette = Palette.from(bitmap).generate()
                        val primary = (palette.vibrantSwatch
                            ?: palette.lightVibrantSwatch
                            ?: palette.mutedSwatch
                            ?: palette.dominantSwatch)?.rgb?.let { Color(it) }
                        val secondary = (palette.mutedSwatch
                            ?: palette.darkMutedSwatch
                            ?: palette.dominantSwatch)?.rgb?.let { Color(it) }
                        if (primary == null) null else primary to (secondary ?: primary)
                    }.getOrNull()
                }
            }

            TomatoTheme(
                darkTheme = false,
                dynamicPrimary = paletteColors?.first,
                dynamicSecondary = paletteColors?.second
            ) {
                AppRoot(tabRequest)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeTabIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        // 本应用在前台时，专注锁屏必须放行
        App.appVisible = true
    }

    override fun onPause() {
        App.appVisible = false
        super.onPause()
    }

    override fun onStop() {
        App.appVisible = false
        super.onStop()
    }

    companion object {
        const val EXTRA_TAB = "open_tab"
        const val TAB_TIMER = 0
    }
}

private val tabs = listOf(
    Icons.Outlined.Timer to "番茄",
    Icons.Outlined.StickyNote2 to "毛毡板",
    Icons.Outlined.Shield to "守护",
    Icons.Outlined.QueryStats to "统计",
    Icons.Outlined.Alarm to "闹钟",
    Icons.Outlined.Person to "我的"
)

@Composable
fun AppRoot(tabRequest: StateFlow<TabRequest?>) {
    // 登录状态：未登录显示认证页，登录后显示主应用
    var loggedIn by remember { mutableStateOf(AuthManager.isLoggedIn) }
    if (!loggedIn) {
        // 登录 / 注册页固定使用品牌番茄色，不跟随自定义背景取色
        TomatoTheme(darkTheme = false, dynamicPrimary = null, dynamicSecondary = null) {
            AuthScreen(onLoggedIn = { loggedIn = true })
        }
        return
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAdmin by remember { mutableStateOf(false) }
    val requested by tabRequest.collectAsState()
    // 守护拦截后回跳到番茄页
    LaunchedEffect(requested?.id) {
        requested?.let {
            showAdmin = false
            tab = it.tab
        }
    }
    val context = LocalContext.current
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // 全局背景：默认纸感或用户选择的相册图片
    val bgUri by Store.backgroundState.collectAsState()

    // 首次启动请求通知权限（Android 13+）
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !Store.notifAsked
        ) {
            Store.notifAsked = true
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // 纸感版：不使用 Haze

    Scaffold(bottomBar = {
        // Zine 版式底栏：平贴纸面 + 顶部极细装订线，选中态番茄红
        Surface(
            color = Calm.CreamBg,
            contentColor = Calm.Ink,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Calm.CardBorder)
                )
                NavigationBar(
                    containerColor = Color.Transparent,
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ) {
                    tabs.forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 12.sp, letterSpacing = 1.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Calm.Tomato,
                                selectedTextColor = Calm.Tomato,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = Calm.Muted,
                                unselectedTextColor = Calm.Muted
                            )
                        )
                    }
                }
            }
        }
    }) { padding ->
        Box(Modifier.padding(padding)) {
            CalmAppBackdrop(imageUri = bgUri)
            if (showAdmin && AuthManager.isAdmin) {
                AdminScreen(onBack = { showAdmin = false })
            } else when (tab) {
                0 -> TimerScreen()
                1 -> NotesScreen()
                2 -> GuardScreen()
                3 -> StatsScreen()
                4 -> AlarmScreen()
                else -> ProfileScreen(
                    onLogout = {
                        // 退出登录必须彻底停止计时与前台服务，否则守护会继续生效
                        PomodoroEngine.stopAndReset()
                        TimerService.stop(context)
                        loggedIn = false
                    },
                    onOpenAdmin = { showAdmin = true }
                )
            }
        }
    }
}
