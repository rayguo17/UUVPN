package com.github.kr328.clash

import android.os.Handler
import android.os.Looper
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.github.kr328.clash.common.log.Log
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.common.util.setUUID
import com.github.kr328.clash.common.util.ticker
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.design.MainDesign
import com.github.kr328.clash.design.ui.ToastDuration
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.util.withClash
import com.github.kr328.clash.util.SubscriptionConverter
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.core.bridge.*
import com.github.kr328.clash.core.model.FetchStatus
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.core.model.TunnelState
import com.github.kr328.clash.design.NewProfileDesign
import com.github.kr328.clash.design.PreferenceLiveData
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.design.R
import com.github.kr328.clash.design.component.ProxyMenu
import com.github.kr328.clash.design.databinding.ActivitySplashBinding
import com.github.kr328.clash.design.dialog.requestModelTextInput
import com.github.kr328.clash.design.dialog.withModelProgressBar
import com.github.kr328.clash.design.network.APIGlobalObject
import com.github.kr328.clash.design.util.ValidatorHttpUrl
import com.github.kr328.clash.design.util.root
import com.github.kr328.clash.design.util.showCustomDialog
import com.github.kr328.clash.design.util.showExceptionToast
import com.github.kr328.clash.network.ApiClient
import com.github.kr328.clash.network.ApiClientConfig
import com.github.kr328.clash.network.ApiService
import com.github.kr328.clash.network.ConfigResponse
import com.github.kr328.clash.network.LoginRequest
import com.github.kr328.clash.network.SubscribeData
import com.github.kr328.clash.network.SubscribeResponse
import com.github.kr328.clash.network.safeApiCall
import com.github.kr328.clash.network.safeApiRequestCall
import com.github.kr328.clash.service.ProfileManager
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.service.remote.IRemoteService
import com.github.kr328.clash.service.util.PreferenceManagerServer
import com.github.kr328.clash.utity.LoadingDialog
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.concurrent.timer

class MainActivity : BaseActivity<MainDesign>() {


    private lateinit var apiService: ApiService
    private  var  subData: SubscribeData? = null



    private val selectnodeName: LiveData<String> by lazy {
        PreferenceLiveData(this)
    }

    override suspend fun main() {
        val design = MainDesign(this)

        if (PreferenceManager.isLoginin){
            setContentDesign(design)

            design.fetch()
            design.startBannsers()


            //1 : 查询 config 信息

            apiService = ApiClientConfig.retrofit.create(ApiService::class.java)

            //获取 Config 数据
//        CoroutineScope(Dispatchers.IO).launch {   }



            val currentTime = System.currentTimeMillis()
            val cacheExpiryTime = 10 * 60 * 1000 // 10 minutes in milliseconds


// 如果缓存数据存在且未超过 10 分钟，使用缓存数据；否则，重新请求数据
            if (  PreferenceManager.cached_data != null && (currentTime - PreferenceManager.cache_timestamp) <= cacheExpiryTime)  {
                // 使用缓存数据
                val gson = Gson()
                val configResponse =  gson.fromJson(PreferenceManager.cached_data, ConfigResponse::class.java)
                println(configResponse)
                println("Using cached data: ${PreferenceManager.cached_data}")
                println("Using cached_userSubscritedata  : ${PreferenceManager.cached_userSubscritedata}")
                if (PreferenceManager.cached_userSubscritedata.length > 0){
                    val subcache =  gson.fromJson(PreferenceManager.cached_userSubscritedata, SubscribeResponse::class.java)
                    subData =  subcache.data
                    ensureSubscriptionProfile()

                    //存储到本地
                    val plainid = subcache.data.plan_id ?: 0
//                    或者检查使用量
                    val guoqi = (subcache.data.u ) +  (subcache.data.d) >  (subcache.data.transfer_enable ?: 0) && (subcache.data.transfer_enable ?: 0) > 0
                    if ( plainid == 0 || guoqi ) {
                        //提示到期
                        //删除所有节点
                        withProfile {
                            var allProfiles = queryAll()
                            println(allProfiles)
                            //删除所有节点
                            if (allProfiles.isNotEmpty() && allProfiles.count() > 0){
                                allProfiles.forEach {
                                    delete(it.uuid)
                                    println("Deleted ${it.uuid} ${it.name}: ${it.source}")
                                }
                            }

                        }

                        //删除所有节点文件

                        withContext(Dispatchers.Main) {
                            showCustomDialog(
                                title = getString(R.string.hc_hint),
                                message = getString(R.string.hc_your_subscription_has_expired_plea),
                                positiveButtonText = getString(R.string.hc_sure),
                                negativeButtonText = getString(R.string.hc_cancel),
                                onPositiveClick = {
                                    // 执行确认操作
                                    startActivity(PlansActivity::class.intent)
                                },
                                onNegativeClick = {
                                    // 执行取消操作
                                }
                            )
                        }

                    }

                }

                println("subData ： ${subData}")



            }else{
                // 缓存已过期，重新请求数据
                println("Cache expired, requesting new data")
                // 重新请求数据
                //requestNewData()
                LoadingDialog.show(this, getString(R.string.hc_updating_node_data))
                configRequesting()

            }




            selectnodeName.observe(this, androidx.lifecycle.Observer { newValue ->
            })

            val ticker = ticker(TimeUnit.SECONDS.toMillis(1))

            while (isActive) {
                select<Unit> {
                    events.onReceive {
                        when (it) {
                            Event.ActivityStart,
                            Event.ServiceRecreated,
                            Event.ProfileLoaded, Event.ProfileChanged -> {
                                connectingSince = 0L
                                design.fetch()
                            }
                            Event.ClashStart -> {
                                connectingSince = 0L
                                connectedSince = System.currentTimeMillis()
                                design.fetch()
                            }
                            Event.ClashStop -> {
                                connectingSince = 0L
                                connectedSince = 0L
                                design.fetch()
                            }
                            else -> Unit
                        }
                    }
                    design.requests.onReceive {
                        when (it) {
                            MainDesign.Request.ToggleStatus -> {
                                if (clashRunning)
                                    stopClashService()
                                else {
                                    // 三态：立即 CONNECTING（禁重复点），ClashStart/Stop/15s 超时收敛
                                    connectingSince = System.currentTimeMillis()
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                        design.setConnState(MainDesign.ConnState.CONNECTING)
                                        design.startClash()
                                    }
                                }
                            }
                            MainDesign.Request.OpenProxy ->
                                startActivity(ProxyActivity::class.intent)

                            MainDesign.Request.OpenProfiles ->
                                startActivity(ProfilesActivity::class.intent)
                            MainDesign.Request.OpenProviders ->
                                startActivity(ProvidersActivity::class.intent)
                            MainDesign.Request.OpenLogs ->
                                startActivity(LogsActivity::class.intent)
                            MainDesign.Request.OpenSettings ->
                                startActivity(SettingsActivity::class.intent)
                            MainDesign.Request.OpenHelp ->
                                startActivity(HelpActivity::class.intent)
                            MainDesign.Request.OpenAbout ->
                                design.showAbout(queryAppVersionName())
                            MainDesign.Request.OpenSettingsDIY ->
                                startActivity(ProfileActivity::class.intent)
                            MainDesign.Request.OpenSettingsKEFU ->
                                startActivity(PlansActivity::class.intent)

                            MainDesign.Request.OpenModeDirect -> withClash {
                                CoroutineScope(Dispatchers.Main).launch {
                                    PreferenceManager.modeName = TunnelState.Mode.Direct.name
                                    LoadingDialog.show(this@MainActivity, getString(R.string.linkvpn_switching))
                                    withClash {
                                        val o = queryOverride(Clash.OverrideSlot.Session)
                                        o.mode = TunnelState.Mode.Direct
                                        patchOverride(Clash.OverrideSlot.Session, o)
                                    }
                                    startServer()
                                }
                            }

                            MainDesign.Request.OpenModeGlobal ->  withClash {
                                CoroutineScope(Dispatchers.Main).launch {
                                    PreferenceManager.modeName =  TunnelState.Mode.Global.name
                                    LoadingDialog.show(this@MainActivity, getString(R.string.hc_switching))

                                    val names = withClash { queryProxyGroupNames(uiStore.proxyExcludeNotSelectable) }

                                    withClash {
                                        val o = queryOverride(Clash.OverrideSlot.Session)
                                        o.mode = TunnelState.Mode.Global
                                        patchOverride(Clash.OverrideSlot.Session, o)


                                    }
                                    startServer()

                                }
                            }
                            MainDesign.Request.OpenModeRule ->  withClash {

                                CoroutineScope(Dispatchers.Main).launch {
                                    PreferenceManager.modeName =  TunnelState.Mode.Rule.name
                                    LoadingDialog.show(this@MainActivity, getString(R.string.hc_switching))
                                        withClash {
                                            val o = queryOverride(Clash.OverrideSlot.Session)
                                            o.mode = TunnelState.Mode.Rule
                                            patchOverride(Clash.OverrideSlot.Session, o)

                                        }
                                    startServer()

                                }
                            }


                            MainDesign.Request.OpenModeMenu -> {
                                design.OpenModeMenu()
                            }

                            MainDesign.Request.OpenChangeMode -> {
                                design.OpenModeMenu()
                            }

                            MainDesign.Request.OpenModeSheet ->{
                                design.OpenModeSheet()
                            }
                        }
                    }
                    ticker.onReceive {
                        if (clashRunning) {
                            design.fetchTraffic()
                            if (connectedSince > 0) {
                                val sec = (System.currentTimeMillis() - connectedSince) / 1000
                                design.setStatusSub(
                                    getString(R.string.linkvpn_connecting_time, String.format("%02d:%02d", sec / 60, sec % 60))
                                )
                            }
                        }
                        // CONNECTING 15s 超时兜底（授权取消/服务无响应）
                        if (connectingSince > 0 && !clashRunning &&
                            System.currentTimeMillis() - connectingSince > 15_000
                        ) {
                            connectingSince = 0L
                            design.setConnState(MainDesign.ConnState.OFF)
                        }
                    }
                }
            }



        }else{
            val binding = ActivitySplashBinding
                .inflate(this.layoutInflater, this.root, false)

            setContentView(binding.root)

            Handler(Looper.getMainLooper()).postDelayed({
                startActivity(LoginActivity::class.intent)

            }, 1000) // Simulating a network delay
        }

    }

    private suspend fun configRequesting(retryCount: Int = 0){
        val gson = Gson()
        val currentTime = System.currentTimeMillis()
        /*apiService.getConfig().let {
            if (it.isSuccessful) {
                val response: ConfigResponse = it.body()  ?: throw Exception("Response body is null")

                if (response.code == 1 ) {
                    PreferenceManager.saveConfigToPreferences(response)
                    //更新缓存数据
                    PreferenceManager.cache_timestamp = currentTime
                    PreferenceManager.cached_data =  gson.toJson( it.body())
                    println("API Response:  ${gson.toJson( it.body())}")
                    //重新初始化 ApiClint
                    //2 : 获取订阅节点信息
                    performSubscrite()
                }

            } else {
                println("API Error: ${it.errorBody()}")
                configRequesting()
            }


        }
         */

        safeApiCall {apiService.getConfig()}.let {
            if (it !=null){
                if (it.code == 1 ) {
                    PreferenceManager.saveConfigToPreferences(it)
                    //更新缓存数据
                    PreferenceManager.cache_timestamp = currentTime
                    PreferenceManager.cached_data =  gson.toJson( it)
                    println("API Response:  ${it}")
                    //重新初始化 ApiClint
                    //2 : 获取订阅节点信息
                    performSubscrite()
                }
            }else{
                if (retryCount < 3) {
                    configRequesting(retryCount + 1)
                } else {
                    withContext(Dispatchers.Main) {
                        LoadingDialog.hide()
                        showCustomDialog(
                            title = getString(R.string.hc_hint),
                            message = getString(R.string.hc_initialization_failed_please_check),
                            positiveButtonText = getString(R.string.hc_sure),
                            negativeButtonText = "",
                            onPositiveClick = {
                            },
                            onNegativeClick = {
                            }
                        )
                    }
                }
            }

        }
    }

    private fun performSubscrite(){


        val apiServiceApp = ApiClient.retrofit.create(ApiService::class.java)

        //获取 Config 数据
        CoroutineScope(Dispatchers.IO).launch {
            safeApiRequestCall {
                apiServiceApp.getSubscribe(PreferenceManager.loginauthData)}.let {
                withContext(Dispatchers.Main) {
                    LoadingDialog.hide()
                }
                if (it != null &&
                    it.isSuccessful) {
                    println(" performSubscrite : ${it.body()?.data}")
                    subData = it.body()?.data
                    ensureSubscriptionProfile()

                    val gson = Gson()
                    PreferenceManager.cached_userSubscritedata =  gson.toJson( it.body())
                    APIGlobalObject.subData =  it.body()?.data
                    //存储到本地
                    val plainid = it.body()?.data?.plan_id ?: 0
//                    或者检查使用量
                    val guoqi = (it.body()?.data?.u ?: 0) +  (it.body()?.data?.d ?: 0) >  (it.body()?.data?.transfer_enable ?: 0) && (it.body()?.data?.transfer_enable ?: 0) > 0
                    if ( plainid == 0 || guoqi ) {
                        //提示到期
                        //删除所有节点
                        withProfile {
                            var allProfiles = queryAll()
                            println(allProfiles)
                            if (allProfiles.isNotEmpty() && allProfiles.count() > 1){
                                allProfiles.forEach { delete(it.uuid) }
                               //删除所有节点
                            }
                        }

                        //删除所有节点文件

                        withContext(Dispatchers.Main) {
                            showCustomDialog(
                                title = getString(R.string.hc_hint),
                                message = getString(R.string.hc_your_subscription_has_expired_plea),
                                positiveButtonText = getString(R.string.hc_sure),
                                negativeButtonText = getString(R.string.hc_cancel),
                                onPositiveClick = {
                                    // 执行确认操作
                                    startActivity(PlansActivity::class.intent)
                                },
                                onNegativeClick = {
                                    // 执行取消操作
                                }
                            )
                        }

                    }else{
                        //更新本地节点
                        withProfile {
                            var profileActive = queryActive()
                            if (profileActive != null){
                                try {
                                    println(">>>>>>>>> 更新节点订阅地址：${profileActive.uuid}  ${profileActive.source}")
                                    update(profileActive.uuid)
                                }catch (e: Exception){
                                    println(">>>>>>>>> 更新节点订阅地址 catch：${e.message}")
                                }
                                finally {
                                    println(getString(R.string.hc_update_node_subscription_address_c_2))
                                }
                            }

                        }
                    }
                }
            }
        }
    }


    private suspend fun MainDesign.fetch() {
        setClashRunning(clashRunning)

        val state = withClash {
            queryTunnelState()
        }

        println("运行时查询系统mode模式： ${state}")

        val providers = withClash {
            queryProviders()
        }

        if (providers.isNotEmpty()) {
            println("模式providers： ${providers}")
            providers.forEach { println("The element is ${it.name}") }
        }

        setMode(state.mode)
        setHasProviders(providers.isNotEmpty())

        withProfile {
            setProfileName(queryActive()?.name)
            setSelectNodeName(PreferenceManager.displayNodeName(PreferenceManager.selectnodeName))
            setSubscriptionEmpty(queryAll().isEmpty())
        }
    }

    // CONNECTING 起始时间戳（0=非连接中）；ClashStart/Stop 事件与 15s 超时清零
    private var connectingSince = 0L
    private var connectedSince = 0L

    //查询上传速度和下载速度（实时秒速；累计量另由 forwarded 承载）
    private suspend fun MainDesign.fetchTraffic() {
        withClash {
            setUploadedSeep(queryTrafficNow())
            setDownloadedSeep(queryTrafficNow())
        }
    }

    // Import subscription as a File profile WITHOUT starting the tunnel so the node list is
    // browsable/selectable right after login; connect then only starts tun with the chosen node.
    private suspend fun ensureSubscriptionProfile() {
        val sd = subData ?: return
        val suburl = sd.subscribe_url ?: return
        if (sd.plan?.name == null || sd.plan?.id == null) return
        val name = sd.plan?.name ?: "VPN"
        withProfile {
            val active = queryActive()
            if (active != null && active.source == suburl) return@withProfile
            queryAll().forEach { delete(it.uuid) }
            val encodeURL = java.net.URLEncoder.encode(suburl, "utf-8").replace("?", "%3F")
            var newULR = suburl
            if (ApiClientConfig.ConfigNodeURL.length > 3) {
                newULR = ApiClientConfig.ConfigNodeURL + encodeURL
            }
            val flagUrl = suburl + if (suburl.contains("?")) "&flag=clash" else "?flag=clash"
            val yaml = try {
                SubscriptionConverter.convert(SubscriptionConverter.fetch(flagUrl))
                    ?: SubscriptionConverter.convert(SubscriptionConverter.fetch(suburl))
            } catch (e: Exception) {
                println("subscription convert failed: ${e.message}")
                null
            }
            val uuid = if (yaml != null) {
                val u = create(Profile.Type.File, name)
                java.io.File(filesDir, "pending/$u/config.yaml").apply {
                    parentFile?.mkdirs()
                    writeText(yaml)
                }
                patch(u, name, suburl, 0)
                u
            } else {
                create(Profile.Type.Url, name).also { patch(it, name, newULR, 0) }
            }
            commit(uuid, null)
            setActive(queryAll().first { it.uuid == uuid })
        }
    }

    override fun onResume() {
        super.onResume()
        // spec v5: node card mirrors offline picks when returning from the sheet
        CoroutineScope(Dispatchers.Main).launch {
            design?.setSelectNodeName(PreferenceManager.displayNodeName(PreferenceManager.selectnodeName))
        }
    }

    private suspend fun MainDesign.startClash() {

        // upgrade guard: drop stale converter profiles so subscription is re-parsed with current rules
        if (PreferenceManager.forceReimport) {
            withProfile { queryAll().forEach { delete(it.uuid) } }
            PreferenceManager.forceReimport = false
        }

        //删除所有节点
        withProfile {
            var allProfiles = queryAll()
            if (allProfiles.isNotEmpty() && allProfiles.count() > 1){ //删除超过多余的 1 个节点之外的节点
                allProfiles.forEach { delete(it.uuid) }
               //删除所有节点
            }
        }


//        val activeProfile = withProfile { queryActive() }
//        if (activeProfile != null) {
//            android.util.Log.i("activeProfile",">> ${activeProfile.type.name}  ${activeProfile.uuid} ${activeProfile.source} ")
//            showToast(R.string.no_profile_selected, ToastDuration.Long) {
//                setAction(R.string.profiles) {
//                    startActivity(ProfilesActivity::class.intent)
//                }
//            }

//        }
        val activeProfile = withProfile { queryActive() }
        println("当前订阅文件：${activeProfile}")
        if (activeProfile == null ) { //|| !activeProfile.imported

            LoadingDialog.show(this@MainActivity, getString(R.string.hc_requesting_node_data))

           // showToast("正在请求节点数据....", ToastDuration.Long)

            //create(Profile.Type.Url, "VPN")
            withProfile{
                println(">>>>>>>>>${subData}")
                if (subData?.subscribe_url != null && subData?.plan?.name != null && subData?.plan?.id != null) {
                    var suburl = subData?.subscribe_url ?: ""
                    var encodeURL = java.net.URLEncoder.encode(suburl, "utf-8")
                    encodeURL =  encodeURL.replace("?","%3F")
                    var newULR =suburl

                    println(">>>>>>>>> "+suburl)
                    if( ApiClientConfig.ConfigNodeURL.length > 3){
                        newULR = ApiClientConfig.ConfigNodeURL + encodeURL
                    }

                    println(">>>>>>>>> "+newULR)

                    //val uuid: UUID = create(Profile.Type.Url,subData?.plan?.name ?: "VPN",newULR)

                    launch {
                        val name = subData?.plan?.name ?: "VPN"
                        val uuid2 = withProfile {
                            // Hotfix: panel clash converter drops vless-reality (proxies: []),
                            // default format = vless:// links mihomo cannot parse -> normalize client-side.
                            val flagUrl = suburl + if (suburl.contains("?")) "&flag=clash" else "?flag=clash"
                            val yaml = try {
                                SubscriptionConverter.convert(SubscriptionConverter.fetch(flagUrl))
                                    ?: SubscriptionConverter.convert(SubscriptionConverter.fetch(suburl))
                            } catch (e: Exception) {
                                println("subscription convert failed: ${e.message}")
                                null
                            }
                            if (yaml != null) {
                                val uuid = create(Profile.Type.File, name)
                                java.io.File(filesDir, "pending/$uuid/config.yaml").apply {
                                    parentFile?.mkdirs()
                                    writeText(yaml)
                                }
                                patch(uuid, name, suburl, 0)
                                uuid
                            } else {
                                create(Profile.Type.Url, name).also {
                                    patch(it, name, newULR, 0)
                                }
                            }
                        }

                        withProcessing { updateStatus ->
                            withProfile {

                               try {
                                   commit(uuid2) {

                                       launch {
                                           activeProfile()
                                           updateStatus(it)
                                       }
                                   }
                               } catch (e: Exception) {
                                   LoadingDialog.hide()
                                   showExceptionToast(getString(R.string.hc_failed_to_initialize_node_data_ple))

                               }
                                coroutineScope {
                                }
                            }
                        }

                       /* coroutineScope {
                            commit(uuid2) {
                                println(">>>>>>>>>> ${it.progress}  ${it.action}  ${it.args.toString()} ${it} ")
                                if (it.action == FetchStatus.Action.Verifying){
                                    // 在协程中启动 activeProfile 调用

                                    CoroutineScope(Dispatchers.IO).launch {
                                        activeProfile()
                                        //自动开启订阅
                                        startServer()
                                    }
                                }
                            }
                        }*/


                    }




                    /* commit(uuid){
                       println(">> ${it.progress}  ${it.action}  ${it.args.toString()} ")
                        if (it.action == FetchStatus.Action.Verifying){
                            // 在协程中启动 activeProfile 调用
                            CoroutineScope(Dispatchers.IO).launch {
                                activeProfile()
                                //自动开启订阅
                                startServer()
                            }
                        }
                    }*/
                }else{
                    //重新请求网络
                    performSubscrite()
                }

/*
                if (subData == null){
                    withContext(Dispatchers.Main){
                        LoadingDialog.hide()
                    }
                    performSubscrite()
                }else{

                    val plainid =subData?.plan_id  ?: 0
//                    或者检查使用量
                    val guoqi = (subData?.u ?: 0) +  (subData?.d ?: 0) >  (subData?.transfer_enable ?: 0) && (subData?.transfer_enable ?: 0) > 0
                    if ( plainid == 0 || guoqi ) {
                        //提示到期
                        performSubscrite()
                    }
                }

 */



            }

        }else{
//            showToast(R.string.no_profile_selected, ToastDuration.Long) {
//                setAction(R.string.profiles) {
//                    startActivity(ProfilesActivity::class.intent)
//                }
//            }

            println("当前订阅文件>> ${activeProfile.type.name}  ${activeProfile.uuid} ${activeProfile.imported} ")
            withProfile {
                activeProfile.uuid
            }
            startServer()
        }


    }


    suspend fun withProcessing(executeTask: suspend (suspend (FetchStatus) -> Unit) -> Unit) {
        try {


            executeTask {
                    // applyFrom(it)
                    println("applyFrom ${it.progress}  ${it}")
                if (it.action == FetchStatus.Action.Verifying) {
                    //验证通过
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            //选中节点
                            activeProfile()
                            //自动开启订阅
                            startServer()
                        } catch (e: Exception) {
                            println("activeProfile/startServer failed: ${e.message}")
                            withContext(Dispatchers.Main) {
                                LoadingDialog.hide()
                                design?.showExceptionToast(this@MainActivity.getString(R.string.hc_failed_to_initialize_node_data_ple))
                            }
                        }
                    }
                }else{
                    //请求中

                }
            }
        } finally {

        }
    }

    private  suspend fun startServer(){

        //读取配置文件


        val vpnRequest = startClashService()

        try {
            if (vpnRequest != null) {
                val result = startActivityForResult(
                    ActivityResultContracts.StartActivityForResult(),
                    vpnRequest
                )

                if (result.resultCode == RESULT_OK)
                {
                    startClashService()
                    withContext(Dispatchers.Main){
                        LoadingDialog.hide()
                    }
                }



            }

            println("缓存配置模式：${PreferenceManager.modeName}")
            CoroutineScope(Dispatchers.Main).launch {
                // Delay for 3 seconds
                //第一次全部使用全局模式连接

                delay(500)
                withClash {
                    // Query the current mode
                    val override = queryOverride(Clash.OverrideSlot.Session)

                    // 尊重用户选择的三种模式（修复：Direct 曾被回写成 Rule）
                    when (PreferenceManager.modeName) {
                        TunnelState.Mode.Global.name -> override.mode = TunnelState.Mode.Global
                        TunnelState.Mode.Direct.name -> override.mode = TunnelState.Mode.Direct
                        else -> override.mode = TunnelState.Mode.Rule //第一次默认使用智能模式连接
                    }
                    // Apply the new mode`
                    patchOverride(Clash.OverrideSlot.Session, override)
                    //模式切换完毕
                    // Optional: Log or display the current mode for verification
                    println("模式切换 Clash mode is now set to: ${override.mode}")

                    delay(500)
                    //如果切换全局模式，默认 直接主动选择节点 根据缓存来
                    //if (override.mode == TunnelState.Mode.Global){
                        val names =  queryProxyGroupNames(uiStore.proxyExcludeNotSelectable)
                        println(getString(R.string.hc_mode_switching)+names)
                        if ( names.size > 0){
                            var progxys  = queryProxyGroup(names[0], ProxySort.Default)

                            if (progxys.proxies.first().title.length > 0){


                                println("模式切换>>>>>>>>>>>>>: "+progxys.proxies.last())
                                if ( progxys.proxies.size > 2)
                                {

                                    val zutuolist = progxys.proxies.filter { PreferenceManager.isAutoNode(it.title) }
                                    var  autoNode = ""
                                    if (PreferenceManager.selectnodeName.length > 0){
                                        autoNode = if (PreferenceManager.isAutoNode(PreferenceManager.selectnodeName))
                                            (zutuolist.firstOrNull()?.title ?: PreferenceManager.selectnodeName)
                                        else PreferenceManager.selectnodeName

                                    }  else{
                                        if (zutuolist.size > 0){
                                            //说明存在自动选择
                                            autoNode = zutuolist.first().title
                                        }else{
                                            autoNode = progxys.proxies.first().title
                                        }
                                        PreferenceManager.selectnodeName  = autoNode   // progxys.proxies.last().title
                                    }


                                    patchSelector(names.first(),autoNode) // progxys.proxies.last().title

                                    withContext(Dispatchers.Main){
                                        design?.setSelectNodeName(PreferenceManager.selectnodeName)
                                    }
                                }

                            }

                        }

                   // }


                    withContext(Dispatchers.Main){
                        LoadingDialog.hide()
                    }
                }

            }



        } catch (e: Exception) {
            withContext(Dispatchers.Main){
                LoadingDialog.hide()
            }
            //design?.showToast(R.string.unable_to_start_vpn, ToastDuration.Long)
        }


    }


    private suspend fun activeProfile(){
        withProfile {
            // Hotfix guard: imported row lands async after commit; wait instead of throwing on empty.
            var target: com.github.kr328.clash.service.model.Profile? = null
            for (i in 0 until 20) {
                target = queryAll().firstOrNull { it.imported }
                if (target != null) break
                delay(300)
            }
            if (target != null) setActive(target)
            else error("no imported profile after commit")
        }

    }
    private suspend fun queryAppVersionName(): String {
        return withContext(Dispatchers.IO) {
            packageManager.getPackageInfo(packageName, 0).versionName// + "\n" + Bridge.nativeCoreVersion().replace("_", "-")

        }
    }
}