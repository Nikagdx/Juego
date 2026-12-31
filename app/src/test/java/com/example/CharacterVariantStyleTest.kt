package com.example

import com.example.data.model.CyberRosterCatalog
import com.example.game.CharacterVariantStyles
import com.example.game.GlbHeroModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterVariantStyleTest {

    @Test
    fun allTwentyRosterSlotsHaveVisualStyles() {
        assertEquals(20, CyberRosterCatalog.allTwenty.size)
        CyberRosterCatalog.allTwenty.forEach { slot ->
            val style = CharacterVariantStyles.forSlot(slot.slotId)
            assertNotNull("Missing visual style for slot ${slot.slotId}", style)
            assertTrue(slot.playableWithBaseGlb)
            assertEquals(slot.glbAvailable, style!!.isOriginalBase)
            assertEquals(slot.baseGlbFileName, style.baseModel.fileName)
        }
    }

    @Test
    fun allFourRealGlbBasesAreUsedAcrossTheTwentyCharacters() {
        val counts = CyberRosterCatalog.allTwenty
            .map { CharacterVariantStyles.forSlot(it.slotId)!!.baseModel }
            .groupingBy { it }
            .eachCount()
        GlbHeroModel.entries.forEach { model ->
            val count = counts[model] ?: 0
            assertTrue("Expected at least 4 characters on ${model.fileName}, got $count", count >= 4)
        }
    }

    @Test
    fun sixteenVariantCharactersHaveDistinctPalettesAndMikuRyoIdentity() {
        val variants = CharacterVariantStyles.allBySlotId.values.filter { !it.isOriginalBase }
        assertEquals(16, variants.size)

        val signatures = variants.map {
            listOf(it.baseModel.id, it.hairTintHex, it.topsTintHex, it.neonColorHex, it.hiddenAccessories.sorted().joinToString(","))
        }.toSet()
        assertEquals("Every styled variant must have a unique visual combo", variants.size, signatures.size)

        val miku = CharacterVariantStyles.forSlot("miku")!!
        assertFalse(miku.isOriginalBase)
        assertEquals(GlbHeroModel.LYRA_ARCHMAGE, miku.baseModel)
        assertEquals(0xFF22D3EEL, miku.hairTintHex)
        assertTrue(miku.hiddenAccessories.contains("crown"))

        val ryo = CharacterVariantStyles.forSlot("ryo")!!
        assertFalse(ryo.isOriginalBase)
        assertEquals(GlbHeroModel.NOVA_VALKYRIE, ryo.baseModel)
        assertEquals(0xFF2563EBL, ryo.hairTintHex)
        assertTrue(ryo.hiddenAccessories.contains("wings"))
    }
}
