package com.github.kr328.clash.design

import android.view.View

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import com.github.kr328.clash.core.bridge.Bridge
import com.github.kr328.clash.design.MainDesign.Request
import com.github.kr328.clash.design.databinding.ActivityProfileBinding

import com.github.kr328.clash.design.databinding.DesignProfilesBinding
import com.github.kr328.clash.design.network.APIGlobalObject
import com.github.kr328.clash.design.util.applyFrom
import com.github.kr328.clash.design.util.bindAppBarElevation
import com.github.kr328.clash.design.util.layoutInflater
import com.github.kr328.clash.design.util.resolveThemedColor
import com.github.kr328.clash.design.util.root
import com.github.kr328.clash.network.ConfigResponse
import com.github.kr328.clash.network.SubscribeData
import com.github.kr328.clash.network.SubscribeResponse
import com.github.kr328.clash.service.model.Profile
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProfileDesign (context: Context) : Design<ProfileDesign.Request>(context) {

    enum class Request {
        OpenBuyPlan,
        OpenMyOrders,
        OpenMyBlance,
        OpenMyInvites,
        OpenCustomView,
        OpenMyGongdan,
        OpenSettingsList,
        OpenLogout,
        OpenGSettings,
        OpenCustomViewIPtest,
        OpenCustomViewSpeed
    }

    private  var  subData: SubscribeData? = null

    private val binding = ActivityProfileBinding
        .inflate(context.layoutInflater, context.root, false)

    override val root: View
        get() = binding.root


    init {
        binding.self = this

        binding.activityBarLayout.applyFrom(context)

//        binding.viewAccountinfo.setBackgroundColor(Color.parseColor("#FFFFFF")) // Semi-transparent white color
//        binding.viewAccountinfo2.setBackgroundColor(Color.parseColor("#FFFFFF")) // Semi-transparent white color
//        binding.viewAccountinfo3.setBackgroundColor(Color.parseColor("#FFFFFF")) // Semi-transparent white color
//        binding.viewAccountinfo4.setBackgroundColor(Color.parseColor("#FFFFFF")) // Semi-transparent white color

    }

    fun request(request: Request) {
        requests.trySend(request)
    }
    fun formatTimestamp(timestamp: Long): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())  // 定义格式
        val date = Date(timestamp)  // 将时间戳转为 Date 对象
        return dateFormat.format(date)  // 格式化为字符串
    }

    fun queryVersion(version: String){
        binding.textVersion.text = if (version.startsWith("LinkVPN")) version else "LinkVPN · v$version"
    }

    suspend fun requestdataDisible() {

        if ( APIGlobalObject.subData == null){
            val gson = Gson()
            val cached_userSubscritedata =  gson.fromJson(PreferenceManager.cached_userSubscritedata, SubscribeResponse::class.java)
            APIGlobalObject.subData =  cached_userSubscritedata?.data
        }
        binding.accountEmail = PreferenceManager.loginemail
        binding.avatarInitial.text = (PreferenceManager.loginemail.firstOrNull() ?: 'L').uppercase()


        if ((APIGlobalObject.subData?.plan?.id ?:0) > 0){

            binding.accountPlanname =  APIGlobalObject.subData?.plan?.name ?: ""
            if ( APIGlobalObject.subData?.expired_at == null){
                binding.accountPlantime = context.getString(R.string.hc_this_subscription_is_valid_for_a_l)
            }else{
                binding.accountPlantime = context.getString(R.string.hc_expiration_time_formattimestamp_ap,  formatTimestamp((APIGlobalObject.subData?.expired_at ?: 0) * 1000L))
            }
            val total = APIGlobalObject.subData?.plan?.transfer_enable ?: 0
            val totalGB = total.toDouble().div(1024).div(1024).div(1024)
            val upmb = (APIGlobalObject.subData?.d ?: 0.00).toDouble().div(1024).div(1024).div(1024)
            val downmb = (APIGlobalObject.subData?.u ?: 0.00).toDouble().div(1024).div(1024).div(1024)
            val usd =  upmb + downmb
            binding.accountPlanuseinfo = context.getString(R.string.linkvpn_plan_used, String.format("%.2f", usd))
            binding.accountPlantotal = context.getString(R.string.linkvpn_plan_total, String.format("%.2f", totalGB))
            binding.accountPlanremain = context.getString(R.string.linkvpn_plan_remain, String.format("%.2f", (totalGB - usd).coerceAtLeast(0.0)), binding.accountPlantime ?: "")

            if (totalGB>0 && usd>0) {
                binding.accountProgressValue = (usd /totalGB  * 100).toInt()
                if(usd > totalGB){
                    binding.useedprogressBar.progressTintList =  ColorStateList.valueOf(
                        androidx.core.content.ContextCompat.getColor(context, R.color.lv_danger)
                    )
                }else{

                }
            }else{
                binding.accountProgressValue = 0
            }
            binding.accountBlance = "${ APIGlobalObject.subData?.transfer_enable }"
        }else{
            binding.accountPlanname = context.getString(R.string.hc_not_subscribed_to_any_package)
            binding.accountPlantime = context.getString(R.string.hc_expired)
            binding.accountPlanuseinfo = context.getString(R.string.linkvpn_plan_used, "0.00")
            binding.accountPlantotal = context.getString(R.string.linkvpn_plan_total, "0.00")
            binding.accountPlanremain = context.getString(R.string.linkvpn_plan_remain, "0.00", binding.accountPlantime ?: "")
        }

    }



}