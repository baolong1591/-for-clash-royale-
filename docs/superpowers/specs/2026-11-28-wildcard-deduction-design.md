# 魔法外卡抵扣设计

日期：2026-11-28

## 目标

允许用户为每个账号分别填写五种稀有度的魔法外卡数量，并从对应稀有度的总卡牌缺口
中抵扣，同时重新计算总体缺口和完成度。

外卡数量由用户手动维护，不从 RoyaleAPI 读取。

## 统计规则

- 外卡按稀有度分别保存：普通、稀有、史诗、传奇、英雄。
- 每个数量必须是非负整数，空值按 0 处理。
- `抵扣后稀有度缺口 = max(原稀有度缺口 - 外卡数量, 0)`。
- `抵扣后总缺口 = 五种稀有度抵扣后缺口之和`。
- 总体完成度使用抵扣后总缺口重新计算。
- 外卡只抵扣稀有度汇总，不自动分配到具体卡牌。
- 单卡明细继续显示原始到满级缺口，并标注“单卡明细未分配外卡”。
- 已满级数量和卡牌等级不受外卡影响。

## 持久化

Room 数据库版本从 2 升级到 3，在 `report_cache` 表中新增：

- `commonWildcards INTEGER NOT NULL DEFAULT 0`
- `rareWildcards INTEGER NOT NULL DEFAULT 0`
- `epicWildcards INTEGER NOT NULL DEFAULT 0`
- `legendaryWildcards INTEGER NOT NULL DEFAULT 0`
- `championWildcards INTEGER NOT NULL DEFAULT 0`

迁移时所有旧账号默认外卡为 0。

外卡与玩家标签绑定。账号数据重新查询时只覆盖报告和更新时间，不覆盖外卡。

## 数据层

新增：

```kotlin
data class WildcardCounts(
    val common: Int = 0,
    val rare: Int = 0,
    val epic: Int = 0,
    val legendary: Int = 0,
    val champion: Int = 0,
)
```

Repository 提供：

- 保存指定账号外卡数量。
- 读取指定账号外卡数量。
- 创建新报告时保留旧外卡数量。

## ViewModel 与 UI

`AppUiState.Result` 增加当前账号的 `WildcardCounts`。

结果页新增“魔法外卡”编辑卡片：

- 五个数字输入框。
- 输入值不能为负数。
- 点击“保存抵扣”后持久化。
- 保存成功后立即更新顶部总缺口、总体完成度和各稀有度显示。

每个稀有度显示：

- 原缺口。
- 外卡数量。
- 抵扣后缺口。

顶部指标改称“外卡抵扣后还缺”，避免误解。

## 测试

- 外卡为 0 时结果不变。
- 外卡小于缺口时正确扣减。
- 外卡大于缺口时结果最低为 0。
- 五种稀有度分别抵扣。
- 总缺口和总体完成度使用抵扣后数据。
- 更新账号报告后外卡仍保留。
- 数据库 2 -> 3 迁移成功并保留旧报告。
- 负数输入被拒绝或归零。

## 非目标

- 自动把外卡分配到具体卡牌。
- 从游戏接口抓取外卡库存。
- 修改游戏内实际卡片数量。
