package com.github.kr328.clash.util

import android.content.Context
import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.service.util.importedDir

/**
 * Offline node list: when the core is stopped the proxy groups are unavailable,
 * but the imported subscription profile yaml on disk still carries every node.
 * Lets the node sheet browse/select nodes right after login (selection persists
 * in prefs and is applied on connect).
 */
object ProfileNodes {

    suspend fun readActive(context: Context): List<Proxy> = withProfile {
        val active = queryActive() ?: return@withProfile emptyList()
        val f = context.importedDir.resolve(active.uuid.toString()).resolve("config.yaml")
        if (!f.exists()) return@withProfile emptyList()
        parse(f.readText())
    }

    private val TYPE_MAP = mapOf(
        "vless" to Proxy.Type.Vless,
        "vmess" to Proxy.Type.Vmess,
        "trojan" to Proxy.Type.Trojan,
        "ss" to Proxy.Type.Shadowsocks,
        "ssr" to Proxy.Type.ShadowsocksR,
        "hysteria" to Proxy.Type.Hysteria,
        "hysteria2" to Proxy.Type.Hysteria2,
        "tuic" to Proxy.Type.Tuic,
        "wireguard" to Proxy.Type.WireGuard,
        "snell" to Proxy.Type.Snell,
        "socks5" to Proxy.Type.Socks5,
        "http" to Proxy.Type.Http,
        "direct" to Proxy.Type.Direct,
        "reject" to Proxy.Type.Reject,
    )

    fun parse(yaml: String): List<Proxy> {
        val sec = yaml.substringAfter("proxies:", "").substringBefore("\nproxy-groups:")
        if (sec.isEmpty()) return emptyList()
        val out = mutableListOf<Proxy>()
        // flow style: - { name: X, type: vless, ... }
        Regex("\\{\\s*name:\\s*([^,}]+?)\\s*,\\s*type:\\s*([^,}]+?)\\s*[,}]").findAll(sec).forEach { m ->
            out += proxy(m.groupValues[1].trim().trim('"'), m.groupValues[2].trim())
        }
        if (out.isEmpty()) {
            // block style: - name: X \n type: vless
            Regex("(?m)^  - name:\\s*(.+)$").findAll(sec).forEach { m ->
                val name = m.groupValues[1].trim().trim('"')
                val after = sec.substring(m.range.last + 1)
                val t = Regex("(?m)^    type:\\s*(\\S+)").find(after)?.groupValues?.get(1) ?: "unknown"
                out += proxy(name, t)
            }
        }
        return out
    }

    private fun proxy(name: String, type: String): Proxy {
        val t = TYPE_MAP[type.lowercase()] ?: Proxy.Type.Unknown
        return Proxy(name, name, t.name, t, 0)
    }
}
