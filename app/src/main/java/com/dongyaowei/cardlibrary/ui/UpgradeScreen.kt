package com.dongyaowei.cardlibrary.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dongyaowei.cardlibrary.domain.PlayerReportCalculator
import com.dongyaowei.cardlibrary.domain.UpgradePlan
import com.dongyaowei.cardlibrary.domain.UpgradePlanner
import com.dongyaowei.cardlibrary.domain.WildcardDeductionResult
import com.dongyaowei.cardlibrary.domain.progressLabel
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import com.dongyaowei.cardlibrary.model.WildcardCounts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Strategy(val label: String) {
    COUNT("满级数量优先"), TARGETS("指定卡牌优先"), DECK("常用卡组优先"),
}

private enum class Picker { TARGETS, DECK, MANUAL }

private fun Context.plannerPreferences() = getSharedPreferences("upgrade_plan", Context.MODE_PRIVATE)

private val ReportCard.planId: String
    get() = href.trimEnd('/').removeSuffix("-ev1").removeSuffix("-hero")

@Composable
internal fun PlannerEntry(tag: String, onClick: () -> Unit) {
    val prefs = LocalContext.current.plannerPreferences()
    val gold = prefs.getInt("$tag.gold", 0)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Calculate, contentDescription = null, tint = Forest)
        Text("升级规划", Modifier.weight(1f), fontWeight = FontWeight.Bold)
        Text(if (gold > 0) "${formatNumber(gold)} 金币" else "打开", color = Forest)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun UpgradeScreen(
    report: PlayerReport,
    wildcards: WildcardCounts,
    deduction: WildcardDeductionResult,
    onSaveWildcards: (WildcardCounts) -> Unit,
    onBack: () -> Unit,
) {
    val prefs = LocalContext.current.plannerPreferences()
    val tag = report.profile.tag
    var gold by remember(tag) { mutableIntStateOf(prefs.getInt("$tag.gold", 0)) }
    var strategy by rememberSaveable(tag) { mutableStateOf(Strategy.COUNT) }
    var targets by remember(tag) { mutableStateOf(prefs.getStringSet("$tag.targets", emptySet()).orEmpty().toSet()) }
    var deck by remember(tag) { mutableStateOf(prefs.getStringSet("$tag.deck", emptySet()).orEmpty().toSet()) }
    var manual by remember(tag, wildcards) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var picker by remember { mutableStateOf<Picker?>(null) }
    var allocationCard by remember { mutableStateOf<ReportCard?>(null) }
    var editGold by remember { mutableStateOf(false) }
    var editWildcards by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    val selected = when (strategy) {
        Strategy.COUNT -> emptySet()
        Strategy.TARGETS -> targets
        Strategy.DECK -> deck
    }
    val cards = report.cards
    val priority = remember(cards, selected) { cards.filter { it.planId in selected }.map { it.href }.toSet() }
    val plan by produceState<UpgradePlan?>(
        initialValue = null,
        key1 = cards,
        key2 = gold to wildcards,
        key3 = priority to manual,
    ) {
        value = null
        value = withContext(Dispatchers.Default) {
            UpgradePlanner.calculate(cards, gold, wildcards, priority, manual)
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("升级规划") },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回") }
            },
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item("resources") {
                PlannerPanel {
                    Text(report.profile.name, style = MaterialTheme.typography.titleMedium)
                    PlannerAction("金币余额", formatNumber(gold), "录入") { editGold = true }
                    PlannerAction("魔法外卡", "${Rarity.entries.sumOf { wildcards.forRarity(it).toLong() }} 张", "编辑") {
                        editWildcards = true
                    }
                    HorizontalDivider()
                    PlannerAction("手动分配外卡", "${formatNumber(manual.values.sum())} 张", "分配") { picker = Picker.MANUAL }
                    if (manual.isNotEmpty()) {
                        TextButton(onClick = { manual = emptyMap() }, Modifier.align(Alignment.End)) { Text("清除试分配") }
                    }
                }
            }
            item("strategy") {
                PlannerPanel {
                    Text("升级策略", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Strategy.entries.forEach { option ->
                            FilterChip(selected = strategy == option, onClick = { strategy = option }, label = { Text(option.label) })
                        }
                    }
                    when (strategy) {
                        Strategy.COUNT -> Text("用现有资源尽量多升满卡牌。", color = Muted)
                        Strategy.TARGETS -> PlannerAction("指定卡牌", "已选 ${targets.size} 种", "选卡") { picker = Picker.TARGETS }
                        Strategy.DECK -> PlannerAction("常用卡组", "已选 ${deck.size} / 8", "选卡") { picker = Picker.DECK }
                    }
                }
            }
            val result = plan
            if (result == null) {
                item("loading") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            } else {
                item("result") {
                    val gap = (report.totalMissing - result.allocated.values.sum()).coerceAtLeast(0)
                    val percent = PlayerReportCalculator.percentage(deduction.collectionSize, gap)
                    PlannerPanel {
                        Text("试算结果", style = MaterialTheme.typography.titleMedium)
                        Text("可新增满级 ${result.upgrades.size} 种", style = MaterialTheme.typography.headlineSmall, color = Forest)
                        Text("满级卡牌 ${report.maxLevelCount + result.upgrades.size} / ${cards.size}")
                        Text("金币剩余 ${formatNumber(result.goldLeft)} · 消耗 ${formatNumber(gold - result.goldLeft)}")
                        Text("外卡分配后收藏进度 ${progressLabel(percent, gap)} · 还缺 ${formatNumber(gap)} 张")
                        HorizontalDivider()
                        Text("剩余外卡", fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Rarity.entries.forEach { rarity ->
                                Text("${rarity.displayName} ${formatNumber(result.wildcardsLeft.getValue(rarity))}", color = Muted)
                            }
                        }
                        val upgraded = result.upgrades.map { it.href }.toSet()
                        val unmet = cards.filter { it.href in priority && it.level < 16 && it.href !in upgraded }
                        if (unmet.isNotEmpty()) Text("暂无法升满 · ${unmet.joinToString("、") { it.title }}", color = Muted)
                        if (result.upgrades.isEmpty()) Text("当前资源不足以再升满卡牌。", color = Muted)
                    }
                }
                items(result.upgrades, key = { "upgrade:${it.href}" }) { card ->
                    PlannerCardRow(card, "Lv.${card.level} → Lv.16 · ${formatNumber(card.maxGold)} 金币") {
                        val used = result.allocated.getOrDefault(card.href, 0)
                        if (used > 0) Text("${card.rarity.displayName}外卡 $used", color = Forest)
                    }
                }
            }
        }
    }

    if (editGold) {
        AmountDialog(
            title = "金币余额",
            description = "保存到当前账号，供升级规划试算。",
            current = gold,
            limit = Int.MAX_VALUE,
            onDismiss = { editGold = false },
        ) {
            gold = it
            prefs.edit().putInt("$tag.gold", it).apply()
            editGold = false
        }
    }
    if (editWildcards) {
        ModalBottomSheet(onDismissRequest = { editWildcards = false }) {
            WildcardEditor(wildcards) {
                onSaveWildcards(it)
                editWildcards = false
            }
        }
    }
    picker?.let { mode ->
        val picked = when (mode) {
            Picker.DECK -> deck
            Picker.TARGETS -> targets
            Picker.MANUAL -> emptySet()
        }
        UpgradePicker(
            mode = mode,
            cards = cards,
            picked = picked,
            manual = manual,
            onDismiss = { picker = null },
        ) { card ->
            if (mode == Picker.MANUAL) {
                allocationCard = card
            } else {
                val update = if (card.planId in picked) picked - card.planId else picked + card.planId
                if (mode == Picker.DECK) {
                    deck = update
                    prefs.edit().putStringSet("$tag.deck", update).apply()
                } else {
                    targets = update
                    prefs.edit().putStringSet("$tag.targets", update).apply()
                }
            }
        }
    }
    allocationCard?.let { card ->
        val otherReserved = cards.filter { it.rarity == card.rarity && it.href != card.href }
            .sumOf { manual.getOrDefault(it.href, 0) }
        val limit = minOf(card.missingToMax, (wildcards.forRarity(card.rarity) - otherReserved).coerceAtLeast(0))
        AmountDialog(
            title = card.title,
            description = "还缺 ${formatNumber(card.missingToMax)} 张 · 最多可分配 ${formatNumber(limit)} 张${card.rarity.displayName}外卡",
            current = manual.getOrDefault(card.href, 0),
            limit = limit,
            onDismiss = { allocationCard = null },
        ) { amount ->
            manual = if (amount == 0) manual - card.href else manual + (card.href to amount)
            allocationCard = null
        }
    }
}

@Composable
private fun PlannerPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun PlannerAction(title: String, value: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(value, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onClick) { Text(action) }
    }
}

@Composable
private fun PlannerCardRow(card: ReportCard, detail: String, trailing: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CardImage(card, Modifier.size(width = 40.dp, height = 48.dp))
        Column(Modifier.weight(1f)) {
            Text(card.title, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        trailing()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpgradePicker(
    mode: Picker,
    cards: List<ReportCard>,
    picked: Set<String>,
    manual: Map<String, Int>,
    onDismiss: () -> Unit,
    onCard: (ReportCard) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val visible = remember(cards, mode, query) {
        cards.filter {
            val eligible = when (mode) {
                Picker.TARGETS -> it.level < 16
                Picker.MANUAL -> it.missingToMax > 0
                Picker.DECK -> true
            }
            eligible && it.name.contains(query.trim(), ignoreCase = true)
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(.86f).padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (mode) {
                        Picker.TARGETS -> "指定卡牌 · ${picked.size}"
                        Picker.DECK -> "常用卡组 · ${picked.size} / 8"
                        Picker.MANUAL -> "手动分配外卡"
                    },
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onDismiss) { Text("完成") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索卡牌") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            LazyColumn(Modifier.weight(1f)) {
                if (visible.isEmpty()) item { Text("没有符合条件的卡牌", Modifier.padding(16.dp), color = Muted) }
                items(visible, key = { it.href }) { card ->
                    val checked = card.planId in picked
                    val enabled = mode != Picker.DECK || checked || picked.size < 8
                    Surface(onClick = { onCard(card) }, enabled = enabled, color = Panel) {
                        PlannerCardRow(card, "${card.rarity.displayName} · Lv.${card.level} · 还缺 ${formatNumber(card.missingToMax)} 张") {
                            if (mode == Picker.MANUAL) {
                                val reserved = manual.getOrDefault(card.href, 0)
                                Text(if (reserved == 0) "分配" else "已分配 $reserved", color = Forest)
                            } else {
                                Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountDialog(
    title: String,
    description: String,
    current: Int,
    limit: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf(if (current == 0) "" else current.toString()) }
    val amount = if (input.isEmpty()) 0 else input.toIntOrNull()
    val valid = amount != null && amount in 0..limit
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description)
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 10 && it.all { digit -> digit in '0'..'9' }) input = it },
                    label = { Text("数量") },
                    isError = !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            }
        },
        confirmButton = { TextButton(onClick = { amount?.let(onSave) }, enabled = valid) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
