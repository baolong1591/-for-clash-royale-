package com.dongyaowei.cardlibrary.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dongyaowei.cardlibrary.domain.CardFilter
import com.dongyaowei.cardlibrary.domain.CardSort
import com.dongyaowei.cardlibrary.domain.CardStatus
import com.dongyaowei.cardlibrary.model.Rarity
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionControls(
    query: String,
    filter: CardFilter,
    matches: Int,
    expanded: Boolean,
    onQuery: (String) -> Unit,
    onFilter: (CardFilter) -> Unit,
    onLayout: () -> Unit,
    onExpand: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    val grid = LocalDisplay.current.grid
    val focus = LocalFocusManager.current
    Surface(color = Paper) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQuery,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    shape = MaterialTheme.shapes.large,
                    placeholder = { Text("搜索卡牌", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = if (query.isEmpty()) null else ({
                        IconButton(onClick = { onQuery("") }) { Icon(Icons.Outlined.Close, "清空搜索") }
                    }),
                )
                IconButton(onClick = {
                    focus.clearFocus()
                    editing = true
                }) {
                    Icon(Icons.Outlined.Tune, "筛选和排序", tint = Forest)
                }
                IconButton(onClick = onLayout) {
                    Icon(
                        if (grid) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                        if (grid) "切换列表" else "切换网格",
                        tint = Forest,
                    )
                }
            }
            val lastStatus = when (filter.status) {
                CardStatus.SHORT, CardStatus.MAX -> filter.status
                else -> CardStatus.ENOUGH
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(CardStatus.ALL, CardStatus.BELOW_MAX, CardStatus.READY, lastStatus).forEach { status ->
                    val selected = filter.status == status
                    Surface(
                        selected = selected,
                        onClick = { onFilter(filter.copy(status = status)) },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Panel,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Muted,
                    ) {
                        Text(
                            status.label,
                            modifier = Modifier.padding(vertical = 9.dp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("共 $matches 种", Modifier.weight(1f), color = Muted, fontSize = 13.sp)
                if (filter.restricted) {
                    IconButton(onClick = { onFilter(CardFilter()) }) {
                        Icon(Icons.Outlined.RestartAlt, "重置筛选", tint = Forest)
                    }
                }
                TextButton(onClick = { onFilter(filter.copy(descending = !filter.descending)) }) {
                    Text(filter.sort.label + if (filter.descending) " ↓" else " ↑", fontSize = 13.sp)
                }
                TextButton(onClick = onExpand, enabled = matches > 0) {
                    Text(if (expanded) "全部收起" else "全部展开")
                }
            }
        }
    }
    if (editing) {
        var draft by remember { mutableStateOf(filter) }
        ModalBottomSheet(
            onDismissRequest = { editing = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Panel,
        ) {
            Column(Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
                Text("筛选和排序", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                FilterLabel("稀有度 · 可多选")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Rarity.entries.forEach { rarity ->
                        val active = rarity in draft.rarities
                        FilterChip(
                            selected = active,
                            onClick = {
                                val set = draft.rarities
                                draft = draft.copy(rarities = if (active) set - rarity else set + rarity)
                            },
                            label = { Text(rarity.displayName) },
                        )
                    }
                }
                FilterLabel("等级   Lv.${draft.levels.first} — Lv.${draft.levels.last}")
                RangeSlider(
                    value = draft.levels.first.toFloat()..draft.levels.last.toFloat(),
                    onValueChange = { draft = draft.copy(levels = it.start.roundToInt()..it.endInclusive.roundToInt()) },
                    valueRange = 1f..16f,
                    steps = 14,
                )
                FilterLabel("卡牌状态")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardStatus.entries.forEach { status ->
                        FilterChip(draft.status == status, { draft = draft.copy(status = status) }, { Text(status.label) })
                    }
                }
                Text("按持有卡数判断，金币另计。", color = Muted, fontSize = 12.sp)
                FilterLabel("组内排序")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardSort.entries.forEach { sort ->
                        FilterChip(draft.sort == sort, { draft = draft.copy(sort = sort) }, { Text(sort.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(draft.descending, { draft = draft.copy(descending = true) }, { Text("降序") })
                    FilterChip(!draft.descending, { draft = draft.copy(descending = false) }, { Text("升序") })
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = { draft = CardFilter() }, modifier = Modifier.weight(1f)) { Text("重置") }
                    Button(
                        onClick = {
                            onFilter(draft)
                            editing = false
                        },
                        modifier = Modifier.weight(2f),
                    ) { Text("应用筛选") }
                }
            }
        }
    }
}

@Composable
private fun FilterLabel(label: String) {
    Text(label, Modifier.padding(top = 14.dp), fontWeight = FontWeight.Bold)
}
