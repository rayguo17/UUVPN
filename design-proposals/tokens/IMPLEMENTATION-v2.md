# LinkVPN Android v2 实现交接（设计师 → android_dev）

对应原型：`../linkvpn-android-redesign-v2.html`（状态与数值都对齐，可点圆钮切状态、右上切深浅主题）

## 0. 文件清单（全在 `design-proposals/tokens/`）

| 文件 | 去处 |
|---|---|
| `colors_linkvpn_day.xml` | 全部 `<color name="linkvpn_*">` 追加进 `design/src/main/res/values/colors.xml` |
| `colors_linkvpn_night.xml` | 新建 `design/src/main/res/values-night/colors.xml`（整文件；资源限定符自动覆盖 day） |
| `dimens_linkvpn.xml` | 全部 `<dimen name="linkvpn_*">` 追加进 `design/src/main/res/values/dimens.xml` |
| `drawables/*.xml` | 复制到 `design/src/main/res/drawable/`（17 个） |
| `connection_ring_view_spec.md` | 新建 `design/.../design/view/ConnectionRingView.kt` + 布局改法 + MainDesign 三态接线 |
| `banners/linkvpn_banner_placeholder_{1,2,3}.png` | 本地兜底广告图，`design/src/main/res/drawable-nodpi/`（1280×480，4x）或按 ImageSlider 的现有取图方式接入 |

---

## 1. P0 · tokens / 主题

- **颜色**：统一 `linkvpn_*` 前缀，**不动现有 `color_*`**（其它页面不受影响）。alpha 用 `#AARRGGBB`。
- **双主题机制不变**：现有 `values/themes.xml` → AppThemeLight、`values-night/themes.xml` → AppThemeDark 已跟随系统；我们只在 `values/` 与 `values-night/` 放同名 `linkvpn_*`，自动切换。
- **检查**：`AppThemeLight` 下 `android:windowLightStatusBar` 应为 `true`（深色图标），`AppThemeDark` 为 `false`（浅色图标）；否则浅色主题状态栏文字会看不见。原型里 day 主题是 深蓝文字 / night 是白字。
- **页面背景**：`design_main.xml` 根 `CoordinatorLayout` 的 `android:background="@color/color_main_bg"` → `@drawable/bg_linkvpn_page`（top `#E3EEFF`→ `#F5F9FF`（day）/ `#1A2E58`→`#070D1B`（night）线性渐变；如果想要原型的「顶部径向光」，可在 `MainDesign` 里给 root 加一个 `RadialGradientDrawable`，非必须）。
- 字体：沿用系统 Roboto / Noto Sans SC，不引入新字体。

## 2. P1 · 主布局（design_main.xml）目标结构

```
CoordinatorLayout (bg=@drawable/bg_linkvpn_page)
└ ScrollView (scrollbars=none)
  └ LinearLayout vertical (paddingTop=@self.surface.insets.top, clipToPadding=false)
    ├─ 顶栏 row 52dp（水平，paddingH 16dp，marginTop 4dp）
    │    ├ [brand] ImageView 26dp @drawable/linkvpn_logo（或 linkvpn-splash-logo）
    │    │         + TextView "LinkVPN" 17sp bold letterSpacing .2px
    │    ├ Space weight=1
    │    ├ [客服] 36dp 圆钮：bg=@drawable/bg_linkvpn_icon_btn(圆)，icon=@drawable/ic_linkvpn_headset 18dp tint=@color/linkvpn_icon
    │    │        onClick → Request.OpenSettingsKEFU（沿用）
    │    └ [菜单] 36dp 圆钮：icon=@drawable/ic_linkvpn_menu → Request.OpenSettingsDIY（沿用）
    ├─ Hero（居中，marginTop 14dp）
    │    ├ FrameLayout 208×208 ← ConnectionRingView（见 ring spec §1；id 保留 connection_button）
    │    └ status row（居中）：View 8dp 圆点 @color/linkvpn_status_dot（仅 ON 可见）
    │          + TextView connection_status：22sp/bold，已连接=@color/linkvpn_text，未连接=@color/linkvpn_text
    │          + TextView connection_status_sub：13sp @color/linkvpn_text_muted（新 id）
    ├─ stack（paddingH 20dp，marginTop 20dp，gap 12dp）
    │    ├ 节点卡（id 保留 server_selection）：bg=@drawable/bg_linkvpn_card_ripple（或 bg_linkvpn_card + foreground ripple）
    │    │     高 ≈ 66dp（paddingV 13dp, paddingH 15dp）；左 40dp 圆角方底 tile（@drawable/bg_linkvpn_node_icon_tile, 12dp 圆角, solid @color/linkvpn_node_ic_bg, icon @drawable/ic_linkvpn_globe 20dp tint @color/linkvpn_node_ic）
    │    │     文本 2 行：k 12sp @color/linkvpn_text_muted「当前节点」/ v 15sp bold @color/linkvpn_text（selectnodeName）
    │    │     右 chevron 18dp tint @color/linkvpn_text_faint
    │    │     ⚠ 改为**未连接也显示**（原 visibility 只 connected 显示）
    │    ├ 空订阅卡（新 id server_selection_empty，同一位置替换）：边框 @color/linkvpn_accent_stroke，
    │    │     icon tile 用 accent；k「订阅状态」/ v「还没有订阅」@color/linkvpn_node_ic；右侧 胶囊 TextView「去订阅」
    │    │     （bg @drawable/bg_linkvpn_pill，padding 6dp×12dp，12sp bold，textColor @color/linkvpn_on_accent）→ PlansActivity
    │    ├ 速率卡（新 id traffic_stats_card，仅 connected 可见）：bg @drawable/bg_linkvpn_card
    │    │     水平 2 列，中间 1dp @color/linkvpn_stroke 分隔；列内：k 12sp muted（↑ 上传 / ↓ 下载 + 小箭头 12dp tint ring_connected_1 / ring_connected_2）
    │    │     v：18sp bold tabular（fontFeatureSettings="tnum"）+ 11.5sp muted「MB/s」
    │    └ 模式分段（新 id mode_seg）：容器 bg=@drawable/bg_linkvpn_segment_container padding 4dp 高 40dp
    │         3 × TextView/Button 高 36dp，选中 bg=@drawable/bg_linkvpn_segment_selected textColor=@color/linkvpn_accent_ink，未选 transparent + @color/linkvpn_text_muted
    │         文案 智能模式 / 全局模式 / 直连模式（现有 string），13sp bold
    └─ 底部广告位（原 cardViewad_banner + ad_banner + tab_layout 整块移到这里，删掉原顶部那份）
          高 120dp（原 180dp），marginH 20dp，圆角 16dp（CardView app:cardCornerRadius=@dimen/linkvpn_banner_radius / 或 bg_linkvpn_ad_card）
          ViewPager2 id 保留 ad_banner（match_parent × 120dp）+ TabLayout 指示器（缩小点、tabBackground 换成 @color/linkvpn_text_faint/选中 accent）
          「广告」小标签（可选）：TextView bg=@drawable/bg_linkvpn_ad_tag 10sp @color/linkvpn_text_muted，右上角 10dp
```

**要删的**：`design_main.xml` 里的 `BottomArcGradientView` 整块（`RelativeLayout` 696–707 行）；想删就一起删了 `BottomArcGradientView.kt`。
**保留的入口语义**：`connection_button`（ToggleStatus）、`server_selection`（OpenProxy）、`ad_banner`、`tab_layout`、`menu_button`（改到顶栏右侧，OpenSettingsDIY）、KEFU（OpenSettingsKEFU）。

> 顶栏那对 36dp 圆钮的底用 `@drawable/bg_linkvpn_icon_btn`（已出）；节点卡图标 tile 用 `@drawable/bg_linkvpn_node_icon_tile`（已出）。也可以直接用 `MaterialCardView` + cardBackgroundColor/cardCornerRadius 省掉 drawable。

## 3. P2 · 行为接线

### 3.1 速率卡（修你发现的 bug）
- 现状：`MainActivity.fetchTraffic()` 把 `queryTrafficTotal()`（累计量）喂给 `setUploadedSeep/setDownloadedSeep`。
- 改：ticker 1s 内取 `Clash.queryTrafficNow()`（照 `DynamicNotificationModule` 的取法）→ `Traffic.trafficUpload()/trafficDownload()` 格式化 → 后缀 `/s` → 两个 setter → `upVal/downVal`。
- 累计量继续用 `queryTrafficTotal()`：可选「本次流量」小字一行（`forwarded`）。原型里没做这行，先把实时速率做对。
- 展示值：`18sp bold` + 单位 `11.5sp` 的 `MB/s`；数字用 `fontFeatureSettings="tnum"`。
- 未连接：整卡隐藏（原 `traffic_stats` 的 visibility 逻辑照搬）。

### 3.2 连接中 / 三态
按 `connection_ring_view_spec.md` §5：
`ToggleStatus` 未运行 → `CONNECTING`（环降饱和旋转 + 「正在连接…」+ 禁用点击）→ `Events.ClashStart` 收敛 ON；`ClashStop` / 授权取消 / 15s 超时 → OFF。

### 3.3 空订阅态
- 触发：`withProfile { queryAll() }` 为空 / `selectnodeName` 为 null 时（你截图里的状态）。
- 节点卡换成 `server_selection_empty`（订阅引导卡），点它 → `PlansActivity`（或现有订阅入口）。
- 速率卡隐藏；连接钮、模式分段、广告位不变。

### 3.4 模式分段
- 三段 = 现有 `Request.OpenModeRule / OpenModeGlobal / OpenModeDirect`（原 `OpenModeSheet` 弹层可保留给别处或删）。
- 选中态由 `binding.mode` 决定：`Rule Mode/智能模式` → 智能；`Global Mode/全局模式` → 全局；`Direct Mode/直连模式` → 直连。

## 4. P3 · 登录页（activity_login.xml）

- 根：`background=@drawable/bg_linkvpn_page`，`paddingHorizontal=@dimen/linkvpn_login_padding_h`（24dp），vertical。
- Logo：`login_logoImage` 160dp → **92dp**，去掉白底方块（透明 logo 直接落底上）；加 `RadialGradient` 柔光可选（原型的 `::before` 光晕）。
- 标题 `login_welcomeText`：22sp / bold / @color/linkvpn_text，marginTop 14dp；副 `login_subText`：13sp @color/linkvpn_text_muted。
- 输入框（`login_emailEditText` / `login_passwordEditText`）：`background=@drawable/bg_linkvpn_field`，height `@dimen/linkvpn_field_height` 52dp，`paddingH=14dp`，`textSize=15sp`，`textColor=@color/linkvpn_text`，`textColorHint=@color/linkvpn_text_faint`，`drawableTint=@color/linkvpn_text_faint`，`drawablePadding=10dp`，marginBottom 12dp；icon 18dp。
- 眼睛按钮：沿用 `togglePasswordVisibility`，图标 tint @color/linkvpn_text_faint，34dp 触区。
- 协议行：自绘 17dp 圆角 5dp 方框（@dimen/linkvpn_checkbox，border @color/linkvpn_cb_border；选中 → `bg_linkvpn_button` + 白勾），文案 12sp @color/linkvpn_text_muted，链接 @color/linkvpn_link。
- 主按钮 `login_loginButton`：`background=@drawable/bg_linkvpn_button`，height 52dp，圆角 15dp，`textColor=@color/linkvpn_on_accent`，16sp bold，`letterSpacing=0.12`（≈2px），无 `backgroundTint`（原来 `@color/blue_gradient` 干掉），android:stateListAnimator 可保留/置空，加 8dp 投影可选。
- 注册链接：13sp，前缀 muted + 「立即注册」@color/linkvpn_link。
- 页脚 `login_footerText`：11sp @color/linkvpn_text_faint。
- 整页垂直方向用 Spacer 把块居中（原型：`login-head margin-top:auto`、`login-foot margin-top:auto`）。

## 5. P4 · 文案（先给 key，你搬的时候用 / 我也可以直接出 strings diff）

| key | zh | en |
|---|---|---|
| linkvpn_tap_to_connect | 点击连接 | Tap to connect |
| linkvpn_tap_to_disconnect | 点击断开 | Tap to disconnect |
| linkvpn_connecting | 正在连接… | Connecting… |
| linkvpn_connecting_time | 已加密 · 连接 %1$s | Encrypted · %1$s |
| linkvpn_tap_to_protect | 点击上方按钮，一键开启保护 | Tap the button to start protection |
| linkvpn_upload / linkvpn_download | 上传 / 下载 | Upload / Download |
| linkvpn_current_node | 当前节点 | Current node |
| linkvpn_subscription | 订阅状态 | Subscription |
| linkvpn_no_subscription | 还没有订阅 | No subscription yet |
| linkvpn_go_subscribe | 去订阅 | Subscribe |
| linkvpn_route_mode | 路由模式 | Routing mode |
| linkvpn_ad | 广告 | Ad |
| linkvpn_welcome | 欢迎使用 LinkVPN | Welcome to LinkVPN |
| linkvpn_login_sub | 全球网络加速，注册即享免费试用 | Global acceleration. Free trial on sign-up. |
| linkvpn_agree_prefix | 我已阅读并同意 | I have read and agree to |
| linkvpn_privacy | 《隐私政策》 | Privacy Policy |
| linkvpn_terms | 《用户协议》 | Terms of Service |
| linkvpn_login | 登 录 | Sign in |
| linkvpn_no_account | 还没有账户？ | New here? |
| linkvpn_register_now | 立即注册 | Create account |
| linkvpn_footer | © 2026 · LinkVPN | © 2026 · LinkVPN |

## 6. 验收截图清单（回归时发我对比）

1. 深色：已连接 / 未连接 / 空订阅 / 连接中（4 张）
2. 浅色：同上 4 张
3. 登录页：深色 + 浅色（2 张）

我这边有对应的 1:1 原型图：`../screens/after-*-v2.png` / `after-*-light-v2.png`。
