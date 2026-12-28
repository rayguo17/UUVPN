package com.github.kr328.clash.nettest

import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.FileProvider
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.util.clashDir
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
        val latest = dir(context).listFiles()?.filter { it.name.endsWith(".jsonl") }?.maxByOrNull { it.lastModified() }
            ?: return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.telemetry", latest)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/x-ndjson"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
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
