package com.example

import com.example.game.EnvGlbModel
import com.example.game.EnvModelCategory
import com.example.game.GlbHeroModel
import com.example.game.PolyHavenApiParser
import com.example.game.RealisticEnvironmentLayout
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvironmentAssetsTest {

    @Test
    fun environmentModelsAreStrictlySeparateFromCharacterGlbs() {
        val characterFiles = GlbHeroModel.entries.map { it.fileName }.toSet()
        for (env in EnvGlbModel.entries) {
            assertFalse(
                "Environment model ${env.fileName} must never collide with a character GLB",
                env.fileName in characterFiles
            )
            assertTrue("Environment model must have a license", env.license.isNotBlank())
            assertTrue("Environment model must have attribution", env.attribution.isNotBlank())
        }
    }

    @Test
    fun polyHavenGltf1kManifestParserExtractsMainAndIncludes() {
        val sampleJson = """
            {
              "gltf": {
                "1k": {
                  "gltf": {
                    "url": "https://dl.polyhaven.org/file/ph-assets/Models/gltf/1k/pine_tree_01/pine_tree_01_1k.gltf",
                    "size": 12345,
                    "include": {
                      "pine_tree_01.bin": {
                        "url": "https://dl.polyhaven.org/file/ph-assets/Models/gltf/1k/pine_tree_01/pine_tree_01.bin",
                        "size": 54321
                      },
                      "../escape.bin": {
                        "url": "https://dl.polyhaven.org/file/ph-assets/bad.bin",
                        "size": 100
                      },
                      "textures/bark_diff_1k.jpg": {
                        "url": "https://dl.polyhaven.org/file/ph-assets/Models/gltf/1k/pine_tree_01/textures/bark_diff_1k.jpg",
                        "size": 9999
                      }
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val bundle = PolyHavenApiParser.parseGltf1kBundle(sampleJson)
        assertNotNull(bundle)
        assertEquals("pine_tree_01_1k.gltf", bundle!!.mainFile.relativePath)
        assertEquals(2, bundle.includes.size)
        assertTrue(bundle.includes.none { it.relativePath.contains("..") })
        assertTrue(bundle.includes.any { it.relativePath == "textures/bark_diff_1k.jpg" })
    }

    @Test
    fun polyHavenDiffuse1kUrlParserPrefers1kJpg() {
        val sampleJson = """
            {
              "Diffuse": {
                "1k": {
                  "jpg": { "url": "https://dl.polyhaven.org/file/ph-assets/Textures/jpg/1k/grass_ground/grass_ground_diff_1k.jpg" },
                  "png": { "url": "https://dl.polyhaven.org/file/ph-assets/Textures/png/1k/grass_ground/grass_ground_diff_1k.png" }
                }
              }
            }
        """.trimIndent()
        val url = PolyHavenApiParser.parseDiffuse1kUrl(sampleJson)
        assertEquals(
            "https://dl.polyhaven.org/file/ph-assets/Textures/jpg/1k/grass_ground/grass_ground_diff_1k.jpg",
            url
        )
    }

    @Test
    fun reliefTerrainMeshHasFlatCenterPositivePeakAndValidNormals() {
        val mesh = RealisticEnvironmentLayout.buildReliefTerrainMesh(halfSize = 64f, gridResolution = 24)
        assertTrue(mesh.vertexCount > 0)
        assertTrue(mesh.triangleCount > 0)
        for (idx in mesh.indices) {
            assertTrue("Index out of bounds: $idx >= ${mesh.vertexCount}", idx in 0 until mesh.vertexCount)
        }
        for (v in 0 until mesh.vertexCount) {
            val nx = mesh.normals[v * 3]
            val ny = mesh.normals[v * 3 + 1]
            val nz = mesh.normals[v * 3 + 2]
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            assertTrue("Normal must be unit length (got $len)", abs(len - 1f) < 0.02f)
        }
        // Central playable arena is flat
        assertEquals(0f, RealisticEnvironmentLayout.sampleTerrainHeight(0f, 0f, 64f), 0.001f)
        assertEquals(0f, RealisticEnvironmentLayout.sampleTerrainHeight(20f, -20f, 64f), 0.001f)
        // Northern peak ridge rises above flat ground
        assertTrue(RealisticEnvironmentLayout.sampleTerrainHeight(0f, -58f, 64f) > 4f)
    }

    @Test
    fun roadRibbonMeshAndPlacementsCoverAllCategories() {
        val roads = RealisticEnvironmentLayout.buildRoadRibbonMesh(halfSize = 64f)
        assertEquals(24, roads.vertexCount)
        assertEquals(12, roads.triangleCount)
        for (idx in roads.indices) {
            assertTrue(idx in 0 until roads.vertexCount)
        }

        val placements = RealisticEnvironmentLayout.buildPlacements(halfSize = 64f)
        val categories = placements.map { it.model.category }.toSet()
        assertTrue(EnvModelCategory.TREE in categories)
        assertTrue(EnvModelCategory.ROCK in categories)
        assertTrue(EnvModelCategory.CLIFF_MOUNTAIN in categories)
        assertTrue(EnvModelCategory.CRATE_BARREL in categories)
        assertTrue(EnvModelCategory.HOUSE in categories)
    }
}
