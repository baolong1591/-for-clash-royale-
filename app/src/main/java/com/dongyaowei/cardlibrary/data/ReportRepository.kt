package com.dongyaowei.cardlibrary.data

import com.dongyaowei.cardlibrary.domain.PlayerReportCalculator
import com.dongyaowei.cardlibrary.domain.CardDeltaCalculator
import com.dongyaowei.cardlibrary.domain.PlayTimeParser
import com.dongyaowei.cardlibrary.model.PlayerProfile
import com.dongyaowei.cardlibrary.model.PlayerReport
import com.dongyaowei.cardlibrary.model.Rarity
import com.dongyaowei.cardlibrary.model.ReportCard
import com.dongyaowei.cardlibrary.model.WildcardCounts
import com.dongyaowei.cardlibrary.scrape.PageParser
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

data class SavedAccount(
    val tag: String,
    val name: String,
    val queriedAtMillis: Long,
    val maxLevelCount: Int,
    val cardCount: Int,
    val goldToMax: Int,
    val wildcards: WildcardCounts = WildcardCounts(),
)

@Singleton
class ReportRepository @Inject constructor(
    private val dao: ReportCacheDao,
    private val parser: PageParser,
    private val catalog: CardCatalog,
    private val json: Json,
) {
    suspend fun createReport(
        requestedTag: String,
        summaryRaw: String,
        overviewRaw: String,
        levelsRaw: String,
        upgradesRaw: String,
        queriedAtMillis: Long = System.currentTimeMillis(),
    ): PlayerReport {
        val summary = parser.parseSummary(summaryRaw)
        val overview = parser.parseOverview(overviewRaw)
        val levels = parser.parseLevels(levelsRaw)
        val upgrades = parser.parseUpgrades(upgradesRaw)
        val upgradesByHref = upgrades.associateBy { it.href }
        val joined = parser.join(
            summary,
            levels.filter { it.href in upgradesByHref },
            upgrades,
        )
        if (joined.levels.isEmpty()) {
            throw IllegalArgumentException("没有匹配的卡牌数据")
        }

        val cards = joined.levels.map { level ->
            val upgrade = upgradesByHref.getValue(level.href)
            val catalogEntry = catalog.find(level.href)
            val rarity = Rarity.fromId(catalogEntry?.rarityId ?: level.rarityId)
            val nextMissing = if (level.level >= 16) {
                0
            } else {
                (level.nextRequired - level.current).coerceAtLeast(0)
            }
            ReportCard(
                href = level.href,
                name = catalogEntry?.name ?: level.name,
                rarity = rarity,
                level = level.level,
                current = level.current,
                nextRequired = level.nextRequired,
                nextMissing = nextMissing,
                missingToMax = upgrade.missingToMax,
                totalCollected = upgrade.totalCollected,
                nextGold = PlayerReportCalculator.nextGold(level.level),
                maxGold = PlayerReportCalculator.goldToMax(level.level),
            )
        }

        val previousReport = getReport(requestedTag)
        val baseReport = PlayerReportCalculator.build(
            profile = PlayerProfile(
                name = summary.name,
                tag = requestedTag,
                personalBest = summary.personalBest,
                clanName = summary.clanName,
            ),
            cards = cards,
            queriedAtMillis = queriedAtMillis,
        )
        val report = baseReport.copy(
            cardGains = if (previousReport == null) {
                emptyList()
            } else {
                CardDeltaCalculator.compare(
                    previous = previousReport.cards,
                    current = baseReport.cards,
                )
            },
            comparedToQueriedAtMillis = previousReport?.queriedAtMillis,
            totalPlayTimeHours = PlayTimeParser.toHours(overview.totalPlayTime),
            totalGames = PlayTimeParser.parseGames(overview.totalGames),
        )
        save(report)
        return report
    }

    private suspend fun save(report: PlayerReport) {
        val existing = dao.getByTag(report.profile.tag)
        dao.replaceReport(
            ReportCacheEntity(
                playerTag = report.profile.tag,
                playerName = report.profile.name,
                payload = json.encodeToString(PlayerReport.serializer(), report),
                queriedAtMillis = report.queriedAtMillis,
                commonWildcards = existing?.commonWildcards ?: 0,
                rareWildcards = existing?.rareWildcards ?: 0,
                epicWildcards = existing?.epicWildcards ?: 0,
                legendaryWildcards = existing?.legendaryWildcards ?: 0,
                championWildcards = existing?.championWildcards ?: 0,
            ),
        )
    }

    fun observeSavedAccounts(): Flow<List<SavedAccount>> =
        dao.observeAll().map { rows ->
            rows.mapNotNull { row ->
                runCatching {
                    val report = json.decodeFromString(PlayerReport.serializer(), row.payload)
                    SavedAccount(
                        tag = row.playerTag,
                        name = report.profile.name.ifBlank { row.playerName },
                        queriedAtMillis = row.queriedAtMillis,
                        maxLevelCount = report.maxLevelCount,
                        cardCount = report.cards.size,
                        goldToMax = report.cards.sumOf { it.maxGold },
                        wildcards = WildcardCounts(
                            common = row.commonWildcards,
                            rare = row.rareWildcards,
                            epic = row.epicWildcards,
                            legendary = row.legendaryWildcards,
                            champion = row.championWildcards,
                        ),
                    )
                }.getOrNull()
            }
        }

    suspend fun history(report: PlayerReport) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        dao.history(report.profile.tag, report.queriedAtMillis).map { payload ->
            json.decodeFromString(PlayerReport.serializer(), payload)
        } + report
    }

    suspend fun getReport(tag: String): PlayerReport? {
        val row = dao.getByTag(tag) ?: return null
        return json.decodeFromString(PlayerReport.serializer(), row.payload)
    }

    suspend fun getWildcards(tag: String): WildcardCounts {
        val row = dao.getByTag(tag) ?: return WildcardCounts()
        return WildcardCounts(
            common = row.commonWildcards,
            rare = row.rareWildcards,
            epic = row.epicWildcards,
            legendary = row.legendaryWildcards,
            champion = row.championWildcards,
        )
    }

    suspend fun saveWildcards(tag: String, counts: WildcardCounts) {
        val updated = dao.updateWildcards(
            tag = tag,
            common = counts.common.coerceAtLeast(0),
            rare = counts.rare.coerceAtLeast(0),
            epic = counts.epic.coerceAtLeast(0),
            legendary = counts.legendary.coerceAtLeast(0),
            champion = counts.champion.coerceAtLeast(0),
        )
        require(updated > 0) { "账号记录不存在" }
    }
}
