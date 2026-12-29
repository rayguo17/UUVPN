package com.github.kr328.clash

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.design.util.V1Config
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.util.clashDir
import com.github.kr328.clash.util.withProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * debug-only adb 联调接收器（SET_BOOTSTRAP / V1_IMPORT）。
 * 位于 debug source set：release 变体编译期即不存在＝零攻击面、dex 无通道常量。
 */
object DebugHook {
    fun register(app: Application) {
        app.registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    when (intent.action) {
                        "com.litevpn.fast.debug.SET_BOOTSTRAP" -> {
                            val url = intent.getStringExtra("url") ?: return
                            PreferenceManager.bootstrapOverride = if (url == "clear") "" else url
                            intent.getStringExtra("cfg_key")?.let { PreferenceManager.v1CfgKey = it }
                            intent.getStringExtra("tel_key")?.let { PreferenceManager.v1TelKey = it }
                            intent.getStringExtra("tel_url")?.let { PreferenceManager.v1TelUrl = it }
                            Log.d("bootstrap override set (debug only)")
                        }
                        "com.litevpn.fast.debug.V1_IMPORT" -> {
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching {
                                    // debug 二分用：yaml_path 指定本地 yaml 跳过拉取/生成
                                    val yaml = intent.getStringExtra("yaml_path")?.let { File(it).readText() }
                                        ?: run {
                                            val manifest = V1Config.fetchManifest()
                                            // v2 门禁：旧 pbk（gen_configs 解析器 bug）全部作废，仅接受 version>=2
                                            val ver = manifest.optInt("version", 1)
                                            check(ver >= 2) { "manifest v$ver: pbk deprecated, await v2" }
                                            V1Config.buildYaml(manifest)
                                        }
                                    val f = File(context.clashDir, "v1-sg.yaml")
                                    f.parentFile?.mkdirs()
                                    f.writeText(yaml)
                                    // source 必须 content://（enforceFieldValid 只认 https/http/content）
                                    val src = androidx.core.content.FileProvider.getUriForFile(
                                        context, "${context.packageName}.debugfiles", f
                                    ).toString()
                                    withProfile {
                                        queryAll().forEach { delete(it.uuid) }
                                        val uuid = create(Profile.Type.File, "LinkVPN-SG-v1")
                                        // File 型：内容须先落 pending/<uuid>/config.yaml（同 service/document/Picker.kt）
                                        File(context.filesDir, "pending/$uuid/config.yaml").apply {
                                            parentFile?.mkdirs()
                                            writeText(yaml)
                                        }
                                        patch(uuid, "LinkVPN-SG-v1", src, 0)
                                        commit(uuid, null)
                                        setActive(queryAll().first { it.uuid == uuid })
                                    }
                                    Log.d("V1 profile imported+active")
                                }.onFailure { Log.e("V1 import failed: ${it.message}") }
                            }
                        }
                    }
                }
            },
            IntentFilter().apply {
                addAction("com.litevpn.fast.debug.SET_BOOTSTRAP")
                addAction("com.litevpn.fast.debug.V1_IMPORT")
            },
            Context.RECEIVER_EXPORTED
        )
    }
}
