package com.dongyaowei.cardlibrary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dongyaowei.cardlibrary.data.ReportRepository
import com.dongyaowei.cardlibrary.domain.CardTag
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.scrape.CollectionEvent
import com.dongyaowei.cardlibrary.scrape.ScrapeStage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AppUiState {
    data class Input(val error: String? = null) : AppUiState

    data class Collecting(
        val tag: String,
        val stage: ScrapeStage,
        val needsVerification: Boolean = false,
    ) : AppUiState

    data class Result(val report: PlayerReport) : AppUiState

    data class Error(
        val message: String,
        val canUseCache: Boolean = true,
    ) : AppUiState
}

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: ReportRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<AppUiState>(AppUiState.Input())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun query(rawTag: String) {
        CardTag.validate(rawTag)
            .onSuccess { normalized ->
                _uiState.value = AppUiState.Collecting(
                    tag = normalized.removePrefix("#"),
                    stage = ScrapeStage.SUMMARY,
                )
            }
            .onFailure { error ->
                _uiState.value = AppUiState.Input(error.message ?: "玩家标签格式不正确")
            }
    }

    fun onCollectionEvent(tag: String, event: CollectionEvent) {
        when (event) {
            is CollectionEvent.Stage -> {
                _uiState.value = AppUiState.Collecting(
                    tag = tag,
                    stage = event.stage,
                    needsVerification = event.needsVerification,
                )
            }

            is CollectionEvent.Failed -> {
                _uiState.value = AppUiState.Error(event.message)
            }

            is CollectionEvent.Complete -> {
                viewModelScope.launch {
                    runCatching {
                        repository.createReport(
                            requestedTag = "#$tag",
                            summaryRaw = event.summary,
                            levelsRaw = event.levels,
                            upgradesRaw = event.upgrades,
                        )
                    }.onSuccess { report ->
                        _uiState.value = AppUiState.Result(report)
                    }.onFailure { error ->
                        _uiState.value = AppUiState.Error(
                            message = error.message ?: "页面数据解析失败",
                        )
                    }
                }
            }
        }
    }

    fun loadCached() {
        viewModelScope.launch {
            runCatching { repository.latest() }
                .onSuccess { report ->
                    _uiState.value = if (report == null) {
                        AppUiState.Input("还没有保存过查询结果")
                    } else {
                        AppUiState.Result(report)
                    }
                }
                .onFailure {
                    _uiState.value = AppUiState.Input("缓存读取失败")
                }
        }
    }

    fun reset() {
        _uiState.value = AppUiState.Input()
    }
}
