# 卡牌库 Android

个人使用的 Clash Royale 卡牌缺口查询应用。应用通过可见的 WebView 读取 RoyaleAPI 的
玩家概览以及 Summary、Levels、Upgrades 页面，不包含官方 API Token，也不依赖私有后端。

## 安装

构建后的可安装 APK：

```text
D:\卡牌库\卡牌库-1.5.0-release.apk
```

在手机上打开 APK 并允许“安装未知应用”即可。应用仅供本人使用，请不要公开分发。

## 首次查询

1. 在首页输入玩家标签，可以带或不带 `#`。
2. 点击“查询”。
3. 如果 RoyaleAPI 显示 Cloudflare 验证，请在下方网页中点击验证。
4. 验证成功后，应用会自动依次读取 Summary、玩家概览、Levels、Upgrades。
5. 数据读取完成后会显示原生卡牌缺口页面。

Cloudflare Cookie 会由 WebView 保存。后续查询通常不需要再次验证；如果网络环境变化
后重新出现验证，按页面提示操作即可。

## 主要功能

- 1.4.0 起，每次成功更新保留上一次报告。成长趋势支持近 7 天、近 30 天和全部记录，按最近查询时间回溯。按实际跨度估算收集和满级用时，历史进度采用外卡抵扣前的数量。
- 1.5.0 起，在“我的卡组”创建多套 8 卡组合，查看平均等级、金币和分稀有度缺口。每套独立试算，设为常用后可在升级规划中优先培养。

- 五档稀有度进度及卡牌数量缺口。
- 每张卡的当前持有量、下一级缺口和满级缺口。
- 正常升级金币和到满级累计金币。
- 首页和账号页的月亮或太阳按钮切换浅色、深色主题。搜索框右侧切换列表和网格，应用记住两项偏好。
- 内置 123 张卡图，支持离线查看已保存账号。列表点击原地展开，网格点击打开详情。
- 支持中英文搜索、稀有度多选、等级范围和卡牌状态筛选。可按等级、满级缺口、金币或收集进度在组内升降序排列。
- “可升一级”和“够升满”只检查持有数量，已满级卡牌单独列出。筛选后汇总仍按全组计算。
- 查询记录按玩家标签分别保存，首页显示账号昵称、标签和更新时间。
- 点击历史账号查看旧报告，并可点击右上角刷新图标。
- 更新失败时保留旧报告，不会覆盖原记录。
- 更新成功后按“累计获得数量”对比上一次报告，显示新增卡牌及新增张数。
- 卡牌名称统一显示为“English（中文）”格式，并支持中英文搜索。
- 每个账号可分别填写五类魔法外卡，抵扣对应稀有度总缺口和总体进度。
- 在账号页进入“升级规划”。手动录入金币后，可按满级数量、指定卡牌或常用卡组试算，并手动预分配同稀有度的外卡。页面显示升满清单、资源余量和分配后的收藏进度。
- 显示全部卡牌及每种稀有度从当前等级升到 Lv16 所需金币。
- 显示 RoyaleAPI 统计的总游戏时长和总游戏场次。

## 金币和统计口径

| 当前等级 | 下一等级 | 金币 |
|---|---:|---:|
| 10 | 11 | 15,000 |
| 11 | 12 | 25,000 |
| 12 | 13 | 40,000 |
| 13 | 14 | 60,000 |
| 14 | 15 | 90,000 |
| 15 | 16 | 120,000 |

按报告中的常规卡牌统计，不含 Tower Princess、Cannoneer、Dagger Duchess、Royal Chef。

## 本地构建

```powershell
cd D:\card-library-worktree
$env:JAVA_HOME='D:\卡牌库\.tools\jdk-21.0.2'
$env:ANDROID_HOME='C:\Users\20230\AppData\Local\Android\Sdk'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

APK 输出：

```text
app\build\outputs\apk\release\app-release.apk
```

生成已签名 release APK 和 AAB：

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:assembleRelease :app:bundleRelease
```

签名密钥保存在 `C:\Users\20230\.gradle\card-library-release.jks`，密码保存在项目根目录的
`keystore.properties`。两个文件均已被 Git 忽略，请自行备份，不要公开分享。后续覆盖安装
必须继续使用同一个签名密钥。

## 已知限制

- RoyaleAPI 页面结构或 Cloudflare 策略改变时，需要更新读取脚本。
- 新卡牌加入游戏后，需要同步更新 `app/src/main/assets/cards.json` 和 `app/src/main/res/drawable-nodpi` 下的基础卡图。
- 数据来自第三方 RoyaleAPI，刷新时间可能晚于游戏。
- 本应用不是 Supercell 或 RoyaleAPI 官方产品。
