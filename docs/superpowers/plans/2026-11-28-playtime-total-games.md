# 游戏时长与总场次实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 读取 RoyaleAPI 玩家资料页的总游戏时长和游戏总数，并显示在结果页。

**Architecture:** 采集流程增加 Overview 页面，使用独立脚本提取原始时间文本和场次。Kotlin 纯函数将周/日/时/分换算成小时，报告模型以可空字段持久化并在 Compose 顶部展示。

**Tech Stack:** Android WebView、kotlinx.serialization、Compose。

---

## Task 1: 四页采集与解析

- ScrapeStage 增加 OVERVIEW，次数显示为 4。
- Overview URL 为 `/player/{TAG}`。
- 新增 `overview.js`、`OverviewPayload` 和解析函数。
- `CollectionEvent.Complete` 携带 overview 原始 JSON。
- 添加采集阶段测试。

## Task 2: 时长换算及模型

- `PlayerReport` 增加 `totalPlayTimeHours` 和 `totalGames` 可空字段。
- 新增 `PlayTimeParser`，支持中英文单位和小数小时。
- Repository 解析 Overview 并写入报告。
- 测试 1周6日12时=324小时、英文单位、分钟和缺失数据。

## Task 3: 界面与发布

- 结果页顶部显示“总游戏时长”和“总游戏场次”。
- 缺失时显示“未知”。
- 更新为 1.1.0 / versionCode 8。
- 运行 Release 测试和签名构建。
- 创建并推送 `1.1.0` 标签。

## Self-Review

- 总时长使用 Overview 页“总”行，场次使用顶层“游戏总数”。
- 旧缓存通过可空默认值保持兼容。
