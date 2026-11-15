package com.dongyaowei.cardlibrary.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CardCatalogEntry(
    val href: String,
    val name: String,
    val rarityId: Int,
)

@Singleton
class CardCatalog @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val entries: List<CardCatalogEntry> by lazy {
        val raw = context.assets.open("cards.json")
            .bufferedReader()
            .use { it.readText() }
            .removePrefix("\uFEFF")
        Json.decodeFromString(raw)
    }

    private val byHref: Map<String, CardCatalogEntry> by lazy {
        entries.associateBy { it.href }
    }

    fun find(href: String): CardCatalogEntry? = byHref[href]
}
