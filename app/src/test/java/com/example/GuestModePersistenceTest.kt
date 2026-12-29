package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesRepository
import com.example.data.model.GameCatalog
import com.example.data.model.MatchHistoryRecord
import com.example.ui.screens.RankingScreen
import com.example.ui.theme.CyberClubTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestModePersistenceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun guestProfileInventoryPassCoinsDiamondsAndHistoryPersistAcrossReload() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = PreferencesRepository(context)

        val savedProfile = PreferencesRepository.defaultGuestProfile().copy(
            displayName = "KairoInvitado",
            coins = 2450L,
            diamonds = 195L,
            selectedSkinId = "shade_demon",
            ownedSkins = GameCatalog.normalizeOwnedSkins(listOf("kael_ronin", "shade_demon")),
            ownedWeapons = listOf("cyber_ar", "aegis_rifle"),
            ownedGliders = listOf("glider_cyber", "glider_nova"),
            battlePassXp = 3200L,
            battlePassPremium = true,
            claimedFreeTiers = listOf(1L, 2L),
            claimedPremiumTiers = listOf(1L),
            kills = 14L,
            wins = 3L,
            matchesPlayed = 5L,
            rankPoints = 185L,
            royaleWonIds = listOf("rp_aegis_rifle"),
            royaleExcludedByBanner = mapOf("banner_dragon" to listOf("rp_pack_react"))
        )
        val savedHistory = listOf(
            MatchHistoryRecord(
                id = "m_guest_1",
                mode = "BATTLE_ROYALE",
                mapId = "NEON_CITY",
                victory = true,
                kills = 7L,
                deaths = 0L,
                damage = 1420L,
                accuracyPct = 58L,
                roundsWon = 1L,
                roundsLost = 0L,
                durationSec = 190L,
                placement = 1L,
                rpDelta = 65L,
                createdAt = Timestamp(1_767_000_000L, 0)
            )
        )

        repo1.saveGuestProfile(savedProfile)
        repo1.saveGuestHistory(savedHistory)

        // Simulate reopening the app with a fresh PreferencesRepository instance
        val repo2 = PreferencesRepository(context)
        val loadedProfile = repo2.loadGuestProfile()
        val loadedHistory = repo2.loadGuestHistory()

        assertNotNull(loadedProfile)
        loadedProfile!!
        assertEquals("KairoInvitado", loadedProfile.displayName)
        assertEquals(2450L, loadedProfile.coins)
        assertEquals(195L, loadedProfile.diamonds)
        assertEquals("shade_demon", loadedProfile.selectedSkinId)
        assertTrue("shade_demon" in loadedProfile.ownedSkins)
        assertTrue("aegis_rifle" in loadedProfile.ownedWeapons)
        assertTrue("glider_nova" in loadedProfile.ownedGliders)
        assertEquals(3200L, loadedProfile.battlePassXp)
        assertTrue(loadedProfile.battlePassPremium)
        assertEquals(listOf(1L, 2L), loadedProfile.claimedFreeTiers)
        assertEquals(listOf(1L), loadedProfile.claimedPremiumTiers)
        assertEquals(14L, loadedProfile.kills)
        assertEquals(3L, loadedProfile.wins)
        assertEquals(5L, loadedProfile.matchesPlayed)
        assertEquals(185L, loadedProfile.rankPoints)
        assertEquals(listOf("rp_aegis_rifle"), loadedProfile.royaleWonIds)
        assertEquals(mapOf("banner_dragon" to listOf("rp_pack_react")), loadedProfile.royaleExcludedByBanner)

        assertEquals(1, loadedHistory.size)
        assertEquals("m_guest_1", loadedHistory.first().id)
        assertEquals("NEON_CITY", loadedHistory.first().mapId)
        assertEquals(65L, loadedHistory.first().rpDelta)
        assertTrue(loadedHistory.first().victory)
    }

    @Test
    fun rankingScreenShowsGoogleSignInNoticeForGuestInsteadOfInfiniteLoading() {
        composeTestRule.setContent {
            CyberClubTheme {
                RankingScreen(
                    profile = PreferencesRepository.defaultGuestProfile(),
                    leaderboard = emptyList(),
                    isGuest = true,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ranking_guest_notice").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inicia sesión con Google para ver el ranking").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cargando clasificación global...").assertDoesNotExist()
    }
}
