package com.dongyaowei.cardlibrary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.WildcardCounts
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun CardGainSection(report: PlayerReport) {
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
                            color = MaterialTheme.colorScheme.tertiary,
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
internal fun WildcardEditor(
    wildcards: WildcardCounts,
    onSave: (WildcardCounts) -> Unit,
) {
    var common by rememberSaveable(wildcards) { mutableStateOf(wildcards.common.toString()) }
    var rare by rememberSaveable(wildcards) { mutableStateOf(wildcards.rare.toString()) }
    var epic by rememberSaveable(wildcards) { mutableStateOf(wildcards.epic.toString()) }
    var legendary by rememberSaveable(wildcards) {
        mutableStateOf(wildcards.legendary.toString())
    }
    var champion by rememberSaveable(wildcards) { mutableStateOf(wildcards.champion.toString()) }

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
internal fun ReportNotes(report: PlayerReport) {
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
            "数据来自 RoyaleAPI。本应用为非官方作品，未经 Supercell 背书。详情见 supercell.com/fan-content-policy。",
            color = Muted,
            fontSize = 12.sp,
        )
    }
}

internal fun Double.formatOne(): String =
    "%.1f".format(Locale.US, this)

internal fun formatNumber(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

internal fun formatPlayTime(hours: Double?): String {
    if (hours == null) return "未知"
    val rounded = Math.round(hours).toInt()
    return if (kotlin.math.abs(hours - rounded) < 0.05) {
        "${formatNumber(rounded)} 小时"
    } else {
        "%.1f 小时".format(Locale.US, hours)
    }
}

internal fun rarityColor(rarity: Rarity): Color = when (rarity) {
    Rarity.COMMON -> Color(0xFF65727F)
    Rarity.RARE -> Color(0xFFC27420)
    Rarity.EPIC -> Color(0xFF8654A6)
    Rarity.LEGENDARY -> Color(0xFF2489B6)
    Rarity.CHAMPION -> Color(0xFFD93D73)
}
