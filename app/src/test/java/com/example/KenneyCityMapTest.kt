package com.example

import com.example.game.KenneyCityMapLayout
import com.example.game.KenneyCityPieces
import com.example.game.KenneyKit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KenneyCityMapTest {

    @Test
    fun streetHasCrossroadsHousesAndBackgroundBuildingsWithInstancing() {
        val placements = KenneyCityMapLayout.placements
        val counts = KenneyCityMapLayout.instanceCounts(includeDetail = true)

        // Crossroads & straight road tiles reused heavily
        assertTrue((counts[KenneyCityPieces.ROAD_CROSSROAD] ?: 0) >= 3)
        assertTrue((counts[KenneyCityPieces.ROAD_STRAIGHT] ?: 0) >= 16)
        assertTrue((counts[KenneyCityPieces.ROAD_CROSSING] ?: 0) >= 2)

        // Houses along both sides of central avenue (x < 0 and x > 0)
        val houses = placements.filter { it.piece.kit == KenneyKit.SUBURBAN && it.piece.fileName.startsWith("building-type-") }
        assertTrue(houses.size >= 8)
        assertTrue(houses.any { it.x < -8f })
        assertTrue(houses.any { it.x > 8f })

        // Commercial buildings & skyscrapers in the background
        val commercial = placements.filter { it.piece.kit == KenneyKit.COMMERCIAL }
        assertTrue(commercial.size >= 10)
        assertTrue(commercial.any { it.z <= -35f })

        // Every collidable piece produces a valid AABB collider
        val colliders = KenneyCityMapLayout.colliders
        assertTrue(colliders.size >= 24)
        for (c in colliders) {
            assertTrue(c.hx > 0f && c.hy > 0f && c.hz > 0f)
        }
    }

    @Test
    fun centralAvenueStaysClearForSpawnsAndShooting() {
        val colliders = KenneyCityMapLayout.colliders
        // Check clear N-S shooting corridor along x = 0 from z = -22 to +22
        val sampleZs = listOf(-20f, -16f, -12f, -9f, -3.5f, 0f, 6f, 12f, 18f)
        for (z in sampleZs) {
            val blocked = colliders.any { it.intersectsCylinder(0f, 0f, 1.8f, z, 0.5f) }
            assertTrue("Central avenue at (0, $z) must stay unobstructed", !blocked)
        }
    }

    @Test
    fun bundledKenneyAssetsAndTexturesExistOnDisk() {
        val base = java.io.File("src/main/assets/models")
        val charDir = java.io.File(base, "characters")
        assertTrue("characters dir must exist", charDir.isDirectory)
        assertEquals(13, charDir.listFiles { f -> f.extension == "glb" }?.size)

        for (kit in KenneyKit.entries) {
            val tex = java.io.File(base, "maps/${kit.folder}/Textures/colormap.png")
            assertTrue("Missing texture for ${kit.folder}: ${tex.path}", tex.exists() && tex.length() > 100L)
        }
        for (piece in KenneyCityMapLayout.instanceCounts(includeDetail = true).keys) {
            val f = java.io.File("src/main/assets", piece.assetPath)
            assertTrue("Missing Kenney piece: ${f.path}", f.exists() && f.length() > 256L)
        }
    }
}
