package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import com.dongyaowei.cardlibrary.model.WildcardCounts
import java.util.Locale

fun progressLabel(percent: Double, missing: Int): String {
    if (missing == 0) return "100.0%"
    for (digits in 1..4) {
        val number = String.format(Locale.US, "%.${digits}f", percent)
        if (!number.startsWith("100.")) return "$number%"
    }
    return "<100%"
}

fun progressBarValue(percent: Double, missing: Int): Float =
    if (missing == 0) 1f else (percent / 100).toFloat().coerceIn(0f, .99f)

data class UpgradePlan(
    val upgrades: List<ReportCard>,
    val goldLeft: Int,
    val wildcardsLeft: Map<Rarity, Int>,
    val allocated: Map<String, Int>,
)

object UpgradePlanner {
    private data class Choice(
        val gold: Int = 0,
        val tickets: Int = 0,
        val cards: List<ReportCard> = emptyList(),
    )

    // Only keep choices that improve wildcard use as gold cost grows for the same card count.
    private fun byRarity(cards: List<ReportCard>, gold: Int, available: Int): List<Choice> {
        val options = MutableList(cards.size + 1) { emptyList<Choice>() }
        options[0] = listOf(Choice())
        cards.forEachIndexed { index, card ->
            for (count in index + 1 downTo 1) {
                val additions = options[count - 1].mapNotNull { old ->
                    val cost = old.gold + card.maxGold
                    val used = old.tickets + card.missingToMax
                    if (cost > gold || used > available) null else Choice(cost, used, old.cards + card)
                }
                if (additions.isEmpty()) continue
                val sorted = (options[count] + additions).sortedWith(compareBy({ it.gold }, { it.tickets }))
                var best = Int.MAX_VALUE
                options[count] = sorted.filter {
                    if (it.tickets >= best) false else {
                        best = it.tickets
                        true
                    }
                }
            }
        }
        return options.mapNotNull { it.firstOrNull() }
    }

    // Once a rarity is processed, only the shared gold budget links it to later rarities.
    private fun maximize(cards: List<ReportCard>, gold: Int, available: Map<Rarity, Int>): List<ReportCard> {
        var choices = listOf(Choice())
        for ((rarity, group) in cards.groupBy { it.rarity }) {
            val local = byRarity(group, gold, available.getValue(rarity))
            val next = mutableMapOf<Int, Choice>()
            for (prior in choices) {
                for (option in local) {
                    val cost = prior.gold + option.gold
                    val count = prior.cards.size + option.cards.size
                    if (cost > gold || cost >= (next[count]?.gold ?: Int.MAX_VALUE)) continue
                    next[count] = Choice(gold = cost, cards = prior.cards + option.cards)
                }
            }
            choices = next.values.toList()
        }
        return choices.maxBy { it.cards.size }.cards
    }

    fun calculate(
        cards: List<ReportCard>,
        gold: Int,
        wildcards: WildcardCounts,
        priority: Set<String> = emptySet(),
        manual: Map<String, Int> = emptyMap(),
    ): UpgradePlan {
        var balance = gold.coerceAtLeast(0)
        val remaining = Rarity.entries.associateWith { wildcards.forRarity(it).coerceAtLeast(0) }.toMutableMap()
        val allocated = mutableMapOf<String, Int>()
        val candidates = cards.filter { it.level < 16 }.map { card ->
            val available = remaining.getValue(card.rarity)
            val reserved = manual.getOrDefault(card.href, 0).coerceIn(0, minOf(available, card.missingToMax))
            remaining[card.rarity] = available - reserved
            if (reserved > 0) allocated[card.href] = reserved
            card.copy(missingToMax = card.missingToMax - reserved)
        }
        val (first, rest) = candidates.partition { it.href in priority }
        val chosen = mutableListOf<ReportCard>()
        for (group in listOf(first, rest)) {
            for (card in maximize(group, balance, remaining)) {
                balance -= card.maxGold
                remaining[card.rarity] = remaining.getValue(card.rarity) - card.missingToMax
                allocated[card.href] = allocated.getOrDefault(card.href, 0) + card.missingToMax
                chosen += card
            }
        }
        return UpgradePlan(chosen, balance, remaining, allocated)
    }
}
