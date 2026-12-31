# LinkVPN v2 设计交付包（给 android_dev）

> 设计师 · 2026-12-30 · 对应原型 `../linkvpn-android-redesign-v2.html`
> **P0 已落地（commit b5fbc75）** → 见 `CROSSCHECK-P0.md`（逐项核对 + 确认 + 补充 token）

## 先看这两份

1. `CROSSCHECK-P0.md` —— P0 核对结论：**通过**；两处推导值（`lv_cyan` light=#0E9BB5、`lv_card_hover` dark=#14203A）**确认可用**；列出 P1 前要补的 20 个 color + 34 个 dimen。
2. `IMPLEMENTATION-v2.md` —— P1 主布局目标结构（含 id 映射）、P2 行为接线、P3 登录页改法、文案 key 表、验收截图清单。

## 文件清单（以 `lv_` 命名 = 与仓库现有 `colors_brand.xml` 对齐）

| 文件 | 去处 |
|---|---|
| `colors_brand_additions_day.xml`（22 个） | 追加进 `design/.../values/colors_brand.xml` |
| `colors_brand_additions_night.xml`（22 个） | 追加进 `design/.../values-night/colors_brand.xml` |
| `dimens_lv_additions.xml`（34 个） | 追加进 `values/dimens.xml` |
| `drawables_lv/*.xml`（17 个，**用这套**） | 复制到 `design/src/main/res/drawable/` |
| `connection_ring_view_spec.md` | ConnectionRingView.kt + 三态接线（含 MainDesign 伪码） |
| `banners/linkvpn_banner_placeholder_{1,2,3}.png` | 1280×480 品牌兜底 banner（`banners.html` 可重出） |
| `banners.html` | 占位图源文件 |

旧文件（**作废，仅对照**）：`colors_linkvpn_day/night.xml`、`dimens_linkvpn.xml`、`drawables/`（linkvpn_* 命名）。

## 响应式（多尺寸）

- 规范：`../RESPONSIVE.md`（断点 320/360/400/600dp、数值表、布局配合、adb 模拟命令、验收矩阵）
- `responsive/values_base_small_changes.xml`（改 values/dimens.xml 小屏基线）
- `responsive/values-sw360dp_dimens.xml` / `values-sw400dp_dimens.xml` / `values-sw600dp_dimens.xml`（新建 res/values-sw*dp/dimens.xml）
- 预览：`../linkvpn-responsive-v3.html`（`../screens/responsive-v3.png`）
- 新增 2 个 dimen：`lv_content_max_width`、`lv_hero_margin_top`

## 后续页面

- 设置中心 v3 原型：`../linkvpn-settings-center-v3.html`（渲染图 `../screens/after-settings-center-v3.png` / `-light-v3.png`；对照 `before-settings-center.png`）——主界面 P1 定稿后做，含 2 个新 token：`lv_danger` / `lv_danger_bg`（已加进 additions 文件）。里面标了一个数据 bug：订阅总量「10737418240GB」是原始字节没格式化（= 10 GB）。
- 子页 v4 原型：`../linkvpn-subpages-v4.html`（4 个 tab：设置列表 / Meta 功能 / 节点选择 / 工单；图 `../screens/after-sub-*-v4.png`、`-light-v4.png`）。评审发现见 `../REVIEW-5001bc2-screens.md`。

## 校验

全部 XML 可解析；追加色 day/night 各 22 个键完全一致；`drawables_lv` 里 `@color` / `@dimen` 引用（含仓库已提交的 lv_*）无缺失。

## 关键点（详见 CROSSCHECK-P0.md）

- `lv_text_secondary` = 原型的 muted；`lv_text_muted` = 原型的 faint —— 别用混
- `lv_cyan`(light #0E9BB5) 只用于图标 / ≥18sp bold 强调（对 #F5F9FF ≈3.1:1），小字用 `lv_selected_text`
- `bg_lv_page`：startColor=`lv_bg_gradient_end` → endColor=`lv_bg`
- `lv_ring_c1`/`lv_ring_c3` 两主题相同；sweep 中色用 `lv_grad_start`
- 要保留的 id：`connection_button` `connection_button_text` `connection_status` `server_selection` `ad_banner` `tab_layout` `menu_button`
