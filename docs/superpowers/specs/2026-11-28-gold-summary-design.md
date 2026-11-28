# 到满级金币汇总设计

日期：2026-11-28

## 目标

展示所有卡牌从当前等级升级到 Lv16 所需的总金币，并分别展示五种稀有度的金币需求。

## 统计规则

- 单张卡金币需求继续使用现有 `ReportCard.maxGold`。
- 总体金币为全部 123 张常规卡牌的 `maxGold` 之和。
- 稀有度金币为对应稀有度卡牌的 `maxGold` 之和。
- 金币只由当前卡牌等级和标准升级费用决定。
- 魔法外卡只抵扣卡牌数量，不抵扣金币。
- 是否已经拥有足够卡牌不影响金币需求。

## 计算组件

新增 `GoldSummaryCalculator`：

```kotlin
data class RarityGoldSummary(
    val rarity: Rarity,
    val goldToMax: Int,
)

data class GoldSummary(
    val totalGoldToMax: Int,
    val raritySummaries: List<RarityGoldSummary>,
)
```

计算器接收 `List<ReportCard>`，返回总体及分稀有度汇总。

## 界面

- 结果页顶部增加“到满级所需金币”总体指标。
- 指标使用千位分隔，例如 `26,140,000`。
- 每个稀有度折叠标题增加“到满级金币”。
- 单卡明细继续显示每张卡自己的“到满级金币”。
- 金币数据不参与魔法外卡抵扣计算。

## 测试

- 多张卡金币正确求和。
- 五种稀有度分别汇总。
- 空卡牌列表返回 0。
- 魔法外卡数量不改变金币汇总。

## 版本与发布

- versionCode 更新为 7。
- versionName 更新为 1.0.3。
- 提交说明使用中文。
- 创建并推送同名 `1.0.3` 标签。

## 非目标

- 统计已花费金币。
- 把魔法外卡换算成金币。
- 修改单卡升级金币规则。
