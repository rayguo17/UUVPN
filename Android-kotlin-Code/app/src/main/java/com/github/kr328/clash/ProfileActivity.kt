package com.github.kr328.clash
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PersistableBundle
import androidx.appcompat.app.AppCompatActivity
import com.github.kr328.clash.common.util.intent
import com.github.kr328.clash.common.util.ticker
import com.github.kr328.clash.core.bridge.Bridge
import com.github.kr328.clash.design.MainDesign
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.design.ProfileDesign
import com.github.kr328.clash.design.ui.ToastDuration
import com.github.kr328.clash.design.util.showCustomDialog
import com.github.kr328.clash.util.stopClashService
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.utity.LoadingDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit


class ProfileActivity  : BaseActivity<ProfileDesign>()  {

    private suspend fun queryAppVersionName(): String {
        return withContext(Dispatchers.IO) {
            packageManager.getPackageInfo(packageName, 0).versionName //+ "\n" + Bridge.nativeCoreVersion().replace("_", "-")

        }
    }

    override suspend fun main() {

        PreferenceManager.init(this)

        val design = ProfileDesign(this)
        setContentDesign(design)

        design.requestdataDisible()

        val ticker = ticker(TimeUnit.SECONDS.toMillis(1))
        design.queryVersion(queryAppVersionName())
        while (isActive) {
            select<Unit> {
                events.onReceive {
                    println("events  : " + it.name)
                }
                design.requests.onReceive {
                    println("requests  : " + it.name)
                    when (it) {

                        ProfileDesign.Request.OpenBuyPlan -> startActivity(PlansActivity::class.intent)
                        ProfileDesign.Request.OpenMyOrders -> startActivity(MyOrdersActivity::class.intent)
                        ProfileDesign.Request.OpenMyBlance -> startActivity(SubmitOrderActivity::class.intent)
                        ProfileDesign.Request.OpenMyInvites ->startActivity(InvitationActivity::class.intent)
                        ProfileDesign.Request.OpenCustomView ->{ startActivity(H5WebActivity::class.intent) }
                            /*try {


                                withContext(Dispatchers.Main) {
                                    val intent = Intent(Intent.ACTION_VIEW)
                                    intent.addCategory(Intent.CATEGORY_BROWSABLE);
                                    intent.setData(Uri.parse(PreferenceManager.getConfigFromPreferences(this@ProfileActivity)?.telegramurl))
                                    startActivity(intent)
                                }
                            } catch (e: Exception) {
                                design.showToast(getString(R.string.hc_there_is_currently_no_browser_inst),ToastDuration.Long)

                            } */

                        ProfileDesign.Request.OpenSettingsList ->
                            startActivity(SettingsActivity::class.intent)
                        ProfileDesign.Request.OpenLogout -> {
                            showCustomDialog(
                                title = getString(R.string.hc_hint),
                                message = getString(R.string.hc_are_you_sure_you_want_to_exit),
                                positiveButtonText = getString(R.string.hc_sure),
                                negativeButtonText = getString(R.string.hc_cancel),
                                onPositiveClick = {
                                    LoadingDialog.show(this@ProfileActivity, getString(R.string.hc_exiting))
                                    // 执行确认操作
                                    stopClashService()
                                    // 清理缓存，清除节点信息，切换界面
                                    launch {
                                        withProfile {
                                            var allProfiles = queryAll()
                                            println(allProfiles)
                                            if (allProfiles.isNotEmpty() && allProfiles.count() > 0) {
                                                allProfiles.forEach {
                                                    delete(it.uuid)
                                                    println("删除节点：${it.source}")
                                                }
                                                //删除所有节点
                                            }
                                        }
                                    }
                                    PreferenceManager.clearData()

                                    //2s 后执行
// 在协程作用域中执行
                                    GlobalScope.launch(Dispatchers.Main) {
                                        delay(2000)  // 协程延迟2000毫秒（2秒）
                                        println(getString(R.string.hc_delayed_execution_in_coroutines))
                                        LoadingDialog.hide()
                                        startActivity(LoginActivity::class.intent)
                                        finish()

                                    }

                                },
                                onNegativeClick = {
                                    // 执行取消操作
                                }
                            )

                        }
                        ProfileDesign.Request.OpenGSettings -> {
                            //查看是否有更新
                            design.showToast(getString(R.string.hc_the_current_version_is_the_latest),ToastDuration.Long)
                        }//  startActivity(NetworkSettingsActivity::class.intent)
                        ProfileDesign.Request.OpenMyGongdan ->startActivity(GongdanActivity::class.intent)
                        ProfileDesign.Request.OpenCustomViewIPtest -> startActivity(H5WebActivity::class.intent.putExtra("url","https://ipcelou.com"))
                        ProfileDesign.Request.OpenCustomViewSpeed ->  startActivity(H5WebActivity::class.intent.putExtra("url","https://fast.com/"))
                    }
                }
            }
        }
    }

}
