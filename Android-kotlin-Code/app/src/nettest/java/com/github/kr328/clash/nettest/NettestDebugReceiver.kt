package com.github.kr328.clash.nettest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.github.kr328.clash.common.log.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * nettest debug-only 触发器：遥测 upload 回归用（面板 UI 后补）。
 * release 构建直接 return（零攻击面原则）。
 * adb shell am broadcast -a com.litevpn.fast.debug.TEL_UPLOAD
 */
class NettestDebugReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!com.github.kr328.clash.BuildConfig.DEBUG) return
        when (intent.action) {
            "com.litevpn.fast.debug.TEL_UPLOAD" -> CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val resp = Telemetry.upload(context)
                    Log.d("TEL_UPLOAD result: ${resp ?: "no pending/key"}")
                }.onFailure { Log.e("TEL_UPLOAD failed: ${it.message}") }
            }
            // 回归 seed：以 App 自身 uid 写 jsonl（外部目录 FUSE 拒 shell/run-as）
            "com.litevpn.fast.debug.TEL_SEED" -> {
                Telemetry.record(
                    context,
                    intent.getStringExtra("entry") ?: "SG",
                    intent.getStringExtra("proto") ?: "cf-ws",
                    intent.getStringExtra("sni") ?: "ws.bayesian.channel",
                    intent.getStringExtra("result") ?: "ok"
                )
                Log.d("TEL_SEED done")
            }
        }
    }
}
