package com.example

import com.example.data.model.BotDifficulty
import com.example.data.model.CharacterId
import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameMode
import com.example.data.model.MapId
import com.example.data.model.MatchResult
import com.example.data.model.MatchRewardPolicy
import com.example.game.CombatEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchRewardsPolicyTest {

    @Test
    fun trainingModeNeverGrantsCoinsXpPassKillsOrWins() {
        val engine = CombatEngine(
            mode = GameMode.TRAINING,
            mapId = MapId.CYBER_ARENA,
            playerCharacterId = CharacterId.KAIRO,
            primaryWeaponId = "cyber_ar"
        )
        val result = engine.exitTrainingToResults()
        assertFalse(result.victory)
        assertEquals(0L, result.xpEarned)
        assertEquals(0L, result.rpDelta)
        assertEquals(0L, result.coinsEarned)
        assertTrue(result.weaponKills.isEmpty())

        // Even if a synthetic MatchResult claims kills/coins/xp/victory in TRAINING, policy blocks persistence
        val syntheticTraining = result.copy(
            victory = true,
            kills = 12,
            xpEarned = 500L,
            rpDelta = 40L,
            coinsEarned = 350L,
            weaponKills = mapOf("cyber_ar" to 12)
        )
        val totals = MatchRewardPolicy.computeTotals(syntheticTraining, EvolutionCatalog.tournamentRounds.first())
        assertFalse(totals.shouldPersist)
        assertEquals(0L, totals.xpAdded)
        assertEquals(0L, totals.battlePassXpAdded)
        assertEquals(0L, totals.coinsAdded)
        assertEquals(0L, totals.diamondsAdded)
        assertEquals(0L, totals.killsInc)
        assertEquals(0L, totals.winInc)
        assertEquals(0L, totals.rawRpDelta)
    }

    @Test
    fun rankPointsCannotDropBelowZero() {
        assertEquals(0L to 0L, MatchRewardPolicy.clampRankPoints(0L, -15L))
        assertEquals(0L to -5L, MatchRewardPolicy.clampRankPoints(5L, -12L))
        assertEquals(0L to 0L, MatchRewardPolicy.clampRankPoints(-10L, -5L))
        assertEquals(18L to -12L, MatchRewardPolicy.clampRankPoints(30L, -12L))
        assertEquals(42L to 42L, MatchRewardPolicy.clampRankPoints(0L, 42L))
    }

    @Test
    fun standardAndTournamentRewardsStayWithinFirestoreBounds() {
        val winResult = MatchResult(
            mode = GameMode.CLASSIC,
            mapId = MapId.NEON_CITY,
            victory = true,
            kills = 8,
            deaths = 1,
            damage = 1400,
            shotsFired = 90,
            shotsHit = 45,
            roundsWon = 2,
            roundsLost = 0,
            durationSec = 145,
            botDifficulty = BotDifficulty.HARD,
            xpEarned = 400L,
            rpDelta = 55L,
            coinsEarned = 320L,
            weaponKills = mapOf("cyber_ar" to 8),
            characterIdUsed = CharacterId.KAIRO
        )
        val finalRound = EvolutionCatalog.tournamentRounds.last()
        val totals = MatchRewardPolicy.computeTotals(winResult, finalRound)

        assertTrue(totals.shouldPersist)
        assertTrue(totals.isTournamentWin)
        assertTrue(totals.isFinalChampion)
        assertEquals(400L + finalRound.rewardXp, totals.xpAdded)
        assertEquals((400L * 0.85).toLong(), totals.battlePassXpAdded)
        assertEquals(320L + finalRound.rewardCoins, totals.coinsAdded)
        assertEquals(finalRound.rewardDiamonds, totals.diamondsAdded)
        assertTrue(totals.coinsAdded <= 20000L)
        assertTrue(totals.diamondsAdded <= 5000L)
    }
}
