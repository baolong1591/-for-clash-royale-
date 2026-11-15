# Clash Royale 个人卡牌缺口 App 设计

日期：2026-11-15

## 1. 目标

开发一个仅供本人使用的原生安卓应用。用户输入 Clash Royale 玩家标签后，应用从
RoyaleAPI 的三个公开页面读取玩家资料、卡牌等级、满级缺口和升级金币，并使用与
`card-gaps-report.html` 相同的信息层级和统计口径展示结果。

第一版不申请 Clash Royale 官方 API Token，不部署后端，不做账号系统、云同步或多人功能。

## 2. 范围

### 包含

- 玩家标签输入、清洗和格式校验。
- 可见的 RoyaleAPI WebView 数据采集页。
- 用户在 WebView 中手动完成 Cloudflare 人机验证。
- 依次读取 Summary、Levels、Upgrades 三个页面。
- 原生结果页面：
  - 玩家名称、标签、历史最高杯、部落。
  - 到满级缺口总数、卡牌总数、已满级数量、整体数量完成百分比。
  - 普通、稀有、史诗、传奇、英雄五组折叠列表。
  - 每组显示到满级缺口、卡牌数、数量已够满级、已满级、数量完成百分比。
  - 卡牌行显示等级、当前持有、升下一级缺口、到满级缺口、累计获得、
    升下一级金币、到满级金币。
  - 卡牌名称搜索。
  - 等级升序或降序切换。
- 最近一次成功查询结果本地缓存。
- 查询时间、数据来源和免责声明。

### 不包含

- 官方 API Token、后端代理或第三方 API Key。
- 用户登录、Supercell 账号绑定或账号写操作。
- 云同步、分享、推送、排行榜或卡组推荐。
- 自动破解或绕过 Cloudflare 验证。
- 将 RoyaleAPI 数据用于商业用途。

## 3. 技术方案

### 3.1 平台

- 语言：Kotlin
- UI：Jetpack Compose + Material 3
- 架构：单 Activity、MVVM、单向数据流
- 最低 Android 版本：Android 8.0（API 26）
- 网络：Android WebView
- 本地缓存：Room 保存一份最近成功快照
- 依赖注入：Hilt
- JSON：kotlinx.serialization

### 3.2 数据来源

所有玩家数据均从 RoyaleAPI 的以下页面读取：

1. `/player/{TAG}/cards/summary`
2. `/player/{TAG}/cards/levels`
3. `/player/{TAG}/cards/upgrades`

WebView 使用普通 Chrome User-Agent，并启用 JavaScript、DOM Storage、Cookie 和第三方
Cookie。Cloudflare Cookie 由 WebView CookieManager 持久化。

### 3.3 页面采集流程

1. 首页校验玩家标签。
2. 显示数据采集页并加载 Summary。
3. 如果页面出现 Cloudflare 验证，显示提示，由用户直接操作 WebView。
4. 验证完成后，Kotlin 轮询页面状态，等待目标 URL 和页面内容就绪。
5. 向页面注入只读 JavaScript，提取结构化数据：
   - Summary：玩家资料、稀有度总量、整体金币概况。
   - Levels：卡牌链接、名称、等级、当前持有量、稀有度。
   - Upgrades：逐卡到满级缺口、累计获得、升级目标等级。
6. 页面采集页显示 `1/3`、`2/3`、`3/3` 进度。
7. 三页全部完成后，在本地计算并保存 PlayerReport。
8. 切换至原生结果页，WebView 在内存中保留 Cookie 会话供下次使用。

采集器只能导航到 `royaleapi.com` 主框架页面。资源请求可访问页面所需的图片、
脚本和 Cloudflare challenge 域名；不暴露可执行任意原生操作的 JavaScript Bridge。

### 3.4 页面读取接口

每个页面定义独立的只读提取脚本：

- `extractSummary()`：返回 JSON。
- `extractLevels()`：返回 JSON。
- `extractUpgrades()`：返回 JSON。

Kotlin 解析脚本返回值并进行 schema 校验。字段缺失、数量为零或页面标题异常时，
不覆盖上一次成功快照。

## 4. 数据模型

### 4.1 采集模型

- `PlayerProfile`
  - `name`
  - `tag`
  - `personalBest`
  - `clanName`
  - `season`
- `RaritySummary`
  - `rarity`
  - `collected`
  - `needed`
  - `maxTotal`
  - `upgradeable`
- `CardLevelRecord`
  - `href`
  - `name`
  - `level`
  - `rarity`
  - `current`
  - `nextRequired`
- `CardUpgradeRecord`
  - `href`
  - `name`
  - `level`
  - `missingToMax`
  - `totalCollected`
  - `upgradeTarget`
- `PlayerReport`
  - 玩家资料
  - 计算后的卡牌列表
  - 稀有度汇总
  - 查询时间
  - 数据来源 URL

### 4.2 本机配置

应用内置以下版本化配置：

- 卡牌稀有度映射。
- 卡牌显示名称及链接。
- Lv10-Lv16 正常升级金币表。
- 稀有度满级数量参考值。

当前金币表：

| 当前等级 | 下一等级 | 金币 |
|---|---:|---:|
| 10 | 11 | 15,000 |
| 11 | 12 | 25,000 |
| 12 | 13 | 40,000 |
| 13 | 14 | 60,000 |
| 14 | 15 | 90,000 |
| 15 | 16 | 120,000 |

## 5. 计算口径

- `升下一级还缺 = max(下一级门槛 - 当前持有，0)`
- `到满级还缺 = max(剩余等级累计需求 - 当前持有，0)`
- `稀有度缺口 = 该组逐卡到满级缺口之和`
- `稀有度数量进度 = (该稀有度满级总需求 - 该组缺口) / 该稀有度满级总需求`
- `升下一级金币 = 当前等级对应的标准升级金币`
- `到满级金币 = 从当前等级到 Lv16 的各档金币之和`

各稀有度缺口优先使用 Upgrades 页面的逐卡数据求和，Summary 主要用于玩家资料及
总需求参考。这样可以避免三个页面缓存时间略有差异时，卡片明细之和与顶部总数不一致。

当前 123 张常规卡牌全部升到 Lv16 需要 26,140,000 金币。四个塔楼单位另需 740,000
金币。第一版结果页默认沿用当前 HTML 的 123 张常规卡牌口径，并明确注明不含塔楼单位。

## 6. UI 设计

### 6.1 首页

- 深绿色视觉头部。
- 玩家标签输入框和查询按钮。
- 标签自动转换为大写，接受带或不带 `#`。
- 最近一次查询入口。
- 数据来源说明。

### 6.2 数据采集页

- 顶部显示当前读取阶段：Summary、Levels、Upgrades。
- 页面主体显示 WebView。
- Cloudflare 验证时显示“请在下方网页完成安全验证”。
- 提供取消查询按钮。
- 用户完成验证后自动继续，无需再次点击查询。

### 6.3 结果页

- 玩家头部卡片。
- 四个总体指标：
  - 到满级缺卡总数。
  - 纳入统计的卡牌数。
  - 已满级数量。
  - 数量完成百分比。
- 等级升序/降序选择器。
- 卡牌搜索框。
- 全部展开/全部收起按钮。
- 五个稀有度折叠卡片，折叠状态显示百分比。
- 卡牌明细表，支持横向滚动。
- 保留当前 HTML 的金色、绿色和米白色视觉体系，不使用 Supercell 官方 Logo。

### 6.4 状态

- 初始状态
- 输入错误
- 网页加载中
- 等待人机验证
- 页面解析中
- 成功
- 网络错误
- 页面结构变化
- 超时
- 读取本地缓存

## 7. 错误处理

- 标签为空或不合法：在输入框下方显示明确错误。
- Cloudflare 验证未完成：保持 WebView 可操作并提供取消按钮。
- 页面 15 秒内未进入目标内容：显示重试。
- 解析脚本返回空值或 schema 不符：显示“页面结构可能已更新”，保留旧缓存。
- 网络失败：读取最近一次成功快照，并显示其查询时间。
- 主框架跳转到非 RoyaleAPI 页面：阻止加载并提示。
- 连续三次解析失败：停止自动重试，避免反复请求。

## 8. 缓存与隐私

- Room 只保存一份最近成功报告。
- WebView Cookie 由系统 CookieManager 保存。
- 不保存账号密码或其他 Supercell 凭据。
- 不上传玩家标签、查询结果或网页内容。
- 不集成统计分析和广告 SDK。

## 9. 测试

### 单元测试

- 标签清洗和格式校验。
- Summary、Levels、Upgrades JSON 解析。
- 到下一级和到满级缺口计算。
- 稀有度汇总及百分比计算。
- 金币单级和累计计算。
- 已知账号 `UY0JLG9L0` 的 123 张卡牌结果回归测试。

### UI 测试

- 输入标签并进入采集页。
- 模拟验证状态。
- 模拟三页采集完成。
- 折叠、展开、搜索和等级排序。
- 错误状态和缓存回退。

### 设备验证

- 真机 WebView 完成 Cloudflare 验证。
- 验证成功后连续读取三个页面。
- 切换 Wi-Fi 和移动网络后仍能正确提示。
- 大屏和窄屏布局。

## 10. 交付

- 完整 Android Studio/Gradle 工程。
- Debug APK，可直接安装到本人设备。
- 使用说明和免责声明。
- 页面结构更新时的解析脚本维护入口。

## 11. 已知风险

- RoyaleAPI 的 HTML、CSS class 或页面路由调整可能导致解析失效。
- Cloudflare 可能更改 WebView 验证策略。
- RoyaleAPI 可能限制或禁止特定内嵌访问方式。
- 第三方数据本身的刷新时间可能晚于游戏。
- 新卡、进化、英雄或塔楼单位需要同步更新本机卡牌目录。

本应用不是 Supercell 或 RoyaleAPI 官方产品。
