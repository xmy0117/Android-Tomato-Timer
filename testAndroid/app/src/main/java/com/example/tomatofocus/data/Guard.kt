package com.example.tomatofocus.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import com.example.tomatofocus.App
import com.example.tomatofocus.service.FocusGuardService
import kotlin.runCatching
import com.example.tomatofocus.data.AuthManager

/**
 * 白名单守护规则：
 * 只有「番茄专注计时进行中 + 总开关打开」时才拦截；
 * 白名单内的应用、系统必需应用、桌面、本应用本身始终放行。
 */
object Guard {

    /** 系统必需应用：拦截会导致用户无法操作手机 */
    private val alwaysAllow = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller"
    )

    /** 常见桌面包名，作为无法解析桌面时的兜底 */
    private val fallbackHomes = setOf(
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher3",
        "com.miui.home",
        "com.huawei.android.launcher",
        "com.hihonor.android.launcher",
        "com.oppo.launcher",
        "com.vivo.launcher",
        "com.bbk.launcher2",
        "com.sec.android.app.launcher",
        "com.teslacoilsw.launcher"
    )

    private var homePackages: Set<String>? = null
    private val launchableCache = mutableMapOf<String, Boolean>()

    /** 当前是否处于「专注计时中」，也就是守护生效的时刻 */
    fun isFocusing(): Boolean {
        val s = PomodoroEngine.state.value
        return s.running && s.type == SessionType.FOCUS
    }

    /** 是否桌面（桌面被锁屏替代，但不算违规） */
    fun isHome(pkg: String): Boolean = pkg in desktopPackages()

    fun shouldBlock(pkg: String): Boolean {
        if (pkg.isBlank()) return false
        if (!AuthManager.isLoggedIn) return false
        // 未登录时 Store 可能未初始化，用 runCatching 兜底
        val guardOn = runCatching { Store.guardEnabled }.getOrDefault(true)
        if (!guardOn) return false
        if (!isFocusing()) return false
        if (pkg == App.appContext.packageName) return false
        if (pkg in alwaysAllow) return false
        if (pkg in desktopPackages()) return false
        // 没有桌面图标的包通常是输入法、系统弹窗等组件，拦截会让手机无法输入
        if (!isLaunchable(pkg)) return false
        return !runCatching { Store.isWhitelisted(pkg) }.getOrDefault(false)
    }

    private fun isLaunchable(pkg: String): Boolean = synchronized(launchableCache) {
        launchableCache.getOrPut(pkg) {
            runCatching {
                App.appContext.packageManager.getLaunchIntentForPackage(pkg) != null
            }.getOrDefault(true)
        }
    }

    /** 所有桌面（Launcher）包名 */
    private fun desktopPackages(): Set<String> {
        homePackages?.let { return it }
        val ctx = App.appContext
        val result = mutableSetOf<String>()
        runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val pm = ctx.packageManager
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                .forEach { result.add(it.activityInfo.packageName) }
            pm.resolveActivity(intent, 0)?.activityInfo?.packageName?.let { result.add(it) }
        }
        result.addAll(fallbackHomes)
        homePackages = result
        return result
    }

    /** 无障碍服务是否已在系统设置中被启用 */
    fun isServiceEnabled(context: Context = App.appContext): Boolean {
        val expectedFull = ComponentName(context, FocusGuardService::class.java).flattenToString()
        val expectedShort = ComponentName(context, FocusGuardService::class.java).flattenToShortString()
        val enabled = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        }.getOrNull() ?: return false
        return enabled.split(':').any { it.equals(expectedFull, true) || it.equals(expectedShort, true) }
    }

    /** 打开系统的无障碍设置页面，让用户开启守护服务 */
    fun openAccessibilitySettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    /** 打开系统里的应用权限页（MIUI 的「后台弹出界面」就在这里） */
    fun openAppPermissionSettings(context: Context) {
        val miuiPages = listOf(
            "com.miui.permcenter.permissions.PermissionsEditorActivity",
            "com.miui.permcenter.permissions.AppPermissionsEditorActivity"
        )
        for (cls in miuiPages) {
            val intent = Intent().setClassName("com.miui.securitycenter", cls)
                .putExtra("extra_pkgname", context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
