# 多账号历史记录设计

日期：2026-11-15

## 目标

将当前仅保存一条报告的缓存扩展为按玩家标签分别保存的账号历史。首页展示昵称和标签，
点击账号可查看历史报告，并可在结果页主动更新该账号。

## 交互

1. 首页“玩家标签”卡片下方显示“已保存账号”。
2. 每个账号项显示昵称、`#标签` 和最近更新时间。
3. 点击账号项直接打开本地历史报告。
4. 结果页提供“更新此账号”按钮。
5. 更新时沿用该账号标签，重新执行 Summary、Levels、Upgrades 三页采集。
6. 更新成功后覆盖同一账号记录并显示新报告。
7. 更新失败时显示错误，但数据库中的旧报告保持不变。
8. 新标签查询成功后自动新增；同标签再次查询时更新原记录，不创建重复项。
9. 首页按最近更新时间倒序排列。

## 数据层

`report_cache` 改为：

- `playerTag TEXT PRIMARY KEY`
- `playerName TEXT NOT NULL`
- `payload TEXT NOT NULL`
- `queriedAtMillis INTEGER NOT NULL`

DAO：

- `observeAll(): Flow<List<ReportCacheEntity>>`
- `getByTag(tag): ReportCacheEntity?`
- `upsert(entity)`

Repository：

- `createReport(...)` 生成并保存报告。
- `observeSavedAccounts(): Flow<List<SavedAccount>>`
- `getReport(tag): PlayerReport?`

`SavedAccount` 只包含界面列表需要的标签、昵称和更新时间，避免首页反序列化全部报告。

## 数据库迁移

数据库版本从 1 升到 2。

迁移步骤：

1. 创建新表 `report_cache_new`。
2. 从旧表复制唯一记录，`id` 不再保留。
3. 从旧记录 payload 中无法由 SQL 提取昵称，因此迁移时先以标签作为昵称。
4. 删除旧表并重命名新表。
5. 首次加载列表时，Repository 可解码旧 payload 并用真实昵称刷新列表字段。

如果旧表为空，新表保持为空。

## ViewModel

`AppViewModel` 通过 `stateIn` 暴露 `savedAccounts: StateFlow<List<SavedAccount>>`。

新增方法：

- `openSaved(tag)`：读取指定账号历史报告。
- `updateTag(tag)`：关闭结果页中的更新选择并进入采集状态。

`AppUiState.Result` 增加 `isCached: Boolean`，用于文案提示。

`AppUiState.Error` 增加 `returnReport: PlayerReport?`。从历史报告发起更新时，错误页可
通过该字段返回原记录。

## UI

### 首页

“查看最近一次结果”按钮移除，由账号列表替代。

账号列表为空时显示：

“还没有保存的账号，先查询一个玩家标签。”

账号项使用轻量卡片，点击区域覆盖整行。

### 结果页

顶部增加两个操作：

- `新查询`
- `更新此账号`

更新按钮调用 `updateTag(report.profile.tag)`。更新失败后的错误页提供“返回原记录”。

## 错误处理

- 账号记录 payload 损坏：跳过该记录并保留其他账号。
- 指定账号不存在：返回首页并显示提示。
- 更新失败：不覆盖旧记录，并可通过错误页回到更新前的报告。
- 数据库迁移失败：应用启动失败时记录详细信息；不得静默删除全部历史。

## 测试

- Room 1 -> 2 迁移保留旧记录。
- 保存多个标签后得到多个独立记录。
- 同标签再次保存只更新原记录。
- 账号列表按最近更新时间倒序。
- 点击历史账号显示对应报告。
- 更新失败不覆盖旧 payload。
- 首页空列表状态。
- 结果页更新按钮使用当前报告标签。

## 非目标

- 账号删除、批量更新、搜索历史记录或云同步。
- 修改游戏账号数据。
