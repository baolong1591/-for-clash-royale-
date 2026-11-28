# 魔法外卡抵扣实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为每个账号保存五类魔法外卡数量，并只从对应稀有度总缺口中抵扣。

**Architecture:** Room 表新增五个外卡数量列，账号更新时保留这些值。纯计算器生成外卡抵扣后的稀有度缺口和总体进度，结果页提供编辑控件并显示抵扣前后数据。

**Tech Stack:** Kotlin、Room Migration、StateFlow、Jetpack Compose。

---

## Task 1: 外卡模型与抵扣计算

- 新建 `WildcardCounts` 数据类。
- 新建 `WildcardDeductionCalculator`。
- 测试零外卡、部分抵扣、超额抵扣和分稀有度抵扣。
- 提交中文说明。

## Task 2: Room 迁移与账号持久化

- 数据库升级到版本 3。
- 新增五列并默认 0。
- Repository 增加读取、保存外卡方法。
- 更新账号报告时保留旧外卡。
- 测试旧数据迁移。
- 提交中文说明。

## Task 3: ViewModel 与结果页

- `Result` 状态携带 `WildcardCounts`。
- 结果页增加五种数字输入和“保存抵扣”。
- 顶部和稀有度汇总显示抵扣后数据。
- 单卡明细标注“未分配外卡”。
- 编译和测试。
- 提交中文说明。

## Task 4: 发布 1.0.2

- versionCode 升到 6，versionName 改为 1.0.2。
- 构建签名 APK/AAB。
- 模拟器验证保存外卡、重新打开账号和更新账号后数量保留。

## Self-Review

- 规格中的所有抵扣规则、迁移和持久化要求均有对应任务。
- 外卡仅影响稀有度与总体汇总，不影响单卡明细。
- 不包含自动分配或外部抓取。
