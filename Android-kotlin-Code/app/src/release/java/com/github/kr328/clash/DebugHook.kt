package com.github.kr328.clash

import android.app.Application

/** release noop：debug 联调接收器在 release 变体不存在（编译期隔离） */
object DebugHook {
    @Suppress("UNUSED_PARAMETER")
    fun register(app: Application) = Unit
}
