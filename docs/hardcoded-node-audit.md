# 硬编码节点信息审计（PM 指令：节点信息仅服务器下发）

审计范围：`app/src`、`design/src`、`service/src`、`core/src`（kt/java/xml）＋ release APK dex 字符串。
审计时间：2027-01-02（4.0.3 / 423004，commit 见 git log「defensive reality injection」批）。

## 1. 节点级常量（IP / 端口段 / uuid / pbk / sid / ws path）

| 模式 | 源码命中 | release dex 命中 | 处置 |
|---|---|---|---|
| `45.32.109.76`（SG） | 0 | 0 | 无残留 |
| `59.148.123.174`（HK Pi） | 0 | 0 | 无残留 |
| `203.184.220.2`（HK 旧） | 0 | 0 | 无残留 |
| `XkjH`（CF-WS path） | 0 | 0 | 无残留 |
| pbk 字面量（`_22WKl…`/`3Bm5gQ…`） | 0 | 0 | 仅 manifest/订阅下发 |
| sid 字面量（`137dd0b1…`） | 0 | 0 | 仅 manifest/订阅下发 |
| uuid 字面量（订阅/manifest） | 0 | 0 | 仅服务器下发 |

dex 实证命令：`unzip -p <release apk> classes*.dex | strings | grep -cE '<上述模式联合>'` = **0**。

## 2. 通道域名（配置/遥测通道，非节点信息）

- `kunmetis` / `bayesian`：main 源码 kt 命中 0；bootstrap 默认端点经 build-time 注入＋XOR/Base64  obfuscation（bootstrap.properties，gitignored 600），release dex 联合 grep 0。
- 遥测端点同机制；nettest flavor 专属接收器（TEL_SEED/TEL_UPLOAD）仅 debug/nettest 源集，release dex 不存在。
- `SubscriptionConverter.DOH_RULES` 含公共 DoH 域（doh.pub/alidns/dns.google/cloudflare-dns/doh.360）＝公共 resolver 名单，非节点信息，保留。

## 3. 节点参数来源（唯一事实源）

- 订阅：`subData.subscribe_url`（面板下发）→ SubscriptionConverter 解析/转换（vless/vmess 链接→clash yaml；reality 缺 fp/mlkem 防御注入）。
- manifest：`c.bayesian.channel/v1/config`（HMAC 门禁 version>=2）→ V1Config（**debug 源集**，release 不编译）。
- 客户端不内置任何节点 IP/uuid/pbk/sid/path；group 名（自动选择/故障转移/XBoard）为客户端 UI 语义常量，非节点信息。

## 4. 防御注入（同批 commit）

- `SubscriptionConverter.parseVless`：reality-opts 内恒补 `support-x25519mlkem768: true`；fp 缺失补 chrome（链接自带 fp 保留）。
- `SubscriptionConverter.injectRealityFields`：面板 clash yaml 路径逐 proxy 块补 `client-fingerprint: chrome`（缺时）＋`support-x25519mlkem768: true`（缺时），口径同 V1Config。
- 回归（Pixel 7a，ray-phone-test，订阅原样导入）：SG-Reality-MS / SG-Reality-Apple / SG-CF-WS 出口均 45.32.109.76；SG-HY2（manifest 路径）出口 45.32.109.76。证据：`design-proposals/screens/inj2-*.png`、`inj2-montage.png`。
- 宿主对照：mihomo 1.19.35 同订阅转换 yaml，fp=safari/chrome＋mlkem 均 204（fp 非失败因子；失败因子为缺 mlkem/缺 fp）。

## 5. 无残留声明

截至本 commit：release 包 dex 与 main 源码中**不存在**任何硬编码节点 IP、端口段、uuid、Reality pbk/sid、ws path；节点信息唯一来源为服务器订阅/manifest 通道。历史 git 中的旧 keystore 二进制另案（用户拍板 filter-repo/转 private，未执行）。
