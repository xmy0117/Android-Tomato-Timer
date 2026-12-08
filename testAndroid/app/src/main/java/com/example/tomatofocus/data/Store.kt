package com.example.tomatofocus.data

import android.content.Context
import android.content.SharedPreferences
import com.example.tomatofocus.App
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 轻量本地存储：JSON 文件 + SharedPreferences。
 *
 * 数据隔离：所有用户数据（专注记录、便利签、闹钟、白名单、拦截记录）
 * 均按当前登录用户的 userId 隔离存储，文件名形如 u_<userId>_sessions.json，
 * 不同用户之间互不可见。未登录时不加载任何用户数据。
 */
object Store {

    private val io = Executors.newSingleThreadExecutor()
    private val ctx: Context get() = App.appContext

    /** 全局设置（不属于某一用户） */
    private val globalPrefs by lazy { ctx.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    /** 当前用户专属设置 */
    private var userPrefs: SharedPreferences? = null

    private val lock = Any()
    private var currentUserId: String? = null
    private val loaded = AtomicBoolean(false)
    private val whitelistLoaded = AtomicBoolean(false)

    // ---------- 用户切换 ----------

    /** 用户登录后调用：加载该用户数据 */
    fun onUserLoggedIn(userId: String) {
        synchronized(lock) {
            currentUserId = userId
            userPrefs = ctx.getSharedPreferences("user_$userId", Context.MODE_PRIVATE)
            clearMemory()
            loaded.set(false)
            whitelistLoaded.set(false)
        }
    }

    /** 用户登出：清空内存，不再持有用户数据 */
    fun onUserLogout() {
        synchronized(lock) {
            currentUserId = null
            userPrefs = null
            clearMemory()
            loaded.set(false)
            whitelistLoaded.set(false)
        }
    }

    private fun clearMemory() {
        _sessions.clear()
        _notes.clear()
        _alarms.clear()
        _blockEvents.clear()
        _whitelist.clear()
    }

    private fun requireUser(): String =
        currentUserId ?: throw IllegalStateException("Store: 未登录用户")

    /**
     * 当前用户专属设置。
     * 未登录时回退到全局设置，避免初始化阶段（如 PomodoroEngine）
     * 读取默认时长时崩溃。
     */
    private fun userPrefs(): SharedPreferences =
        userPrefs ?: globalPrefs

    // ---------- 全局设置（与用户无关） ----------

    var notifAsked: Boolean
        get() = globalPrefs.getBoolean("notif_asked", false)
        set(v) = globalPrefs.edit().putBoolean("notif_asked", v).apply()

    // ---------- 应用背景（全局，跨用户共享） ----------

    private val _backgroundState = MutableStateFlow(globalPrefs.getString("bg_uri", null))
    val backgroundState: StateFlow<String?> = _backgroundState

    /** 自定义背景图 uri，null 表示使用默认奶油纸感背景 */
    var backgroundPath: String?
        get() = globalPrefs.getString("bg_uri", null)
        set(v) {
            globalPrefs.edit().apply {
                if (v == null) remove("bg_uri") else putString("bg_uri", v)
            }.apply()
            _backgroundState.value = v
        }

    // ---------- 用户专属设置 ----------

    var focusMin: Int
        get() = userPrefs().getInt("focus_min", 25)
        private set(v) = userPrefs().edit().putInt("focus_min", v).apply()
    var shortMin: Int
        get() = userPrefs().getInt("short_min", 5)
        private set(v) = userPrefs().edit().putInt("short_min", v).apply()
    var longMin: Int
        get() = userPrefs().getInt("long_min", 15)
        private set(v) = userPrefs().edit().putInt("long_min", v).apply()

    fun setDurations(focus: Int, short: Int, long: Int) {
        focusMin = focus; shortMin = short; longMin = long
    }

    var ringOn: Boolean
        get() = userPrefs().getBoolean("ring_on", true)
        set(v) = userPrefs().edit().putBoolean("ring_on", v).apply()

    // ---------- 白名单 ----------
    /** 白名单总开关 */
    var guardEnabled: Boolean
        get() = userPrefs().getBoolean("guard_enabled", true)
        set(v) = userPrefs().edit().putBoolean("guard_enabled", v).apply()

    private val _whitelist = linkedSetOf<String>()

    val whitelist: Set<String>
        get() { ensureWhitelistLoaded(); synchronized(lock) { return _whitelist.toSet() } }

    fun isWhitelisted(pkg: String): Boolean {
        ensureWhitelistLoaded()
        synchronized(lock) { return _whitelist.contains(pkg) }
    }

    fun setWhitelisted(pkg: String, allowed: Boolean) {
        ensureWhitelistLoaded()
        synchronized(lock) {
            if (allowed) _whitelist.add(pkg) else _whitelist.remove(pkg)
            persistWhitelist()
        }
    }

    private fun ensureWhitelistLoaded() {
        if (!whitelistLoaded.compareAndSet(false, true)) return
        synchronized(lock) {
            runCatching {
                _whitelist.addAll(userPrefs().getStringSet("whitelist", emptySet()).orEmpty())
            }
        }
    }

    private fun persistWhitelist() {
        val snapshot = synchronized(lock) { _whitelist.toSet() }
        userPrefs().edit().putStringSet("whitelist", snapshot).apply()
    }

    // ---------- 拦截记录 ----------
    private val _blockEvents = mutableListOf<BlockEvent>()
    val blockEvents: List<BlockEvent>
        get() { ensureLoaded(); synchronized(lock) { return _blockEvents.toList() } }

    fun addBlockEvent(pkg: String, appLabel: String) {
        ensureLoaded()
        val e = BlockEvent(System.currentTimeMillis(), pkg, appLabel)
        synchronized(lock) { _blockEvents.add(e) }
        save("blocks") { JSONArray().also { arr -> _blockEvents.forEach { arr.put(it.toJson()) } } }
    }

    // ---------- 专注记录 ----------
    private val _sessions = mutableListOf<FocusSession>()
    val sessions: List<FocusSession>
        get() { ensureLoaded(); synchronized(lock) { return _sessions.toList() } }

    /** 专注记录版本号：每次新增记录 +1，用于驱动统计界面刷新 */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision

    fun addFocusSession(minutes: Int) {
        ensureLoaded()
        synchronized(lock) { _sessions.add(FocusSession(System.currentTimeMillis(), minutes)) }
        save("sessions") { JSONArray().also { arr -> _sessions.forEach { arr.put(it.toJson()) } } }
        _revision.value = _revision.value + 1
    }

    // ---------- 便利签 ----------
    private val _notes = mutableListOf<Note>()
    val notes: List<Note>
        get() { ensureLoaded(); synchronized(lock) { return _notes.sortedByDescending { it.updatedAt } } }

    fun addNote(
        title: String,
        content: String,
        colorIndex: Int,
        imageUri: String = "",
        imageHeightDp: Int = 88
    ) {
        ensureLoaded()
        val n = Note(
            System.currentTimeMillis(), title, content, colorIndex,
            System.currentTimeMillis(), imageUri, imageHeightDp
        )
        synchronized(lock) { _notes.add(n) }
        saveNotes()
    }

    fun updateNote(note: Note) {
        ensureLoaded()
        synchronized(lock) {
            _notes.removeAll { it.id == note.id }
            _notes.add(note)
        }
        saveNotes()
    }

    fun deleteNote(id: Long) {
        ensureLoaded()
        synchronized(lock) { _notes.removeAll { it.id == id } }
        saveNotes()
    }

    private fun saveNotes() {
        save("notes") { JSONArray().also { arr -> synchronized(lock) { _notes.forEach { arr.put(it.toJson()) } } } }
    }

    // ---------- 闹钟 ----------
    private val _alarms = mutableListOf<AlarmItem>()
    val alarms: List<AlarmItem>
        get() { ensureLoaded(); synchronized(lock) { return _alarms.sortedWith(compareBy({ it.hour }, { it.minute })) } }

    fun addAlarm(item: AlarmItem) {
        ensureLoaded()
        synchronized(lock) { _alarms.add(item) }
        saveAlarms()
    }

    fun updateAlarm(item: AlarmItem) {
        ensureLoaded()
        synchronized(lock) {
            _alarms.removeAll { it.id == item.id }; _alarms.add(item)
        }
        saveAlarms()
    }

    fun deleteAlarm(id: Long) {
        ensureLoaded()
        synchronized(lock) { _alarms.removeAll { it.id == id } }
        saveAlarms()
    }

    fun findAlarm(id: Long): AlarmItem? {
        ensureLoaded()
        synchronized(lock) { return _alarms.find { it.id == id } }
    }

    private fun saveAlarms() {
        save("alarms") { JSONArray().also { arr -> synchronized(lock) { _alarms.forEach { arr.put(it.toJson()) } } } }
    }

    // ---------- 底层 IO ----------

    private fun ensureLoaded() {
        if (!loaded.compareAndSet(false, true)) return
        val uid = requireUser()
        runCatching { loadArray(uid, "sessions").let { for (i in 0 until it.length()) _sessions.add(jsonToSession(it.getJSONObject(i))) } }
        runCatching { loadArray(uid, "notes").let { for (i in 0 until it.length()) _notes.add(jsonToNote(it.getJSONObject(i))) } }
        runCatching { loadArray(uid, "alarms").let { for (i in 0 until it.length()) _alarms.add(jsonToAlarm(it.getJSONObject(i))) } }
        runCatching { loadArray(uid, "blocks").let { for (i in 0 until it.length()) _blockEvents.add(jsonToBlockEvent(it.getJSONObject(i))) } }
    }

    private fun loadArray(uid: String, name: String): JSONArray =
        runCatching { JSONArray(File(ctx.filesDir, "u_${uid}_$name.json").readText()) }.getOrDefault(JSONArray())

    private fun save(name: String, build: () -> JSONArray) {
        val uid = requireUser()
        io.execute {
            runCatching {
                File(ctx.filesDir, "u_${uid}_$name.json").writeText(build().toString())
            }
        }
    }
}
