package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard

enum class CardStatus(val label: String) {
    ALL("全部"),
    BELOW_MAX("未满级"),
    READY("可升一级"),
    ENOUGH("够升满"),
    MAX("已满级"),
    SHORT("下级缺卡");

    fun accepts(card: ReportCard): Boolean = when (this) {
        ALL -> true
        BELOW_MAX -> card.level < 16
        READY -> card.level < 16 && card.nextMissing == 0
        ENOUGH -> card.level < 16 && card.missingToMax == 0
        MAX -> card.level >= 16
        SHORT -> card.level < 16 && card.nextMissing > 0
    }
}

enum class CardSort(val label: String) {
    LEVEL("等级"), MISSING("满级缺口"), GOLD("满级金币"), PROGRESS("收集进度");

    fun value(card: ReportCard): Double = when (this) {
        LEVEL -> card.level.toDouble()
        MISSING -> card.missingToMax.toDouble()
        GOLD -> card.maxGold.toDouble()
        PROGRESS -> if (card.missingToMax == 0) 1.0 else {
            card.totalCollected.toDouble() / (card.totalCollected + card.missingToMax)
        }
    }
}

data class CardFilter(
    val rarities: Set<Rarity> = emptySet(),
    val levels: IntRange = 1..16,
    val status: CardStatus = CardStatus.ALL,
    val sort: CardSort = CardSort.LEVEL,
    val descending: Boolean = true,
) {
    val restricted: Boolean
        get() = rarities.isNotEmpty() || levels != 1..16 || status != CardStatus.ALL

    fun applyTo(cards: List<ReportCard>, search: String): List<ReportCard> {
        val query = search.trim()
        val order = compareBy<ReportCard> { sort.value(it) }
        val directed = if (descending) order.reversed() else order
        return cards.filter { card ->
            (rarities.isEmpty() || card.rarity in rarities) &&
                card.level in levels && status.accepts(card) && card.name.contains(query, ignoreCase = true)
        }.sortedWith(directed.thenBy { it.name })
    }
}
