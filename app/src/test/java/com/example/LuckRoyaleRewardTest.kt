package com.example

import com.example.data.model.EvolutionCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.UserProfile
import com.example.ui.screens.DEFAULT_ROYALE_BANNERS
import com.example.ui.screens.RoyaleRewardCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LuckRoyaleRewardTest {

    @Test
    fun all24PrizesHaveRealCatalogOrCoinRewardsWithinFirestoreRuleBounds() {
        val weaponIds = GameCatalog.weapons.map { it.id }.toSet()
        val gliderIds = GameCatalog.gliders.map { it.id }.toSet()
        val accIds = GameCatalog.accessoriesCatalog.map { it.first }.toSet()
        val emoteIds = GameCatalog.emotesCatalog.map { it.first }.toSet()
        val skinIds = GameCatalog.VALID_SKIN_IDS
        val petIds = EvolutionCatalog.pets.map { it.id }.toSet()
        val frameIds = EvolutionCatalog.frames.map { it.id }.toSet()

        DEFAULT_ROYALE_BANNERS.forEach { banner ->
            assertEquals("Banner ${banner.id} should have 8 prizes", 8, banner.prizes.size)
            val rewards = banner.prizes.map { prize ->
                val reward = RoyaleRewardCatalog.rewardFor(prize.id)
                assertNotNull("Missing reward mapping for ${prize.id}", reward)
                reward!!
            }

            // Every prize must grant coins, diamonds, or at least one real item
            rewards.forEach { r ->
                val grantsSomething = r.bonusCoins > 0L ||
                    r.bonusDiamonds > 0L ||
                    r.tier5Items.values.any { it.isNotEmpty() } ||
                    r.tier4Items.values.any { it.isNotEmpty() }
                assertTrue("Prize ${r.prizeId} grants nothing", grantsSomething)

                r.tier4Items["ownedWeapons"]?.forEach { wid ->
                    assertTrue("Weapon $wid missing in GameCatalog", wid in weaponIds)
                }
                r.tier4Items["ownedSkins"]?.forEach { sid ->
                    assertTrue("Skin $sid missing in VALID_SKIN_IDS", sid in skinIds)
                }
                r.tier5Items["ownedGliders"]?.forEach { gid ->
                    assertTrue("Glider $gid missing in GameCatalog", gid in gliderIds)
                }
                r.tier5Items["ownedBackpacks"]?.forEach { bid ->
                    assertTrue("Backpack $bid missing in GameCatalog", bid in accIds)
                }
                r.tier5Items["ownedAccessories"]?.forEach { aid ->
                    assertTrue("Accessory $aid missing in GameCatalog", aid in accIds)
                }
                r.tier5Items["ownedEmotes"]?.forEach { eid ->
                    assertTrue("Emote $eid missing in GameCatalog", eid in emoteIds)
                }
                r.tier5Items["ownedPets"]?.forEach { pid ->
                    assertTrue("Pet $pid missing in EvolutionCatalog", pid in petIds)
                }
                r.tier5Items["unlockedFrames"]?.forEach { fid ->
                    assertTrue("Frame $fid missing in EvolutionCatalog", fid in frameIds)
                }
            }

            // Tier 5 firestore.rules: newData.coins <= oldData.coins + 5000 per spin
            val top5Coins = rewards.map { it.bonusCoins }.sortedDescending().take(5).sum()
            assertTrue("Top 5 bonus coins ($top5Coins) exceeds Tier 5 cap", top5Coins <= 5000L)

            // Tier 5 firestore.rules: newData.diamonds < oldData.diamonds per spin
            val maxDiamonds = rewards.maxOf { it.bonusDiamonds }
            assertTrue("Bonus diamonds ($maxDiamonds) must stay < 1-spin cost", maxDiamonds < banner.spinCostDiamonds)
        }
    }

    @Test
    fun ownedPrizeIdsExcludesAlreadyOwnedPermanentItemsAcrossAllCategories() {
        val profile = UserProfile(
            ownedWeapons = listOf("cyber_ar", "aegis_rifle", "eclipse_smg"),
            ownedSkins = listOf("kael_ronin", "shade_demon"),
            ownedGliders = listOf("glider_cyber", "glider_nova"),
            ownedBackpacks = listOf("pack_basic", "pack_react"),
            ownedEmotes = listOf("wave_neon", "victory_blade", "shadow_bow"),
            ownedAccessories = listOf("visor_neon"),
            ownedPets = listOf("pet_kitsune", "pet_wolf"),
            unlockedFrames = listOf("frame_neon_cyan", "frame_golden_eclipse", "frame_lunar_moon")
        )
        val owned = RoyaleRewardCatalog.ownedPrizeIds(profile)
        assertEquals(
            setOf(
                "rp_aegis_rifle",
                "rp_nova_wing",
                "rp_pack_react",
                "rp_emote_win",
                "rp_eclipse_smg",
                "rp_visor_cyber",
                "rp_frame_evo",
                "rp_noctis_pack",
                "rp_pet_shadow",
                "rp_emote_bow",
                "rp_banner_moon"
            ),
            owned
        )
    }
}
