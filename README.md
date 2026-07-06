# PocketQuake

PocketQuake 是一个**公益、免费、开源**的 Android 地震预警与地震信息客户端。它通过公开的第三方数据源获取地震预警、地震速报与历史地震信息，并以**前台常驻服务**的方式在锁屏/熄屏时维持实时连接，及时以高优先级通知、震动、声音和全屏预警提醒用户。

> [!WARNING]
> **重要免责声明**
> 1. 本应用为个人公益项目，**非政府或官方机构发布**。
> 2. 所有地震信息均来自**公开第三方数据源，仅供学习和辅助参考**。
> 3. 不保证信息的实时性、准确性和完整性，**一切以官方发布为准**。
> 4. 因使用本应用信息造成的任何损失，开发者不承担任何责任。
> 5. 本应用不存储、不上传用户的任何个人数据。

## 功能特性

- **实时地震预警**：并行连接多个公开数据源，接收地震预警与地震速报。
- **后台常驻保活**：熄屏/锁屏时维持 WebSocket 连接；断线自动重连
- **多源智能合并**：按时间、震中距、震级三维匹配跨源同一地震，去重并支持多来源交叉确认，避免重复刷屏通知。
- **分级告警通知**：按预警等级（信息 / 注意 / 警告 / 强警告）选择通知行为，强警告支持全屏预警界面
- **地震波到达预测**：根据用户位置计算震中距、P/S 波到达倒计时与预估本地烈度。
- **历史地震信息平台**：独立于实时预警链路，支持按来源、震级阈值、FSSN 接收类型与地名白名单筛选，按发震时间倒序展示历史事件
- **烈度速报测站观测**：详情页展示地震事件对应的 CENC 烈度速报测站观测点（震后事件详情数据，非实时观测）


## 数据源

当前实时预警源限定为**中国地区**公开来源（在 `PocketQuakeService` 中配置）：

| 来源 | 说明 |
| --- | --- |
| `Wolfx-SC` / `Wolfx-CENC` | Wolfx 四川 / 中国地震预警 WebSocket |
| `FAN-CENC` / `FAN-CEA` / `FAN-CEA-PR` | FAN Studio 中国地震台网 / 预警网 |
| `FAN-Ningxia` / `FAN-Guangxi` / `FAN-Shanxi` / `FAN-Beijing` / `FAN-Yunnan` | FAN Studio 省级端点 |

历史信息经 FAN all WebSocket 的 `cenclist` / `fssnlist` / `cwalist`（FAN-CENC / FAN-FSSN / FAN-CWA）与 Wolfx HTTP `cenc_eqlist.json`（Wolfx-CENC）获取，支持来源开关、震级阈值、FSSN 接收类型与地名白名单过滤。

测站观测数据来自 FAN `cencirlist` / `cencirdetail`（CENC 烈度速报）。经现网核实，该接口返回的是**震后生成的烈度速报快照**（事件触发、静态、震后约数分钟发布），不是持续实时测站流，因此仅用于详情页按事件时间/震中匹配的观测点回放，不作为实时测站网数据。

数据源的可用性、频率限制、准确性与再分发权限均受各服务提供方条款约束，详见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。

## 项目结构

```
app/src/main/java/top/qmqaq/pquake/
├─ core/
│  ├─ service/        # PocketQuakeService（前台服务）、ServiceState（状态总线）
│  ├─ notification/   # 通知渠道、通知器、告警策略、全屏预警 Activity 与权限
│  ├─ time/           # NTP / SNTP 应用时间源、设备时区格式化
│  └─ location/       # 高德一次性定位客户端
├─ data/
│  ├─ model/          # QuakeEvent / QuakeMagnitude / Epicenter / WarningLevel 等领域模型
│  ├─ source/         # 数据源抽象、Wolfx/FAN 解析器、多源管理、合并去重、重连
│  ├─ history/        # 历史地震来源、Repository、过滤策略（parser/ 子包：FAN、Wolfx 解析器）
│  ├─ station/        # 事件观测点来源、模型、Repository（parser/ 子包：CENC 烈度速报解析器）
│  └─ SettingsStore   # DataStore 设置持久化
├─ domain/            # SeismicWaveCalculator、WarningDecisionEngine、RealtimeEventDisplayPolicy
│  └─ station/        # 测站烈度换算展示
└─ ui/                # home / detail / settings / about / history / navigation / theme
```

## 构建与运行

### 环境要求

- Android Studio（建议最新稳定版）
- JDK 11
- Android SDK Platform 36

### 配置高德定位 Key（可选）

自动定位功能依赖高德定位 SDK，**Key 不写入仓库**。如需启用，在下列任一位置配置 `AMAP_API_KEY`（构建脚本会按顺序读取）：

1. `local.properties`：`AMAP_API_KEY=你的Key`
2. 根目录 `.env`：`AMAP_API_KEY=你的Key`（可参考 [`.env.example`](.env.example)）
3. 系统环境变量 `AMAP_API_KEY`

未配置时应用仍可运行，只是自动定位不可用，用户可手动输入经纬度。

### 构建与测试

```bash
# 调试包
./gradlew assembleDebug

# JVM 单元测试
./gradlew test

# 安装到已连接设备
./gradlew installDebug
```

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `INTERNET` | 连接 WebSocket 数据源 |
| `POST_NOTIFICATIONS` | Android 13+ 发送通知 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | 后台常驻保活服务 |
| `USE_FULL_SCREEN_INTENT` | 强预警全屏弹出 |
| `VIBRATE` | 预警震动 |
| `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` 及定位相关 | 高德一次性定位（用户主动触发） |

应用不承诺绕过系统省电策略，会在 UI 中引导用户关闭电池优化、开启全屏预警权限，保持透明合规。


## 开源许可

本项目代码采用 [Apache License 2.0](LICENSE)。第三方依赖、SDK 和数据源的许可与服务条款请参见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)；它们仍受各自许可或服务条款约束，Apache-2.0 不自动覆盖这些依赖、数据与素材。

## 致谢

感谢以下公开项目在数据源生态、产品边界与素材上的参考：

- [kanameishi](https://github.com/Lipomoea/kanameishi) — 多源地震信息整合参考
- [SREV](https://github.com/kotoho7/scratch-realtime-earthquake-viewer-page) — 音效参考
- [地牛 Wake Up!](https://eew.earthquake.tw/) — 中文倒计时播报素材
- Wolfx、FAN Studio 等公开地震信息数据生态源
