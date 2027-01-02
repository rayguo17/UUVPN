package com.github.kr328.clash.util

import android.content.Context
import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.service.util.importedDir

/**
 * Offline node sheet (spec v5): mirror the ONLINE list exactly — first `type: select`
 * proxy-group's name + its ordered members (nodes AND group entries like AUTO-ENTRY),
 * parsed from the imported profile yaml on disk while the core is stopped.
 * delay = -1 offline (adapter renders "—"); selection persists and applies on connect.
 */
object ProfileNodes {

    data class Sheet(val groupName: String?, val nodes: List<Proxy>)

    suspend fun readActive(context: Context): Sheet? = withProfile {
        val active = queryActive() ?: return@withProfile null
        val f = context.importedDir.resolve(active.uuid.toString()).resolve("config.yaml")
        if (!f.exists()) return@withProfile null
        parseSheet(f.readText())
    }

    private val NODE_TYPES = mapOf(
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
    )

    private val GROUP_TYPES = mapOf(
        "url-test" to Proxy.Type.URLTest,
        "fallback" to Proxy.Type.Fallback,
        "select" to Proxy.Type.Selector,
        "load-balance" to Proxy.Type.LoadBalance,
        "relay" to Proxy.Type.Relay,
    )

    fun parseSheet(yaml: String): Sheet {
        val nodesSec = yaml.substringAfter("proxies:", "").substringBefore("\nproxy-groups:")
        val nodeMap = LinkedHashMap<String, Proxy>()
        // flow style: - { name: X, type: vless, ... }
        Regex("\\{\\s*name:\\s*([^,}]+?)\\s*,\\s*type:\\s*([^,}]+?)\\s*[,}]").findAll(nodesSec).forEach { m ->
            val n = m.groupValues[1].trim().trim('"')
            nodeMap[n] = node(n, m.groupValues[2].trim())
        }
        if (nodeMap.isEmpty()) {
            // block style: - name: X \n type: vless
            Regex("(?m)^  - name:\\s*(.+)$").findAll(nodesSec).forEach { m ->
                val n = m.groupValues[1].trim().trim('"')
                val after = nodesSec.substring(m.range.last + 1)
                val t = Regex("(?m)^    type:\\s*(\\S+)").find(after)?.groupValues?.get(1) ?: "unknown"
                nodeMap[n] = node(n, t)
            }
        }

        val groupsSec = yaml.substringAfter("proxy-groups:", "")
        if (groupsSec.isNotEmpty() && nodeMap.isNotEmpty()) {
            val entries = groupEntries(groupsSec)
            val groupTypes = LinkedHashMap<String, Proxy.Type>()
            entries.forEach { (name, type, _) ->
                GROUP_TYPES[type]?.let { groupTypes[name] = it }
            }
            val firstSelect = entries.firstOrNull { it.second == "select" }
            if (firstSelect != null) {
                val (gname, _, members) = firstSelect
                val list = members.map { name ->
                    nodeMap[name]
                        ?: groupTypes[name]?.let { Proxy(name, name, it.name, it, -1) }
                        ?: when (name) {
                            "DIRECT" -> Proxy(name, name, "Direct", Proxy.Type.Direct, -1)
                            "REJECT" -> Proxy(name, name, "Reject", Proxy.Type.Reject, -1)
                            else -> Proxy(name, name, name, Proxy.Type.Unknown, -1)
                        }
                }
                if (list.isNotEmpty()) return Sheet(gname, list)
            }
        }
        return Sheet(null, nodeMap.values.toList())
    }

    /** (name, type, ordered member names) for each proxy-group entry, flow or block style. */
    private fun groupEntries(sec: String): List<Triple<String, String, List<String>>> {
        val out = mutableListOf<Triple<String, String, List<String>>>()
        // flow: - { name: X, type: select, proxies: [A, B] }
        Regex("\\{\\s*name:\\s*([^,}]+?)\\s*,\\s*type:\\s*([^,}]+?)\\s*,\\s*proxies:\\s*\\[([^\\]]*)\\]").findAll(sec).forEach { m ->
            out += Triple(
                m.groupValues[1].trim().trim('"'),
                m.groupValues[2].trim(),
                m.groupValues[3].split(",").map { it.trim().trim('"') }.filter { it.isNotEmpty() }
            )
        }
        if (out.isNotEmpty()) return out
        // block: - name: X \n type: select \n proxies: [..] or list lines
        Regex("(?m)^  - name:\\s*(.+)$").findAll(sec).forEach { m ->
            val name = m.groupValues[1].trim().trim('"')
            val after = sec.substring(m.range.last + 1)
            val next = Regex("(?m)^  - name:").find(after)
            val body = if (next != null) after.substring(0, next.range.first) else after
            val type = Regex("(?m)^    type:\\s*(\\S+)").find(body)?.groupValues?.get(1) ?: ""
            val inline = Regex("proxies:\\s*\\[([^\\]]*)\\]").find(body)
            val members = if (inline != null) {
                inline.groupValues[1].split(",").map { it.trim().trim('"') }.filter { it.isNotEmpty() }
            } else {
                Regex("(?m)^      - (.+)$").findAll(body).map { it.groupValues[1].trim().trim('"') }.toList()
            }
            out += Triple(name, type, members)
        }
        return out
    }

    private fun node(name: String, type: String): Proxy {
        val t = NODE_TYPES[type.lowercase()] ?: Proxy.Type.Unknown
        return Proxy(name, name, t.name, t, -1)
    }
}
