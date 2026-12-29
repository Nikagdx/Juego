package com.example

import com.example.data.model.GameCatalog
import com.example.ui.screens.CYBER_PASS_SEASONS
import com.example.ui.screens.buildBattlePassLevels50
import com.example.ui.screens.buildBattlePassTierForLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BattlePassConsistencyTest {

    @Test
    fun singleSeasonEnforced() {
        assertEquals("Debe existir solo 1 temporada", 1, CYBER_PASS_SEASONS.size)
        assertEquals("s1-cyberclub", CYBER_PASS_SEASONS.first().seasonId)
    }

    @Test
    fun consistentXpPerLevelAcrossAll50Tiers() {
        assertEquals(1500L, GameCatalog.BATTLE_PASS_XP_PER_LEVEL)
        for (lvl in 1..50) {
            val tier = GameCatalog.battlePassTier(lvl)
            assertEquals("Nivel $lvl debe requerir ${lvl * 1500L} XP", lvl * 1500L, tier.xpRequired)
            val builtTier = buildBattlePassTierForLevel(lvl)
            assertEquals("buildBattlePassTierForLevel nivel $lvl debe coincidir en XP", lvl * 1500L, builtTier.xpRequired)
        }
    }

    @Test
    fun labelsExactlyMatchDeliveredRewardsAndNoNonExistentCosmetics() {
        val pairs = buildBattlePassLevels50()
        assertEquals(50, pairs.size)

        val validSkinIds = GameCatalog.VALID_SKIN_IDS
        val validGliderIds = GameCatalog.gliders.map { it.id }.toSet()
        val validEmoteIds = GameCatalog.emotesCatalog.map { it.first }.toSet()

        for (lvl in 1..50) {
            val tier = GameCatalog.battlePassTier(lvl)
            val pair = pairs[lvl - 1]

            // Free track checks
            if (tier.freeSkinId != null) {
                assertTrue("Free skin id debe existir en el catálogo", tier.freeSkinId in validSkinIds)
                assertTrue("Free label debe reflejar el skin", tier.freeLabel.contains("Skin", ignoreCase = true))
                assertEquals(0L, tier.freeCoins)
                assertEquals(0L, tier.freeDiamonds)
            } else if (tier.freeDiamonds > 0L) {
                assertEquals("${tier.freeDiamonds} Diamantes", tier.freeLabel)
                assertEquals(0L, tier.freeCoins)
            } else {
                assertTrue("Debe otorgar monedas", tier.freeCoins > 0L)
                assertEquals("${tier.freeCoins} Monedas", tier.freeLabel)
            }
            assertEquals("Card label free debe ser idéntico al tier", tier.freeLabel, pair.free.label)

            // Premium track checks
            if (tier.premiumSkinId != null) {
                assertTrue("Premium skin debe ser válido", tier.premiumSkinId in validSkinIds)
                assertTrue("Premium label debe reflejar el skin", tier.premiumLabel.contains("Skin", ignoreCase = true))
                assertEquals(0L, tier.premiumCoins)
                assertEquals(0L, tier.premiumDiamonds)
            } else if (tier.premiumGliderId != null) {
                assertTrue("Glider debe existir", tier.premiumGliderId in validGliderIds)
                assertTrue("Label debe reflejar planeador", tier.premiumLabel.contains("Planeador", ignoreCase = true))
                assertEquals(0L, tier.premiumCoins)
                assertEquals(0L, tier.premiumDiamonds)
            } else if (tier.premiumEmoteId != null) {
                assertTrue("Emote debe existir", tier.premiumEmoteId in validEmoteIds)
                assertTrue("Label debe reflejar emote", tier.premiumLabel.contains("Emote", ignoreCase = true))
                assertEquals(0L, tier.premiumCoins)
                assertEquals(0L, tier.premiumDiamonds)
            } else if (tier.premiumDiamonds > 0L) {
                assertEquals("${tier.premiumDiamonds} Diamantes", tier.premiumLabel)
                assertEquals(0L, tier.premiumCoins)
            } else {
                assertTrue("Debe otorgar monedas", tier.premiumCoins > 0L)
                assertEquals("${tier.premiumCoins} Monedas", tier.premiumLabel)
            }
            assertEquals("Card label premium debe ser idéntico al tier", tier.premiumLabel, pair.premium.label)
        }
    }

    @Test
    fun keyMilestoneTiersDeliverExactItems() {
        // Nivel 1 premium: Planeador Delta Violeta
        val t1 = GameCatalog.battlePassTier(1)
        assertEquals("glider_violet", t1.premiumGliderId)
        assertEquals("Planeador Delta Violeta", t1.premiumLabel)

        // Nivel 5: Free Nova_Valkyrie, Premium Lyra_Archmage
        val t5 = GameCatalog.battlePassTier(5)
        assertEquals("nova_valkyrie", t5.freeSkinId)
        assertEquals("Skin Nova_Valkyrie", t5.freeLabel)
        assertEquals("lyra_archmage", t5.premiumSkinId)
        assertEquals("Skin Lyra_Archmage", t5.premiumLabel)

        // Nivel 10 premium: Emote Pose Victoria
        val t10 = GameCatalog.battlePassTier(10)
        assertEquals("victory_blade", t10.premiumEmoteId)
        assertEquals("Emote Pose Victoria", t10.premiumLabel)

        // Nivel 15 premium: Planeador Áureo
        val t15 = GameCatalog.battlePassTier(15)
        assertEquals("glider_gold", t15.premiumGliderId)
        assertEquals("Planeador Áureo", t15.premiumLabel)

        // Nivel 20 premium: Skin Shade_Demon
        val t20 = GameCatalog.battlePassTier(20)
        assertEquals("shade_demon", t20.premiumSkinId)
        assertEquals("Skin Shade_Demon", t20.premiumLabel)
        assertNull(t20.freeSkinId)
        assertTrue(t20.freeDiamonds > 0L)

        // Niveles 30, 40, 50 no deben tener personajes inexistentes (Kestrel, Noctis, etc.)
        val t30 = GameCatalog.battlePassTier(30)
        assertNull(t30.premiumSkinId)
        assertEquals(80L, t30.premiumDiamonds)
        assertEquals("80 Diamantes", t30.premiumLabel)

        val t40 = GameCatalog.battlePassTier(40)
        assertNull(t40.premiumSkinId)
        assertEquals(120L, t40.premiumDiamonds)
        assertEquals("120 Diamantes", t40.premiumLabel)

        val t50 = GameCatalog.battlePassTier(50)
        assertNull(t50.premiumSkinId)
        assertEquals(250L, t50.premiumDiamonds)
        assertEquals("250 Diamantes", t50.premiumLabel)
    }
}
