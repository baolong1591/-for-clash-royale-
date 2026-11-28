package com.dongyaowei.cardlibrary.scrape

import kotlinx.serialization.json.Json

class PageParser(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    },
) {
    fun parseSummary(raw: String): SummaryPayload = json.decodeFromString(raw)

    fun parseLevels(raw: String): List<LevelPayload> = json.decodeFromString(raw)

    fun parseUpgrades(raw: String): List<UpgradePayload> = json.decodeFromString(raw)

    fun parseOverview(raw: String): OverviewPayload = json.decodeFromString(raw)

    fun join(
        summary: SummaryPayload,
        levels: List<LevelPayload>,
        upgrades: List<UpgradePayload>,
    ): ScrapePayload {
        if (summary.name.isBlank() || summary.tag.isBlank()) {
            throw PageParserException("玩家资料不完整")
        }
        if (levels.isEmpty()) {
            throw PageParserException("卡牌等级数据为空")
        }
        val byHref = upgrades.associateBy { it.href }
        if (levels.any { it.href !in byHref }) {
            throw PageParserException("升级明细不完整")
        }
        return ScrapePayload(summary, levels, upgrades)
    }
}

class PageParserException(message: String) : IllegalArgumentException(message)
