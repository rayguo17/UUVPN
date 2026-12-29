package com.github.kr328.clash.design.util

import android.util.Base64
import java.security.MessageDigest

/**
 * 构建期注入的引导地址解码（XOR+Base64，密钥派生自固定标签）。
 * 混淆≠加密：目的是消除代码/APK 明文域名常量（DPI 静态分析），不是保密通道。
 * 空串＝未注入（keyless clone）→ 调用方走错误提示路径。
 */
object Bootstrap {
    private val key: ByteArray =
        MessageDigest.getInstance("SHA-256").digest("linkvpn-bootstrap-v1".toByteArray()).copyOf(16)

    fun decode(s: String): String {
        if (s.isEmpty()) return ""
        val x = Base64.decode(s, Base64.NO_WRAP)
        return String(ByteArray(x.size) { i -> (x[i].toInt() xor key[i % 16].toInt()).toByte() })
    }
}
