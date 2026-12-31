# P0 token cross-check（收到 commit `b5fbc75` 后核对）

> 对照基准：`../linkvpn-android-redesign-v2.html` 原型 + `colors_linkvpn_day/night.xml` + `dimens_linkvpn.xml`
> 我的 token 命名是 `linkvpn_*`，你已落地 `lv_*`（更短，OK）——**以后以你的 lv_ 为准**，我的旧文件保留作对照。

## 1. 颜色逐项对照 —— 全部通过 ✓

| 语义 | 我的 token | day 我的 | night 我的 | 你的 lv_ | day 你 | night 你 | 结论 |
|---|---|---|---|---|---|---|---|
| 页面底 | linkvpn_bg | F5F9FF | 070D1B | `lv_bg` | 同 | 同 | ✓ |
| 顶部渐变起色 | linkvpn_bg_top | E3EEFF | 1A2E58 | `lv_bg_gradient_end` | 同 | 同 | ✓（`bg_lv_page` 中：startColor=lv_bg_gradient_end，endColor=lv_bg） |
| 卡片底 | linkvpn_surface | FFFFFF | 101B33 | `lv_card` | 同 | 同 | ✓ |
| 卡片按下 | linkvpn_surface_pressed | F2F6FD | 16233F | `lv_card_hover` | F2F6FD | **14203A** | day ✓；night **确认 #14203A 可用**（与原型 #16233F 差 2 级，屏幕上看不出，不用改） |
| 描边 | linkvpn_stroke | 140E1B33 | 12FFFFFF | `lv_stroke` | 同 | 同 | ✓ |
| 主文字 | linkvpn_text | 0E1B33 | EAF1FF | `lv_text_primary` | 同 | 同 | ✓ |
| 次文字 | linkvpn_text_muted | 5B6C8C | 8A9ABE | `lv_text_secondary` | 同 | 同 | ✓ |
| 弱文字 | linkvpn_text_faint | 8A99B8 | 5E6E92 | `lv_text_muted` | 同 | 同 | ✓ ⚠ **语义注意**：你的 `muted` = 我的 `faint`；你的 `secondary` = 我的 `muted`。别用混 |
| 主蓝 | linkvpn_accent | 2F7BF6 | 3BA8FF | `lv_blue` | 同 | 同 | ✓ |
| 青 | linkvpn_accent_cyan | 39D2FF | 4BE3FF | `lv_cyan` | **0E9BB5** | 4BE3FF | night ✓；day **确认 #0E9BB5**：只用于图标/大号强调（≥18sp bold 或图形），对 #F5F9FF 对比 ≈3.1:1 → 不写小号正文；小字用 `lv_selected_text`（1E66D0） |
| 已连接 | linkvpn_connected | 0B9C82 | 5CF0D2 | `lv_connected` | 0B9C82 | 3EE8C5 | ✓（night 用 3EE8C5 统一环/点/文字，对比足够） |
| 渐变起/止 | linkvpn_grad_start/end | 39D2FF / 2F7BF6 | 同 | `lv_grad_start/end` | 同 | 同 | ✓ |
| 离线环 | linkvpn_ring_off_start/end | DEE8F7 / C6D4EB | 2B3654 / 1A2338 | `lv_ring_idle_start/end` | 同 | 同 | ✓ |
| 环内芯 | linkvpn_core_start/end | FFFFFF / EEF4FD | 1D2B4C / 0A1224 | `lv_ring_core_start/end` | 同 | 同 | ✓ |
| 选中底/字 | linkvpn_accent_soft / accent_ink | 1F2F7BF6 / 1E66D0 | 2E3BA8FF / 8FD0FF | `lv_selected_bg/text` | 同 | 同 | ✓ |
| 主背景别名 | — | — | — | `color_main_bg` 移入 day/night | F5F9FF | 070D1B | ✓ 干净（#2A2A2A 已除） |

## 2. P0 缺的 color（P1/P2/P3 要用）→ 已出 `colors_brand_additions_day.xml` / `colors_brand_additions_night.xml`

追加进 `colors_brand.xml`（day / night 各 20 个）：

`lv_stroke_strong` `lv_selected_stroke` `lv_icon` `lv_node_icon_bg` `lv_link` `lv_on_accent`
`lv_chip_bg` `lv_chip_bg_pressed` `lv_seg_bg` `lv_field_bg` `lv_field_bg_focus` `lv_field_border` `lv_field_border_focus` `lv_checkbox_border`
`lv_ad_start` `lv_ad_end` `lv_ad_tag_bg`
`lv_status_dot` `lv_ring_c1` `lv_ring_c3`

> `lv_ring_c1`(#3EE8C5) / `lv_ring_c3`(#4A7CFF) 两主题相同；sweep 第 2 色用 `lv_grad_start`(#39D2FF)。

## 3. dimens 对照

P0 的 15 个 lv_ dimen 与我的原型值 **全部一致 ✓**（20/12/52/16/14/15/208/12/40/36/36/10/120/52/26）。

P1/P2/P3 还要用的 34 个（卡片内边距、字号、状态标题、速率、分段内衬、广告标签、登录页等）→ `dimens_lv_additions.xml`，追加即可。

## 4. themes 核对

- `values-v23/themes.xml` 与 `values-v27/themes.xml` 里 `AppThemeLight` 已 `windowLightStatusBar=true`、`AppThemeDark=false` ✓ —— P0 不用再动。base 里新加的 `statusBarColor=@color/lv_bg` 实际会被 v23 的 `transparent` 覆盖（minSdk 24），无害。
- ⚠ 回归提醒：`AppThemeLight` 的 `colorControlNormal` / `android:textColor` 改成 `lv_text_primary`（深色字）后，**其它旧页面**（设置中心 / 节点选择弹层 / 日志 / 关于）在 light 下的控件颜色会跟着变，P4 全量回归时扫一眼。

## 5. drawables：请用 `drawables_lv/`（17 个，lv_ 命名，直接拷）

我上一轮的 `drawables/` 用的是 `linkvpn_*` 引用，作废；这轮已按你的 lv_ 命名重出 **`drawables_lv/`**：

| 文件 | 用途 |
|---|---|
| `bg_lv_page.xml` | 页面渐变底（lv_bg_gradient_end → lv_bg） |
| `bg_lv_card.xml` / `bg_lv_card_ripple.xml` | 卡片（16dp 圆角 + 描边）/ 可点卡片 ripple |
| `bg_lv_segment_container.xml` / `bg_lv_segment_selected.xml` | 分段外框 / 选中项 |
| `bg_lv_field.xml` | 输入框 selector（聚焦青描边） |
| `bg_lv_ad_card.xml` / `bg_lv_ad_tag.xml` | 广告卡渐变底 / 「广告」小标签 |
| `bg_lv_button.xml` | 登录主按钮渐变（angle=315） |
| `bg_lv_pill.xml` | 「去订阅」胶囊 |
| `bg_lv_icon_btn.xml` | 顶栏 36dp 圆钮（ripple + oval lv_chip_bg） |
| `bg_lv_node_icon_tile.xml` | 节点卡 40dp 图标方底 |
| `ic_lv_power.xml` `ic_lv_globe.xml` `ic_lv_headset.xml` `ic_lv_menu.xml` `ic_lv_chevron_right.xml` | 5 个 24 视口 vector |

## 6. Banner 占位图

`banners/linkvpn_banner_placeholder_{1,2,3}.png` —— 1280×480（4× of 320×120dp，圆角由 CardView 裁），3 张：深海军蓝 / 青蓝渐变 / 夜蓝。
要放 `design/src/main/res/drawable-nodpi/` 就叫什么名，说一声我改；或你直接改名用。

## 7. 结论

P0 **通过**：两处推导值（light `lv_cyan=#0E9BB5`、dark `lv_card_hover=#14203A`）**确认可用**，无需改值。
P1 开工前把 additions 两份颜色 + dimens 追加进去、`drawables_lv/` 拷进 `res/drawable/` 就行。详细布局结构见 `IMPLEMENTATION-v2.md` §2。
