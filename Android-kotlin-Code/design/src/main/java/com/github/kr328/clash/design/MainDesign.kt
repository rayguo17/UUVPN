package com.github.kr328.clash.design

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import com.airbnb.lottie.LottieAnimationView
import com.github.kr328.clash.common.util.ticker
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.TunnelState
import com.github.kr328.clash.core.util.trafficDownload
import com.github.kr328.clash.core.util.trafficTotal
import com.github.kr328.clash.core.util.trafficUpload
import com.github.kr328.clash.design.adapter.ImageSliderImagesAdapter
import com.github.kr328.clash.design.component.ProxyMenu
import com.github.kr328.clash.design.component.ProxyViewConfig
import com.github.kr328.clash.design.databinding.DesignAboutBinding
import com.github.kr328.clash.design.databinding.DesignMainBinding
import com.github.kr328.clash.design.preference.selectableList
import com.github.kr328.clash.design.util.layoutInflater
import com.github.kr328.clash.design.util.resolveThemedColor
import com.github.kr328.clash.design.util.root
import com.github.kr328.clash.service.model.AccessControlMode
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit
import com.github.kr328.clash.design.preference.*
import com.github.kr328.clash.design.ui.ToastDuration
import com.github.kr328.clash.service.store.ServiceStore
import com.github.kr328.clash.utity.LoadingDialog
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch

class MainDesign(context: Context) : Design<MainDesign.Request>(context) ,PopupMenu.OnMenuItemClickListener {
    enum class Request {
        ToggleStatus,
        OpenProxy,
        OpenProfiles,
        OpenProviders,
        OpenLogs,
        OpenSettings,
        OpenHelp,
        OpenAbout,
        OpenSettingsDIY,
        OpenSettingsKEFU,
        OpenModeDirect,
        OpenChangeMode,
        OpenModeGlobal,
        OpenModeRule,
        OpenModeMenu,
        OpenModeSheet
    }
    private var menu:PopupMenu? = null
    private val binding = DesignMainBinding
        .inflate(context.layoutInflater, context.root, false)

    override val root: View
        get() = binding.root

    suspend fun setProfileName(name: String?) {
        withContext(Dispatchers.Main) {
            binding.profileName = name
        }

    }

    suspend fun setSelectNodeName(name: String?) {
        withContext(Dispatchers.Main) {
            binding.selectnodeName = PreferenceManager.displayNodeName(name ?: "")
        }
    }

    suspend fun setClashRunning(running: Boolean) {
        setConnState(if (running) ConnState.ON else ConnState.OFF)
    }

    enum class ConnState { OFF, CONNECTING, ON }

    suspend fun setConnState(state: ConnState) {
        withContext(Dispatchers.Main) {
            val on = state == ConnState.ON
            binding.clashRunning = on
            binding.connectionButton.state = when (state) {
                ConnState.OFF -> com.github.kr328.clash.design.view.ConnectionRingView.RingState.OFF
                ConnState.CONNECTING -> com.github.kr328.clash.design.view.ConnectionRingView.RingState.CONNECTING
                ConnState.ON -> com.github.kr328.clash.design.view.ConnectionRingView.RingState.ON
            }
            binding.connectionButtonText.setText(
                when (state) {
                    ConnState.ON -> R.string.linkvpn_tap_to_disconnect
                    ConnState.CONNECTING -> R.string.linkvpn_connecting
                    ConnState.OFF -> R.string.linkvpn_tap_to_connect
                }
            )
            val ink = ContextCompat.getColor(
                context,
                when (state) {
                    ConnState.ON -> R.color.lv_connected
                    ConnState.CONNECTING -> R.color.lv_selected_text
                    ConnState.OFF -> R.color.lv_text_secondary
                }
            )
            binding.connectionButtonText.setTextColor(ink)
            binding.connectionIcon.imageTintList = android.content.res.ColorStateList.valueOf(ink)
            binding.connectionButton.isClickable = state != ConnState.CONNECTING
            binding.connectionButton.isEnabled = state != ConnState.CONNECTING
            binding.statusSub = when (state) {
                ConnState.ON -> context.getString(R.string.linkvpn_connecting_time, "")
                ConnState.CONNECTING -> context.getString(R.string.linkvpn_connecting)
                ConnState.OFF -> context.getString(R.string.linkvpn_tap_to_protect)
            }
            // 节点卡常驻（设计师 v2）；速率卡仅已连接
            binding.serverSelection.visibility = View.VISIBLE
            binding.trafficStats.visibility = if (on) View.VISIBLE else View.GONE
        }
    }

    suspend fun setSubscriptionEmpty(empty: Boolean) {
        withContext(Dispatchers.Main) {
            binding.serverSelection.visibility = if (empty) View.GONE else View.VISIBLE
            binding.serverSelectionEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        }
    }

    suspend fun setStatusSub(text: String) {
        withContext(Dispatchers.Main) {
            binding.statusSub = text
        }
    }


    suspend fun setUploadedSeep(value: Long){
        withContext(Dispatchers.Main) {
            binding.uploadedseed = value.trafficUpload() + "/s"
        }
    }


    suspend fun setDownloadedSeep(value: Long){
        withContext(Dispatchers.Main) {
            binding.downloadseed = value.trafficDownload() + "/s"
        }
    }

    suspend fun setForwarded(value: Long) {
        withContext(Dispatchers.Main) {
            binding.forwarded = value.trafficTotal()
        }
    }

    suspend fun setMode(mode: TunnelState.Mode) {
        withContext(Dispatchers.Main) {
            binding.mode = when (mode) {
                TunnelState.Mode.Direct -> context.getString(R.string.direct_mode)
                TunnelState.Mode.Global -> context.getString(R.string.global_mode)
                TunnelState.Mode.Rule -> context.getString(R.string.rule_mode)
                else -> context.getString(R.string.rule_mode)
            }
            // 三段控件选中态（不再覆盖节点名）
            val selBg = ContextCompat.getColor(context, R.color.lv_selected_bg)
            val selInk = ContextCompat.getColor(context, R.color.lv_selected_text)
            val idleInk = ContextCompat.getColor(context, R.color.lv_text_secondary)
            val buttons = listOf(
                binding.modeSegRule to TunnelState.Mode.Rule,
                binding.modeSegGlobal to TunnelState.Mode.Global,
                binding.modeSegDirect to TunnelState.Mode.Direct
            )
            for ((b, m) in buttons) {
                val sel = m == mode
                b.backgroundTintList = android.content.res.ColorStateList.valueOf(
                    if (sel) selBg else android.graphics.Color.TRANSPARENT
                )
                b.setTextColor(if (sel) selInk else idleInk)
            }
        }
    }

    suspend fun setHasProviders(has: Boolean) {
        withContext(Dispatchers.Main) {
            binding.hasProviders = has
        }
    }

    suspend fun showAbout(versionName: String) {
        withContext(Dispatchers.Main) {
            val binding = DesignAboutBinding.inflate(context.layoutInflater).apply {
                this.versionName = versionName
            }

            AlertDialog.Builder(context)
                .setView(binding.root)
                .show()
        }
    }

    init {
        binding.self = this

        binding.colorClashStarted = context.resolveThemedColor(R.attr.colorPrimary)
        binding.colorClashStopped = context.resolveThemedColor(R.attr.colorClashStopped)


//        menu = PopupMenu(context, binding.menuView)
//        menu?.menuInflater?.inflate(R.menu.activity_menu_mode, menu?.menu)
//        menu?.setOnMenuItemClickListener(this)



    }


    override fun onMenuItemClick(item: MenuItem): Boolean {
        item.isChecked = !item.isChecked
        when (item.itemId) {
            R.id.global_mode -> {
                requests.trySend(Request.OpenModeGlobal)
            }
            R.id.rule_mode -> {
                requests.trySend(Request.OpenModeRule)
            }
            else -> return false
        }

        return true
    }

    fun request(request: Request) {
        requests.trySend(request)
    }

    suspend fun startAutoScroll(viewPager2: androidx.viewpager2.widget.ViewPager2,nextItem: Int){

        withContext(Dispatchers.Main) {
            viewPager2.setCurrentItem(nextItem, true)
        }
    }



    suspend fun OpenModeSheet(){

        // 创建 BottomSheetDialog
        val bottomSheetDialog = BottomSheetDialog(context)

        // 加载自定义的底部布局
        val view = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_layout, null)
        bottomSheetDialog.setContentView(view)


        view.findViewById<TextView>(R.id.mode_rule).setOnClickListener {
            // 处理点击事件
            bottomSheetDialog.dismiss()
            requests.trySend(Request.OpenModeRule)

        }
        view.findViewById<TextView>(R.id.mode_global).setOnClickListener {
            // 处理点击事件
            bottomSheetDialog.dismiss()
            requests.trySend(Request.OpenModeGlobal)

        }
        // 显示 BottomSheetDialog
        bottomSheetDialog.show()
    }

    suspend fun OpenModeMenu(){

      menu?.show()

    }

    suspend fun startBannsers() {
        withContext(Dispatchers.Main) {
            //sart ad bannsers
            val viewPager2  = binding.adBanner
            val tabLayout = binding.tabLayout
            // 创建图片资源列表
           /* val imageList = listOf(
                R.drawable.linkvpn_banner_placeholder_1,
                R.drawable.linkvpn_banner_placeholder_2,
                R.drawable.linkvpn_banner_placeholder_3
            )*/

            // 服务器下发 banners 优先；过滤旧作者遗留 CDN（gooapis），空则品牌兜底图
            val imageList = PreferenceManager.getConfigFromPreferences(context)?.banners
                ?.filterNot { it.contains("gooapis") }
                ?.takeIf { it.isNotEmpty() }

            //binding.menuView.text = PreferenceManager.modeName
            // 设置适配器
            //val adapter = ImageSliderAdapter(imageList)

            if (imageList != null){

                viewPager2.adapter = ImageSliderImagesAdapter(imageList){ position ->
                    // 点击图片时的处理逻辑

                }
                // 设置 TabLayoutMediator 来同步 ViewPager2 和 TabLayout
                TabLayoutMediator(tabLayout, viewPager2) { tab, position ->
                    // Tab 的自定义逻辑可以放在这里
                }.attach()
            } else {
                // 服务器未下发 banners 时的品牌兜底图（设计师 v2 物料）
                val fallback = (1..3).map {
                    "android.resource://${context.packageName}/drawable/linkvpn_banner_placeholder_$it"
                }
                viewPager2.adapter = ImageSliderImagesAdapter(fallback) { }
                TabLayoutMediator(tabLayout, viewPager2) { _, _ -> }.attach()
            }

            val uncheckedColor = ColorStateList(
                arrayOf(intArrayOf(-android.R.attr.state_checked)), // 未选中状态
                intArrayOf(Color.parseColor("#40383838")) // 未选中颜色
            )

            val checkedColor = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked)), // 选中状态
                intArrayOf(Color.parseColor("#2b9a45")) // 选中颜色
            )


/*
             val screen = preferenceScreen(context) {
                val vpnDependencies: MutableList<Preference> = mutableListOf()
                val srvStore =  ServiceStore(context)
                val selectMode = selectableList(
                    value = srvStore::accessControlMode,
                    values = AccessControlMode.values(),
                    valuesText = arrayOf(
                        R.string.direct_mode,
                        R.string.rule_mode,
                        R.string.global_mode
                    ),
                    title =  R.string.rule_mode,
                    configure = vpnDependencies::add,
                )
            }
            binding.linearLayoutMode.addView(screen.root)
*/
            binding.modeSelection.addOnButtonCheckedListener { group, checkedId, isChecked ->

//
//                if(button.id == checkedId){
//                    button.backgroundTintList = checkedColor // 选中状态颜色
//                }else{
//                    button.backgroundTintList = uncheckedColor // 未选中状态颜色
//                }

               /*
                for (buttonId in listOf(binding.modeSelectionbutton1,binding.modeSelectionbutton2,binding.modeSelectionbutton3)) {
                    if (buttonId.id != checkedId) {
//                        binding.modeSelection.uncheck(buttonId.id)
                        buttonId.backgroundTintList = uncheckedColor

                    }
                }


                val button = group.findViewById<MaterialButton>(checkedId)
                button.backgroundTintList = checkedColor // 选中状态颜色
*/

//                binding.modeSelectionbutton1.invalidate()
//                binding.modeSelectionbutton2.invalidate()
//                binding.modeSelectionbutton3.invalidate()

                // Reset all buttons to default background tint
//                binding.modeSelectionbutton1.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#40383838"))
//                binding.modeSelectionbutton2.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#40383838"))
//                binding.modeSelectionbutton3.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#40383838"))
//


                when (checkedId) {
                    R.id.modeSelectionbutton1 -> {
                        request(Request.OpenModeDirect)
                        binding.modeSelectionbutton1.backgroundTintList = checkedColor // 选中状态颜色
                       // binding.modeSelectionbutton1.backgroundTintList =  ColorStateList.valueOf(Color.parseColor("#2b9a45"))
                    }

                    R.id.modeSelectionbutton2 -> {

                        request(Request.OpenModeGlobal)
                        binding.modeSelectionbutton2.backgroundTintList = checkedColor // 选中状态颜色
                        //binding.modeSelectionbutton2.backgroundTintList =  ColorStateList.valueOf(Color.parseColor("#2b9a45"))
                    }

                    R.id.modeSelectionbutton3 -> {
                        request(Request.OpenModeRule)
                        binding.modeSelectionbutton3.backgroundTintList = checkedColor // 选中状态颜色
                       // binding.modeSelectionbutton3.backgroundTintList =  ColorStateList.valueOf(Color.parseColor("#2b9a45"))
                    }
                }


            }
        }



    }




}