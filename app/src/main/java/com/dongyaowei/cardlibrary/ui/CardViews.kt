package com.dongyaowei.cardlibrary.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dongyaowei.cardlibrary.model.ReportCard

@Composable
internal fun CardImage(card: ReportCard, modifier: Modifier) {
    val context = LocalContext.current
    val id = remember(card.href) {
        val slug = card.href.substringBefore('?').trimEnd('/').substringAfterLast('/')
            .removeSuffix("-ev1").removeSuffix("-hero").replace('-', '_')
        context.resources.getIdentifier("card_$slug", "drawable", context.packageName)
    }
    if (id != 0) {
        Image(painterResource(id), null, modifier)
    } else {
        Box(modifier.background(Paper, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Text(card.title.take(2), color = Forest)
        }
    }
}

internal val ReportCard.title get() = name.substringAfter('（').removeSuffix("）")

@Composable
private fun CardState(card: ReportCard) {
    val dark = LocalDisplay.current.dark
    val (label, color) = when {
        card.level >= 16 -> "已满级" to MaterialTheme.colorScheme.tertiary
        card.missingToMax == 0 -> "够升满" to if (dark) Color(0xFF80EAB1) else Color(0xFF167044)
        card.nextMissing == 0 -> "可升一级" to if (dark) Color(0xFF98C6FF) else Color(0xFF195EB0)
        else -> "缺${formatNumber(card.missingToMax)}张" to Muted
    }
    Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
}

@Composable
internal fun CardListItem(card: ReportCard, expanded: Boolean, onToggle: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(14.dp), color = Panel) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CardImage(card, Modifier.size(55.dp, 81.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(card.title, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Lv.${card.level}", fontWeight = FontWeight.Bold, color = Forest)
                    }
                    if (card.name.contains('（')) {
                        Text(card.name.substringBefore('（'), fontSize = 12.sp, color = Muted)
                    }
                    if (card.level < 16) {
                        if (card.missingToMax == 0) {
                            CardState(card)
                        } else {
                            Text("升满还缺 ${formatNumber(card.missingToMax)} 张", fontSize = 13.sp)
                        }
                        Text("需 ${formatNumber(card.maxGold)} 金币", color = MaterialTheme.colorScheme.tertiary, fontSize = 13.sp)
                    } else {
                        CardState(card)
                    }
                }
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    if (expanded) "收起详情" else "展开详情",
                    tint = Muted,
                )
            }
            if (expanded) CardDetails(card)
        }
    }
}

@Composable
internal fun CardGridRow(cards: List<ReportCard>, columns: Int, onSelect: (ReportCard) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        cards.forEach { card ->
            Surface(
                onClick = { onSelect(card) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = Panel,
            ) {
                Column(Modifier.padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CardImage(card, Modifier.widthIn(max = 105.dp).fillMaxWidth().aspectRatio(285f / 420f))
                    Text(card.title, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Lv.${card.level}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    CardState(card)
                }
            }
        }
        repeat(columns - cards.size) { Spacer(Modifier.weight(1f)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardDetailSheet(card: ReportCard, onClose: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = Panel,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Row(
                Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CardImage(card, Modifier.size(74.dp, 109.dp))
                Column {
                    Text(card.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(card.name.substringBefore('（'), color = Muted)
                    Text("${card.rarity.displayName} · Lv.${card.level}", color = Forest)
                    CardState(card)
                }
            }
            CardDetails(card)
        }
    }
}

@Composable
private fun CardDetails(card: ReportCard) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider()
        if (card.level < 16 && card.nextRequired > 0) {
            DetailValue("下一级进度", "${formatNumber(card.current)} / ${formatNumber(card.nextRequired)}")
            LinearProgressIndicator(
                progress = { (card.current.toFloat() / card.nextRequired).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DetailValue("当前持有", if (card.level >= 16) "—" else "${formatNumber(card.current)} 张")
        DetailValue("累计获得", "${formatNumber(card.totalCollected)} 张")
        if (card.level < 16) {
            DetailValue("升下一级还缺", "${formatNumber(card.nextMissing)} 张")
            DetailValue("到满级还缺", "${formatNumber(card.missingToMax)} 张")
            DetailValue("升下一级金币", formatNumber(card.nextGold))
            DetailValue("到满级金币", formatNumber(card.maxGold))
        }
    }
}

@Composable
private fun DetailValue(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
