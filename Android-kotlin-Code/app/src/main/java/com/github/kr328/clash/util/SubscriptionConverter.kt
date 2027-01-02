package com.github.kr328.clash.util

import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

/**
 * Hotfix (Ray 4.0.0 connect loop): panel default subscription = base64 vless:// share links
 * (mihomo cannot parse), and flag=clash output drops vless-reality nodes (proxies: []).
 * Fetch subscription client-side and normalize to clash yaml; import as File profile.
 * Node data still comes ONLY from the server subscription — nothing hardcoded.
 */
object SubscriptionConverter {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()

    fun fetch(url: String): ByteArray {
        // panel 301s http->https; okhttp refuses cleartext before redirect, upgrade upfront
        val u = if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
        val req = Request.Builder().url(u).header("User-Agent", "okhttp/4.12.0").build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("subscription HTTP ${resp.code}")
            return resp.body?.bytes() ?: error("subscription empty body")
        }
    }

    /** Returns clash yaml text, or null when input is neither usable yaml nor convertible links. */
    fun convert(raw: ByteArray): String? {
        val text = String(raw, Charsets.UTF_8).trim()
        if (text.contains("proxies:") && !text.contains("proxies: []")) return injectRealityFields(withDohRules(text))
        val decoded = try {
            String(Base64.decode(text, Base64.DEFAULT), Charsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            text
        }
        val entries = decoded.lines().mapNotNull { line ->
            val t = line.trim()
            when {
                t.startsWith("vless://") -> parseVless(t)
                t.startsWith("vmess://") -> parseVmess(t)
                else -> null
            }
        }
        if (entries.isEmpty()) return null
        return buildYaml(entries)
    }

    private data class Node(val name: String, val yaml: String)

    // Mainland browser DoH/HTTPDNS to CN resolvers egressing DIRECT returns polluted Google IPs;
    // force common DoH endpoints through the proxy so bypass-DNS apps still get clean answers.
    private val DOH_RULES = listOf(
        "DOMAIN-SUFFIX,doh.pub,XBoard",
        "DOMAIN-SUFFIX,alidns.com,XBoard",
        "DOMAIN-SUFFIX,dns.google,XBoard",
        "DOMAIN-SUFFIX,cloudflare-dns.com,XBoard",
        "DOMAIN-SUFFIX,dns.cloudflare.com,XBoard",
        "DOMAIN-SUFFIX,doh.360.cn,XBoard",
    )

    private fun withDohRules(yaml: String): String {
        if (yaml.contains("doh.pub")) return yaml
        val idx = yaml.indexOf("rules:")
        if (idx < 0) return yaml
        val insert = idx + "rules:".length
        return yaml.substring(0, insert) + "\n" + DOH_RULES.joinToString("\n") { "  - $it" } + yaml.substring(insert)
    }

    /**
     * Defensive injection (PM-directed, panel-independent): reality proxies missing
     * client-fingerprint / support-x25519mlkem768 always fail (uTLS error / REALITY auth failed).
     * Same caliber as the manifest yaml generator (V1Config): fp at proxy level, mlkem inside reality-opts.
     */
    private fun injectRealityFields(yaml: String): String {
        val blockRe = Regex("(?m)^  - name:.*?(?=^  - name:|^proxy-groups:|^rules:|\\z)", RegexOption.DOT_MATCHES_ALL)
        return blockRe.replace(yaml) { m ->
            var b = m.value
            if (!b.contains("reality-opts:")) return@replace b
            if (!b.contains("client-fingerprint:")) {
                b = b.replace("    reality-opts:", "    client-fingerprint: chrome\n    reality-opts:")
            }
            if (!b.contains("support-x25519mlkem768")) {
                b = b.replace("    reality-opts:", "    reality-opts:\n      support-x25519mlkem768: true")
            }
            b
        }
    }

    private fun q(s: String): String = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    private fun params(query: String?): Map<String, String> =
        (query ?: "").split("&").filter { it.contains("=") }.associate {
            val k = it.substringBefore("=")
            val v = URLDecoder.decode(it.substringAfter("="), "utf-8")
            k to v
        }

    private fun parseVless(line: String): Node? {
        val m = Regex("^vless://([^@]+)@([^:/?#]+):(\\d+)(\\?([^#]*))?(#(.*))?$").find(line) ?: return null
        val (uuid, host, port) = m.destructured
        val p = params(m.groupValues[5])
        val name = URLDecoder.decode(m.groupValues[7].ifEmpty { "$host:$port" }, "utf-8")
        val sb = StringBuilder()
        sb.append("  - name: ").append(q(name)).append('\n')
        sb.append("    type: vless\n")
        sb.append("    server: ").append(host).append('\n')
        sb.append("    port: ").append(port).append('\n')
        sb.append("    uuid: ").append(uuid).append('\n')
        sb.append("    udp: true\n")
        val security = p["security"] ?: ""
        if (security == "reality" || security == "tls") {
            sb.append("    tls: true\n")
            val sni = p["sni"] ?: p["serverName"] ?: p["peer"] ?: ""
            if (sni.isNotEmpty()) sb.append("    servername: ").append(sni).append('\n')
            val fp = p["fp"] ?: p["client-fingerprint"] ?: "chrome"
            sb.append("    client-fingerprint: ").append(fp).append('\n')
            val flow = p["flow"] ?: ""
            if (flow.isNotEmpty()) sb.append("    flow: ").append(flow).append('\n')
            if (security == "reality") {
                val pbk = p["pbk"] ?: p["public-key"] ?: ""
                val sid = p["sid"] ?: p["short-id"] ?: ""
                if (pbk.isNotEmpty()) {
                    sb.append("    reality-opts:\n")
                    sb.append("      public-key: ").append(pbk).append('\n')
                    sb.append("      short-id: ").append(sid).append('\n')
                    // defensive injection (PM): panel templates may omit fp/mlkem -> Reality always fails
                    sb.append("      support-x25519mlkem768: true\n")
                }
            }
            val alpn = p["alpn"] ?: ""
            if (alpn.isNotEmpty()) sb.append("    alpn: [").append(alpn).append("]\n")
        }
        val net = p["type"] ?: p["network"] ?: "tcp"
        if (net == "ws") {
            sb.append("    network: ws\n")
            sb.append("    ws-opts:\n")
            sb.append("      path: ").append(q(p["path"] ?: "/")).append('\n')
            val whost = p["host"] ?: ""
            if (whost.isNotEmpty()) {
                sb.append("      headers:\n")
                sb.append("        Host: ").append(q(whost)).append('\n')
            }
        } else if (net == "grpc") {
            sb.append("    network: grpc\n")
            sb.append("    grpc-opts:\n")
            sb.append("      grpc-service-name: ").append(q(p["serviceName"] ?: "")).append('\n')
        }
        return Node(name, sb.toString())
    }

    private fun parseVmess(line: String): Node? {
        return try {
            val json = JSONObject(String(Base64.decode(line.removePrefix("vmess://"), Base64.DEFAULT), Charsets.UTF_8))
            val name = json.optString("ps", json.optString("add", "vmess"))
            val sb = StringBuilder()
            sb.append("  - name: ").append(q(name)).append('\n')
            sb.append("    type: vmess\n")
            sb.append("    server: ").append(json.optString("add")).append('\n')
            sb.append("    port: ").append(json.optInt("port", 443)).append('\n')
            sb.append("    uuid: ").append(json.optString("id")).append('\n')
            sb.append("    alterId: ").append(json.optInt("aid", 0)).append('\n')
            sb.append("    cipher: auto\n")
            sb.append("    udp: true\n")
            val tls = json.optString("tls", "")
            if (tls == "tls") {
                sb.append("    tls: true\n")
                val sni = json.optString("sni", "")
                if (sni.isNotEmpty()) sb.append("    servername: ").append(sni).append('\n')
            }
            val net = json.optString("net", "tcp")
            if (net == "ws") {
                sb.append("    network: ws\n")
                sb.append("    ws-opts:\n")
                sb.append("      path: ").append(q(json.optString("path", "/"))).append('\n')
                val whost = json.optString("host", "")
                if (whost.isNotEmpty()) {
                    sb.append("      headers:\n")
                    sb.append("        Host: ").append(q(whost)).append('\n')
                }
            }
            Node(name, sb.toString())
        } catch (e: Exception) {
            null
        }
    }

    private fun buildYaml(entries: List<Node>): String {
        val names = entries.joinToString(", ") { q(it.name) }
        return buildString {
            append("mixed-port: 7890\n")
            append("allow-lan: false\n")
            append("mode: rule\n")
            append("log-level: info\n")
            append("unified-delay: true\n")
            append("tcp-concurrent: true\n")
            append("dns:\n")
            append("  enable: true\n")
            append("  ipv6: false\n")
            append("  enhanced-mode: fake-ip\n")
            append("  fake-ip-range: 198.18.0.1/16\n")
            append("  default-nameserver: [223.5.5.5, 119.29.29.29]\n")
            append("  nameserver: [https://doh.pub/dns-query, https://dns.alidns.com/dns-query]\n")
            append("proxies:\n")
            entries.forEach { append(it.yaml) }
            append("proxy-groups:\n")
            append("  - name: 自动选择\n")
            append("    type: url-test\n")
            append("    proxies: [").append(names).append("]\n")
            append("    url: http://www.gstatic.com/generate_204\n")
            append("    interval: 300\n")
            append("  - name: 故障转移\n")
            append("    type: fallback\n")
            append("    proxies: [").append(names).append("]\n")
            append("    url: http://www.gstatic.com/generate_204\n")
            append("    interval: 300\n")
            append("  - name: XBoard\n")
            append("    type: select\n")
            append("    proxies: [自动选择, 故障转移, DIRECT]\n")
            append("rules:\n")
            DOH_RULES.forEach { append("  - ").append(it).append('\n') }
            append("  - GEOIP,CN,DIRECT\n")
            append("  - MATCH,XBoard\n")
        }
    }
}
