package com.dongyaowei.cardlibrary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dongyaowei.cardlibrary.domain.*
import com.dongyaowei.cardlibrary.model.*

@Composable
fun ResultScreen(
    history: suspend (PlayerReport) -> List<PlayerReport>,
    report: PlayerReport,
    isCached: Boolean,
    wildcards: WildcardCounts,
    onBack: () -> Unit,
    onUpdate: () -> Unit,
    onSaveWildcards: (WildcardCounts) -> Unit,
) {
    var decks by rememberSaveable { mutableStateOf(false) }
    var trends by rememberSaveable { mutableStateOf(false) }
    var planning by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    val display = LocalDisplay.current
    val grid = display.grid
    val narrow = LocalConfiguration.current.screenWidthDp < 355 || LocalDensity.current.fontScale > 1.15f
    val columns = if (narrow) 3 else 4
    val scroll = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by remember { mutableStateOf(CardFilter()) }
    var detail by remember { mutableStateOf<ReportCard?>(null) }
    var openCard by rememberSaveable { mutableStateOf<String?>(null) }
    var editWildcards by rememberSaveable { mutableStateOf(false) }
    var showGains by rememberSaveable { mutableStateOf(false) }
    val localized = remember(report) {
        report.copy(
            cards = report.cards.map { it.copy(name = CardNameFormatter.displayName(it.name)) },
            cardGains = report.cardGains.map { it.copy(name = CardNameFormatter.displayName(it.name)) },
        )
    }
    val deduction = remember(report, wildcards) { WildcardDeductionCalculator.calculate(report, wildcards) }
    val gold = remember(report) { GoldSummaryCalculator.calculate(report.cards) }
    if (decks) {
        DeckScreen(localized, wildcards) { decks = false }
        return
    }
    if (trends) {
        GrowthScreen(report, history) { trends = false }
        return
    }
    if (planning) {
        UpgradeScreen(localized, wildcards, deduction, onSaveWildcards) { planning = false }
        return
    }
    val groups = remember(localized, filter, query) {
        filter.applyTo(localized.cards, query).groupBy { it.rarity }
    }
    val restricted = query.isNotBlank() || filter.restricted
    var expanded by remember(query, filter.rarities, filter.levels, filter.status) {
        mutableStateOf(if (restricted) groups.keys else emptySet())
    }
    val allExpanded = groups.isNotEmpty() && expanded.containsAll(groups.keys)
    val toolbarIndex = 2 + listOf(editWildcards, showGains).count { it }
    fun showFirstMatch() {
        if (scroll.firstVisibleItemIndex >= toolbarIndex) scroll.requestScrollToItem(toolbarIndex)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = scroll,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item("overview") {
            ReportHeader(report, isCached, deduction, gold.totalGoldToMax, onBack, onUpdate)
        }
        item("sections") {
            Surface(Modifier.padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), color = Panel) {
                Column {
                    FeatureLink("成长趋势", "统计与预测") { trends = true }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    FeatureLink("我的卡组", "养成计算器") { decks = true }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    PlannerEntry(report.profile.tag) { planning = true }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SectionToggle("魔法外卡", "已抵扣 ${formatNumber(report.totalMissing - deduction.totalMissingAfterDeduction)} 张", editWildcards) {
                        editWildcards = !editWildcards
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val gains = if (report.comparedToQueriedAtMillis == null) "首次记录" else {
                        "+${formatNumber(report.cardGains.sumOf { it.amount })} 张"
                    }
                    SectionToggle("本次新增", gains, showGains) { showGains = !showGains }
                }
            }
        }
        if (editWildcards) item("wildcards") {
            WildcardEditor(wildcards) {
                onSaveWildcards(it)
                editWildcards = false
            }
        }
        if (showGains) item("gains") { CardGainSection(localized) }

        stickyHeader(key = "controls") {
            CollectionControls(
                query = query,
                filter = filter,
                matches = groups.values.sumOf { it.size },
                expanded = allExpanded,
                onQuery = {
                    query = it
                    if (it.isNotBlank()) scroll.requestScrollToItem(toolbarIndex)
                },
                onFilter = {
                    filter = it
                    showFirstMatch()
                },
                onLayout = {
                    display.toggleLayout()
                    showFirstMatch()
                },
                onExpand = {
                    expanded = if (allExpanded) emptySet() else groups.keys
                    showFirstMatch()
                },
            )
        }
        if (groups.isEmpty()) item {
            Text("没有匹配的卡牌", Modifier.padding(20.dp), color = Muted)
        }
        deduction.summaries.forEach { summary ->
            val rarity = summary.rarity
            val cards = groups[rarity] ?: return@forEach
            val isOpen = rarity in expanded
            item(rarity.name) {
                val total = localized.cards.count { it.rarity == rarity }
                RarityHeader(
                    summary,
                    gold.raritySummaries.first { it.rarity == rarity }.goldToMax,
                    if (restricted) "匹配 ${cards.size} / $total 种" else "$total 种",
                    isOpen,
                ) { expanded = if (isOpen) expanded - rarity else expanded + rarity }
            }
            if (isOpen && grid) {
                items(cards.chunked(columns), key = { "grid:${it.first().href}" }) { row ->
                    CardGridRow(row, columns) { detail = it }
                }
            } else if (isOpen) {
                items(cards, key = { it.href }) { card ->
                    CardListItem(card, openCard == card.href) {
                        openCard = if (openCard == card.href) null else card.href
                    }
                }
            }
        }
        item("notes") { ReportNotes(report) }
    }
    detail?.let { CardDetailSheet(it) { detail = null } }
}

@Composable
private fun SectionToggle(label: String, info: String, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold)
        Text(info, fontSize = 13.sp, color = Forest)
        ExpandArrow(open)
    }
}

@Composable
private fun ExpandArrow(open: Boolean) {
    Icon(if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, null, tint = Muted)
}

@Composable
private fun ReportHeader(
    report: PlayerReport,
    cached: Boolean,
    deduction: WildcardDeductionResult,
    gold: Int,
    onBack: () -> Unit,
    onUpdate: () -> Unit,
) {
    var details by rememberSaveable { mutableStateOf(false) }
    val progress = deduction.overallProgressAfterDeduction
    val profile = report.profile
    Column(
        Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(DeepForest, HeaderEnd)))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回我的账号", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(profile.name, fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Color.White)
                Text(profile.tag, color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
            }
            ThemeToggle(Color.White)
            IconButton(onClick = onUpdate) { Icon(Icons.Outlined.Refresh, "更新此账号", tint = Lime) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("收藏进度 · 外卡抵扣后", Modifier.weight(1f), color = Color.White, fontSize = 14.sp)
            Text(progressLabel(progress, deduction.totalMissingAfterDeduction), color = Lime, fontWeight = FontWeight.Black, fontSize = 24.sp)
        }
        LinearProgressIndicator(
            progress = { progressBarValue(progress, deduction.totalMissingAfterDeduction) },
            modifier = Modifier.fillMaxWidth().height(7.dp),
            color = Lime,
            trackColor = Color.White.copy(alpha = .18f),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            HeaderMetric("已满级", "${report.maxLevelCount} / ${report.cards.size}")
            HeaderMetric("未满级", "${report.cards.size - report.maxLevelCount}")
            HeaderMetric("还缺卡牌", "${formatNumber(deduction.totalMissingAfterDeduction)} 张")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("升满所需金币", Modifier.weight(1f), fontSize = 14.sp, color = Color.White)
            Text(formatNumber(gold), fontWeight = FontWeight.Bold, fontSize = 21.sp, color = Color(0xFFFFDD89))
        }
        Row(
            Modifier.fillMaxWidth().clickable { details = !details }.heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val time = formatSavedTime(report.queriedAtMillis)
            Text(if (cached) "历史记录 · $time" else "更新于 $time", Modifier.weight(1f), fontSize = 12.sp, color = Color.White)
            Text("账号详情", color = Color.White, fontSize = 13.sp)
            Icon(if (details) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, null, tint = Color.White)
        }
        if (details) {
            Text("最高奖杯 ${formatNumber(profile.personalBest)} · 部落 ${profile.clanName}", color = Color.White, fontSize = 14.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HeaderMetric("总游戏时长", formatPlayTime(report.totalPlayTimeHours))
                HeaderMetric("总游戏场次", report.totalGames?.let(::formatNumber) ?: "未知")
            }
        }
    }
}

@Composable
private fun HeaderMetric(label: String, value: String) {
    Column {
        Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = .82f))
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

@Composable
private fun RarityHeader(
    summary: DeductedRaritySummary,
    gold: Int,
    count: String,
    open: Boolean,
    onToggle: () -> Unit,
) {
    val color = rarityColor(summary.rarity)
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = Panel,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).background(color, RoundedCornerShape(5.dp)))
                Text(summary.rarity.displayName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(count, Modifier.weight(1f), color = Muted, fontSize = 12.sp)
                Text(progressLabel(summary.progressAfterDeduction, summary.missingAfterDeduction), fontWeight = FontWeight.Bold, color = Forest)
                ExpandArrow(open)
            }
            LinearProgressIndicator(
                progress = { progressBarValue(summary.progressAfterDeduction, summary.missingAfterDeduction) },
                modifier = Modifier.fillMaxWidth(),
                color = color,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(
                "全组还缺 ${formatNumber(summary.missingAfterDeduction)} 张 · 需 ${formatNumber(gold)} 金币",
                fontSize = 13.sp,
            )
            if (summary.wildcardCount > 0) {
                Text("原缺 ${formatNumber(summary.originalMissing)} · 外卡 ${formatNumber(summary.wildcardCount)}", color = Muted, fontSize = 12.sp)
            }
        }
    }
}
