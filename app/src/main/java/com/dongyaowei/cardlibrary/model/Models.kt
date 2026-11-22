package com.dongyaowei.cardlibrary.model

import kotlinx.serialization.Serializable

@Serializable
enum class Rarity(val id: Int, val displayName: String, val maxTotal: Int) {
    COMMON(0, "普通", 692580),
    RARE(1, "稀有", 148366),
    EPIC(2, "史诗", 20264),
    LEGENDARY(3, "传奇", 1608),
    CHAMPION(4, "英雄", 328);

    companion object {
        fun fromId(id: Int): Rarity = entries.first { it.id == id }
    }
}

@Serializable
data class PlayerProfile(
    val name: String,
    val tag: String,
    val personalBest: Int,
    val clanName: String,
)

@Serializable
data class RaritySummary(
    val rarity: Rarity,
    val missingToMax: Int,
    val progress: Double,
)

@Serializable
data class ReportCard(
    val href: String,
    val name: String,
    val rarity: Rarity,
    val level: Int,
    val current: Int,
    val nextRequired: Int,
    val nextMissing: Int,
    val missingToMax: Int,
    val totalCollected: Int,
    val nextGold: Int,
    val maxGold: Int,
)

@Serializable
data class CardGain(
    val href: String,
    val name: String,
    val amount: Int,
)

@Serializable
data class PlayerReport(
    val profile: PlayerProfile,
    val cards: List<ReportCard>,
    val raritySummaries: List<RaritySummary>,
    val totalMissing: Int,
    val maxLevelCount: Int,
    val overallProgress: Double,
    val queriedAtMillis: Long,
    val cardGains: List<CardGain> = emptyList(),
    val comparedToQueriedAtMillis: Long? = null,
)
