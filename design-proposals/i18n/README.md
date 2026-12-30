# LinkVPN i18n · 字符串总表 & 应用内语言切换

> 设计师 · 2026-12-30

## 1. 交付文件（`design-proposals/i18n/`）

| 文件 | 用途 |
|---|---|
| **`strings.json`** | **主表**（类 JSON 的 key→{en, zh, my}）：`strings[key] = {en, zh, my, src, note}` |
| **`strings_table.csv`** | 同一份数据的 CSV（Excel / Sheets 可直接打开改） |
| **`strings-review.html`** | 可搜索/筛选的核对页（key、中文、English、မြန်မာ，含 src 标签） |
| `_raw_inventory.json` | 原始提取（en/zh 资源 + 硬编码出现位置） |
| `_trans_cache.json` | 翻译缓存（脚本重跑用） |

## 2. 规模

- 总计 **516** 条：
  - **290** 条来自 existing `design/values/strings.xml`（key 原样保留，含 P1 的 24 个 `linkvpn_*`）
  - **226** 条来自硬编码（layout 69 + Kotlin 160 去重后），新 key 前缀 `hc_`，按英文自动 slug（如 `hc_confirm`、`hc_welcome_to_linkvpn`）；**key 可以改名**，改完脚本重跑即可
- 语言列：**en / zh / my**
  - en：资源原值；硬编码的中文先机翻成 en
  - zh：`values-zh` 原值；缺的 23 个用 en→zh 机翻补上（在 note 里标了）
  - my：**Google Translate 初稿**（有 zh 的从 zh→my，否则 en→my；占位符 ${…}/%s 已做保护）

## 3. 需要人工核对的点（翻译初稿的坑）

1. **按钮词**：`Cancel` → 机翻 `မလုပ်တော့`（更像"算了"）；建议统一为 `ပယ်ဖျက်မည်` 或 `မလုပ်တော့ပါ`
2. **Override（覆写）** → 机翻 `ထပ်ရေးပါ။`（像"重新写"）；建议改为 `Override`（保留英文）或 `အစားထိုးခြင်း`
3. **术语要统一**：节点 / 订阅 / 套餐 / 流量 / 工单 / 智能模式 …
4. **占位符**：`%s`、`%1$s`、`${response.code()}` 已保护，但请抽查 `format_*` / `linkvpn_connecting_time` 这类
5. **长文本**：缅文字形堆叠，横向长度约比中文长 30–50% → 分段控件「智能模式/全局模式/直连模式」和底部按钮可能撑爆，保持 `autoSizeTextType="uniform"`；文本容器不要写死高度
6. **不要翻的**：LinkVPN、VLESS/Trojan、TUN、DNS、URL、HTTP 等（脚本里已白名单跳过一批，`hc_*` 里的短英文若发现被翻了请标回）

### 建议 gloss（先在表里按这个统一，再人工改）

| 中文 | 建议 my | 备注 |
|---|---|---|
| LinkVPN | LinkVPN | 不译 |
| 节点 | ဆာဗာ | server 的说法，缅甸用户更常用 |
| 订阅 | စာရင်းသွင်းမှု | |
| 套餐 | အစီအစဉ် | plan |
| 流量 | ဒေတာ | |
| 邀请 | ဖိတ်ကြားမှု | |
| 工单 | တင်ပြချက် | ticket/反馈 |
| 客服 | ဝန်ဆောင်မှု | |
| 智能模式 | စည်းမျဉ်းအရ | Rule 语义；也可保留 "Rule" |
| 全局模式 | အားလုံး | 也可保留 "Global" |
| 直连模式 | တိုက်ရိုက် | Direct |
| 已连接 | ချိတ်ဆက်ထားသည် | |
| 未连接 | ချိတ်ဆက်မထားပါ | |
| 点击连接 | ချိတ်ဆက်ရန် နှိပ်ပါ။ | |
| 点击断开 | အဆက်ဖြတ်ရန် နှိပ်ပါ။ | |

## 4. 应用内语言切换（设计 + 实现）

### UI（已加进 v4 原型：设置列表）

- 设置列表（SettingsActivity）顶部加一行：`🌐 语言` — 右侧当前值（`跟随系统` / `简体中文` / `English` / `မြန်မာ`）+ chevron
- 点击弹 **单选底部弹层**：标题「语言」，4 个选项（跟随系统 / 简体中文 / English / မြန်မာ），当前选中打 ✓ → 选完立即生效（Activity recreate）

### 实现（AppCompat 1.6.1 已满足）

```kotlin
// 选择某语言
AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("zh-CN"))   // 或 "en", "my"
// 跟随系统
AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
```

- 语言代码：简体 `zh-CN`（或 `zh`）、英文 `en`、缅语 `my`
- AppCompat 1.6 会持久化（`AppCompatDelegate` 自动存储），并在下次启动/重建时生效；不需要再自己 setDefault/new Configuration
- Android 13+ 想在系统「应用语言」里出现：新建 `res/xml/locales_config.xml` + manifest `android:localeConfig="@xml/locales_config"`：
  ```xml
  <locale-config xmlns:android="http://schemas.android.com/apk/res/android">
      <locale android:name="en"/><locale android:name="zh"/><locale android:name="my"/>
  </locale-config>
  ```
- 检查现有 activity 的 `configChanges="uiMode"`：`setApplicationLocales` 会导致 Activity recreate，确认不依赖状态保存的页面没问题（MainActivity 有事件循环，重建时重新 fetch 即可）
- **资源目录**：`values-my/strings.xml`（缅语）、`values-zh/strings.xml`（已有，需补 23 key）、`values/strings.xml`（en 默认）
- 默认策略：未选择过 → 跟随系统；系统缅甸语 → 直接走 `values-my`（Android 自动匹配）

### 上线顺序建议

1. 人工核对完 `strings.json`（或在 CSV 里改）
2. 我/脚本生成 `values-my/strings.xml`、补全 `values-zh/strings.xml`、把 `hc_*` 的 key 一并整理成 `strings.xml` 里的正式 key
3. 开发：`setApplicationLocales` + 设置语言行 + `locales_config`；用 `hc_*` 替换硬编码引用
4. 回归：3 语言 × 深/浅 × 关键页

## 5. 一键重跑

- `strings.json` 是唯一真源；改了「my」之后告诉我，我把 Android 资源 XML 生成出来（`values/values-zh/values-my`）。
