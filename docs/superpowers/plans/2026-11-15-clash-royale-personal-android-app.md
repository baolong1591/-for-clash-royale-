# Clash Royale 个人卡牌缺口 App Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a personal Android app that accepts a Clash Royale player tag, scrapes three public RoyaleAPI card pages through a user-visible WebView, and renders the same player and card-gap information as `card-gaps-report.html`.

**Architecture:** A single-Activity Kotlin/Jetpack Compose app coordinates a visible WebView collector for Summary, Levels, and Upgrades pages. Parsed page data becomes a native PlayerReport through a tested calculator and is cached in Room. The APK contains no API token and makes no requests to a private backend.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, MVVM, Android WebView, Room, Hilt, kotlinx.serialization, JUnit 4, Android Gradle Plugin, Gradle wrapper.

---

## Execution Note

The user explicitly asked to start implementation. Parallel subagents were not requested, so this plan is executed inline with `superpowers:executing-plans`.

## File Map

- `android/settings.gradle.kts`: project and dependency repositories.
- `android/build.gradle.kts`: root plugin versions.
- `android/gradle.properties`: AndroidX and memory settings.
- `android/app/build.gradle.kts`: Android app configuration.
- `android/app/src/main/AndroidManifest.xml`: internet permission and Activity declaration.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/MainActivity.kt`: Compose entry point.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/model/Models.kt`: domain and parser models.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/domain/CardTag.kt`: tag normalization and validation.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/domain/PlayerReportCalculator.kt`: gap, progress, and gold calculations.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/scrape/PageModels.kt`: JSON shapes returned by injected scripts.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/scrape/PageParser.kt`: validates and converts extracted JSON.
- `android/app/src/main/assets/scraper/summary.js`: read-only Summary extractor.
- `android/app/src/main/assets/scraper/levels.js`: read-only Levels extractor.
- `android/app/src/main/assets/scraper/upgrades.js`: read-only Upgrades extractor.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/scrape/RoyaleWebCollector.kt`: three-page WebView workflow.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/data/ReportDatabase.kt`: Room database and DAO.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/data/ReportRepository.kt`: cache and report orchestration.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/ui/AppViewModel.kt`: UI state machine.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/ui/CardLibraryApp.kt`: navigation between input, collection, and result screens.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/ui/ResultScreen.kt`: native player report.
- `android/app/src/main/java/com/dongyaowei/cardlibrary/ui/Theme.kt`: colors and theme.
- `android/app/src/test/java/com/dongyaowei/cardlibrary/domain/CardTagTest.kt`: tag tests.
- `android/app/src/test/java/com/dongyaowei/cardlibrary/domain/PlayerReportCalculatorTest.kt`: calculation tests.
- `android/app/src/test/java/com/dongyaowei/cardlibrary/scrape/PageParserTest.kt`: parser tests.
- `android/app/src/test/resources/levels.json`: Levels extractor fixture.
- `android/app/src/test/resources/upgrades.json`: Upgrades extractor fixture.
- `android/app/src/test/resources/summary.json`: Summary extractor fixture.
- `android/app/src/main/assets/cards.json`: versioned card-name and rarity mapping.
- `README-Android.md`: installation and usage instructions.

### Task 1: Bootstrap the Android Build

- [ ] **Step 1: Verify the installed toolchain**

Run:

```powershell
& 'C:\Program Files\JetBrains\PyCharm 2025.1.2\jbr\bin\java.exe' -version
& 'C:\Users\20230\AppData\Local\Android\Sdk\platform-tools\adb.exe' version
Get-ChildItem 'C:\Users\20230\AppData\Local\Android\Sdk\platforms'
```

Expected: Java 21, ADB version output, and Android API 37 platform.

- [ ] **Step 2: Create Gradle project files**

Create `android/settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "CardLibrary"
include(":app")
```

Create `android/build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application") version "8.13.0" apply false
    id("org.jetbrains.kotlin.android") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.21" apply false
    id("com.google.devtools.ksp") version "2.2.21-2.0.4" apply false
    id("com.google.dagger.hilt.android") version "2.57.2" apply false
}
```

Create `android/gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

- [ ] **Step 3: Create the app module**

Create `android/app/build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.dongyaowei.cardlibrary"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.dongyaowei.cardlibrary"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.hilt:hilt-navigation-compose:1.3.0")
    implementation("com.google.dagger:hilt-android:2.57.2")
    ksp("com.google.dagger:hilt-compiler:2.57.2")
    implementation("androidx.room:room-runtime:2.8.3")
    implementation("androidx.room:room-ktx:2.8.3")
    ksp("androidx.room:room-compiler:2.8.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
```

- [ ] **Step 4: Add a Gradle wrapper and run the bootstrap test**

Download a compatible Gradle 8.13 distribution outside source control, then run:

```powershell
$env:JAVA_HOME='C:\Program Files\JetBrains\PyCharm 2025.1.2\jbr'
$env:ANDROID_HOME='C:\Users\20230\AppData\Local\Android\Sdk'
& 'D:\卡牌库\.tools\gradle-8.13\bin\gradle.bat' wrapper --gradle-version 8.13 --distribution-type bin
.\gradlew.bat :app:tasks
```

Expected: Gradle resolves the Android plugin and prints app tasks.

- [ ] **Step 5: Commit the scaffold**

```powershell
git add android
git commit -m "build: scaffold Android application"
```

### Task 2: Implement Tag Validation

- [ ] **Step 1: Write the failing test**

Create `android/app/src/test/java/com/dongyaowei/cardlibrary/domain/CardTagTest.kt`:

```kotlin
package com.dongyaowei.cardlibrary.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTagTest {
    @Test
    fun normalizesHashAndCase() {
        assertEquals("#UY0JLG9L0", CardTag.normalize("uy0jlg9l0"))
    }

    @Test
    fun rejectsInvalidCharacters() {
        assertTrue(CardTag.validate("UY0JLG9LO").isFailure)
    }
}
```

- [ ] **Step 2: Run the test and confirm failure**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*CardTagTest'
```

Expected: compilation fails because `CardTag` does not exist.

- [ ] **Step 3: Implement tag handling**

Create `android/app/src/main/java/com/dongyaowei/cardlibrary/domain/CardTag.kt`:

```kotlin
package com.dongyaowei.cardlibrary.domain

object CardTag {
    private val pattern = Regex("^[0-9PYLQGRJCUV]{3,15}$")

    fun normalize(input: String): String {
        val body = input.trim().removePrefix("#").uppercase()
        return "#$body"
    }

    fun validate(input: String): Result<String> {
        val normalized = normalize(input)
        return if (pattern.matches(normalized.removePrefix("#"))) {
            Result.success(normalized)
        } else {
            Result.failure(IllegalArgumentException("玩家标签格式不正确"))
        }
    }

    fun pathSegment(input: String): String = normalize(input).removePrefix("#")
}
```

- [ ] **Step 4: Run tests**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*CardTagTest'
```

Expected: both tests pass.

- [ ] **Step 5: Commit**

```powershell
git add android/app/src/main/java/com/dongyaowei/cardlibrary/domain/CardTag.kt android/app/src/test/java/com/dongyaowei/cardlibrary/domain/CardTagTest.kt
git commit -m "feat: validate Clash Royale player tags"
```

### Task 3: Implement Report Calculations

- [ ] **Step 1: Define domain models**

Create `android/app/src/main/java/com/dongyaowei/cardlibrary/model/Models.kt`:

```kotlin
package com.dongyaowei.cardlibrary.model

enum class Rarity(val id: Int, val displayName: String, val maxTotal: Int) {
    COMMON(0, "普通", 692580),
    RARE(1, "稀有", 148366),
    EPIC(2, "史诗", 20264),
    LEGENDARY(3, "传奇", 1608),
    CHAMPION(4, "英雄", 328);

    companion object {
        fun fromId(id: Int): Rarity = entries.first { it.id == id }
    }
}

data class PlayerProfile(
    val name: String,
    val tag: String,
    val personalBest: Int,
    val clanName: String,
)

data class RaritySummary(val rarity: Rarity, val missingToMax: Int, val progress: Double)

data class ReportCard(
    val href: String,
    val name: String,
    val rarity: Rarity,
    val level: Int,
    val current: Int,
    val nextRequired: Int,
    val nextMissing: Int,
    val missingToMax: Int,
    val totalCollected: Int,
    val nextGold: Int,
    val maxGold: Int,
)

data class PlayerReport(
    val profile: PlayerProfile,
    val cards: List<ReportCard>,
    val raritySummaries: List<RaritySummary>,
    val totalMissing: Int,
    val maxLevelCount: Int,
    val overallProgress: Double,
    val queriedAtMillis: Long,
)
```

- [ ] **Step 2: Write the failing calculator test**

Create `android/app/src/test/java/com/dongyaowei/cardlibrary/domain/PlayerReportCalculatorTest.kt`:

```kotlin
package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerReportCalculatorTest {
    @Test
    fun levelTenToSixteenCosts350000() {
        assertEquals(350_000, PlayerReportCalculator.goldToMax(10))
    }

    @Test
    fun nextGoldMatchesCurrentLevel() {
        assertEquals(15_000, PlayerReportCalculator.nextGold(10))
        assertEquals(120_000, PlayerReportCalculator.nextGold(15))
        assertEquals(0, PlayerReportCalculator.nextGold(16))
    }

    @Test
    fun rarityProgressUsesKnownWebTotal() {
        val progress = PlayerReportCalculator.progress(Rarity.COMMON, 102_874)
        assertEquals(85.1, progress, 0.1)
    }
}
```

- [ ] **Step 3: Run the test and confirm failure**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*PlayerReportCalculatorTest'
```

Expected: compilation fails because `PlayerReportCalculator` does not exist.

- [ ] **Step 4: Implement the calculator**

Create `android/app/src/main/java/com/dongyaowei/cardlibrary/domain/PlayerReportCalculator.kt`:

```kotlin
package com.dongyaowei.cardlibrary.domain

import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.RaritySummary
import com.dongyaowei.cardlibrary.model.ReportCard

object PlayerReportCalculator {
    private val goldByLevel = mapOf(
        10 to 15_000,
        11 to 25_000,
        12 to 40_000,
        13 to 60_000,
        14 to 90_000,
        15 to 120_000,
    )

    fun nextGold(level: Int): Int = if (level >= 16) 0 else goldByLevel[level]
        ?: error("Missing gold cost for level $level")

    fun goldToMax(level: Int): Int =
        (level until 16).sumOf(::nextGold)

    fun progress(rarity: Rarity, missingToMax: Int): Double =
        ((rarity.maxTotal - missingToMax).toDouble() / rarity.maxTotal) * 100.0

    fun build(
        profile: com.dongyaowei.cardlibrary.model.PlayerProfile,
        cards: List<ReportCard>,
        queriedAtMillis: Long,
    ): PlayerReport {
        val summaries = Rarity.entries.map { rarity ->
            val missing = cards.filter { it.rarity == rarity }.sumOf { it.missingToMax }
            RaritySummary(rarity, missing, progress(rarity, missing))
        }
        val totalMissing = summaries.sumOf { it.missingToMax }
        val maxTotal = Rarity.entries.sumOf { it.maxTotal }
        return PlayerReport(
            profile = profile,
            cards = cards,
            raritySummaries = summaries,
            totalMissing = totalMissing,
            maxLevelCount = cards.count { it.level >= 16 },
            overallProgress = ((maxTotal - totalMissing).toDouble() / maxTotal) * 100.0,
            queriedAtMillis = queriedAtMillis,
        )
    }
}
```

- [ ] **Step 5: Run tests**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*PlayerReportCalculatorTest'
```

Expected: all three tests pass.

- [ ] **Step 6: Commit**

```powershell
git add android/app/src/main/java/com/dongyaowei/cardlibrary/model android/app/src/main/java/com/dongyaowei/cardlibrary/domain/PlayerReportCalculator.kt android/app/src/test/java/com/dongyaowei/cardlibrary/domain/PlayerReportCalculatorTest.kt
git commit -m "feat: calculate card gaps progress and upgrade gold"
```

### Task 4: Implement and Test Page Parsing

- [ ] **Step 1: Create JSON parser models**

Create `android/app/src/main/java/com/dongyaowei/cardlibrary/scrape/PageModels.kt`:

```kotlin
package com.dongyaowei.cardlibrary.scrape

import kotlinx.serialization.Serializable

@Serializable
data class SummaryPayload(
    val name: String,
    val tag: String,
    val personalBest: Int,
    val clanName: String,
)

@Serializable
data class LevelPayload(
    val href: String,
    val name: String,
    val level: Int,
    val rarityId: Int,
    val current: Int,
    val nextRequired: Int,
)

@Serializable
data class UpgradePayload(
    val href: String,
    val missingToMax: Int,
    val totalCollected: Int,
)

@Serializable
data class ScrapePayload(
    val summary: SummaryPayload,
    val levels: List<LevelPayload>,
    val upgrades: List<UpgradePayload>,
)
```

- [ ] **Step 2: Add representative fixtures**

Create `android/app/src/test/resources/summary.json`:

```json
{
  "name": "再化降水驻守",
  "tag": "#UY0JLG9L0",
  "personalBest": 14060,
  "clanName": "你说你想逃开松手"
}
```

Create `android/app/src/test/resources/levels.json`:

```json
[
  {"href":"/card/arrows","name":"Arrows","level":16,"rarityId":0,"current":0,"nextRequired":0},
  {"href":"/card/musketeer","name":"Musketeer","level":10,"rarityId":1,"current":3354,"nextRequired":300},
  {"href":"/card/baby-dragon","name":"Baby Dragon","level":10,"rarityId":2,"current":646,"nextRequired":30},
  {"href":"/card/mother-witch","name":"Mother Witch","level":10,"rarityId":3,"current":55,"nextRequired":4},
  {"href":"/card/goblinstein","name":"Goblinstein","level":15,"rarityId":4,"current":10,"nextRequired":15}
]
```

Create `android/app/src/test/resources/upgrades.json`:

```json
[
  {"href":"/card/arrows","missingToMax":0,"totalCollected":23086},
  {"href":"/card/musketeer","missingToMax":11718,"totalCollected":10017},
  {"href":"/card/baby-dragon","missingToMax":3205,"totalCollected":2199},
  {"href":"/card/mother-witch","missingToMax":10,"totalCollected":57},
  {"href":"/card/goblinstein","missingToMax":5,"totalCollected":36}
]
```

- [ ] **Step 3: Write the failing parser test**

Create `android/app/src/test/java/com/dongyaowei/cardlibrary/scrape/PageParserTest.kt`:

```kotlin
package com.dongyaowei.cardlibrary.scrape

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PageParserTest {
    private val parser = PageParser()

    @Test
    fun joinsLevelsAndUpgradesByHref() {
        val summary = parser.parseSummary(read("summary.json"))
        val levels = parser.parseLevels(read("levels.json"))
        val upgrades = parser.parseUpgrades(read("upgrades.json"))

        val payload = parser.join(summary, levels, upgrades)

        assertEquals("再化降水驻守", payload.summary.name)
        assertEquals(5, payload.levels.size)
        assertEquals(10, payload.levels[1].level)
        assertEquals(1, payload.levels[1].rarityId)
        assertEquals(11718, payload.upgrades[1].missingToMax)
    }

    @Test
    fun rejectsIncompleteUpgradeData() {
        val summary = parser.parseSummary(read("summary.json"))
        val levels = parser.parseLevels(read("levels.json"))
        val upgrades = parser.parseUpgrades(read("upgrades.json")).dropLast(1)

        assertThrows(PageParserException::class.java) {
            parser.join(summary, levels, upgrades)
        }
    }

    private fun read(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource(name)).readText()
}
```

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*PageParserTest'
```

Expected: compilation fails because `PageParser` does not exist.

- [ ] **Step 4: Implement parser**

Create `PageParser.kt` with:

```kotlin
class PageParser(private val json: Json = Json { ignoreUnknownKeys = true }) {
    fun parseSummary(raw: String): SummaryPayload = json.decodeFromString(raw)
    fun parseLevels(raw: String): List<LevelPayload> = json.decodeFromString(raw)
    fun parseUpgrades(raw: String): List<UpgradePayload> = json.decodeFromString(raw)

    fun join(summary: SummaryPayload, levels: List<LevelPayload>, upgrades: List<UpgradePayload>): ScrapePayload {
        val byHref = upgrades.associateBy { it.href }
        if (levels.any { it.href !in byHref }) throw PageParserException("升级明细不完整")
        return ScrapePayload(summary, levels, upgrades)
    }
}

class PageParserException(message: String) : IllegalArgumentException(message)
```

- [ ] **Step 5: Run parser tests**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*PageParserTest'
```

Expected: parser tests pass.

- [ ] **Step 6: Commit**

```powershell
git add android/app/src/main/java/com/dongyaowei/cardlibrary/scrape android/app/src/test/java/com/dongyaowei/cardlibrary/scrape android/app/src/test/resources
git commit -m "feat: parse extracted RoyaleAPI page data"
```

### Task 5: Implement the Three-Page WebView Collector

- [ ] **Step 1: Add injected read-only scripts**

Create `summary.js`:

```javascript
(() => JSON.stringify({
  name: document.querySelector('h1')?.textContent?.trim() || '',
  tag: document.querySelector('h2')?.textContent?.trim() || '',
  personalBest: Number((document.body.innerText.match(/([\d,]+)\s*\/\s*[\d,]+\s*PB/) || [])[1]?.replaceAll(',', '') || 0),
  clanName: [...document.querySelectorAll('a[href^="/clan/"]')].map(a => a.textContent.trim()).find(Boolean) || ''
}))()
```

Create `levels.js`:

```javascript
(() => JSON.stringify([...document.querySelectorAll('a.player_card_link[href^="/card/"]')].map(a => {
  const text = a.innerText;
  const level = Number(a.dataset.commonLevel);
  const match = text.match(/([\d,]+)\s*\/\s*([\d,]+)/);
  return {
    href: a.getAttribute('href'),
    name: a.querySelector('img')?.alt || '',
    level,
    rarityId: Number(a.dataset.rarityId),
    current: match ? Number(match[1].replaceAll(',', '')) : 0,
    nextRequired: match ? Number(match[2].replaceAll(',', '')) : 0
  };
})))()
```

Create `upgrades.js`:

```javascript
(() => JSON.stringify([...document.querySelectorAll('.ui.list')].map(list => {
  const link = list.querySelector(':scope > a.item[href^="/card/"]');
  if (!link) return null;
  const items = [...list.querySelectorAll(':scope > .item')].map(item => item.innerText.trim());
  return {
    href: link.getAttribute('href'),
    missingToMax: Number((items[5] || '').replace(/\D/g, '')),
    totalCollected: Number((items[6] || '').replace(/\D/g, ''))
  };
}).filter(Boolean)))()
```

- [ ] **Step 2: Implement `RoyaleWebCollector`**

Create a class that owns a single WebView and exposes:

```kotlin
data class CollectionState(
    val stage: ScrapeStage,
    val needsVerification: Boolean,
    val url: String,
)

sealed interface CollectionEvent {
    data object NeedsVerification : CollectionEvent
    data object StageChanged : CollectionEvent
    data class Complete(val summary: String, val levels: String, val upgrades: String) : CollectionEvent
    data class Failed(val message: String) : CollectionEvent
}
```

The collector must:

- Use a Chrome user agent and enable JavaScript, DOM storage, cookies, and third-party cookies.
- Load Summary first, then Levels, then Upgrades.
- Re-inject the matching script after `onPageFinished`.
- Wait for required selectors and retry up to 20 times at 500 ms intervals.
- Detect challenge pages with titles or text containing `请稍候`, `Just a moment`, `安全验证`, or `Verify you are human`.
- Keep the WebView attached and visible whenever verification is required.
- Use a main-frame allowlist for `royaleapi.com`.
- Never add a `JavascriptInterface`.

- [ ] **Step 3: Add extraction unit tests**

Run the JavaScript extractors against saved desktop DOM fixtures using a Kotlin test that
asserts JSON shape. Since WebView is unavailable in local JVM tests, parser and DOM-fixture
coverage are separate from the device collector test.

- [ ] **Step 4: Run unit tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Expected: tag, calculator, parser, and extractor-shape tests pass.

- [ ] **Step 5: Commit**

```powershell
git add android/app/src/main/assets/scraper android/app/src/main/java/com/dongyaowei/cardlibrary/scrape
git commit -m "feat: collect Summary Levels and Upgrades through WebView"
```

### Task 6: Add Room Cache and ViewModel State

- [ ] **Step 1: Write a cache round-trip test**

Use an in-memory Room database and assert that saving one `PlayerReport` then loading it
returns the same tag, total gap, and queried timestamp.

- [ ] **Step 2: Implement Room entities and DAO**

Create one entity keyed by `playerTag`, one DAO with `observeLatest()` and
`upsert()`, and a `ReportDatabase` singleton.

- [ ] **Step 3: Implement repository**

The repository exposes:

```kotlin
class ReportRepository(
    private val dao: ReportDao,
    private val parser: PageParser,
    private val cardCatalog: CardCatalog,
) {
    suspend fun saveCollected(tag: String, summary: String, levels: String, upgrades: String): PlayerReport
    suspend fun latest(): PlayerReport?
}
```

It joins payloads, resolves rarity, computes gold and gaps, then persists the report.

- [ ] **Step 4: Implement `AppViewModel`**

Use `StateFlow<AppUiState>` with states:

```kotlin
sealed interface AppUiState {
    data object Input : AppUiState
    data class Collecting(val stage: ScrapeStage, val needsVerification: Boolean) : AppUiState
    data class Result(val report: PlayerReport) : AppUiState
    data class Error(val message: String, val canUseCache: Boolean) : AppUiState
}
```

Expose:

```kotlin
fun query(rawTag: String)
fun onCollectionEvent(event: CollectionEvent)
fun loadCached()
fun reset()
```

- [ ] **Step 5: Run tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Expected: cache round-trip and existing tests pass.

- [ ] **Step 6: Commit**

```powershell
git add android/app/src/main/java/com/dongyaowei/cardlibrary/data android/app/src/main/java/com/dongyaowei/cardlibrary/ui/AppViewModel.kt
git commit -m "feat: cache reports and coordinate collection state"
```

### Task 7: Build the Compose Interface

- [ ] **Step 1: Create the app theme and entry point**

Create `MainActivity.kt` with Hilt application setup and `setContent { CardLibraryTheme { CardLibraryApp() } }`.

- [ ] **Step 2: Build the input screen**

Include:

- Dark green hero.
- Player-tag `OutlinedTextField`.
- `查询` button.
- Last-cache button.
- Data-source disclaimer.

- [ ] **Step 3: Build the collection screen**

Use `AndroidView` for the WebView. Show the current stage and the verification instruction.
Keep the WebView interactive while a challenge is present.

- [ ] **Step 4: Build the result screen**

Port these HTML behaviors:

- Four overall metrics.
- Search by card name.
- Level ascending/descending selector.
- All expand/collapse controls.
- Five rarity cards with progress percentages in collapsed rows.
- Card table with eight data columns.
- Notes covering card copy and gold definitions.

- [ ] **Step 5: Add UI tests**

Test:

- Invalid tag shows an error.
- Result screen shows five rarity groups.
- Sort selector reverses the first two levels.
- A card search hides nonmatching cards.

- [ ] **Step 6: Run unit tests and compile**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Expected: tests pass and `android/app/build/outputs/apk/debug/app-debug.apk` exists.

- [ ] **Step 7: Commit**

```powershell
git add android/app/src/main/java/com/dongyaowei/cardlibrary/ui android/app/src/main/java/com/dongyaowei/cardlibrary/MainActivity.kt
git commit -m "feat: implement player card gap interface"
```

### Task 8: Manifest, Card Catalog, and Documentation

- [ ] **Step 1: Add the manifest**

Declare:

- `android.permission.INTERNET`
- `MainActivity`
- `android:usesCleartextTraffic="false"`
- Hilt application class

- [ ] **Step 2: Bundle the card catalog**

Generate `cards.json` from the existing Level DOM data. Include:

```json
{"href":"/card/arrows","name":"Arrows","rarityId":0}
```

Validate 123 unique regular-card records and five rarity IDs.

- [ ] **Step 3: Write usage documentation**

Create `README-Android.md` with:

- APK installation path.
- First-query verification instructions.
- Wi-Fi/mobile-network behavior.
- Cache behavior.
- Data-source and maintenance limitations.
- Build command using the local JDK and Android SDK.

- [ ] **Step 4: Run final verification**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
& 'C:\Users\20230\AppData\Local\Android\Sdk\platform-tools\adb.exe' devices
```

Expected: tests pass, APK exists, and any connected device is listed.

- [ ] **Step 5: Commit**

```powershell
git add android README-Android.md
git commit -m "build: deliver personal Android APK"
```

### Task 9: Device Verification

- [ ] **Step 1: Install the APK**

```powershell
& 'C:\Users\20230\AppData\Local\Android\Sdk\platform-tools\adb.exe' install -r 'android\app\build\outputs\apk\debug\app-debug.apk'
```

Expected: `Success`.

- [ ] **Step 2: Verify with player tag `UY0JLG9L0`**

Check:

- Summary player name is `再化降水驻守`.
- Overall progress is approximately `85.6%`.
- Five rarity groups are visible.
- Ordinary rarity progress is approximately `85.1%`.
- Level sorting and search work.
- Cached report is visible after restarting the app.

- [ ] **Step 3: Capture a device screenshot**

Save the result as `android/screenshots/result.png` and verify no text is clipped at a
narrow device width.

- [ ] **Step 4: Commit verification artifacts**

```powershell
git add android/screenshots README-Android.md
git commit -m "test: verify Android app on device"
```

## Plan Self-Review

- Spec coverage: all three pages, user verification, calculations, cache, Compose UI,
  search, sorting, error states, card catalog, tests, and APK delivery have tasks.
- Placeholder scan: parser fixtures and assertions are explicit; remaining implementation
  tasks name exact files, commands, and observable outcomes.
- Type consistency: page payloads use `href`, the parser joins by `href`, and report cards
  retain the same key.
- Scope: this is one coherent Android application with no backend or account system.
