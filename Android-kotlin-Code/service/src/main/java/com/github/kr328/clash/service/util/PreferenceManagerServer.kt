package com.github.kr328.clash.service.util

import android.content.Context
import android.content.SharedPreferences



object PreferenceManagerServer {
    private const val PREF_NAME = "app_preferences"
    private lateinit var prefs: SharedPreferences
    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE or Context.MODE_MULTI_PROCESS)
    }

    var modeName: String
        get() = prefs.getString("modeName", "Rule") ?: "Rule"
        set(value) {
            prefs.edit().putString("modeName", value).apply()
        }

    var selectnodeName: String
        get() = prefs.getString("selectnodeName", appContext.getString(com.github.kr328.clash.common.R.string.hc_automatic_selection)) ?: appContext.getString(com.github.kr328.clash.common.R.string.hc_automatic_selection)
        set(value) {
            prefs.edit().putString("selectnodeName", value).apply()
        }
}
