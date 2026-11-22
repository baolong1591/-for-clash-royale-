# Card Gain Delta Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Store and display which cards gained cumulative copies since the previous saved report for the same account.

**Architecture:** Extend the serializable report with a persisted gain list and comparison timestamp. A pure calculator compares old and new card totals; the repository computes the delta before overwriting the account record. Compose shows a dedicated gain summary near the top of the result page.

**Tech Stack:** Kotlin, kotlinx.serialization, Room payload storage, Compose Material 3.

---

## Task 1: Add Delta Models and Calculator

**Files:**
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/model/Models.kt`
- Create: `app/src/main/java/com/dongyaowei/cardlibrary/domain/CardDeltaCalculator.kt`
- Test: `app/src/test/java/com/dongyaowei/cardlibrary/domain/CardDeltaCalculatorTest.kt`

- [ ] **Step 1: Add serializable gain fields with defaults**

```kotlin
@Serializable
data class CardGain(
    val href: String,
    val name: String,
    val amount: Int,
)

@Serializable
data class PlayerReport(
    // existing fields
    val cardGains: List<CardGain> = emptyList(),
    val comparedToQueriedAtMillis: Long? = null,
)
```

- [ ] **Step 2: Write failing calculator tests**

```kotlin
@Test
fun keepsOnlyPositiveCumulativeGains() {
    val previous = listOf(card("/card/a", "A", 100), card("/card/b", "B", 50))
    val current = listOf(card("/card/a", "A", 130), card("/card/b", "B", 40))

    val gains = CardDeltaCalculator.compare(previous, current)

    assertEquals(listOf(CardGain("/card/a", "A", 30)), gains)
}

@Test
fun includesCardsMissingFromThePreviousReport() {
    val gains = CardDeltaCalculator.compare(
        previous = emptyList(),
        current = listOf(card("/card/new", "New", 7)),
    )

    assertEquals(listOf(CardGain("/card/new", "New", 7)), gains)
}
```

- [ ] **Step 3: Implement comparison**

```kotlin
object CardDeltaCalculator {
    fun compare(previous: List<ReportCard>, current: List<ReportCard>): List<CardGain> {
        val previousByHref = previous.associateBy { it.href }
        return current.mapNotNull { card ->
            val oldAmount = previousByHref[card.href]?.totalCollected ?: 0
            val amount = card.totalCollected - oldAmount
            if (amount > 0) CardGain(card.href, card.name, amount) else null
        }.sortedWith(
            compareByDescending<CardGain> { it.amount }.thenBy { it.name },
        )
    }
}
```

- [ ] **Step 4: Run tests and commit**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*CardDeltaCalculatorTest'
git add app/src/main/java/com/dongyaowei/cardlibrary/model/Models.kt app/src/main/java/com/dongyaowei/cardlibrary/domain/CardDeltaCalculator.kt app/src/test/java/com/dongyaowei/cardlibrary/domain/CardDeltaCalculatorTest.kt
git commit -m "feat: calculate cumulative card gains"
```

## Task 2: Persist Delta When Updating an Account

**Files:**
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/data/ReportRepository.kt`

- [ ] **Step 1: Read the previous report before saving**

```kotlin
val previousReport = getReport(requestedTag)
val baseReport = PlayerReportCalculator.build(...)
val gains = CardDeltaCalculator.compare(
    previous = previousReport?.cards.orEmpty(),
    current = baseReport.cards,
)
val report = baseReport.copy(
    cardGains = gains,
    comparedToQueriedAtMillis = previousReport?.queriedAtMillis,
)
```

- [ ] **Step 2: Preserve first-query behavior**

If no previous report exists, gains are empty and `comparedToQueriedAtMillis` is null.

- [ ] **Step 3: Save after comparison**

Only call `save(report)` after parsing and comparison succeed. A failed update must not
overwrite the existing report.

- [ ] **Step 4: Verify backward-compatible decoding**

Add a unit test that decodes a `PlayerReport` JSON payload without the new fields and
asserts the default comparison values.

- [ ] **Step 5: Run tests and commit**

```powershell
.\gradlew.bat :app:testDebugUnitTest
git add app/src/main/java/com/dongyaowei/cardlibrary/data/ReportRepository.kt app/src/test
git commit -m "feat: persist per-account card gain deltas"
```

## Task 3: Display the Latest Gain Report

**Files:**
- Modify: `app/src/main/java/com/dongyaowei/cardlibrary/ui/ResultScreen.kt`

- [ ] **Step 1: Add gain summary card between hero and rarity controls**

```kotlin
item {
    CardGainSection(report = report)
}
```

- [ ] **Step 2: Implement all states**

First query:

```text
首次查询，还没有上次数据可以比较。
```

No gains:

```text
与上次相比没有检测到新增卡牌。
```

Positive gains:

```text
共新增 137 张，涉及 9 种卡牌
```

Each gain row displays card name and `+N`.

- [ ] **Step 3: Show comparison time**

If `comparedToQueriedAtMillis` is not null, display the previous query date in the section.

- [ ] **Step 4: Test and commit**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
git add app/src/main/java/com/dongyaowei/cardlibrary/ui/ResultScreen.kt
git commit -m "feat: show newly gained cards after updates"
```

## Task 4: Build the New Release

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `README-Android.md`

- [ ] **Step 1: Increment version**

```kotlin
versionCode = 3
versionName = "1.2.0-card-gains"
```

- [ ] **Step 2: Document the feature**

Explain cumulative-copy comparison, positive-only gains and first-query behavior.

- [ ] **Step 3: Run release verification**

```powershell
$env:JAVA_HOME='D:\卡牌库\.tools\jdk-21.0.2'
$env:ANDROID_HOME='C:\Users\20230\AppData\Local\Android\Sdk'
.\gradlew.bat clean :app:testReleaseUnitTest :app:assembleRelease :app:bundleRelease
```

- [ ] **Step 4: Verify on emulator**

1. Install over the previous signed release.
2. Open a saved account and update it.
3. Verify gains appear only when cumulative totals increase.
4. Reopen history and verify the persisted gain section remains visible.

- [ ] **Step 5: Copy artifacts with distinct names**

```text
D:\卡牌库\卡牌库-新增卡牌统计-release.apk
D:\卡牌库\卡牌库-新增卡牌统计-release.aab
```

- [ ] **Step 6: Verify signature and commit**

```powershell
git add app/build.gradle.kts README-Android.md
git commit -m "build: release card gain statistics"
```

## Self-Review

- All specification states and calculations map to a task.
- Types use `CardGain`, `cardGains`, and `comparedToQueriedAtMillis` consistently.
- Scope remains limited to local previous-versus-current gain reporting.
