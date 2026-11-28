package com.dongyaowei.cardlibrary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dongyaowei.cardlibrary.domain.CardNameFormatter
import com.dongyaowei.cardlibrary.domain.GoldSummaryCalculator
import com.dongyaowei.cardlibrary.domain.WildcardDeductionCalculator
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import com.dongyaowei.cardlibrary.model.WildcardCounts
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ResultScreen(
    report: PlayerReport,
    isCached: Boolean,
    wildcards: WildcardCounts,
    onBack: () -> Unit,
    onUpdate: () -> Unit,
    onSaveWildcards: (WildcardCounts) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var descending by remember { mutableStateOf(true) }
    val expanded = remember { mutableStateMapOf<Rarity, Boolean>() }
    val localizedReport = remember(report) {
        report.copy(
            cards = report.cards.map { card ->
                card.copy(name = CardNameFormatter.displayName(card.name))
            },
            cardGains = report.cardGains.map { gain ->
                gain.copy(name = CardNameFormatter.displayName(gain.name))
            },
        )
    }
    val deduction = remember(localizedReport, wildcards) {
        WildcardDeductionCalculator.calculate(localizedReport, wildcards)
    }
    val goldSummary = remember(localizedReport.cards) {
        GoldSummaryCalculator.calculate(localizedReport.cards)
    }

    val filteredCards = remember(query, localizedReport) {
        localizedReport.cards.filter { it.name.contains(query, ignoreCase = true) }
    }
    val visibleRarities = Rarity.entries.filter { rarity ->
        filteredCards.any { it.rarity == rarity }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ReportHero(
                report = localizedReport,
                isCached = isCached,
                totalMissing = deduction.totalMissingAfterDeduction,
                overallProgress = deduction.overallProgressAfterDeduction,
                totalGoldToMax = goldSummary.totalGoldToMax,
                onBack = onBack,
                onUpdate = onUpdate,
            )
        }
        item {
            WildcardEditor(
                wildcards = wildcards,
                onSave = onSaveWildcards,
            )
        }
        item {
            CardGainSection(report = localizedReport)
        }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "按稀有度展开",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row {
                        TextButton(onClick = {
                            visibleRarities.forEach { expanded[it] = true }
                        }) { Text("全部展开") }
                        TextButton(onClick = {
                            Rarity.entries.forEach { expanded[it] = false }
                        }) { Text("全部收起") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("搜索卡牌") },
                    )
                    OutlinedButton(onClick = { descending = !descending }) {
                        Icon(
                            imageVector = if (descending) {
                                Icons.Default.KeyboardArrowDown
                            } else {
                                Icons.Default.KeyboardArrowUp
                            },
                            contentDescription = null,
                        )
                        Text(if (descending) "降序" else "升序")
                    }
                }
            }
        }

        if (visibleRarities.isEmpty()) {
            item {
                Text(
                    text = "没有匹配的卡牌",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        items(visibleRarities) { rarity ->
            val summary = deduction.summaries.first { it.rarity == rarity }
            val goldToMax = goldSummary.raritySummaries
                .first { it.rarity == rarity }
                .goldToMax
            val groupCards = filteredCards.filter { it.rarity == rarity }
            val cards = if (descending) {
                groupCards.sortedWith(
                    compareByDescending<ReportCard> { it.level }.thenBy { it.name },
                )
            } else {
                groupCards.sortedWith(
                    compareBy<ReportCard> { it.level }.thenBy { it.name },
                )
            }
            RaritySection(
                rarity = rarity,
                originalMissing = summary.originalMissing,
                wildcardCount = summary.wildcardCount,
                missing = summary.missingAfterDeduction,
                progress = summary.progressAfterDeduction,
                goldToMax = goldToMax,
                cards = cards,
                expanded = expanded[rarity] == true || query.isNotBlank(),
                onToggle = { expanded[rarity] = expanded[rarity] != true },
            )
        }

        item {
            ReportNotes(report = localizedReport)
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CardGainSection(report: PlayerReport) {
    val totalGained = report.cardGains.sumOf { it.amount }
    val comparedAt = report.comparedToQueriedAtMillis?.let {
        Instant.ofEpochMilli(it)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(17.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "本次更新新增卡牌",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            if (comparedAt == null) {
                Text(
                    text = "首次查询，还没有上次数据可以比较。",
                    color = Muted,
                    fontSize = 13.sp,
                )
            } else if (report.cardGains.isEmpty()) {
                Text(
                    text = "与上次相比没有检测到新增卡牌。",
                    color = Muted,
                    fontSize = 13.sp,
                )
                Text(
                    text = "上次查询：$comparedAt",
                    color = Muted,
                    fontSize = 11.sp,
                )
            } else {
                Text(
                    text = "共新增 ${formatNumber(totalGained)} 张，涉及 ${report.cardGains.size} 种卡牌",
                    color = Forest,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "上次查询：$comparedAt",
                    color = Muted,
                    fontSize = 11.sp,
                )
                report.cardGains.forEach { gain ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = gain.name,
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "+${formatNumber(gain.amount)}",
                            color = WarmOrange,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WildcardEditor(
    wildcards: WildcardCounts,
    onSave: (WildcardCounts) -> Unit,
) {
    var common by remember(wildcards) { mutableStateOf(wildcards.common.toString()) }
    var rare by remember(wildcards) { mutableStateOf(wildcards.rare.toString()) }
    var epic by remember(wildcards) { mutableStateOf(wildcards.epic.toString()) }
    var legendary by remember(wildcards) {
        mutableStateOf(wildcards.legendary.toString())
    }
    var champion by remember(wildcards) { mutableStateOf(wildcards.champion.toString()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(17.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("魔法外卡", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                "按账号保存，只抵扣对应稀有度的总缺口，不分配到单张卡牌。",
                color = Muted,
                fontSize = 12.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WildcardInput("普通", common, { common = it }, Modifier.weight(1f))
                WildcardInput("稀有", rare, { rare = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WildcardInput("史诗", epic, { epic = it }, Modifier.weight(1f))
                WildcardInput("传奇", legendary, { legendary = it }, Modifier.weight(1f))
            }
            WildcardInput("英雄", champion, { champion = it }, Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        WildcardCounts(
                            common = common.toIntOrNull() ?: 0,
                            rare = rare.toIntOrNull() ?: 0,
                            epic = epic.toIntOrNull() ?: 0,
                            legendary = legendary.toIntOrNull() ?: 0,
                            champion = champion.toIntOrNull() ?: 0,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存抵扣")
            }
        }
    }
}

@Composable
private fun WildcardInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            val digits = input.filter(Char::isDigit).take(9)
            onValueChange(digits)
        },
        modifier = modifier,
        singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun ReportHero(
    report: PlayerReport,
    isCached: Boolean,
    totalMissing: Int,
    overallProgress: Double,
    totalGoldToMax: Int,
    onBack: () -> Unit,
    onUpdate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(DeepForest, Forest, Color(0xFF1D5D49)),
                ),
            )
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CLASH ROYALE · CARD COLLECTION",
                    color = Lime,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = report.profile.name,
                    color = Color.White,
                    fontSize = 31.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = report.profile.tag,
                    color = Color(0xFFD9E8DF),
                    fontSize = 13.sp,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(onClick = onBack) {
                    Text("新查询", color = Color.White)
                }
                OutlinedButton(onClick = onUpdate) {
                    Text("更新此账号", color = Lime)
                }
            }
        }
        Text(
            text = "最高奖杯 ${formatNumber(report.profile.personalBest)}  ·  部落 ${report.profile.clanName}",
            color = Color(0xFFC7D9D0),
            fontSize = 12.sp,
        )
        if (isCached) {
            Text(
                text = "正在查看历史记录，最后更新于 ${
                    Instant.ofEpochMilli(report.queriedAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                }",
                color = Color(0xFFFFE39B),
                fontSize = 12.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroMetric(
                formatPlayTime(report.totalPlayTimeHours),
                "总游戏时长",
                Modifier.weight(1f),
            )
            HeroMetric(
                report.totalGames?.let(::formatNumber) ?: "未知",
                "总游戏场次",
                Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroMetric(formatNumber(totalMissing), "外卡抵扣后还缺", Modifier.weight(1f))
            HeroMetric(report.cards.size.toString(), "纳入统计", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroMetric(report.maxLevelCount.toString(), "已满级", Modifier.weight(1f))
            HeroMetric("${overallProgress.formatOne()}%", "数量进度", Modifier.weight(1f))
        }
        HeroMetric(
            formatNumber(totalGoldToMax),
            "到满级所需金币",
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HeroMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(text = label, color = Color(0xFFC7D9D0), fontSize = 11.sp)
    }
}

@Composable
private fun RaritySection(
    rarity: Rarity,
    originalMissing: Int,
    wildcardCount: Int,
    missing: Int,
    progress: Double,
    goldToMax: Int,
    cards: List<ReportCard>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val color = rarityColor(rarity)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(17.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(color),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(rarity.displayName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "${cards.size} 张卡牌 · 原缺 ${formatNumber(originalMissing)} · 外卡 ${formatNumber(wildcardCount)}",
                        fontSize = 10.sp,
                        color = Muted,
                    )
                    Text(
                        "到满级金币 ${formatNumber(goldToMax)}",
                        fontSize = 10.sp,
                        color = Forest,
                    )
                }
                SummaryValue(formatNumber(missing), "抵扣后缺口")
                SummaryValue("${progress.formatOne()}%", "数量进度", color = Forest)
                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.KeyboardArrowUp
                    } else {
                        Icons.Default.KeyboardArrowDown
                    },
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = Forest,
                )
            }
            if (expanded) {
                LinearProgressIndicator(
                    progress = { (progress / 100.0).toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp),
                    color = color,
                    trackColor = Line,
                )
                CardTable(cards = cards)
            }
        }
    }
}

@Composable
private fun SummaryValue(value: String, label: String, color: Color = Ink) {
    Column(horizontalAlignment = Alignment.End) {
        Text(value, fontWeight = FontWeight.Bold, color = color, fontSize = 13.sp)
        Text(label, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun CardTable(cards: List<ReportCard>) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .widthIn(min = 900.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        TableRow(
            values = listOf(
                "卡牌", "等级", "当前持有", "升下一级还缺", "到满级还差",
                "累计获得", "升下一级金币", "到满级金币",
            ),
            header = true,
        )
        cards.forEach { card ->
            TableRow(
                values = listOf(
                    card.name,
                    "Lv ${card.level}",
                    if (card.level >= 16) "—" else formatNumber(card.current),
                    formatNumber(card.nextMissing),
                    formatNumber(card.missingToMax),
                    formatNumber(card.totalCollected),
                    if (card.level >= 16) "—" else formatNumber(card.nextGold),
                    if (card.level >= 16) "—" else formatNumber(card.maxGold),
                ),
                highlightMissing = card.missingToMax > 0,
            )
        }
    }
}

@Composable
private fun TableRow(
    values: List<String>,
    header: Boolean = false,
    highlightMissing: Boolean = false,
) {
    val widths = listOf(180.dp, 72.dp, 100.dp, 112.dp, 112.dp, 100.dp, 112.dp, 112.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (header) Color(0xFFF5F0E4) else Color.Transparent)
            .padding(vertical = if (header) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        values.forEachIndexed { index, value ->
            Text(
                text = value,
                modifier = Modifier
                    .width(widths[index])
                    .wrapContentHeight(),
                textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
                fontSize = if (header) 10.sp else 12.sp,
                fontWeight = if (header) FontWeight.Bold else {
                    if (index == 0) FontWeight.SemiBold else FontWeight.Normal
                },
                color = when {
                    header || index > 0 -> if (index == 4 && highlightMissing) {
                        Color(0xFFA34522)
                    } else {
                        if (header) Muted else Ink
                    }
                    else -> Ink
                },
            )
        }
    }
}

@Composable
private fun ReportNotes(report: PlayerReport) {
    val queryTime = remember(report.queriedAtMillis) {
        Instant.ofEpochMilli(report.queriedAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Panel)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text("数据说明", fontWeight = FontWeight.Bold)
        Text(
            "查询时间：$queryTime。数量缺口来自 RoyaleAPI Upgrades 页面；金币按当前等级标准表在本地计算。",
            color = Muted,
            fontSize = 12.sp,
        )
        Text(
            "“到满级还差”显示 0 表示卡牌数量已经够满级，但仍可能需要金币。统计不含四个塔楼单位。",
            color = Muted,
            fontSize = 12.sp,
        )
        Text(
            "魔法外卡只抵扣各稀有度汇总，单卡明细仍显示未分配外卡前的原始缺口。",
            color = Muted,
            fontSize = 12.sp,
        )
        Text(
            "数据来自 RoyaleAPI，本应用不是 Supercell 或 RoyaleAPI 官方产品。",
            color = Muted,
            fontSize = 12.sp,
        )
    }
}

private fun Double.formatOne(): String =
    "%.1f".format(Locale.US, this)

private fun formatNumber(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

private fun formatPlayTime(hours: Double?): String {
    if (hours == null) return "未知"
    val rounded = Math.round(hours).toInt()
    return if (kotlin.math.abs(hours - rounded) < 0.05) {
        "${formatNumber(rounded)} 小时"
    } else {
        "%.1f 小时".format(Locale.US, hours)
    }
}

private fun rarityColor(rarity: Rarity): Color = when (rarity) {
    Rarity.COMMON -> Color(0xFF65727F)
    Rarity.RARE -> Color(0xFFC27420)
    Rarity.EPIC -> Color(0xFF8654A6)
    Rarity.LEGENDARY -> Color(0xFF2489B6)
    Rarity.CHAMPION -> Color(0xFFD93D73)
}
