# LinkVPN Android · 页面对照表（修改前 / 修改后）

> 设计师 · 2026-12-30 · 图在 `screens/`，原型在 `linkvpn-android-redesign-v2.html`（主界面/登录）与 `linkvpn-settings-center-v3.html`（设置中心）

## 一、逐页对照

| # | 页面 | 修改前（真机现状） | 修改后（提案） | 状态 |
|---|---|---|---|---|
| 1 | **主界面·已连接** | `#2A2A2A` 平灰底；顶部 180dp 随机配图 banner；200dp 绿色 Lottie 圆钮 + 白字「点击断开」；`Running`（英文）；「Rule Mode →」一行；「当前节点」卡；底部绿色弧（`BottomArcGradientView`） | 深海军蓝渐变底；208dp 电光青蓝 conic 环 + 柔光呼吸；「已连接 ●」+「已加密 · 连接 00:12:34」；节点卡常驻；**新增速率卡** ↑上传/↓下载；智能/全局/直连**三段控件**；banner 降 120dp 移到底部；无绿弧 | 原型 v2 ✔ · P1/P2 实施中 |
| 2 | **主界面·未连接** | 白底黑字 Lottie 圆钮「点击连接」；`Stopped`；节点行隐藏 → 大片空白；绿弧 | 低饱和蓝灰环 +「未连接」「点击上方按钮，一键开启保护」；节点卡仍可点；模式三段常驻；速率卡隐藏；底部广告位 | 原型 v2 ✔ · P1 实施中 |
| 3 | **主界面·空订阅**（无 profile） | 同未连接 + 节点区完全空白 | 节点卡换成引导卡：「订阅状态 · 还没有订阅」+ 渐变胶囊「去订阅」→ PlansActivity | 原型 v2 ✔ · P1 |
| 4 | **主界面·连接中** | **无此状态** | 环变淡 + 90° 弧旋转 +「正在连接…」+ 禁重复点；`ClashStart/Stop` 收敛，取消/15s 回退 | 规范已出（`tokens/connection_ring_view_spec.md`）· P2 |
| 5 | **登录页** | 纯白底；160dp 白底方块 logo；20sp 黑标题；默认输入框；`#6495ED` 蓝按钮；系统 Checkbox；底部 © | 深蓝渐变 + 92dp 透明 logo + 柔光；22sp 标题；52dp 输入框（聚焦青描边）；52dp 渐变主按钮；自绘 17dp 复选框；密码眼睛/注册/页脚沿用 | 原型 v2 ✔ · P3 |
| 6 | **设置中心**（菜单 ≡ → ProfileActivity） | 绿色渐变顶栏；20/24sp 大字账号；订阅卡；「已用 0.28GB / 总计 **10737418240GB**」（未格式化 bug）；黑色实心六宫格图标；`#4A90E2` 实心「退出登录」 | 渐变底 + 返回钮 + 18sp 标题；48dp 渐变头像 + 15sp 邮箱；「长期有效」胶囊 + 已用/共 10 GB + 6dp 进度条；44dp 圆角底 + 电光线稿图标；危险色幽灵「退出登录」；版本行 | 原型 v3 ✔ · 待排期（P1 后） |
| 7 | **模式选择弹层**（`bottom_sheet_layout`） | 绿字「智能模式(推荐)」+ 分隔线 +「全局模式 (代理所有流量)」（**无直连**） | **取消弹层** → 由主界面三段分段控件取代（智能/全局/直连常驻可见） | 随主界面 v2 · P1 |
| 8 | 节点选择页（ProxyActivity） | 绿顶栏 + 浅底 + 裸行（彩色图标 + 名称 + 0ms 绿字）；无选中态 | 渐变底 + 返回/标题/测速圆钮；「自动选择」置顶卡（accent 描边 ✓）；节点行：40dp 信号图标底 + 名称 15sp/650 + 协议 chip + 「地区·端口」+ 延迟 pill（绿/橙/超时） | 原型 v4 ✔ · 待排期 |
| 9 | 设置页（应用 / 网络 / 覆写 / Meta 功能） | 绿顶栏；Settings 列表 4 行裸文字；Meta 页双行密排；**App/Network 两页显示成工单表单**（`design_settings_common.xml` 残留工单控件 + 0dp 高度 bug） | 设置列表 → 卡片行（44dp 图标底 + 标题 + 副标题 + chevron）；Meta → 分组卡片 + 值右对齐；工单表单 → 登录页字段样式 | 原型 v4 ✔ · 待排期 |
| 9b | 工单表单（NewGongdan） | 两个默认 EditText + `#6495ED` 蓝按钮 | 52dp 输入框 + 150dp 文本域（bg_lv_field）+ 52dp 渐变按钮 | 原型 v4 ✔ · 待排期 |
| 10 | 购买订阅 / 订单 / 邀请 / 工单 / 帮助 / 日志 / 关于 / 配置页 | 未看未设计 | — | 未开始 |

### 对应图片（`screens/`）

| 页面 | 修改前 | 修改后 |
|---|---|---|
| 主界面·已连接 | `before-main-connected.png` | `after-main-connected-v2.png`（浅色 `after-main-connected-light-v2.png`） |
| 主界面·未连接 | `before-main-stopped.png` | `after-main-stopped-v2.png` |
| 主界面·空订阅 | `before-main-stopped.png` | `after-main-empty-v2.png` |
| 登录页 | `before-login.png` | `after-login-v2.png`（浅色 `after-login-light-v2.png`） |
| 设置中心 | `before-settings-center.png` | `after-settings-center-v3.png`（浅色 `after-settings-center-light-v3.png`） |

## 二、模式（智能 / 全局 / 直连）与自定义

- 核心支持三态：`TunnelState.Mode.Direct / Global / Rule`；`MainActivity` 有 `OpenModeDirect / OpenModeGlobal / OpenModeRule` 三个分支，均写 `PreferenceManager.modeName` + patch Session override。
- 现状 UI：主界面「Rule Mode →」行（连接后才有）→ `bottom_sheet_layout` 只有「智能 / 全局」两项；三按钮 `mode_selection` 在 `design_main.xml` 里 `visibility="gone"` 且从未显示 → **直连只能从代码进入，用户点不到**。
- ⚠ **bug（P2 必须修）**：`MainActivity.kt` ~691–696 连接块写死 `if (modeName == Global) Global else Rule` → 直连选择在下次连接被改回智能模式；应为 `when(modeName)` 三分支。另外 `OpenModeDirect` 分支没有 `LoadingDialog("正在切换中...")` / `startServer()`，与 Global/Rule 不一致。
- 自定义：模式本身不可自定义（固定三值，规则来自订阅配置）。可自定义的是：设置 → 应用（自动重启、深色模式）、设置 → 网络（访问控制模式+名单、路由系统流量、绕过私有网络、DNS 劫持、IPv6、系统代理、TUN stack 等）、设置 → 覆写（端口/认证/TUN 等 override + 重置）、设置 → Meta 功能（统一延迟、geodata 模式、TCP 并发、进程查找、Sniffer 等）、节点选择页、访问控制页。
- 已看过：主界面（两态）、登录页、设置中心（截图）；仅读代码/布局：模式弹层、设置页四子页、其余页面。

## 三、已知 bug 清单

1. `MainActivity` 连接块只认 Global/Rule，Direct 被覆盖（P2 修，做直连分段时一起）。
2. 设置中心订阅总量显示 `10737418240GB`（原始字节未格式化，应为 10 GB）。
3. 英文 locale 下主界面混排英文（`Running / Stopped / Rule Mode`）：`values/strings.xml` 是英文、`values-zh` 才是中文（P4 统一）。
4. `OpenModeDirect` 分支缺 LoadingDialog/startServer，与其余两模式行为不一致。
