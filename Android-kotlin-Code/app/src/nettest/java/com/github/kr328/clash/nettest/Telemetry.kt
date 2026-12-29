package com.github.kr328.clash.nettest

import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.FileProvider
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.util.clashDir
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * nettest 遥测（协议参数清单 §5）：JSON Lines、匿名、无用户标识。
 * 落盘 app 外部私有目录 telemetry/；导出走 FileProvider 分享；wipe 一键清痕（§6）。
 */
object Telemetry {
    private const val DIR = "telemetry"

    private fun dir(context: Context): File =
        File(context.getExternalFilesDir(null), DIR).apply { mkdirs() }

    private fun now(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    /** SIM MCC-MNC → 运营商；无 SIM 记 WiFi/unknown */
    fun carrier(context: Context): String {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val op = tm.simOperator ?: ""
        return when (op) {
            "41401", "41405" -> "MPT"
            "41406" -> "Atom"
            "41409" -> "Mytel"
            "41404" -> "U9"
            "" -> "WiFi"
            else -> "unknown($op)"
        }
    }

    fun record(
        context: Context,
        entry: String,
        proto: String,
        sni: String,
        result: String,
        tcpMs: Long = 0,
        tlsMs: Long = 0,
        ttfbMs: Long = 0,
        err: String = "none",
        kbps: Long = 0
    ) {
        val obj = JSONObject()
            .put("ts", now())
            .put("carrier", carrier(context))
            .put("entry", entry)
            .put("proto", proto)
            .put("sni", sni)
            .put("result", result)
            .put("tcp_ms", tcpMs)
            .put("tls_ms", tlsMs)
            .put("ttfb_ms", ttfbMs)
            .put("err", err)
            .put("kbps_sample", kbps)
        File(dir(context), "telemetry-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.jsonl")
            .appendText(obj.toString() + "\n")
    }

    /** 最新一份 JSONL 的分享 Intent；无数据返回 null */
    fun exportIntent(context: Context): Intent? {
        val latest = dir(context).listFiles()?.filter { it.name.contains(".jsonl") }?.maxByOrNull { it.lastModified() }
            ?: return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.telemetry", latest)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/x-ndjson"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * HMAC 上报到收集端点（X-LV-Ts/X-LV-Sig=HMAC(ts+"\n"+body)）。
     * UA 必须 okhttp：CF BIC 拦非浏览器 UA（python-urllib 实测 403/1010）。
     * 成功后文件改名 .jsonl.up 防重复上报；密钥未注入（release/未联调）返回 null。
     */
    fun upload(context: Context): String? {
        val key = PreferenceManager.v1TelKey.takeIf { it.isNotEmpty() } ?: return null
        // 端点运行时注入（debug SET_BOOTSTRAP tel_url）；代码不写死服务器地址
        val endpoint = PreferenceManager.v1TelUrl.takeIf { it.isNotEmpty() } ?: return null
        val pending = dir(context).listFiles()?.filter { it.name.endsWith(".jsonl") }?.sortedBy { it.name }
            ?: return null
        if (pending.isEmpty()) return null
        val body = pending.joinToString("") { it.readText() }
        val ts = (System.currentTimeMillis() / 1000).toString()
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(javax.crypto.spec.SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val sig = mac.doFinal((ts + "\n" + body).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        val req = okhttp3.Request.Builder()
            .url(endpoint)
            .header("X-LV-Ts", ts)
            .header("X-LV-Sig", sig)
            .header("User-Agent", "okhttp/4.12.0")
            .post(okhttp3.RequestBody.create("application/x-ndjson".toMediaTypeOrNull(), body))
            .build()
        okhttp3.OkHttpClient.Builder().callTimeout(30, java.util.concurrent.TimeUnit.SECONDS).build()
            .newCall(req).execute().use { resp ->
                val text = resp.body?.string() ?: ""
                if (!resp.isSuccessful) error("telemetry upload HTTP ${resp.code}: $text")
                pending.forEach { it.renameTo(File(it.parentFile, it.name + ".up")) }
                return text
            }
    }

    /** 一键清除所有痕迹：配置/prefs/缓存/遥测（geo 文件下次启动自动重解） */
    fun wipe(context: Context) {
        PreferenceManager.clearData()
        context.clashDir.deleteRecursively()
        context.cacheDir.deleteRecursively()
        dir(context).deleteRecursively()
    }
}
