package com.github.kr328.clash.design

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.github.kr328.clash.design.databinding.DialogLanguageBinding
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * 应用内语言切换（AppCompat 1.6 per-app locales，自动持久化＋Activity 重建）。
 * 选项：跟随系统 / 简体中文 / English / မြန်မာ（自治名不翻译，惯例）。
 */
object LanguageSheet {
    private const val TAG_ZH = "zh-CN"
    private const val TAG_EN = "en"
    private const val TAG_MY = "my"

    fun currentTag(): String =
        AppCompatDelegate.getApplicationLocales().toLanguageTags()

    fun currentDisplayName(context: Context): String {
        val tag = currentTag()
        return when {
            tag.isEmpty() -> context.getString(R.string.linkvpn_language_system)
            tag.startsWith("zh") -> "简体中文"
            tag.startsWith("my") -> "မြန်မာ"
            else -> "English"
        }
    }

    fun show(context: Context) {
        val binding = DialogLanguageBinding.inflate(android.view.LayoutInflater.from(context))
        val dialog = BottomSheetDialog(context)
        dialog.setContentView(binding.root)
        val tag = currentTag()
        val rows = listOf(
            binding.langSystem to "",
            binding.langZh to TAG_ZH,
            binding.langEn to TAG_EN,
            binding.langMy to TAG_MY
        )
        for ((row, t) in rows) {
            val selected = t == tag || (t.isEmpty() && tag.isEmpty())
            row.setTypeface(null, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            row.setTextColor(
                androidx.core.content.ContextCompat.getColor(
                    context, if (selected) R.color.lv_blue else R.color.lv_text_primary
                )
            )
            row.setOnClickListener {
                if (t.isEmpty()) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                } else {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(t))
                }
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}
