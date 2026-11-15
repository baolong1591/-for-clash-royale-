# Multi-Account History Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Persist a separate report for each player tag, show saved nickname/tag entries on the home screen, and let the user update any saved account.

**Architecture:** Room stores many reports keyed by player tag with a versioned migration from the current singleton row. A repository stream exposes lightweight saved-account cards, while the ViewModel controls historical viewing, update fallback, and error return. Compose renders the list on the existing home screen and adds an update action to the result screen.

**Tech Stack:** Kotlin, Room, Hilt, StateFlow, Jetpack Compose.

---

## Task 1: Migrate and Expose Per-Account Records

**Files:**
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/data/ReportCache.kt`
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/data/ReportRepository.kt`
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/data/AppModule.kt`
- Test: `app/src/androidTest/java/com/dongyaowei/cardlibrary/data/ReportDatabaseMigrationTest.kt`

- [ ] **Step 1: Change the Room schema to tag-primary-key records**

```kotlin
@Entity(tableName = "report_cache")
data class ReportCacheEntity(
    @PrimaryKey val playerTag: String,
    val playerName: String,
    val payload: String,
    val queriedAtMillis: Long,
)

@Dao
interface ReportCacheDao {
    @Query("SELECT * FROM report_cache ORDER BY queriedAtMillis DESC")
    fun observeAll(): Flow<List<ReportCacheEntity>>

    @Query("SELECT * FROM report_cache WHERE playerTag = :tag LIMIT 1")
    suspend fun getByTag(tag: String): ReportCacheEntity?

    @Upsert
    suspend fun upsert(entity: ReportCacheEntity)
}
```

- [ ] **Step 2: Add database version 2 and migration**

```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE report_cache_new (
                playerTag TEXT NOT NULL PRIMARY KEY,
                playerName TEXT NOT NULL,
                payload TEXT NOT NULL,
                queriedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO report_cache_new(playerTag, playerName, payload, queriedAtMillis)
            SELECT playerTag, playerTag, payload, queriedAtMillis FROM report_cache
            """.trimIndent()
        )
        db.execSQL("DROP TABLE report_cache")
        db.execSQL("ALTER TABLE report_cache_new RENAME TO report_cache")
    }
}
```

- [ ] **Step 3: Map corrupted records safely**

```kotlin
data class SavedAccount(
    val tag: String,
    val name: String,
    val queriedAtMillis: Long,
)

fun observeSavedAccounts(): Flow<List<SavedAccount>> =
    dao.observeAll().map { rows ->
        rows.mapNotNull { row ->
            runCatching {
                val report = json.decodeFromString(PlayerReport.serializer(), row.payload)
                SavedAccount(row.playerTag, report.profile.name, row.queriedAtMillis)
            }.getOrNull()
        }
    }
```

- [ ] **Step 4: Add `getReport(tag)` and save name**

```kotlin
suspend fun getReport(tag: String): PlayerReport? {
    val row = dao.getByTag(tag) ?: return null
    return json.decodeFromString(PlayerReport.serializer(), row.payload)
}

private suspend fun save(report: PlayerReport) {
    dao.upsert(
        ReportCacheEntity(
            playerTag = report.profile.tag,
            playerName = report.profile.name,
            payload = json.encodeToString(PlayerReport.serializer(), report),
            queriedAtMillis = report.queriedAtMillis,
        ),
    )
}
```

- [ ] **Step 5: Add migration instrumentation test**

Create a version-1 database, insert a row with id=1, run `MIGRATION_1_2`, and assert
the row is preserved under its player tag.

- [ ] **Step 6: Run data tests and commit**

```powershell
.\gradlew.bat :app:testDebugUnitTest
git add app/src/main/java/com/dongyaowei/cardlibrary/data app/src/androidTest
git commit -m "feat: store reports per player account"
```

## Task 2: Add History and Update State to ViewModel

**Files:**
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/ui/AppViewModel.kt`

- [ ] **Step 1: Extend result and error states**

```kotlin
data class Result(
    val report: PlayerReport,
    val isCached: Boolean = false,
) : AppUiState

data class Error(
    val message: String,
    val canUseCache: Boolean = true,
    val returnReport: PlayerReport? = null,
) : AppUiState
```

- [ ] **Step 2: Expose the saved-account stream**

```kotlin
val savedAccounts: StateFlow<List<SavedAccount>> =
    repository.observeSavedAccounts().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
```

- [ ] **Step 3: Add open and update methods**

```kotlin
private var fallbackReport: PlayerReport? = null

fun openSaved(tag: String) {
    viewModelScope.launch {
        val report = repository.getReport(tag)
        _uiState.value = if (report == null) {
            AppUiState.Input("没有找到该账号的保存记录")
        } else {
            AppUiState.Result(report, isCached = true)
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
```

- [ ] **Step 4: Preserve old report on update failure**

When `CollectionEvent.Failed` is received:

```kotlin
_uiState.value = AppUiState.Error(
    message = event.message,
    returnReport = fallbackReport,
)
```

When a collection succeeds, set `fallbackReport = null`.

- [ ] **Step 5: Run tests and commit**

```powershell
.\gradlew.bat :app:testDebugUnitTest
git add app/src/main/java/com/dongyaowei/cardlibrary/ui/AppViewModel.kt
git commit -m "feat: expose saved accounts and update flow"
```

## Task 3: Render Account History and Update Actions

**Files:**
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/ui/CardLibraryApp.kt`
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/ui/ResultScreen.kt`

- [ ] **Step 1: Pass saved accounts and callbacks from the app root**

```kotlin
val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()

InputScreen(
    error = current.error,
    savedAccounts = savedAccounts,
    onQuery = viewModel::query,
    onOpenSaved = viewModel::openSaved,
)

ResultScreen(
    report = current.report,
    isCached = current.isCached,
    onBack = viewModel::reset,
    onUpdate = { viewModel.updateTag(current.report.profile.tag) },
)
```

- [ ] **Step 2: Replace the singleton cache button with a saved-account list**

Each item displays:

```text
玩家昵称
#PLAYER_TAG · 更新于 2026-11-15 20:45
```

Empty-state text:

```text
还没有保存的账号，先查询一个玩家标签。
```

- [ ] **Step 3: Add result actions**

Show two actions in the hero:

- `新查询`
- `更新此账号`

Cached result text:

```text
正在查看历史记录，最后更新于 ...
```

- [ ] **Step 4: Add error return behavior**

If `returnReport` is not null, display `返回原记录` and restore:

```kotlin
AppUiState.Result(returnReport, isCached = true)
```

Add `returnToReport(report)` to ViewModel.

- [ ] **Step 5: Compile, test and commit**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
git add app/src/main/java/com/dongyaowei/cardlibrary/ui
git commit -m "feat: show saved accounts and allow per-account updates"
```

## Task 4: Verify and Build New Release

**Files:**
- Modify: `README-Android.md`

- [ ] **Step 1: Update documentation**

Describe the saved-account list, history viewing, update flow and migration.

- [ ] **Step 2: Run final tests**

```powershell
$env:JAVA_HOME='D:\卡牌库\.tools\jdk-21.0.2'
$env:ANDROID_HOME='C:\Users\20230\AppData\Local\Android\Sdk'
.\gradlew.bat :app:testReleaseUnitTest :app:assembleRelease :app:bundleRelease
```

- [ ] **Step 3: Verify on emulator**

1. Query `UY0JLG9L0`.
2. Confirm it appears as nickname plus tag.
3. Open the saved row and verify the historical report.
4. Press update and confirm collection starts.
5. Repeat with a second tag if available.

- [ ] **Step 4: Name the new signed artifacts distinctly**

```text
D:\卡牌库\卡牌库-多账号历史-release.apk
D:\卡牌库\卡牌库-多账号历史-release.aab
```

- [ ] **Step 5: Verify signature and commit**

```powershell
git add README-Android.md
git commit -m "docs: document multi-account history"
```

## Self-Review

- Specification coverage: migration, list, open, update, failure fallback and release artifacts
  are each represented.
- Type consistency: the tag key is `playerTag`; the UI receives `SavedAccount`.
- Scope is limited to local history and update; deletion/cloud sync remain excluded.
