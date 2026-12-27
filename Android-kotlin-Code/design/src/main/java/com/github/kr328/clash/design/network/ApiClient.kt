package com.github.kr328.clash.network

import android.content.Context
import com.github.kr328.clash.design.PreferenceManager
import com.github.kr328.clash.design.BuildConfig
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit


object ApiClient {
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    // Lazy initialization of configURL
    private val configURL: String
        get() {
            val url = PreferenceManager.baseURL
            return if (url.isNullOrEmpty()) {
                "https://tunnel.kunmetis.io/" // Default fallback URL to prevent crash
            } else {
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    "https://$url"
                } else {
                    url
                }
            }
        }


    // Retrofit initialization
    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(configURL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(okHttpClient)
            .build()
    }
}

object ApiClientConfig {
        // 2026-12: vungles.com 引导地址已失效（返回"站点建设中"页），切换到 Xboard 面板的引导配置
        // TODO(轮换): 工程师给匿名新域名后替换默认值并做混淆(拆分/XOR)，消除明文常量（Geedge 静态分析头号目标）
        private const val DefaultBootstrap = "https://tunnel.kunmetis.io/api/" // 现引导地址，本轮不变
//    private const val ConfigURL = "https://vungles.com/api/test/" // 旧地址（已失效）
//    private const val ConfigURL = "https://uuvpn.oss-cn-hongkong.aliyuncs.com/api/test/" // BASE 请求配置文件地址 见说明文档

        /** debug 构建允许加密覆写（联调/测试包）；release 恒用默认，覆写值不生效 */
        val configURL: String
            get() {
                if (BuildConfig.DEBUG) {
                    val ov = PreferenceManager.bootstrapOverride
                    if (ov.isNotEmpty()) return if (ov.endsWith("/")) ov else "$ov/"
                }
                return DefaultBootstrap
            }
    //这个链接主要是为了配置转化，一般有的订阅地址被墙之后国内无法访问，这里就是了防止被墙，使用我们的香港服务器进行顶级域名防护
    //const val ConfigNodeURL = "https://api.xxxx.com/api/parseyamlclash.php?target=clashmeta&url=" //通过香港服务器转接一次Clash转化的订阅地址
    const val ConfigNodeURL = ""

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    @Volatile private var cachedUrl: String? = null
    @Volatile private var cachedRetrofit: Retrofit? = null

    /** 按当前 configURL 缓存 Retrofit；覆写变化时重建（联调免重启进程） */
    val retrofit: Retrofit
        get() {
            val url = configURL
            cachedRetrofit?.let { if (cachedUrl == url) return it }
            return synchronized(this) {
                if (cachedRetrofit == null || cachedUrl != url) {
                    cachedUrl = url
                    cachedRetrofit = Retrofit.Builder()
                        .baseUrl(url)
                        .addConverterFactory(GsonConverterFactory.create())
                        .client(okHttpClient)
                        .build()
                }
                cachedRetrofit!!
            }
        }
}
