# 到满级金币汇总实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 展示全部卡牌及五种稀有度从当前等级升到 Lv16 的所需金币。

**Architecture:** 新增纯计算器汇总 `ReportCard.maxGold`，结果页读取总体和稀有度汇总并直接展示；魔法外卡抵扣逻辑保持不变。

**Tech Stack:** Kotlin、JUnit、Jetpack Compose。

---

## Task 1: 金币汇总计算

- 新建 `GoldSummaryCalculator`。
- 实现总体金币和分稀有度金币。
- 添加空列表、多卡、分稀有度测试。
- 使用中文提交说明。

## Task 2: 结果页展示

- 顶部增加“到满级所需金币”。
- 每个稀有度增加该组金币需求。
- 保持千位分隔。
- 运行单元测试和 APK 构建。

## Task 3: 发布 1.0.3

- versionCode 升为 7，versionName 改为 1.0.3。
- 构建签名 APK/AAB。
- 模拟器验证总体和稀有度金币。
- 本地创建 `1.0.3` 标签。
- 按发布约定推送版本提交和标签。

## Self-Review

- 规格中的总体、各稀有度、外卡不抵扣金币均被覆盖。
- 不改数据库和单卡金币规则。
