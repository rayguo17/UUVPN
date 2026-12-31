# ConnectionRingView · 自定义 View spec（替代 Lottie 连接按钮）

- **文件**：`design/src/main/java/com/github/kr328/clash/design/view/ConnectionRingView.kt`
- **目的**：替代 `connection_button` 上那个 Lottie 动画（`51a05581.json` / `1d2a0fe5.json`）。同一 commit 里删这两个 json；Lottie 依赖保留（礼物/声波动画别页在用）。
- **尺寸**：`@dimen/linkvpn_ring_size` = 208dp × 208dp，环宽 `@dimen/linkvpn_ring_stroke` = 12dp。

## 1. 布局用法（design_main.xml 里替换原 Lottie）

```xml
<FrameLayout
    android:id="@+id/connection_button_wrap"
    android:layout_width="@dimen/linkvpn_ring_size"
    android:layout_height="@dimen/linkvpn_ring_size"
    android:layout_gravity="center_horizontal"
    android:layout_marginTop="14dp">

    <com.github.kr328.clash.design.view.ConnectionRingView
        android:id="@+id/connection_button"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:clickable="true"
        android:focusable="true"
        android:onClick="@{() -> self.request(Request.ToggleStatus)}" />

    <LinearLayout
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center"
        android:gravity="center_horizontal"
        android:orientation="vertical"
        android:importantForAccessibility="no">

        <ImageView
            android:id="@+id/connection_icon"
            android:layout_width="46dp"
            android:layout_height="46dp"
            android:src="@drawable/ic_linkvpn_power"
            app:tint="@color/linkvpn_text_muted" />

        <TextView
            android:id="@+id/connection_button_text"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="8dp"
            android:textSize="14sp"
            android:textStyle="bold"
            android:textColor="@color/linkvpn_text_muted"
            android:text="@string/linkvpn_tap_to_connect" />
    </LinearLayout>
</FrameLayout>
```

> 图标 + 文案留在布局里（不画在 View 内），i18n / 无障碍 / 字号缩放都省事；`connection_button_text` id 沿用，MainDesign 里现有引用不用改名。

## 2. State（`RingState`）

```kotlin
enum class RingState { OFF, CONNECTING, ON }
var state: RingState = RingState.OFF   // setter 触发重建 Paint + 动画
```

| State | 环 | 内芯 | 图标 / 文字颜色 | 动效 |
|---|---|---|---|---|
| OFF | 线性渐变 `linkvpn_ring_off_start → linkvpn_ring_off_end`（约 160°） | 径向 `linkvpn_core_start → linkvpn_core_end` | `linkvpn_text_muted`；文案「点击连接」 | 无 |
| ON | **SweepGradient**：`[ring_connected_1, ring_connected_2, ring_connected_3, ring_connected_1]`，positions `[0, .33, .66, 1]`，整体 `canvas.rotate(200f, cx, cy)`，360° 闭合 | 同 OFF | `linkvpn_connected_ink`；文案「点击断开」 | 外发光呼吸 + 轻微 scale |
| CONNECTING | 单色 `accent` @ 50% alpha 的 90° 弧，绕圆心 **1.1s/圈** 线性旋转 | 同 OFF | `linkvpn_accent_ink`；文案「正在连接…」 | 旋转；**禁用点击** |

## 3. 绘制细节（px = dp × density）

- `D = min(w, h)`；`S = 12dp`；环半径 `R = (D − S) / 2`；圆心 `(cx, cy) = (D/2, D/2)`。
- 环：`Paint(STROKE)`，`strokeWidth = S`，`strokeCap = BUTT`（ON 的 sweep 是整圆）；OFF 用 `LinearGradient(D*0.1, D*0.05, D*0.9, D*0.95, [ring_off_start, ring_off_end], null, CLAMP)`。
- ON 的 **SweepGradient**：`SweepGradient(cx, cy, intArrayOf(c1,c2,c3,c1), floatArrayOf(0f,.33f,.66f,1f))` 构造后调用 `shader.setLocalMatrix(Matrix().apply { setRotate(200f, cx, cy) })`（Android 的 SweepGradient 从 3 点钟方向起，0° 在右；rotate 200° 让青绿起点落在左下，方向与原型一致）。
- 外发光：环 Paint `setShadowLayer(24dp, 0f, 0f, colorWithAlpha(0x4D, ring_connected_2))`，并 `setLayerType(LAYER_TYPE_SOFTWARE, null)`（`onDetachedFromWindow` 时不会泄漏）。**只 ON 时开**；OFF/CONNECTING 关掉。
- 内芯：`RadialGradient(cx, cy − coreR * 0.4f, coreR * 1.05f, [core_start, core_end], null, CLAMP)`，`coreR = D/2 − S`（即 92dp）。用 `Paint(FILL)` 画圆。
- ON 内芯可加一点点内圈光晕（可选）：`Paint(STROKE)` 内缘 `colorWithAlpha(0x1A, ring_connected_1)`；没有也行，原型里很淡。
- 图标/文字是布局里的子 View，View 不需要画字。

## 4. 动效

**ON 呼吸（2.8s 一循环）**
```kotlin
ValueAnimator.ofFloat(0f, 1f).apply {
    duration = 1400
    repeatCount = ValueAnimator.INFINITE
    repeatMode = ValueAnimator.REVERSE
    interpolator = AccelerateDecelerateInterpolator()
    addUpdateListener { v ->
        val t = v.animatedValue as Float
        glowAlpha = lerp(0.55f, 1.0f, t)     // shadow 层 alpha
        breathScale = lerp(1.0f, 1.03f, t)   // 环整体扩 0.03（用 canvas.scale 绕圆心）
        invalidate()
    }
    start()
}
```

**CONNECTING 旋转**
```kotlin
ValueAnimator.ofFloat(0f, 360f).apply {
    duration = 1100; repeatCount = ValueAnimator.INFINITE
    interpolator = LinearInterpolator()
    addUpdateListener { v -> angle = v.animatedValue as Float; invalidate() }
    start()
}
```

**降级（省电/关闭动画）**：`ValueAnimator.areAnimatorsEnabled()` 为 false（API 26+；minSdk 24 用 `Settings.Global.getFloat(ANIMATOR_DURATION_SCALE, 1f) == 0f`）→ ON 只画静态渐变环 + 固定 glow，不跑呼吸；CONNECTING 保留旋转也可停，改为静态半透明环（跟着 `ClashStart/ClashStop` 很快收敛，问题不大）。

**释放**：`onDetachedFromWindow()` 里 `animator?.cancel()`；`setState` 切换时先 cancel 旧 animator 再建新 Paint。

## 5. MainDesign / MainActivity 接线

现有 `setClashRunning(running: Boolean)` 扩展成三态（或者加一个 `setConnecting()`）：

```kotlin
// MainDesign
fun setConnState(state: ConnState) {   // OFF / CONNECTING / ON
    withContext(Dispatchers.Main) {
        binding.connectionButton.state = when (state) {
            OFF -> RingState.OFF
            CONNECTING -> RingState.CONNECTING
            ON -> RingState.ON
        }
        val on = state == ON
        binding.connectionButtonText.text = context.getString(when (state) {
            ON -> R.string.linkvpn_tap_to_disconnect
            CONNECTING -> R.string.linkvpn_connecting
            OFF -> R.string.linkvpn_tap_to_connect
        })
        binding.connectionButtonText.setTextColor(ContextCompat.getColor(context,
            when (state) {
                ON -> R.color.linkvpn_connected_ink
                CONNECTING -> R.color.linkvpn_accent_ink
                OFF -> R.color.linkvpn_text_muted
            }))
        binding.connectionIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context,
            when (state) {
                ON -> R.color.linkvpn_connected_ink
                CONNECTING -> R.color.linkvpn_accent_ink
                OFF -> R.color.linkvpn_text_muted
            })))
        binding.connectionButton.isClickable = state != CONNECTING
        binding.connectionButton.isEnabled = state != CONNECTING
        binding.serverSelection.visibility = if (on) View.VISIBLE else View.GONE  // 沿用原逻辑
        binding.trafficStats.visibility = if (on) View.VISIBLE else View.GONE     // 速率卡（P2 新增）
    }
}
```

**连接中状态（按你同意的流程）**
1. `ToggleStatus` 点击（当前 OFF）→ 立即 `design.setConnState(CONNECTING)`（环变暗 + 「正在连接…」+ 禁点）。
2. `Events.ClashStart` → `setConnState(ON)`；`Events.ClashStop` / VPN 授权取消 → `setConnState(OFF)`；15s 超时 `select` 分支兜底 → `setConnState(OFF)`（可复用现有 `ticker` / `delay`）。
3. `ActivityStart/ServiceRecreated/ProfileLoaded` 等事件仍按原样 `design.fetch()` 刷新为 ON/OFF。

## 6. 文案（strings，先给 key，P4 统一搬）

| key | zh | en |
|---|---|---|
| linkvpn_tap_to_connect | 点击连接 | Tap to connect |
| linkvpn_tap_to_disconnect | 点击断开 | Tap to disconnect |
| linkvpn_connecting | 正在连接… | Connecting… |
