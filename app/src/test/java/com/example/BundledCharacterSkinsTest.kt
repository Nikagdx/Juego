package com.example

import com.example.data.model.GameCatalog
import com.example.game.GlbHeroModel
import com.example.game.GlbPipeline
import com.example.ui.screens.CYBER_AGENT_ROSTER
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledCharacterSkinsTest {

    @Test
    fun bundledAndRegisteredGlbSkinsMatchExpectedInventory() {
        val dir = File("src/main/assets/models/characters")
        assertTrue("Expected assets/models/characters directory", dir.isDirectory)

        val actualFiles = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".glb", ignoreCase = true) }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()

        val expectedBundledFour = listOf(
            "Kael_Ronin.glb",
            "Lyra_Archmage.glb",
            "Nova_Valkyrie.glb",
            "Shade_Demon.glb"
        )
        assertEquals("Only the 4 bundled original GLB files should exist on disk", expectedBundledFour, actualFiles)
        assertEquals(7, GameCatalog.skins.size)
        assertEquals(7, CYBER_AGENT_ROSTER.size)
        assertEquals(
            "https://raw.githubusercontent.com/Nikagdx/Personajes/main/kira.glb",
            GlbHeroModel.KIRA.url
        )
        assertEquals(
            "https://raw.githubusercontent.com/Nikagdx/Personajes/main/nova.glb",
            GlbHeroModel.NOVA.url
        )
        assertEquals(
            "https://raw.githubusercontent.com/Nikagdx/Personajes/main/kira-demonio.glb",
            GlbHeroModel.KIRA_DEMONIO.url
        )

        expectedBundledFour.forEach { fileName ->
            val file = File(dir, fileName)
            assertTrue("Missing file $fileName", file.exists())
            val report = GlbPipeline.validateFile(file)
            assertTrue(
                "Invalid GLB $fileName: ${report.issues.joinToString()}",
                report.isValid
            )
            assertEquals("Animation count mismatch for $fileName", 11, report.animationsCount)
            assertEquals(
                "Front yaw mismatch for $fileName",
                180f,
                GlbPipeline.detectFrontYawDeg(file),
                0.01f
            )
        }
    }

    @Test
    fun lobbyFontsRajdhaniAndInterAreBundled() {
        val rajdhani = File("src/main/res/font/rajdhani.ttf")
        val inter = File("src/main/res/font/inter.ttf")
        assertTrue("rajdhani.ttf must exist in res/font", rajdhani.exists() && rajdhani.length() > 10_000L)
        assertTrue("inter.ttf must exist in res/font", inter.exists() && inter.length() > 10_000L)
    }
}
