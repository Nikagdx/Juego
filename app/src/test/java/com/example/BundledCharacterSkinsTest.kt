package com.example

import com.example.game.BundledCharacterSkinCatalog
import com.example.game.GlbPipeline
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledCharacterSkinsTest {

    @Test
    fun allThirteenBundledGlbFilesExistAndAreValid() {
        val dir = File("src/main/assets/models/characters")
        assertTrue("Expected assets/models/characters directory", dir.isDirectory)

        val actualFiles = dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".glb", ignoreCase = true) }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()

        val catalogFiles = BundledCharacterSkinCatalog.knownSkins.map { it.fileName }.sorted()
        assertEquals("Catalog must match all 13 bundled GLB files", actualFiles, catalogFiles)
        assertEquals(13, catalogFiles.size)

        BundledCharacterSkinCatalog.knownSkins.forEach { skin ->
            val file = File(dir, skin.fileName)
            assertTrue("Missing file ${skin.fileName}", file.exists())
            val report = GlbPipeline.validateFile(file)
            assertTrue(
                "Invalid GLB ${skin.fileName}: ${report.issues.joinToString()}",
                report.isValid
            )
            assertTrue("Expected animations inside ${skin.fileName}", report.animationsCount > 0)
            assertEquals(
                "Animation count mismatch for ${skin.fileName}",
                skin.animCount,
                report.animationsCount
            )
            assertEquals(
                "Front yaw mismatch for ${skin.fileName}",
                skin.frontYawDeg,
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

    @Test
    fun formatDisplayNameCleansFutureFileNames() {
        assertEquals(
            "Cyber Ninja Girl",
            BundledCharacterSkinCatalog.formatDisplayName("anime-cyber-ninja-girl-animado.glb")
        )
        assertEquals(
            "Miku Idol",
            BundledCharacterSkinCatalog.formatDisplayName("Miku_Idol.glb")
        )
    }
}
