package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.CardGain
import com.dongyaowei.cardlibrary.model.ReportCard

object CardDeltaCalculator {
    fun compare(
        previous: List<ReportCard>,
        current: List<ReportCard>,
    ): List<CardGain> {
        val previousByHref = previous.associateBy { it.href }
        return current.mapNotNull { card ->
            val oldAmount = previousByHref[card.href]?.totalCollected ?: 0
            val amount = card.totalCollected - oldAmount
            if (amount > 0) {
                CardGain(
                    href = card.href,
                    name = card.name,
                    amount = amount,
                )
            } else {
                null
            }
        }.sortedWith(
            compareByDescending<CardGain> { it.amount }
                .thenBy { it.name },
        )
    }
}
