package com.dongyaowei.cardlibrary.ui

import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dongyaowei.cardlibrary.scrape.CollectionEvent
import com.dongyaowei.cardlibrary.scrape.RoyaleWebCollector
import com.dongyaowei.cardlibrary.scrape.ScrapeStage
import com.dongyaowei.cardlibrary.data.SavedAccount
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun CardLibraryApp(viewModel: AppViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()
    when (val current = state) {
        is AppUiState.Input -> InputScreen(
            error = current.error,
            savedAccounts = savedAccounts,
            onQuery = viewModel::query,
            onOpenSaved = viewModel::openSaved,
        )

        is AppUiState.Collecting -> CollectionScreen(
            state = current,
            onEvent = { event -> viewModel.onCollectionEvent(current.tag, event) },
            onCancel = viewModel::reset,
        )

        is AppUiState.Result -> ResultScreen(
            report = current.report,
            isCached = current.isCached,
            wildcards = current.wildcards,
            onBack = viewModel::reset,
            onUpdate = { viewModel.updateTag(current.report.profile.tag) },
            onSaveWildcards = { counts ->
                viewModel.saveWildcards(current.report.profile.tag, counts)
            },
        )

        is AppUiState.Error -> ErrorScreen(
            state = current,
            onBack = viewModel::reset,
            onReturnReport = current.returnReport?.let { report ->
                { viewModel.returnToReport(report) }
            },
        )
    }
}

@Composable
private fun InputScreen(
    error: String?,
    savedAccounts: List<SavedAccount>,
    onQuery: (String) -> Unit,
    onOpenSaved: (String) -> Unit,
) {
    var tag by remember { mutableStateOf("UY0JLG9L0") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(DeepForest, Forest, Color(0xFF1D5D49)),
                        ),
                    )
                    .padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "CLASH ROYALE · CARD COLLECTION",
                    color = Lime,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = "卡牌库",
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "输入玩家标签，读取 RoyaleAPI 的玩家概览、Summary、Levels 和 Upgrades 数据。",
                    color = Color(0xFFD6E5DD),
                    fontSize = 14.sp,
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("玩家标签", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it.uppercase().take(16) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("例如 UY0JLG9L0") },
                        isError = error != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii,
                        ),
                    )
                    if (error != null) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                        )
                    }
                    Button(
                        onClick = { onQuery(tag) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Forest),
                    ) {
                        Text("查询玩家")
                    }
                }
            }
        }

        item {
            Text(
                text = "已保存账号",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        }

        if (savedAccounts.isEmpty()) {
            item {
                Text(
                    text = "还没有保存的账号，先查询一个玩家标签。",
                    color = Muted,
                    fontSize = 13.sp,
                )
            }
        } else {
            items(savedAccounts, key = { it.tag }) { account ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSaved(account.tag) },
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = account.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                            )
                            Text(
                                text = "${account.tag} · 更新于 ${formatSavedTime(account.queriedAtMillis)}",
                                color = Muted,
                                fontSize = 12.sp,
                            )
                        }
                        Text("查看", color = Forest, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "首次查询可能需要在页面中完成 Cloudflare 人机验证。数据来自 RoyaleAPI，本应用不是 Supercell 或 RoyaleAPI 官方产品。",
                color = Muted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun CollectionScreen(
    state: AppUiState.Collecting,
    onEvent: (CollectionEvent) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val webView = remember(state.tag) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }
    val collector = remember(webView, state.tag) {
        RoyaleWebCollector(
            context = context,
            webView = webView,
            tag = state.tag,
            onEvent = onEvent,
        )
    }

    LaunchedEffect(collector) {
        collector.start()
    }
    DisposableEffect(collector) {
        onDispose {
            collector.cancel()
            webView.stopLoading()
            webView.destroy()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepForest)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "正在读取 ${state.stage.progress}/4",
                        color = Lime,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = state.stage.displayName,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(onClick = onCancel) {
                    Text("取消", color = Color.White)
                }
            }
            if (state.needsVerification) {
                Text(
                    text = "请在下方网页完成 Cloudflare 人机验证，验证后会自动继续。",
                    color = Color(0xFFFFE39B),
                    fontSize = 13.sp,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Lime,
                        strokeWidth = 2.dp,
                    )
                    Text("正在等待页面数据", color = Color(0xFFD6E5DD), fontSize = 13.sp)
                }
            }
        }

        AndroidView(
            factory = { webView },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

@Composable
private fun ErrorScreen(
    state: AppUiState.Error,
    onBack: () -> Unit,
    onReturnReport: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("读取失败", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(state.message, color = Muted)
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                    Text("返回重试")
                }
                if (onReturnReport != null) {
                    OutlinedButton(onClick = onReturnReport, modifier = Modifier.fillMaxWidth()) {
                        Text("返回原记录")
                    }
                }
            }
        }
    }
}

private fun formatSavedTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
