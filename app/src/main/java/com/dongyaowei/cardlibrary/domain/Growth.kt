package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import kotlin.math.ceil

const val DAY_MS = 86_400_000L

val ReportCard.stableId: String
    get() = href.trimEnd('/').removeSuffix("-ev1").removeSuffix("-hero")

fun PlayerReport.collectionPercent() =
    PlayerReportCalculator.percentage(PlayerReportCalculator.collectionSize(cards), totalMissing)

class Growth(history: List<PlayerReport>, days: Int) {
    private val last = history.last()
    val samples = history.filter { days == 0 || last.queriedAtMillis - it.queriedAtMillis <= days * DAY_MS }
    private val first = samples.first()
    val span = (last.queriedAtMillis - first.queriedAtMillis).toDouble() / DAY_MS
    private val baseline = first.cards.associateBy { it.stableId }
    private val pairs = last.cards.mapNotNull { card -> baseline[card.stableId]?.let { it to card } }
    val gained = Rarity.entries.associateWith { rarity ->
        pairs.filter { it.second.rarity == rarity }.sumOf { (old, new) ->
            (new.totalCollected - old.totalCollected).coerceAtLeast(0)
        }
    }
    val upgrades = pairs.sumOf { (old, new) -> (new.level - old.level).coerceAtLeast(0) }
    val maxed = pairs.count { (old, new) -> old.level < 16 && new.level >= 16 }
    val change = last.collectionPercent() - first.collectionPercent()
    val missing = Rarity.entries.associateWith { rarity ->
        last.cards.filter { it.rarity == rarity }.sumOf { it.missingToMax }
    }

    fun estimate(gain: Int, gap: Int): Int? = when {
        gap == 0 -> 0
        span < 1 || gain <= 0 -> null
        else -> ceil(gap * span / gain).toInt()
    }

    val collectionDays: Int? get() {
        val estimates = Rarity.entries.map { estimate(gained.getValue(it), missing.getValue(it)) ?: return null }
        return estimates.max()
    }
    val maxDays: Int? get() {
        val pace = estimate(maxed, last.cards.size - last.maxLevelCount) ?: return null
        return maxOf(pace, collectionDays ?: return null)
    }
}
