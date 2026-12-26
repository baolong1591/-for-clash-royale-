package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import com.dongyaowei.cardlibrary.model.WildcardCounts

class DeckCost(cards: List<ReportCard>, wildcards: WildcardCounts, balance: Int) {
    val level = cards.map { it.level }.average()
    val maxed = cards.count { it.level >= 16 }
    val gold = cards.sumOf { it.maxGold }
    val goldGap = (gold - balance).coerceAtLeast(0)
    val raw = Rarity.entries.associateWith { rarity ->
        cards.filter { it.rarity == rarity }.sumOf { it.missingToMax }
    }
    val gaps = raw.mapValues { (rarity, count) -> (count - wildcards.forRarity(rarity)).coerceAtLeast(0) }
    val missing = gaps.values.sum()
    val progress = PlayerReportCalculator.percentage(PlayerReportCalculator.collectionSize(cards), missing)
}
