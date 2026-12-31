# i18n 审计（2026-12-30）

## 1. 现状

| 项 | 结论 |
|---|---|
| 跟随系统语言 | ✅ 靠 Android 资源机制自动；**代码里没有任何** `setApplicationLocales` / `Locale.setDefault` / `localeConfig` |
| 应用内切换语言 | ❌ 没有入口、没有设置项、没有 per-app language（Android 13 系统设置里也不会出现） |
| design 模块（主 UI） | 只有 `values/`（**默认英文**）+ `values-zh/`（简体中文） |
| service 模块（通知） | `values` + `ja` / `ko` / `ru` / `zh` / `zh-rHK` / `zh-rTW`（上游 Clash 遗留） |
| app 模块 | 只有 values / values-night（无 strings） |
| 系统语言 = 中文 | → `values-zh` 简体 |
| 系统语言 = 英文 / 其他所有语言 | → 默认英文 |
| 系统语言 = 繁体中文（zh-TW / zh-HK） | → 落 `values-zh`（简体，没做繁体） |

## 2. 缺口（为什么"支持了但不完整"）

### 2.1 硬编码中文 392 行 / 65 个文件（英文系统下仍是中文）
Top 文件：
- `design/.../network/ApiService.kt` 35 行、`adapter/ServerListAdapter.kt` 31 行、`app/.../MainActivity.kt` 31 行、`SubmitOrderViewDesign.kt` 20、`InvitationDesign.kt` 17、`activity_profile.xml` 16、`ConfigOrderDesign.kt` 15、`activity_item_subscription.xml` 12、`activity_register.xml` 10、`ProfileActivity.kt` 10、`TicketDetailActivity.kt` 10、`ProfileDesign.kt` 9、`activity_invitation.xml` 9、`LoginActivity.kt` 9、`MainDesign.kt` 8 …
- 典型可见处：登录页（欢迎使用 LinkVPN / 全球网络加速 / 同意《隐私政策》）、注册页、设置中心（账号信息/我的订阅/退出登录…）、工单、订阅/订单、Loading（"正在切换中..."）、Toast/错误提示
- 结果：英文系统下这些页面仍是中文；中文系统下这些本来就是中文 → **表面看"中文没问题"，一换成英文就混排**

### 2.2 `values-zh` 比默认（en）少 23 个 key → 中文系统下这些显示英文
`allow_origins` `allow_private_network` `animation_running` `animation_stopped` `clash_meta_core_url` `clash_meta_wiki_url` `clash_wiki_url` `download_traffic` `external_controller` `external_controller_tls` `geoip_url` `geosite_url` `import_asn_file` `meta_github_url` `mmdb_url` `no_traffic` `raw_cn` `secret` `tun_stack_gvisor` `tun_stack_mixed` `tun_stack_mode` `tun_stack_system` `upload_traffic`
（反过来 `values-zh` 多 1 个 `clash_wiki`）

### 2.3 服务端数据语言
节点名（「自动选择」）、订阅套餐名等来自服务端/配置 → 跟随系统切不了；产品上可接受（数据），或服务端按 `Accept-Language` 下发。

## 3. 已经做好的

- P1 新增 24 个 `linkvpn_*` 主界面 key：`values`(en) + `values-zh`(zh) 都有 ✓（截图里英文系统下是 Tap to disconnect / Running / Encrypted ✓）
- 主题/尺寸/颜色都不含文字，不影响 i18n

## 4. 如果要「应用内切换语言」（可行方案）

AppCompat 1.6.1（项目已在用）自带，一行 API 即可，向下兼容到 minSdk：
```kotlin
AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("zh-CN")) // 或 "en", "my"
```
- 需要：设置里加一项「语言」选择（跟随系统 / 简体中文 / English），值存 sharedPref；AppCompat 会自动重建 Activity
- Android 13+ 可选加 `localeConfig`（`res/xml/locales_config.xml` + manifest `android:localeConfig`）→ 系统设置「应用语言」里可单独选
- 默认语言建议保持英文（主市场缅甸+国际），`values-zh` 中文；缅甸语需加 `values-my`

## 5. 建议的优先级（等用户/PM 拍板）

1. **P4 必须**：392 行硬编码搬到 `strings.xml`（先做可见的主路径：登录/注册、设置中心、工单、Loading、Toast），补齐 23 个 zh 缺失 key
2. **P4 可选**：`localeConfig` + 应用内语言选择器（1 个设置项）
3. 未来：缅甸语 `values-my`；繁体 `values-zh-rTW`
