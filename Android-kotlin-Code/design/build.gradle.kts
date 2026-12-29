import java.util.Properties
import java.security.MessageDigest
import java.util.Base64 as JBase64

plugins {
    kotlin("android")
    kotlin("kapt")
    id("com.android.library")
}

// 引导地址构建期注入（bootstrap.properties，仓外 600/gitignore）＋XOR+Base64 混淆：
// 代码仓与 APK 字符串表均无明文服务器域名（DPI 静态分析防护）；缺省文件→空串→运行时错误提示而非崩溃
android {
    defaultConfig {
        val props = Properties()
        val bp = rootProject.file("bootstrap.properties")
        if (bp.exists()) bp.inputStream().use { props.load(it) }
        fun enc(v: String): String {
            if (v.isEmpty()) return ""
            val key = MessageDigest.getInstance("SHA-256")
                .digest("linkvpn-bootstrap-v1".toByteArray()).copyOf(16)
            val b = v.toByteArray()
            val x = ByteArray(b.size) { i -> (b[i].toInt() xor key[i % 16].toInt()).toByte() }
            return JBase64.getEncoder().encodeToString(x)
        }
        buildConfigField("String", "BOOTSTRAP_API", "\"${enc(props.getProperty("bootstrap.api", ""))}\"")
        buildConfigField("String", "BOOTSTRAP_BASE", "\"${enc(props.getProperty("bootstrap.base", ""))}\"")
    }
}

dependencies {


    implementation("com.airbnb.android:lottie:6.5.2")
//    implementation("androidx.cardview:cardview:1.0.0")

    implementation(project(":common"))
    implementation(project(":core"))
    implementation(project(":service"))

    implementation(libs.kotlin.coroutine)
    implementation(libs.androidx.core)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.coordinator)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.viewpager)
    implementation(libs.google.material)


    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.10.0")

    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    implementation("com.github.bumptech.glide:glide:4.16.0")
    kapt("com.github.bumptech.glide:compiler:4.15.1")
    
}
