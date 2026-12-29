package com.github.kr328.clash

import androidx.core.content.FileProvider

/** debug-only：独立类名避免与 nettest flavor 的 FileProvider manifest 合并冲突 */
class DebugFileProvider : FileProvider()
