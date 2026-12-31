package com.example

import com.example.game.GlbAssetRegistry
import com.example.game.GlbHeroModel
import com.example.game.GlbPipeline
import com.example.game.GlbPipelineSpec
import com.example.game.GlbSourceKind
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlbPipelineTest {

    private fun buildSyntheticGlb(
        jsonBody: String,
        version: Int = 2,
        magic: Int = GlbPipelineSpec.GLB_MAGIC_UINT32,
        chunkType: Int = GlbPipelineSpec.GLB_CHUNK_JSON,
        padToBytes: Int = 1024
    ): ByteArray {
        val rawJson = jsonBody.toByteArray(Charsets.UTF_8)
        val paddedJsonLen = (rawJson.size + 3) and 3.inv()
        val jsonPadded = rawJson.copyOf(paddedJsonLen)
        for (i in rawJson.size until paddedJsonLen) {
            jsonPadded[i] = 0x20 // JSON chunk pad byte per glTF 2.0 spec (space)
        }
        val minTotal = 20 + paddedJsonLen
        val total = maxOf(minTotal, padToBytes)
        val out = ByteArray(total)
        val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        bb.putInt(magic)
        bb.putInt(version)
        bb.putInt(total)
        bb.putInt(paddedJsonLen)
        bb.putInt(chunkType)
        bb.put(jsonPadded)
        return out
    }

    @Test
    fun validGlbWithAll11ClipsPassesValidation() {
        val animsJson = GlbPipelineSpec.REQUIRED_ANIMATION_CLIPS
            .joinToString(",") { "{\"name\":\"$it\"}" }
        val jointsJson = (0 until 129).joinToString(",") { "$it" }
        val json = """
            {
              "asset": {"version": "2.0", "generator": "blender_vrm_test"},
              "scenes": [{}],
              "nodes": [{}, {}],
              "meshes": [{"primitives": [{"attributes": {"POSITION": 0}}]}],
              "accessors": [{"min": [-0.69, 0.0, -0.14], "max": [0.69, 1.834, 0.23]}],
              "skins": [{"joints": [$jointsJson]}],
              "materials": [{}, {}],
              "textures": [{}],
              "images": [{}],
              "extensionsUsed": ["KHR_materials_unlit", "VRM"],
              "animations": [$animsJson]
            }
        """.trimIndent()

        val bytes = buildSyntheticGlb(json)
        val report = GlbPipeline.validateBytes(bytes, "Kael_Ronin.glb", GlbSourceKind.RAW_BYTES)

        assertTrue("Expected valid GLB: ${report.issues}", report.isValid)
        assertEquals(2, report.gltfVersion)
        assertEquals(1, report.meshesCount)
        assertEquals(1, report.skinsCount)
        assertEquals(129, report.jointsCount)
        assertEquals(2, report.materialsCount)
        assertEquals(1, report.texturesCount)
        assertEquals(11, report.animationsCount)
        assertTrue(report.hasAllRequiredClips)
        assertTrue(report.missingRequiredClips.isEmpty())
        assertEquals(1.834f, report.heightMeters, 0.002f)
        assertEquals(0.0f, report.feetOffsetY, 0.002f)
        assertTrue(report.warnings.isEmpty())
    }

    @Test
    fun missingAnimationClipsAreReportedHonestly() {
        val json = """
            {
              "asset": {"version": "2.0"},
              "meshes": [{"primitives": [{"attributes": {"POSITION": 0}}]}],
              "accessors": [{"min": [-0.5, 0.0, -0.2], "max": [0.5, 1.80, 0.2]}],
              "skins": [{"joints": [0, 1]}],
              "animations": [{"name": "idle"}, {"name": "walk"}]
            }
        """.trimIndent()
        val report = GlbPipeline.validateBytes(buildSyntheticGlb(json), "Test.glb")

        assertTrue(report.isValid)
        assertFalse(report.hasAllRequiredClips)
        assertEquals(9, report.missingRequiredClips.size)
        assertTrue(report.missingRequiredClips.contains("run"))
        assertTrue(report.missingRequiredClips.contains("shoot"))
        assertTrue(report.warnings.any { it.contains("Faltan clips requeridos") })
    }

    @Test
    fun renamedPngOrFakeHeaderIsRejected() {
        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01
        )
        val report = GlbPipeline.validateBytes(pngHeader, "fake_miku.glb")

        assertFalse(report.isValid)
        assertTrue(report.issues.any { it.contains("Firma mágica inválida") })
        assertFalse(GlbPipeline.isQuickGlbHeaderValid(pngHeader))
    }

    @Test
    fun unsupportedGltfVersion1IsRejected() {
        val bytes = buildSyntheticGlb("""{"asset":{"version":"1.0"},"meshes":[{}]}""", version = 1)
        val report = GlbPipeline.validateBytes(bytes, "old_v1.glb")

        assertFalse(report.isValid)
        assertTrue(report.issues.any { it.contains("Versión GLB no soportada") })
    }

    @Test
    fun emptyOrNoMeshGlbIsRejected() {
        val emptyReport = GlbPipeline.validateBytes(ByteArray(0), "empty.glb")
        assertFalse(emptyReport.isValid)

        val noMeshBytes = buildSyntheticGlb("""{"asset":{"version":"2.0"},"meshes":[]}""")
        val noMeshReport = GlbPipeline.validateBytes(noMeshBytes, "nomesh.glb")
        assertFalse(noMeshReport.isValid)
        assertTrue(noMeshReport.issues.any { it.contains("no contiene mallas") })
    }

    @Test
    fun registryContainsFourVerifiedCc0AndThreePersonajesModels() {
        assertEquals(7, GlbHeroModel.entries.size)
        assertEquals(4, GlbAssetRegistry.verifiedSpecs.size)
        GlbAssetRegistry.verifiedSpecs.forEach { spec ->
            assertTrue(spec.expectedJoints >= 100)
            assertTrue(spec.expectedHeightMeters in 1.5f..2.2f)
            assertTrue(spec.license.contains("CC0 1.0"))
        }
        assertEquals(null, GlbAssetRegistry.specFor(GlbHeroModel.KIRA))
        assertEquals(null, GlbAssetRegistry.specFor(GlbHeroModel.NOVA))
        assertEquals(null, GlbAssetRegistry.specFor(GlbHeroModel.KIRA_DEMONIO))
    }
}
