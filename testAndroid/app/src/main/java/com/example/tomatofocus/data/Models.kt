package com.example.tomatofocus.data

import org.json.JSONObject

/** 会话类型 */
enum class SessionType(val label: String, val defaultMinutes: Int) {
    FOCUS("专注", 25),
    SHORT_BREAK("短休息", 5),
    LONG_BREAK("长休息", 15)
}

/** 一条已完成的专注记录 */
data class FocusSession(val timestamp: Long, val minutes: Int)

/** 便利签（imageUri 为可选的配图，空串表示无图；imageHeightDp 控制配图显示高度） */
data class Note(
    val id: Long,
    val title: String,
    val content: String,
    val colorIndex: Int,
    val updatedAt: Long,
    val imageUri: String = "",
    val imageHeightDp: Int = 88
)

/** 每日学习闹钟 */
data class AlarmItem(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val label: String,
    val enabled: Boolean
)

/** 一次被白名单拦截的记录 */
data class BlockEvent(
    val timestamp: Long,
    val packageName: String,
    val appLabel: String
)

/**
 * 用户账户信息。
 * 密码绝不明文存储：passwordHash 为 SHA-256(salt + password) 的十六进制串，
 * salt 为每个用户独立的 16 字节随机值。
 */
data class User(
    val userId: String,
    val username: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long,
    val isAdmin: Boolean = false
)

fun FocusSession.toJson(): JSONObject = JSONObject()
    .put("ts", timestamp)
    .put("min", minutes)

fun jsonToSession(o: JSONObject) = FocusSession(o.optLong("ts"), o.optInt("min"))

fun Note.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("title", title)
    .put("content", content)
    .put("color", colorIndex)
    .put("updated", updatedAt)
    .put("img", imageUri)
    .put("imgH", imageHeightDp)

fun jsonToNote(o: JSONObject) = Note(
    o.optLong("id"),
    o.optString("title"),
    o.optString("content"),
    o.optInt("color"),
    o.optLong("updated"),
    o.optString("img"),
    o.optInt("imgH", 88)
)

fun AlarmItem.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("h", hour)
    .put("m", minute)
    .put("label", label)
    .put("on", enabled)

fun jsonToAlarm(o: JSONObject) = AlarmItem(
    o.optLong("id"),
    o.optInt("h"),
    o.optInt("m"),
    o.optString("label"),
    o.optBoolean("on", true)
)

fun BlockEvent.toJson(): JSONObject = JSONObject()
    .put("ts", timestamp)
    .put("pkg", packageName)
    .put("app", appLabel)

fun jsonToBlockEvent(o: JSONObject) = BlockEvent(
    o.optLong("ts"),
    o.optString("pkg"),
    o.optString("app")
)

fun User.toJson(): JSONObject = JSONObject()
    .put("uid", userId)
    .put("name", username)
    .put("hash", passwordHash)
    .put("salt", salt)
    .put("created", createdAt)
    .put("admin", isAdmin)

fun jsonToUser(o: JSONObject) = User(
    o.optString("uid"),
    o.optString("name"),
    o.optString("hash"),
    o.optString("salt"),
    o.optLong("created"),
    o.optBoolean("admin", false)
)
