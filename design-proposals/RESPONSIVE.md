# LinkVPN 响应式 / 多屏适配规范（v1）

> 设计师 · 2026-12-30 · 配套：`linkvpn-responsive-v3.html`（四尺寸预览）、`tokens/responsive/*.xml`

## 0. 目标

同一套 XML 布局 + 资源限定符（`sw` 桶），支持从 **320dp 小屏到 600dp+ 平板**；**不写第二套 layout**（不搞 layout-sw600dp 复制文件），只改 dimens 数值 + 内容列限宽。

## 1. 现状问题（P1 之前要解决）

| 问题 | 位置 |
|---|---|
| 全工程**没有任何** `values-sw*dp*` 限定符 | `design/src/main/res/` |
| `design_main.xml` 硬编码大量 dp：50dp 边距 ×7、200/250dp Lottie、180dp banner、25dp 图标 | 布局里 `/build` 之外的写死值 |
| 登录页 `activity_login.xml` 是固定 `LinearLayout`（无 ScrollView）→ 小屏 / 大字体 + 软键盘会裁切 | `design/src/main/res/layout/activity_login.xml` |
| 主界面 manifest 未锁竖屏 | `app/src/main/AndroidManifest.xml` |

主界面本身有 `ScrollView` ✓，竖向能滚；问题在**横向尺度和字号**不会随屏宽变。

## 2. 断点（Android `smallestWidth` 桶）

| 桶 | 判定 | 设备举例 |
|---|---|---|
| 小屏（基线） | `< 360dp` | 320dp 老设备 / 折叠外屏 |
| 常见 | `360–399dp` | 大多数国产/中端机（原来 P0 的值就是按这档定的） |
| 大屏手机 | `400–599dp` | Pixel 7a（411dp，当前测试机）、大屏/新机 |
| 平板 | `≥ 600dp` | 平板 / 折叠展开 |

> Android 的 `sw` 限定符只能表达「≥ X」，不能表达「< X」。
> 所以做法：**`values/dimens.xml` 改成小屏基线**，再用 `values-sw360dp/`、`values-sw400dp/`、`values-sw600dp/` 把大屏"还原/放大"。

## 3. 数值表（只需覆盖这 13 个 dimens，其余不变）

| dimen | 320dp（base） | 360dp | 400dp | 600dp+ |
|---|---|---|---|---|
| `lv_page_h_margin` | 16dp | 20dp | 20dp | 24dp |
| `lv_ring_size` | 184dp | 208dp | 224dp | 240dp |
| `lv_ring_width` | 11dp | 12dp | 13dp | 14dp |
| `lv_ring_icon` | 42dp | 46dp | 50dp | 54dp |
| `lv_ring_label` | 13sp | 14sp | 14sp | 15sp |
| `lv_status_title` | 21sp | 22sp | 24sp | 26sp |
| `lv_status_sub` | 13sp | 13sp | 13sp | 14sp |
| `lv_banner_h` | 108dp | 120dp | 132dp | 140dp |
| `lv_logo` | 24dp | 26dp | 26dp | 30dp |
| `lv_brand_name` | 16sp | 17sp | 17sp | 19sp |
| `lv_login_pad_h` | 20dp | 24dp | 24dp | 32dp |
| `lv_login_logo` | 80dp | 92dp | 100dp | 104dp |
| `lv_hero_margin_top`（新） | 8dp | 14dp | 18dp | 20dp |
| `lv_content_max_width`（新） | 400dp | 400dp | 420dp | 480dp |
| `lv_segment_h` / `lv_segment_text` | 36dp / 13sp | 同 | 同 | 40dp / 14sp |
| `lv_toolbar_h` / `lv_top_btn` / `lv_top_btn_icon` | 52 / 36 / 18 | 同 | 同 | 56 / 40 / 20 |
| `lv_card_gap` / `lv_card_pad_v` / `lv_card_pad_h` | 12 / 13 / 15 | 同 | 同 | 14 / 15 / 18 |
| `lv_input_h` / `lv_button_h` | 52 / 52 | 同 | 同 | 56 / 56 |

文件：
- `tokens/responsive/values_base_small_changes.xml` → 改 `values/dimens.xml` 里对应的 12 个值 + 新增 2 个 dimen
- `tokens/responsive/values-sw360dp_dimens.xml` → 新建 `design/src/main/res/values-sw360dp/dimens.xml`
- `tokens/responsive/values-sw400dp_dimens.xml` → 新建 `.../values-sw400dp/dimens.xml`
- `tokens/responsive/values-sw600dp_dimens.xml` → 新建 `.../values-sw600dp/dimens.xml`

## 4. 布局要配合改的地方

### 4.1 内容列限宽（平板居中、大屏不拉满）

主界面/登录页/设置中心套一层 ConstraintLayout 内容列：

```xml
<LinearLayout
    android:layout_width="0dp"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    app:layout_constraintWidth_percent="1"
    app:layout_constraintWidth_max="@dimen/lv_content_max_width"
    app:layout_constraintStart_toStartOf="parent"
    app:layout_constraintEnd_toEndOf="parent" />
```
（父容器为 ConstraintLayout 时；若父是 ScrollView>LinearLayout，可继续用 Weight + 居中 wrapper，或把根换成 ConstraintLayout + ScrollView 包住。）

### 4.2 圆环 / 图标自动缩放

- `ConnectionRingView` 用 `layout_width/height = @dimen/lv_ring_size` 驱动，View 内部按 `min(w,h)` 算几何（`D = min(w,h); R = (D−stroke)/2; coreR = D/2 − stroke`）→ **自动随屏幕缩放**，不需要改代码。
- 环里的 power 图标 `@dimen/lv_ring_icon`；环里文字 `@dimen/lv_ring_label`。
- 顶栏圆钮：**视觉 36dp（`@dimen/lv_top_btn`），点击热区补到 48dp**（外层 FrameLayout 或 `minWidth/minHeight + padding`），保证触控达标（现在原型 36dp 触区偏小）。

### 4.3 文字与字号缩放（系统 fontScale）

- 全部用 `sp`（已如此）；文本容器 **不要写死 height**：用 `wrap_content` + `minHeight`，否则系统字号 1.3× 会裁切。
- 分段控件三个按钮（"智能模式/全局模式/直连模式"）在 320dp + 1.3× 可能挤：`app:autoSizeTextType="uniform"`（MaterialButton 支持）或 `android:maxLines="1"` + `autoSize`。
- 状态标题/副标题在 320dp 下已按 21/13sp 处理。

### 4.4 ScrollView 与 insets

- 主界面已有 ScrollView（保留 `clipToPadding=false` + 底部 padding 用 nav inset）。
- **登录页 & 设置中心要补 ScrollView**（现在登录页是固定 LinearLayout）。
- 平板 / 横屏：内容列限宽已居中；纵向上 ScrollView 兜底。

### 4.5 方向

- **手机锁竖屏**：`MainActivity` / `LoginActivity` / `ProfileActivity` 在 manifest 加 `android:screenOrientation="portrait"`（现在没锁，旋转后布局未适配）。
- 平板（`sw600dp`）可允许横屏 —— 若要做到"平板可旋转"，用 `values-sw600dp/bools.xml` + `requestedOrientation` 判断；本轮先保证「手机锁竖屏 + 平板居中列」，平板横屏的专门排版后续再说。

### 4.6 广告 banner 图

- banner 图 1280×480（8:3）；`ImageView` 用 `scaleType="centerCrop"`。
- 600dp 桶 banner 是 480×140dp（3.43:1）→ centerCrop 会裁上下；**图的重要信息放中间 70% 安全区**（占位图 1-3 已按此留白）。

## 5. 验证方法（不用买设备，adb 改 density 模拟）

测试机 Pixel 7a：1080×2400 @420dpi = **411×914dp**（本机 Lenovo 1080×2400 @420dpi 同）。

```bash
adb shell wm density 480   # → 360 × 800 dp（常见桶）
adb shell wm density 540   # → 320 × 711 dp（小屏桶；此时 sw 桶走 base）
adb shell wm density 288   # → 600 × 1333 dp（平板桶；像素会虚，只看布局）
adb shell wm density reset # 还原 420（411×914）
```
（改完等系统 reload，或切一次后台/重进 Activity；**这些命令改设备显示状态，请在回归窗口内由 dev 执行，设计师不碰设备**。）

另外：`设置 → 显示 → 字体大小` 调到最大（≈1.3×）再看一遍。

## 6. 验收矩阵

| 宽×高 | 桶 | 主题 | 字体 |
|---|---|---|---|
| 320×568 / 320×711 | base | dark / light | 1.0 / 1.3 |
| 360×640 / 360×800 | sw360 | dark / light | 1.0 / 1.3 |
| 411×914 | sw400 | dark / light | 1.0 / 1.3 |
| 600×960 / 800×1280 | sw600 | dark / light | 1.0 / 1.3 |

每个桶至少截：**主界面（已连接/未连接）+ 登录页**；设置中心做后补。
重点看：无横向溢出、无文字裁切、环不溢出屏幕、分段控件不换行、平板内容列居中、banner 不被裁掉关键内容。

## 7. 实施顺序

P1 主界面一起把上面 dimens 落地（+ `lv_content_max_width` / `lv_hero_margin_top` 两个新 dimen）→ P3 登录页沿用 → 设置中心做时沿用同一套（不改断点）。
