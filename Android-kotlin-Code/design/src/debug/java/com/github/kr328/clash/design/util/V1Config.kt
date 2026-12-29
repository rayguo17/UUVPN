package com.github.kr328.clash.design.util

import com.github.kr328.clash.design.PreferenceManager
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * LinkVPN v1 加密配置通道客户端（联调/测试用）：
 * GET {endpoint} 头 X-LV-Ts/X-LV-Sig=HMAC-SHA256(ts+"\n"+path, cfgKey) → manifest JSON → 生成 clash yaml。
 * 密钥经 debug 广播注入、SecureBox 加密落盘；release 不注入即不可用。
 * 注意：当前 KV blob 为明文 manifest（push_kv.py 原样推送），"内置公钥解密"尚未实现——传输靠 TLS+HMAC。
 */
object V1Config {
    const val DEFAULT_ENDPOINT = "https://c.bayesian.channel/v1/config"

    private val client = OkHttpClient.Builder()
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    fun hmacHex(key: String, msg: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(msg.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun endpoint(): String =
        PreferenceManager.bootstrapOverride.takeIf { it.isNotEmpty() } ?: DEFAULT_ENDPOINT

    fun fetchManifest(): JSONObject {
        val ep = endpoint()
        val key = PreferenceManager.v1CfgKey
        require(key.isNotEmpty()) { "v1 cfg key not injected" }
        val ts = (System.currentTimeMillis() / 1000).toString()
        val path = URI(ep).path
        val req = Request.Builder().url(ep)
            .header("X-LV-Ts", ts)
            .header("X-LV-Sig", hmacHex(key, "$ts\n$path"))
            .header("User-Agent", "okhttp/4.12.0")
            .build()
        client.newCall(req).execute().use { resp ->
            check(resp.isSuccessful) { "config fetch HTTP ${resp.code}" }
            return JSONObject(resp.body!!.string())
        }
    }

    /** manifest → clash/mihomo yaml（Reality×2 + CF-WS + Hy2，双入口自动选路） */
    fun buildYaml(m: JSONObject): String {
        val host = m.getJSONArray("entries").getJSONObject(0).getString("host")
        val uuids = m.getJSONArray("testUuids")
        val r0 = m.getJSONArray("reality").getJSONObject(0)
        val r1 = m.getJSONArray("reality").getJSONObject(1)
        val cf = m.getJSONObject("cf_ws")
        val hy = m.getJSONObject("hy2")
        fun reality(name: String, r: JSONObject, uuid: String) = """
  - name: $name
    type: vless
    server: $host
    port: ${r.getInt("port")}
    uuid: $uuid
    network: tcp
    tls: true
    flow: ${r.getString("flow")}
    servername: ${r.getString("sni")}
    client-fingerprint: chrome
    reality-opts:
      public-key: ${r.getString("pbk")}
      short-id: "${r.getJSONArray("sid").getString(0)}"
      support-x25519mlkem768: true
"""
        return buildString {
            // 端口段必填：bridge 启动读 socksaddr，缺则 Go panic "bad socksaddr"
            // 不写 external-controller：App 自起控制监听（TunModule.listenHttp），profile 里写会冲突
            append("mixed-port: 7890\nsocks-port: 7891\nallow-lan: false\nmode: rule\nlog-level: info\n")
            append("proxies:\n")
            append(reality("SG-R443", r0, uuids.getString(0)))
            append(reality("SG-R8443", r1, uuids.getString(1)))
            append(
                """
  - name: SG-CFWS
    type: vless
    server: ${cf.getString("domain")}
    port: ${cf.getInt("port")}
    uuid: ${uuids.getString(2)}
    network: ws
    tls: true
    servername: ${cf.getString("sni")}
    alpn: [http/1.1]
    ws-opts:
      path: ${cf.getString("path")}
      headers:
        Host: ${cf.getString("domain")}
  - name: SG-HY2
    type: hysteria2
    server: $host
    port: ${hy.getInt("port")}
    password: ${hy.getString("password")}
    sni: ${hy.optString("sni", cf.getString("domain"))}
    obfs: ${hy.getString("obfs")}
    obfs-password: ${hy.getString("obfsPassword")}
    skip-cert-verify: ${hy.getBoolean("insecure")}
"""
            )
            append(
                """
proxy-groups:
  - name: AUTO-ENTRY
    type: url-test
    proxies: [SG-R443, SG-R8443, SG-CFWS, SG-HY2]
    url: http://www.gstatic.com/generate_204
    interval: 300
    tolerance: 50
  - name: PROXY
    type: select
    proxies: [AUTO-ENTRY, SG-R443, SG-R8443, SG-CFWS, SG-HY2]
rules:
  - MATCH,PROXY
"""
            )
        }
    }
}
