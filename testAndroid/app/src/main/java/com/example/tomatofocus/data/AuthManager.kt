package com.example.tomatofocus.data

import android.content.Context
import com.example.tomatofocus.App
import org.json.JSONArray
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 用户认证管理器。
 *
 * 安全设计：
 * - 密码使用 SHA-256 + 每用户独立 salt 哈希，不明文存储
 * - 用户列表存储在 users.json（仅包含哈希与盐，不含明文密码）
 * - 登录成功后只在内存中保存当前 User 对象，不缓存密码
 * - 会话通过 SharedPreferences 记录当前用户 ID（不含密码），应用重启后可自动恢复登录
 * - 登出会清除当前会话，但保留用户数据
 */
object AuthManager {

    private val io = Executors.newSingleThreadExecutor()
    private val ctx: Context get() = App.appContext
    private val prefs by lazy { ctx.getSharedPreferences("auth", Context.MODE_PRIVATE) }
    private val lock = Any()
    private val usersLoaded = AtomicBoolean(false)

    private val _users = mutableListOf<User>()
    val users: List<User>
        get() { ensureUsersLoaded(); synchronized(lock) { return _users.toList() } }

    /** 当前登录用户，未登录为 null */
    @Volatile
    private var current: User? = null

    val currentUser: User? get() = current
    val isLoggedIn: Boolean get() = current != null
    val isAdmin: Boolean get() = current?.isAdmin == true

    // ---------- 持久化 ----------

    private fun ensureUsersLoaded() {
        if (!usersLoaded.compareAndSet(false, true)) return
        synchronized(lock) {
            runCatching {
                val arr = JSONArray(File(ctx.filesDir, "users.json").readText())
                for (i in 0 until arr.length()) {
                    _users.add(jsonToUser(arr.getJSONObject(i)))
                }
            }
        }
    }

    private fun saveUsers() {
        val snapshot = synchronized(lock) { _users.toList() }
        io.execute {
            runCatching {
                File(ctx.filesDir, "users.json").writeText(
                    JSONArray().also { arr -> snapshot.forEach { arr.put(it.toJson()) } }.toString()
                )
            }
        }
    }

    // ---------- 注册 / 登录 ----------

    sealed class AuthResult {
        data class Success(val user: User) : AuthResult()
        data class Failure(val message: String) : AuthResult()
    }

    /**
     * 注册新用户。
     * 校验：用户名 3-20 字符，密码至少 6 位，用户名唯一。
     */
    fun register(username: String, password: String): AuthResult {
        val name = username.trim()
        if (name.length < 3) return AuthResult.Failure("用户名至少 3 个字符")
        if (name.length > 20) return AuthResult.Failure("用户名最多 20 个字符")
        if (password.length < 6) return AuthResult.Failure("密码至少 6 位")

        ensureUsersLoaded()
        synchronized(lock) {
            if (_users.any { it.username.equals(name, ignoreCase = true) }) {
                return AuthResult.Failure("用户名已存在")
            }
            val salt = Crypto.generateSalt()
            val user = User(
                userId = UUID.randomUUID().toString(),
                username = name,
                passwordHash = Crypto.hashPassword(password, salt),
                salt = salt,
                createdAt = System.currentTimeMillis(),
                isAdmin = name.equals("admin", ignoreCase = true)
            )
            _users.add(user)
            saveUsers()
            return AuthResult.Success(user)
        }
    }

    /** 登录：用户名 + 密码校验 */
    fun login(username: String, password: String): AuthResult {
        ensureUsersLoaded()
        val name = username.trim()
        val user = synchronized(lock) {
            _users.find { it.username.equals(name, ignoreCase = true) }
        } ?: return AuthResult.Failure("用户名或密码错误")

        if (!Crypto.verify(password, user.salt, user.passwordHash)) {
            return AuthResult.Failure("用户名或密码错误")
        }
        current = user
        prefs.edit().putString("current_user_id", user.userId).apply()
        return AuthResult.Success(user)
    }

    /** 登出，清除当前会话（保留用户账户与数据） */
    fun logout() {
        current = null
        prefs.edit().remove("current_user_id").apply()
        Store.onUserLogout()
    }

    /** 应用启动时根据已保存的会话恢复登录状态 */
    fun restoreSession() {
        if (current != null) return
        val uid = prefs.getString("current_user_id", null) ?: return
        ensureUsersLoaded()
        current = synchronized(lock) { _users.find { it.userId == uid } }
        current?.let { Store.onUserLoggedIn(it.userId) }
    }

    // ---------- 管理员 ----------

    /** 单个用户的统计数据（仅数量，不含具体内容） */
    data class UserStats(
        val sessions: Int,
        val focusMinutes: Int,
        val notes: Int,
        val blocks: Int
    )

    /**
     * 读取指定用户的统计信息，仅供管理员面板使用。
     * 只读取记录数量与专注分钟数，不读取便利签内容等隐私数据。
     */
    fun statsFor(userId: String): UserStats {
        fun read(name: String): JSONArray = runCatching {
            JSONArray(File(ctx.filesDir, "u_${userId}_$name.json").readText())
        }.getOrDefault(JSONArray())
        val sess = read("sessions")
        var minutes = 0
        for (i in 0 until sess.length()) minutes += sess.getJSONObject(i).optInt("min")
        return UserStats(
            sessions = sess.length(),
            focusMinutes = minutes,
            notes = read("notes").length(),
            blocks = read("blocks").length()
        )
    }
}
