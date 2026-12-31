# P1 物料截图评审（commit 5001bc2 后）

> 设计师 · 2026-12-30 · 截图在 `screens/current-*.png`

## 一、这批截图本身的问题

| 文件 | 实际内容 | 问题 |
|---|---|---|
| `current-main-connected.png` | **选择节点**页 | 不是主界面（md5 与 `current-node-sheet.png` 不同，但画面是同一页） |
| `current-node-sheet.png` | 选择节点页 ✓ | 可用 |
| `current-settings-override.png` | **和 node-sheet 一模一样**（md5 相同） | Override 页没截到 |
| `current-settings-app.png` | **工单表单**（请输入工单标题/内容/提交，顶栏标题 App） | 见 bug ① |
| `current-settings-network.png` | **工单表单**（顶栏标题 Network） | 见 bug ① |
| `current-settings-meta.png` | Meta Features ✓ | 可用 |
| `current-settings-center.png` | Settings 列表页（App/Network/Override/Meta Features）✓ | 可用（不是 ProfileActivity 的「设置中心」） |

**缺**：主界面·已连接（新）、Override 设置页、ProfileActivity 设置中心（新）

## 二、发现 2 个真 bug

### ① App / Network 设置页显示成了「工单表单」
`design_settings_common.xml`（`AppSettingsDesign` 与 `NetworkSettingsDesign` 共用）里混进了工单控件：
`gondan_subText`、`gondan_subContent`、`gongdan_button` 还带一个 80dp 空白 TextView，并且
`scroll_root` 的 `layout_height="0dp"`、`content` 的 `layout_height="0dp"` → `binding.content.addView(screen.root)` 添加的设置项**完全不可见**。
对照干净的 `design_settings_meta_feature.xml`：`scroll_root` / `content` 都是 `wrap_content`。
**修法**：删掉 `design_settings_common.xml` 里 gongdan 那坨（TextView + 2 个 EditText + Button），`scroll_root` 和 `content` 的 `layout_height` 改 `wrap_content`（照 meta_feature 的写法）。

### ② 节点选择页（ProxyActivity）深色主题下还是浅色底
`design_proxy.xml` 根用 `@drawable/gradient_background`（#f5f5f5）→ 深色主题下整页是白的。

## 三、剩余绿色顶栏 —— 改一个地方全搞定

- 所有子页的绿色顶栏来自 **`ActivityBarLayout` → `R.drawable.gradient_background_navi`**（#93E379 → #45B160，angle 0）。
- 箭头/标题颜色写死在 `common_activity_bar.xml`：`app:tint="@color/white"`、`android:textColor="@android:color/white"`。
- **修法（一次覆盖全部子页）**：
  - `gradient_background_navi.xml` → 渐变 `@color/lv_bg_gradient_end` → `@color/lv_bg`（和主界面 `bg_lv_page` 同一个渐变）
  - `common_activity_bar.xml` 的 arrow tint / title color → `@color/lv_text_primary`（day 深蓝 / night 浅蓝自动切换）
- 另一个全局浅底：`gradient_background.xml`（#f5f5f5）被 10+ 页面根引用（activity_profile、design_proxy、activity_base_list、design_settings_common、activity_configorder、activity_submitorder、common_recycler_list、activity_h5webview、activity_invitation…）。深色主题下这些页面都会是浅底 → 建议统一换 `@drawable/bg_lv_page` 或 `@color/lv_bg`；改后逐页看一眼字色/卡片色（有些页面靠白底）。

## 四、对剩余页面的设计方向（下一批，等主界面 P1 定稿）

| 页面 | 现状（截图） | 设计方向 |
|---|---|---|
| Settings 列表（App/Network/Override/Meta Features） | 绿色顶栏，4 行裸图标+英文文字，无分隔无卡片 | 渐变顶栏+新 activity bar；4 行改成卡片式行：44dp 圆角图标底 + 标题 15sp/650 + 副标题 12sp muted + chevron；行高 64dp；分组标题可省 |
| Meta Features | 深色底 ✓，蓝色分组标题（Settings / Sniffer Setting），每项「标题 20sp-ish + 子行 Do not modify」，密排无分隔线 | 分组标题 12sp muted；每组一张卡（16dp 圆角），行：标题 15sp/650 + 当前值 13sp muted 右侧；行间 1dp 分隔；顶部 reset 图标保留 |
| 节点选择（ProxyActivity） | 绿顶栏+浅底；一行：彩色图标 + SG-R443（20sp）/ Vless（14sp）+ 信号条 + 0ms 绿字；无选中态 | 渐变底；每行一张卡或一张大卡内多行：名称 15sp/650 + 协议 chip 12sp + 延迟 pill（<150ms 绿 / 高延迟 橙 / 超时 灰）；当前选中 accent 描边 + ✓；「自动选择」置顶 |
| 工单表单（现在就是 App/Network 看到的那页） | 两个默认 EditText + #6495ED 蓝按钮 | 复用登录页字段样式（bg_lv_field / 52dp / 14dp 圆角）+ 渐变主按钮 + 标题 |

## 五、确认好的部分

- Settings 列表页背景已是深色（P0 的 lv_bg 生效了），只剩顶栏绿色。
- Meta Features / 选择节点 的深色底不一致（前者 dark ✓，后者浅底）——同上 ②。
