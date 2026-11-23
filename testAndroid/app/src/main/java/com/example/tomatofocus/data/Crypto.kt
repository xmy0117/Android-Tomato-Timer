package com.example.tomatofocus.data

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * 密码安全工具：盐值生成 + SHA-256 哈希。
 * 每个用户使用独立的随机 salt，即使密码相同，存储的哈希也不同，
 * 防止彩虹表攻击。
 */
object Crypto {

    private const val SALT_BYTES = 16

    /** 生成 16 字节随机盐，以十六进制字符串返回 */
    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    /**
     * 计算 SHA-256(salt + password) 哈希。
     * salt 在前可以防止长度扩展攻击（虽然 SHA-256 本身不严重）。
     */
    fun hashPassword(password: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt.toByteArray(Charsets.UTF_8))
        val digest = md.digest(password.toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    /** 校验密码是否匹配 */
    fun verify(password: String, salt: String, expectedHash: String): Boolean =
        hashPassword(password, salt) == expectedHash

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }
}
