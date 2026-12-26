package com.dongyaowei.cardlibrary.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dongyaowei.cardlibrary.domain.DeckCost
import com.dongyaowei.cardlibrary.domain.progressLabel
import com.dongyaowei.cardlibrary.domain.stableId
import com.dongyaowei.cardlibrary.model.*
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class Deck(val name: String, val ids: Set<String>)

@Composable
internal fun DeckScreen(report: PlayerReport, wildcards: WildcardCounts, back: () -> Unit) {
    val prefs = LocalContext.current.plannerPreferences()
    val tag = report.profile.tag
    val key = "$tag.decks"
    val balance = prefs.getInt("$tag.gold", 0)
    val catalog = remember(report) { report.cards.associateBy { it.stableId } }
    var active by remember(tag) { mutableStateOf(prefs.getStringSet("$tag.deck", emptySet()).orEmpty().toSet()) }
    var decks by remember(tag) {
        val stored = prefs.getString(key, null)
        mutableStateOf(when {
            stored != null -> Json.decodeFromString<List<Deck>>(stored)
            active.size == 8 -> listOf(Deck("常用卡组", active))
            else -> emptyList()
        })
    }
    var editing by remember { mutableStateOf<Deck?>(null) }
    var removing by remember { mutableStateOf<Deck?>(null) }
    fun save(updated: List<Deck>, preferred: Set<String> = active) {
        prefs.edit().putString(key, Json.encodeToString(updated)).putStringSet("$tag.deck", preferred).apply()
        decks = updated
        active = preferred
    }
    val draft = editing
    if (draft != null) {
        DeckEditor(draft, report.cards, decks, { editing = null }) { deck ->
            val other = decks - draft
            val preferred = if (draft.ids == active && draft.ids.isNotEmpty()) deck.ids else active
            save(listOf(deck) + other, preferred)
            editing = null
        }
        return
    }
    FeaturePage("我的卡组", back) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(report.profile.name, style = MaterialTheme.typography.titleLarge)
                Text("每套单独试算 · 可用金币 ${formatNumber(balance)}", color = Muted)
                Button({ editing = Deck("", emptySet()) }, Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text("新建卡组")
                }
            }
            if (decks.isEmpty()) item {
                InfoPanel { Text("选择 8 张卡牌，查看升满整套卡组所需的金币和各类外卡。") }
            }
            items(decks, key = { it.name }) { deck ->
                val cards = deck.ids.mapNotNull(catalog::get)
                InfoPanel {
                    Text(deck.name, style = MaterialTheme.typography.titleLarge)
                    CardStrip(cards)
                    if (cards.size == 8) {
                        DeckSummary(DeckCost(cards, wildcards, balance))
                    } else Text("有卡牌未出现在当前报告中，请编辑后重新选卡。")
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton({ editing = deck }) { Text("编辑") }
                        TextButton({ removing = deck }) { Text("删除") }
                        TextButton({ save(decks, deck.ids) }, enabled = active != deck.ids && cards.size == 8) {
                            Text(if (active == deck.ids) "当前常用" else "设为常用")
                        }
                    }
                }
            }
        }
    }
    removing?.let { deck ->
        AlertDialog(onDismissRequest = { removing = null },
            title = { Text("删除「${deck.name}」？") },
            text = { Text(if (active == deck.ids) "升级规划中的常用卡组也将清空。" else "删除后需要重新创建。") },
            confirmButton = {
                TextButton({
                    save(decks - deck, if (active == deck.ids) emptySet() else active)
                    removing = null
                }) { Text("删除") }
            },
            dismissButton = { TextButton({ removing = null }) { Text("取消") } })
    }
}

@Composable
private fun CardStrip(cards: List<ReportCard>) {
    cards.chunked(4).forEach { group ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.forEach { card ->
                Column(Modifier.weight(1f)) {
                    CardImage(card, Modifier.fillMaxWidth().height(82.dp))
                    Text(card.title, style = MaterialTheme.typography.labelSmall)
                    Text("Lv.${card.level}", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
            repeat(4 - group.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DeckSummary(cost: DeckCost) {
    Text(String.format(Locale.US, "满级 %d / 8  ·  平均等级 %.2f", cost.maxed, cost.level), fontWeight = FontWeight.Bold)
    Text("外卡抵扣后 ${progressLabel(cost.progress, cost.missing)} · 缺 ${formatNumber(cost.missing)} 张")
    LinearProgressIndicator(progress = { com.dongyaowei.cardlibrary.domain.progressBarValue(cost.progress, cost.missing) }, modifier = Modifier.fillMaxWidth())
    Text("升满需 ${formatNumber(cost.gold)} 金币 · 还差 ${formatNumber(cost.goldGap)}", color = Forest)
    Rarity.entries.filter { cost.raw.getValue(it) > 0 }.forEach { rarity ->
        val raw = cost.raw.getValue(rarity)
        val gap = cost.gaps.getValue(rarity)
        Text("${rarity.displayName}  原缺 ${formatNumber(raw)} · 抵扣 ${formatNumber(raw - gap)} · 缺 ${formatNumber(gap)}", color = Muted)
    }
}

@Composable
private fun DeckEditor(original: Deck, cards: List<ReportCard>, decks: List<Deck>, cancel: () -> Unit, save: (Deck) -> Unit) {
    var name by remember { mutableStateOf(original.name) }
    var selected by remember { mutableStateOf(original.ids.intersect(cards.map { it.stableId }.toSet())) }
    var picking by remember { mutableStateOf(false) }
    val duplicate = decks.any { it != original && (it.name == name.trim() || it.ids == selected) }
    FeaturePage(if (original.name.isEmpty()) "新建卡组" else "编辑卡组", cancel) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedTextField(name, { if (it.length <= 24) name = it }, Modifier.fillMaxWidth(),
                    label = { Text("卡组名称") }, singleLine = true)
            }
            item { CardStrip(cards.filter { it.stableId in selected }) }
            item {
                OutlinedButton({ picking = true }, Modifier.fillMaxWidth()) { Text("选择卡牌 · ${selected.size} / 8") }
                if (duplicate) Text("名称或卡牌组合与已有卡组重复", color = MaterialTheme.colorScheme.error)
                Button({ save(Deck(name.trim(), selected)) }, Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && selected.size == 8 && !duplicate) { Text("保存卡组") }
            }
        }
    }
    if (picking) {
        UpgradePicker(Picker.DECK, cards, selected, emptyMap(), { picking = false }) { card ->
            selected = if (card.stableId in selected) selected - card.stableId else selected + card.stableId
        }
    }
}
