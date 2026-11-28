package com.dongyaowei.cardlibrary.scrape

import kotlinx.serialization.Serializable

@Serializable
data class SummaryPayload(
    val name: String,
    val tag: String,
    val personalBest: Int,
    val clanName: String,
)

@Serializable
data class LevelPayload(
    val href: String,
    val name: String,
    val level: Int,
    val rarityId: Int,
    val current: Int,
    val nextRequired: Int,
)

@Serializable
data class UpgradePayload(
    val href: String,
    val missingToMax: Int,
    val totalCollected: Int,
)

@Serializable
data class OverviewPayload(
    val totalPlayTime: String = "",
    val totalGames: String = "",
)

data class ScrapePayload(
    val summary: SummaryPayload,
    val levels: List<LevelPayload>,
    val upgrades: List<UpgradePayload>,
)
