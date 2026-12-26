package com.dongyaowei.cardlibrary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dongyaowei.cardlibrary.domain.*
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException

@Composable
internal fun FeatureLink(title: String, info: String, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = open).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
        Text(info, color = Forest, style = MaterialTheme.typography.bodySmall)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted)
    }
}

@Composable
internal fun InfoPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = Panel, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeaturePage(title: String, back: () -> Unit, body: @Composable () -> Unit) {
    BackHandler(onBack = back)
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title) }, navigationIcon = {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回") }
        })
        body()
    }
}

private val timestamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())
private fun PlayerReport.timeLabel() = timestamp.format(Instant.ofEpochMilli(queriedAtMillis))
private fun PlayerReport.percentLabel() = progressLabel(collectionPercent(), totalMissing)

@Composable
internal fun GrowthScreen(report: PlayerReport, load: suspend (PlayerReport) -> List<PlayerReport>, back: () -> Unit) {
    var days by rememberSaveable { mutableIntStateOf(30) }
    var history by remember(report) { mutableStateOf<List<PlayerReport>?>(null) }
    var failed by remember(report) { mutableStateOf(false) }
    LaunchedEffect(report) {
        try {
            history = load(report)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    FeaturePage("成长趋势", back) {
        val rows = history
        if (rows == null) {
            if (failed) Text("历史记录读取失败，请返回后重试。", Modifier.padding(16.dp))
            else LinearProgressIndicator(Modifier.fillMaxWidth())
            return@FeaturePage
        }
        val stats = remember(rows, days) { Growth(rows, days) }
        val samples = stats.samples
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(report.profile.name, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in listOf(7, 30, 0)) {
                        FilterChip(days == option, { days = option }, {
                            Text(if (option == 0) "全部" else "近 $option 天")
                        })
                    }
                }
                Text("截至 ${report.timeLabel()} · ${samples.size} 次查询", color = Muted)
            }
            item {
                InfoPanel {
                    Text("收藏进度 · 外卡抵扣前", color = Muted)
                    Text(report.percentLabel(), style = MaterialTheme.typography.headlineMedium, color = Forest)
                    if (samples.size == 1) {
                        Text("本时段只有一条记录。下次刷新成功后可对比成长，也可切换到全部记录。")
                    } else {
                        TrendLine(samples)
                        Text("${samples.first().timeLabel()} 起", color = Muted)
                        Text(String.format(Locale.US, "进度变化 %+.4f 个百分点", stats.change))
                        Text("新增 ${formatNumber(stats.gained.values.sum())} 张 · 升级 ${stats.upgrades} 次 · 新满级 ${stats.maxed} 种")
                    }
                }
            }
            if (samples.size > 1) item { Forecast(stats) }
            item { Text("查询记录", style = MaterialTheme.typography.titleMedium) }
            items(samples.asReversed()) { entry ->
                InfoPanel {
                    Text(entry.timeLabel(), color = Muted)
                    Text("${entry.percentLabel()} · 满级 ${entry.maxLevelCount}/${entry.cards.size} · 缺 ${formatNumber(entry.totalMissing)} 张")
                }
            }
        }
    }
}

@Composable
private fun TrendLine(rows: List<PlayerReport>) {
    val color = Forest
    val grid = Muted.copy(alpha = .2f)
    val values = rows.map { it.collectionPercent() }
    val low = values.min()
    val range = values.max() - low
    val start = rows.first().queriedAtMillis
    val span = (rows.last().queriedAtMillis - start).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(rows.first().percentLabel())
        Text(rows.last().percentLabel())
    }
    Canvas(Modifier.fillMaxWidth().height(110.dp).padding(6.dp)) {
        for (i in 0..4) {
            val y = size.height * i / 4
            drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val points = rows.mapIndexed { i, row ->
            val fraction = if (range == 0.0) .5f else ((values[i] - low) / range).toFloat()
            Offset(size.width * (row.queriedAtMillis - start) / span, size.height * (1 - fraction))
        }
        points.zipWithNext { a, b -> drawLine(color, a, b, 2.dp.toPx()) }
        points.forEach { drawCircle(color, 3.dp.toPx(), it) }
    }
}

private fun Int?.durationLabel() = when (this) {
    null -> "待积累"
    0 -> "已完成"
    else -> "约 $this 天"
}

@Composable
private fun Forecast(stats: Growth) {
    InfoPanel {
        Text("成长与预测", style = MaterialTheme.typography.titleMedium)
        Text(String.format(Locale.US, "实际跨度 %.2f 天 · 仅比较两次都有的卡牌", stats.span), color = Muted)
        if (stats.span >= 1) {
            Text(String.format(Locale.US, "折合每 30 天获得 %.0f 张，升级 %.1f 次",
                stats.gained.values.sum() * 30 / stats.span, stats.upgrades * 30 / stats.span))
        }
        HorizontalDivider()
        Row {
            listOf("稀有度", "新增", "缺口", "预计集齐").forEach { Text(it, Modifier.weight(1f), color = Muted) }
        }
        for (rarity in Rarity.entries) {
            val gain = stats.gained.getValue(rarity)
            val gap = stats.missing.getValue(rarity)
            Row {
                Text(rarity.displayName, Modifier.weight(1f))
                Text("+${formatNumber(gain)}", Modifier.weight(1f))
                Text(formatNumber(gap), Modifier.weight(1f))
                Text(stats.estimate(gain, gap).durationLabel(), Modifier.weight(1f))
            }
        }
        HorizontalDivider()
        Text("全卡集齐  ${stats.collectionDays.durationLabel()}    全部满级  ${stats.maxDays.durationLabel()}", color = Forest)
        Text("按查询时的历史速度估算。集齐取最慢的稀有度，满级还参考新增满级速度。跨度不足一天或缺少增长记录时显示待积累。", color = Muted,
            style = MaterialTheme.typography.bodySmall)
    }
}
