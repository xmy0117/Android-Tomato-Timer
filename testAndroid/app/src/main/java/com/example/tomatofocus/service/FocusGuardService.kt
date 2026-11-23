package com.example.tomatofocus.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.tomatofocus.App
import com.example.tomatofocus.MainActivity
import com.example.tomatofocus.data.Guard
import com.example.tomatofocus.data.Store

/**
 * 专注守护：监听前台应用切换，若应用不在白名单则立即用遮罩盖住，
 * 并尝试把番茄专注拉回前台。只在番茄专注计时进行中生效。
 */
class FocusGuardService : AccessibilityService() {

    private val main = Handler(Looper.getMainLooper())
    private var overlay: View? = null
    private var overlayLabel: String? = null
    private var lastLogPkg: String? = null
    private var lastLogAt = 0L
    private var lastKickAt = 0L
    private var lastKickPkg: String? = null
    private var lastTickLogAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo?.apply {
            // 同时监听窗口变化事件，能比窗口状态事件更早拿到前台包名
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            // 事件合并延迟从 80ms 降到 30ms，拦截更跟手
            notificationTimeout = 30
            flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }
        Log.i(TAG, "service connected")
        main.removeCallbacks(watchdog)
        main.post(watchdog)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        if (!Guard.isFocusing()) {
            if (overlay != null) removeOverlay()
            return
        }

        // 快路径：事件本身就带着包名，直接判定并立刻拦截，
        // 不做任何窗口查询（省掉 rootInActiveWindow/windows 的 IPC，响应快一个量级）
        val epkg = event.packageName?.toString()?.takeIf { it.isNotBlank() }
        if (epkg != null && epkg != packageName &&
            runCatching { Guard.shouldBlock(epkg) }.getOrDefault(false)
        ) {
            enforce(epkg)
            return
        }

        // 其余情况（桌面、白名单、小窗并存等）交给统一巡检
        tick()
    }

    /**
     * 常驻看门狗：每 250ms 巡检一次，兜住事件丢失 / 小窗不产生焦点切换的情况。
     */
    private val watchdog = object : Runnable {
        override fun run() {
            runCatching { tick() }
                .onFailure { Log.w(TAG, "tick failed: ${it.javaClass.simpleName}") }
            main.postDelayed(this, 250)
        }
    }

    private fun tick() {
        if (!Guard.isFocusing()) {
            if (overlay != null) removeOverlay()
            return
        }

        // 1) 所有可见应用窗口里只要有被拦应用，立刻处理（分屏/小窗也能抓到）
        val splitBlocked = visibleBlockedApp()
        if (splitBlocked != null) {
            logTick("split=$splitBlocked")
            enforce(splitBlocked)
            return
        }

        // 2) 焦点窗口是被拦应用：即使本应用以小窗形式仍在 resumed，也必须先拦
        val active = activeWindowPackage()
        if (active != null && active != packageName &&
            runCatching { Guard.shouldBlock(active) }.getOrDefault(false)
        ) {
            logTick("active-blocked=$active")
            enforce(active)
            return
        }

        // 3) 本应用可见（含小窗）且没有违规窗口：放行
        if (App.appVisible) {
            if (overlay != null) removeOverlay()
            return
        }

        logTick("active=$active")
        if (active == null || active == packageName) {
            if (overlay != null) removeOverlay()
            return
        }
        if (Guard.isHome(active)) {
            showOverlay(null)
            return
        }
        if (overlay != null) removeOverlay()
    }

    /** 拦截生效：盖专注锁屏 + 把被拦应用顶掉（窗口里出现的都被压下去） */
    private fun enforce(pkg: String) {
        val now = SystemClock.elapsedRealtime()
        val label = appLabelOf(pkg)
        showOverlay(label)
        // 新应用首次出现立刻踢回桌面；同一应用反复刷新时限流，避免狂闪
        if (pkg != lastKickPkg || now - lastKickAt >= 600) {
            lastKickPkg = pkg
            lastKickAt = now
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
        if (pkg != lastLogPkg || now - lastLogAt > 3000) {
            lastLogPkg = pkg
            lastLogAt = now
            Log.i(TAG, "block $pkg")
            runCatching { Store.addBlockEvent(pkg, label) }
        }
    }

    private fun logTick(msg: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickLogAt < 1500) return
        lastTickLogAt = now
        Log.d(TAG, "tick $msg appVisible=${App.appVisible} windows=${appWindowCount()}")
    }

    /** 当前可见的应用窗口里是否有被拦应用（覆盖分屏、小窗这类非焦点窗口） */
    private fun visibleBlockedApp(): String? = runCatching {
        windows.asSequence()
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .mapNotNull { w ->
                val root = runCatching { w.root }.getOrNull() ?: return@mapNotNull null
                if (!root.isVisibleToUser) return@mapNotNull null
                root.packageName?.toString()
            }
            .distinct()
            .firstOrNull { it != packageName && Guard.shouldBlock(it) }
    }.getOrNull()

    private fun appWindowCount(): Int = runCatching {
        windows.count { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
    }.getOrDefault(0)

    /** 当前获得焦点的窗口包名 */
    private fun activeWindowPackage(): String? {
        runCatching { rootInActiveWindow?.packageName?.toString() }
            .getOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        return runCatching {
            windows.firstOrNull { it.isActive }?.root?.packageName?.toString()
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    /** 把番茄专注拉到前台并定位到番茄页；失败仅记录日志 */
    private fun launchApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_TAB, MainActivity.TAB_TIMER)
        }
        runCatching { startActivity(intent) }
            .onFailure { Log.w(TAG, "background launch denied: ${it.javaClass.simpleName}") }
    }

    /**
     * 专注锁屏：把手机锁住，只放行白名单应用。
     * 用 TYPE_ACCESSIBILITY_OVERLAY 实现，不依赖 Activity，能瞬间盖住当前界面。
     * label 为空表示当前在桌面；否则是被拦截的应用名。
     */
    private fun showOverlay(label: String?): Boolean {
        if (overlay != null) {
            if (overlayLabel == label) return true
            removeOverlay()
        }
        return runCatching {
            val density = resources.displayMetrics.density
            fun dp(v: Int) = (v * density).toInt()

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#FDFCFA"))
                setPadding(dp(24), dp(24), dp(24), dp(24))
                isClickable = true
            }

            root.addView(TextView(this).apply {
                text = "🍅"
                textSize = 42f
                gravity = Gravity.CENTER
            })
            root.addView(TextView(this).apply {
                text = "专注中 · 已锁定"
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#2B211C"))
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, 0)
            })
            root.addView(TextView(this).apply {
                text = if (label != null) "「$label」不在白名单" else "只有白名单应用可以使用"
                textSize = 13f
                setTextColor(Color.parseColor("#6B5B50"))
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, dp(16))
            })

            buildWhitelistGrid(::dp)?.let { root.addView(it) }

            root.addView(Button(this).apply {
                text = "回到番茄专注"
                textSize = 16f
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#C23B22"))
                    cornerRadius = dp(14).toFloat()
                }
                setPadding(dp(28), dp(12), dp(28), dp(12))
                setOnClickListener { launchApp() }
            })
            root.addView(TextView(this).apply {
                text = "白名单以外的应用已全部锁定"
                textSize = 11f
                setTextColor(Color.parseColor("#A09187"))
                gravity = Gravity.CENTER
                setPadding(0, dp(16), 0, 0)
            })

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            getSystemService(WindowManager::class.java).addView(root, params)
            overlay = root
            overlayLabel = label
            true
        }.getOrDefault(false)
    }

    /** 锁屏里的白名单应用入口：点图标直接启动该应用 */
    private fun buildWhitelistGrid(dp: (Int) -> Int): View? {
        val pkgs = runCatching { Store.whitelist.toList() }.getOrDefault(emptyList())
        if (pkgs.isEmpty()) return null

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        pkgs.chunked(4).forEach { rowPkgs ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowPkgs.forEach { pkg ->
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isClickable = true
                    setPadding(dp(8), dp(6), dp(8), dp(6))
                    setOnClickListener { launchPackage(pkg) }
                }
                runCatching {
                    item.addView(ImageView(this).apply {
                        setImageDrawable(packageManager.getApplicationIcon(pkg))
                        layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
                    })
                }
                item.addView(TextView(this).apply {
                    text = appLabelOf(pkg)
                    textSize = 10f
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor("#4A3F37"))
                    setPadding(0, dp(4), 0, 0)
                    layoutParams = LinearLayout.LayoutParams(dp(62), LinearLayout.LayoutParams.WRAP_CONTENT)
                })
                row.addView(item)
            }
            grid.addView(row)
        }
        return grid
    }

    private fun launchPackage(pkg: String) {
        runCatching {
            packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }?.let { startActivity(it) }
        }.onFailure { Log.w(TAG, "launch $pkg failed: ${it.javaClass.simpleName}") }
    }

    private fun removeOverlay() {
        val view = overlay ?: return
        overlay = null
        overlayLabel = null
        runCatching { getSystemService(WindowManager::class.java).removeView(view) }
    }

    private fun appLabelOf(pkg: String): String = runCatching {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)

    override fun onInterrupt() {
        main.removeCallbacks(watchdog)
        removeOverlay()
    }

    override fun onDestroy() {
        Log.i(TAG, "service destroyed")
        main.removeCallbacks(watchdog)
        removeOverlay()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "FocusGuard"
    }
}
