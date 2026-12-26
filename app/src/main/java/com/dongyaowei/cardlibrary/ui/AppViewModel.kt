package com.dongyaowei.cardlibrary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dongyaowei.cardlibrary.data.ReportRepository
import com.dongyaowei.cardlibrary.data.SavedAccount
import com.dongyaowei.cardlibrary.domain.CardTag
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.WildcardCounts
import com.dongyaowei.cardlibrary.scrape.CollectionEvent
import com.dongyaowei.cardlibrary.scrape.ScrapeStage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppUiState {
    data class Input(val error: String? = null) : AppUiState

    data class Collecting(
        val tag: String,
        val stage: ScrapeStage,
        val needsVerification: Boolean = false,
    ) : AppUiState

    data class Result(
        val report: PlayerReport,
        val isCached: Boolean = false,
        val wildcards: WildcardCounts = WildcardCounts(),
    ) : AppUiState

    data class Error(
        val message: String,
        val canUseCache: Boolean = true,
        val returnReport: PlayerReport? = null,
    ) : AppUiState
}

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: ReportRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<AppUiState>(AppUiState.Input())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()
    val savedAccounts: StateFlow<List<SavedAccount>> =
        repository.observeSavedAccounts().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList(),
        )
    private var fallbackReport: PlayerReport? = null

    suspend fun history(report: PlayerReport) = repository.history(report)

    fun query(rawTag: String) {
        fallbackReport = null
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
                _uiState.value = AppUiState.Error(
                    message = event.message,
                    returnReport = fallbackReport,
                )
            }

            is CollectionEvent.Complete -> {
                viewModelScope.launch {
                    runCatching {
                        val report = repository.createReport(
                            requestedTag = "#$tag",
                            summaryRaw = event.summary,
                            overviewRaw = event.overview,
                            levelsRaw = event.levels,
                            upgradesRaw = event.upgrades,
                        )
                        report to repository.getWildcards("#$tag")
                    }.onSuccess { report ->
                        fallbackReport = null
                        _uiState.value = AppUiState.Result(
                            report = report.first,
                            isCached = false,
                            wildcards = report.second,
                        )
                    }.onFailure { error ->
                        _uiState.value = AppUiState.Error(
                            message = error.message ?: "页面数据解析失败",
                            returnReport = fallbackReport,
                        )
                    }
                }
            }
        }
    }

    fun openSaved(tag: String) {
        viewModelScope.launch {
            runCatching {
                repository.getReport(tag) to repository.getWildcards(tag)
            }.onSuccess { result ->
                val report = result.first
                    _uiState.value = if (report == null) {
                        AppUiState.Input("没有找到该账号的保存记录")
                    } else {
                    AppUiState.Result(
                        report = report,
                        isCached = true,
                        wildcards = result.second,
                    )
                    }
                }
                .onFailure {
                    _uiState.value = AppUiState.Input("账号记录读取失败")
                }
        }
    }

    fun updateTag(tag: String) {
        fallbackReport = (_uiState.value as? AppUiState.Result)?.report
        CardTag.validate(tag).onSuccess { normalized ->
            _uiState.value = AppUiState.Collecting(
                tag = normalized.removePrefix("#"),
                stage = ScrapeStage.SUMMARY,
            )
        }
    }

    fun returnToReport(report: PlayerReport) {
        fallbackReport = null
        viewModelScope.launch {
            val wildcards = repository.getWildcards(report.profile.tag)
            _uiState.value = AppUiState.Result(
                report = report,
                isCached = true,
                wildcards = wildcards,
            )
        }
    }

    fun saveWildcards(tag: String, counts: WildcardCounts) {
        viewModelScope.launch {
            runCatching { repository.saveWildcards(tag, counts) }
                .onSuccess {
                    val current = _uiState.value as? AppUiState.Result
                    if (current != null && current.report.profile.tag == tag) {
                        _uiState.value = current.copy(wildcards = counts)
                    }
                }
                .onFailure { error ->
                    _uiState.value = AppUiState.Error(
                        message = error.message ?: "外卡数量保存失败",
                    )
                }
        }
    }

    fun reset() {
        fallbackReport = null
        _uiState.value = AppUiState.Input()
    }
}
