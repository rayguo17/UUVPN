# P4-3 剩余 75 条 triage（给 android_dev）

> 依据 `p4-2-skips.json`（46 条 template-fragment + 29 条 kt-nocontext）逐条看过，分四类：

## A. 日志/调试 —— 不用进 strings（约 8 条）

`>>>>>>>> 更新节点订阅地址：${...}`、`>>>>>>>> 更新节点订阅地址 catch`、`运行时查询系统mode模式：${state}`、`模式providers：${providers}`、`当前订阅文件：${...}`、`当前订阅文件>> ...`、`缓存配置模式：${PreferenceManager.modeName}`、`模式切换 Clash mode is now set to: ${override.mode}`、`删除节点：${it.source}`
→ 都是 `println`，保留中文或删掉都行，不用翻译。

## B. 真 UI 模板 —— 走 `%1$s` + `getString(key, args)`（约 38 条，同意你的建议）

按界面分：

| 分组 | 条 | 注意 |
|---|---|---|
| 登录/注册失败 | `登录失败：${message}`、`登录失败：${e.message}`、`注册失败：${message}`、`注册失败：${e.message}` | `%1$s` |
| 订单详情（SubmitOrder / TicketDetail） | 商品名称/商品流量/订单号/类型/周期/创建时间/到期时间/手续费/加载失败/生成失败/提交失败/订单请求失败/结算请求失败/下单失败/回复失败 | 这组最多，逐条 `format_*` 或 `linkvpn_order_*` |
| 邀请分享文案 | `下载链接（推荐使用Chrome浏览器访问）：${...}`、`安装后打开填写我的邀请码：${code} 你能多得3天会员!`、`${item}人` | 长句，建议人工核缅语 |
| 价格/流量 | `${...}元/天` ×4、`元/GB`、`流量：…GB`、`流量：…GB 一次性` | ⚠ 「元」是 CNY 单位，缅语/英语用户未必认——建议产品定：显示原币种还是换算；文案做成 `%1$s 元/天` 可换 |
| 套餐列表 | `已用 ${...}GB/总计 ${total}GB` | ⚠ 这就是 **10737418240GB** 那个 bug 的同一条串——顺手按已排队的格式化修 |
| 网络错误（ApiService） | `请求失败，错误码: ${response.code()}`、`请求超时，请检查网络连接: ${e.message}`、`网络错误，请检查网络连接: ${e.message}`、`未知错误: ${e.message}` | 无 Context → 上移到调用方（有 context）再 getString |

> 这 ~38 条在 `strings.json` 里都有对应 `hc_*` 条目（含 my 初稿），key 直接用我表里的即可（有些是整句，拆 `%1$s` 后句子不变）。

## C. 无 Context 的状态/周期标签（ApiService 24 处 + ProxyAdapter 2 处）

- `待支付` `已支付` `已取消` `未知` `月付` `季付` `半年付` `年付` `两年付` `三年付` `一次性付`（ApiService 两段 code 各 12 处）→ 做成 `order_status_*` / `period_*` 的 strings，在**有 context 的展示层**映射（或给 ApiService 注入 `@ApplicationContext`）
- `在线可用`（ProxyAdapter ×2）→ strings 即可（adapter 有 context）

## D. PreferenceManager 默认值（3 处）

`自动选择`（39、196）、`智能模式`（45）——这是**数据默认值**不是文案：建议存 key/enum 或语言无关值，展示时再本地化；已经存进 prefs 的中文旧值可以接受（不迁移）。
你已用 appContext 承载默认值 → OK，不用硬塞 `hc_*` 进 prefs 值（否则切语言后旧值不更新）。

## 另外（设计侧观察）

- 主界面底部 banner 占位图（`linkvpn_banner_placeholder_*.png`）里文字是中文的：英文/缅语界面下它还是中文。它是**兜底占位图**（服务器有 banners 就不显示），可接受；要彻底干净我可以再出「无文字版」占位图（纯品牌视觉），说一声。
- `类型/周期：${data?.periodZh}` 的 `periodZh` 是**服务端字段** → 本地化不了，建议改用上面的本地 period 枚举映射。
