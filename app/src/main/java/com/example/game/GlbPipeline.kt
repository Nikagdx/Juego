package com.example.game

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

enum class GlbSourceKind(val label: String) {
    BUNDLED_ASSET("Asset empaquetado (assets/characters)"),
    CACHED_FILE("Caché local validada"),
    REMOTE_URL("Remoto HTTPS"),
    RAW_BYTES("Bytes en memoria")
}

/**
 * Canonical CYBERCLUB glTF 2.0 / GLB specification verified against the 4 real CC0 1.0 models
 * and the Filament/SceneView runtime in this project.
 */
object GlbPipelineSpec {
    const val BUNDLED_ASSETS_DIR = "characters"
    const val GLB_MAGIC_UINT32 = 0x46546C67 // ASCII "glTF" in little-endian
    const val GLB_CHUNK_JSON = 0x4E4F534A   // ASCII "JSON" in little-endian
    const val GLB_CHUNK_BIN = 0x004E4942    // ASCII "BIN\0" in little-endian
    const val GLB_VERSION_SUPPORTED = 2
    const val MIN_VALID_GLB_BYTES = 1024L
    const val MAX_RECOMMENDED_BYTES = 12_000_000L
    const val TARGET_HEIGHT_METERS = 1.85f
    const val HEIGHT_WARN_MIN_METERS = 1.45f
    const val HEIGHT_WARN_MAX_METERS = 2.25f
    const val FEET_GROUND_TOLERANCE_METERS = 0.08f
    const val LICENSE_CC0 = "CC0 1.0 Public Domain (LBG Studios / Base_Shibu_CC0.vrm)"

    /** Exact 11 animation clip names consumed by [Cyber3DCombatSceneView] and [Cyber3DLobbyView]. */
    val REQUIRED_ANIMATION_CLIPS: List<String> = listOf(
        "idle",
        "walk",
        "run",
        "jump",
        "shoot",
        "run_shoot",
        "reload",
        "heal",
        "crouch",
        "slide",
        "death"
    )

    val LOBBY_IDLE_CLIPS: List<String> = listOf("idle_afk", "idle", "afk_bajo")
    val EXTRA_IDLE_VARIATION_CLIPS: List<String> = listOf("afk_bajo")

    val SUPPORTED_EXTENSIONS: Set<String> = setOf(
        "KHR_materials_unlit",
        "KHR_materials_emissive_strength",
        "KHR_texture_transform",
        "KHR_materials_pbrSpecularGlossiness",
        "KHR_mesh_quantization",
        "VRM"
    )
}

data class GlbAssetSpec(
    val model: GlbHeroModel,
    val expectedHeightMeters: Float,
    val expectedJoints: Int,
    val license: String,
    val sourceRepo: String
)

data class GlbValidationReport(
    val label: String,
    val sourceKind: GlbSourceKind,
    val fileSizeBytes: Long,
    val isValid: Boolean,
    val gltfVersion: Int = 0,
    val assetVersion: String = "",
    val generator: String = "",
    val scenesCount: Int = 0,
    val nodesCount: Int = 0,
    val meshesCount: Int = 0,
    val skinsCount: Int = 0,
    val jointsCount: Int = 0,
    val materialsCount: Int = 0,
    val texturesCount: Int = 0,
    val imagesCount: Int = 0,
    val animationsCount: Int = 0,
    val animationClips: List<String> = emptyList(),
    val missingRequiredClips: List<String> = emptyList(),
    val extensionsUsed: List<String> = emptyList(),
    val boundsMin: FloatArray? = null,
    val boundsMax: FloatArray? = null,
    val heightMeters: Float = 0f,
    val feetOffsetY: Float = 0f,
    val recommendedScaleToTarget: Float = 1f,
    val issues: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    val fileSizeMb: Float get() = fileSizeBytes / (1024f * 1024f)
    val hasAllRequiredClips: Boolean get() = missingRequiredClips.isEmpty()
    val hasRig: Boolean get() = skinsCount > 0 && jointsCount > 0
}

object GlbAssetRegistry {

    val verifiedSpecs: List<GlbAssetSpec> = listOf(
        GlbAssetSpec(
            model = GlbHeroModel.KAEL_RONIN,
            expectedHeightMeters = 1.834f,
            expectedJoints = 129,
            license = GlbPipelineSpec.LICENSE_CC0,
            sourceRepo = "Nikagdx/Personajes (main)"
        ),
        GlbAssetSpec(
            model = GlbHeroModel.NOVA_VALKYRIE,
            expectedHeightMeters = 1.911f,
            expectedJoints = 155,
            license = GlbPipelineSpec.LICENSE_CC0,
            sourceRepo = "Nikagdx/Personajes (main)"
        ),
        GlbAssetSpec(
            model = GlbHeroModel.LYRA_ARCHMAGE,
            expectedHeightMeters = 2.051f,
            expectedJoints = 162,
            license = GlbPipelineSpec.LICENSE_CC0,
            sourceRepo = "Nikagdx/Personajes (main)"
        ),
        GlbAssetSpec(
            model = GlbHeroModel.SHADE_DEMON,
            expectedHeightMeters = 1.765f,
            expectedJoints = 149,
            license = GlbPipelineSpec.LICENSE_CC0,
            sourceRepo = "Nikagdx/Personajes (main)"
        )
    )

    fun specFor(model: GlbHeroModel): GlbAssetSpec? =
        verifiedSpecs.firstOrNull { it.model == model }

    fun bundledAssetPath(fileName: String): String =
        "models/characters/$fileName"

    fun hasBundledAsset(context: Context, fileName: String): Boolean = try {
        val primary = context.applicationContext.assets.list("models/characters")
        if (primary?.contains(fileName) == true) {
            true
        } else {
            val fallback = context.applicationContext.assets.list(GlbPipelineSpec.BUNDLED_ASSETS_DIR)
            fallback?.contains(fileName) == true
        }
    } catch (_: IOException) {
        false
    }
}

/**
 * Authentic binary GLB (glTF 2.0) parser and validator.
 * Reads the 12-byte GLB header + JSON chunk directly without inventing data.
 * Compatible with Android, Robolectric, and plain JVM tests (powered by Moshi).
 */
object GlbPipeline {

    private val mapAdapter by lazy {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        Moshi.Builder().build().adapter<Map<String, Any?>>(type)
    }

    fun isQuickGlbHeaderValid(headerBytes: ByteArray): Boolean {
        if (headerBytes.size < 12) return false
        val bb = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int
        val version = bb.int
        val length = bb.int.toLong() and 0xFFFFFFFFL
        return magic == GlbPipelineSpec.GLB_MAGIC_UINT32 &&
            version == GlbPipelineSpec.GLB_VERSION_SUPPORTED &&
            length >= GlbPipelineSpec.MIN_VALID_GLB_BYTES
    }

    fun validateFile(
        file: File,
        sourceKind: GlbSourceKind = GlbSourceKind.CACHED_FILE
    ): GlbValidationReport {
        if (!file.exists() || !file.isFile) {
            return GlbValidationReport(
                label = file.name,
                sourceKind = sourceKind,
                fileSizeBytes = 0L,
                isValid = false,
                issues = listOf("Archivo no encontrado: ${file.name}")
            )
        }
        return try {
            val fileSize = file.length()
            if (fileSize < 20L) {
                return GlbValidationReport(
                    label = file.name,
                    sourceKind = sourceKind,
                    fileSizeBytes = fileSize,
                    isValid = false,
                    issues = listOf("Archivo demasiado pequeño ($fileSize B); no es un GLB 2.0 válido.")
                )
            }
            // Stream only header + JSON chunk so large textures never waste memory
            file.inputStream().use { input ->
                val header = ByteArray(20)
                val readHeader = input.readFullyCompat(header)
                if (readHeader < 20) {
                    return GlbValidationReport(
                        label = file.name,
                        sourceKind = sourceKind,
                        fileSizeBytes = fileSize,
                        isValid = false,
                        issues = listOf("Cabecera GLB incompleta.")
                    )
                }
                val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                val magic = bb.int
                val version = bb.int
                val declaredLen = bb.int.toLong() and 0xFFFFFFFFL
                val jsonChunkLen = bb.int
                val jsonChunkType = bb.int

                if (magic != GlbPipelineSpec.GLB_MAGIC_UINT32 ||
                    version != GlbPipelineSpec.GLB_VERSION_SUPPORTED ||
                    jsonChunkType != GlbPipelineSpec.GLB_CHUNK_JSON ||
                    jsonChunkLen <= 0 ||
                    jsonChunkLen > 16 * 1024 * 1024
                ) {
                    return validateHeaderFailure(
                        label = file.name,
                        sourceKind = sourceKind,
                        fileSize = fileSize,
                        magic = magic,
                        version = version,
                        jsonChunkType = jsonChunkType,
                        jsonChunkLen = jsonChunkLen
                    )
                }
                if (20L + jsonChunkLen > fileSize) {
                    return GlbValidationReport(
                        label = file.name,
                        sourceKind = sourceKind,
                        fileSizeBytes = fileSize,
                        isValid = false,
                        gltfVersion = version,
                        issues = listOf("Chunk JSON truncado (esperaba ${20L + jsonChunkLen} B, archivo tiene $fileSize B).")
                    )
                }
                val jsonBytes = ByteArray(jsonChunkLen)
                val readJson = input.readFullyCompat(jsonBytes)
                if (readJson < jsonChunkLen) {
                    return GlbValidationReport(
                        label = file.name,
                        sourceKind = sourceKind,
                        fileSizeBytes = fileSize,
                        isValid = false,
                        gltfVersion = version,
                        issues = listOf("Lectura incompleta del chunk JSON.")
                    )
                }
                val jsonStr = String(jsonBytes, Charsets.UTF_8).trimEnd('\u0000', ' ')
                parseAndValidateJson(
                    label = file.name,
                    sourceKind = sourceKind,
                    fileSizeBytes = fileSize,
                    gltfVersion = version,
                    declaredLength = declaredLen,
                    json = jsonStr
                )
            }
        } catch (e: Exception) {
            GlbValidationReport(
                label = file.name,
                sourceKind = sourceKind,
                fileSizeBytes = runCatching { file.length() }.getOrDefault(0L),
                isValid = false,
                issues = listOf("Error al inspeccionar GLB: ${e.localizedMessage ?: e::class.simpleName}")
            )
        }
    }

    fun validateBytes(
        bytes: ByteArray,
        label: String,
        sourceKind: GlbSourceKind = GlbSourceKind.RAW_BYTES
    ): GlbValidationReport {
        val fileSize = bytes.size.toLong()
        if (bytes.size < 20) {
            return GlbValidationReport(
                label = label,
                sourceKind = sourceKind,
                fileSizeBytes = fileSize,
                isValid = false,
                issues = listOf("Datos demasiado pequeños ($fileSize B); no es un GLB 2.0 válido.")
            )
        }
        val bb = ByteBuffer.wrap(bytes, 0, 20).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int
        val version = bb.int
        val declaredLen = bb.int.toLong() and 0xFFFFFFFFL
        val jsonChunkLen = bb.int
        val jsonChunkType = bb.int

        if (magic != GlbPipelineSpec.GLB_MAGIC_UINT32 ||
            version != GlbPipelineSpec.GLB_VERSION_SUPPORTED ||
            jsonChunkType != GlbPipelineSpec.GLB_CHUNK_JSON ||
            jsonChunkLen <= 0 ||
            jsonChunkLen > 16 * 1024 * 1024
        ) {
            return validateHeaderFailure(
                label = label,
                sourceKind = sourceKind,
                fileSize = fileSize,
                magic = magic,
                version = version,
                jsonChunkType = jsonChunkType,
                jsonChunkLen = jsonChunkLen
            )
        }
        if (20L + jsonChunkLen > fileSize) {
            return GlbValidationReport(
                label = label,
                sourceKind = sourceKind,
                fileSizeBytes = fileSize,
                isValid = false,
                gltfVersion = version,
                issues = listOf("Chunk JSON truncado (esperaba ${20L + jsonChunkLen} B, tiene $fileSize B).")
            )
        }
        val jsonStr = String(bytes, 20, jsonChunkLen, Charsets.UTF_8).trimEnd('\u0000', ' ')
        return parseAndValidateJson(
            label = label,
            sourceKind = sourceKind,
            fileSizeBytes = fileSize,
            gltfVersion = version,
            declaredLength = declaredLen,
            json = jsonStr
        )
    }

    private fun validateHeaderFailure(
        label: String,
        sourceKind: GlbSourceKind,
        fileSize: Long,
        magic: Int,
        version: Int,
        jsonChunkType: Int,
        jsonChunkLen: Int
    ): GlbValidationReport {
        val issues = mutableListOf<String>()
        if (magic != GlbPipelineSpec.GLB_MAGIC_UINT32) {
            issues += "Firma mágica inválida (se esperaba 'glTF'). Archivo no auténtico o imagen renombrada."
        }
        if (version != GlbPipelineSpec.GLB_VERSION_SUPPORTED) {
            issues += "Versión GLB no soportada ($version; se requiere glTF 2.0)."
        }
        if (jsonChunkType != GlbPipelineSpec.GLB_CHUNK_JSON) {
            issues += "El primer chunk no es JSON glTF válido."
        }
        if (jsonChunkLen <= 0 || jsonChunkLen > 16 * 1024 * 1024) {
            issues += "Longitud del chunk JSON fuera de rango ($jsonChunkLen B)."
        }
        return GlbValidationReport(
            label = label,
            sourceKind = sourceKind,
            fileSizeBytes = fileSize,
            isValid = false,
            gltfVersion = version,
            issues = issues
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseAndValidateJson(
        label: String,
        sourceKind: GlbSourceKind,
        fileSizeBytes: Long,
        gltfVersion: Int,
        declaredLength: Long,
        json: String
    ): GlbValidationReport {
        val issues = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (declaredLength > fileSizeBytes) {
            issues += "Tamaño declarado en cabecera ($declaredLength B) supera el archivo real ($fileSizeBytes B)."
        } else if (declaredLength != fileSizeBytes) {
            warnings += "Diferencia entre cabecera ($declaredLength B) y archivo ($fileSizeBytes B)."
        }

        if (fileSizeBytes < GlbPipelineSpec.MIN_VALID_GLB_BYTES) {
            warnings += "Archivo muy pequeño ($fileSizeBytes B) para un personaje 3D completo."
        }
        if (fileSizeBytes > GlbPipelineSpec.MAX_RECOMMENDED_BYTES) {
            warnings += "Tamaño alto (${"%.1f".format(fileSizeBytes / (1024f * 1024f))} MB > 12 MB recomendados para Android)."
        }

        val root = try {
            mapAdapter.fromJson(json)
        } catch (e: Exception) {
            return GlbValidationReport(
                label = label,
                sourceKind = sourceKind,
                fileSizeBytes = fileSizeBytes,
                isValid = false,
                gltfVersion = gltfVersion,
                issues = listOf("JSON glTF corrupto: ${e.localizedMessage ?: e::class.simpleName}")
            )
        } ?: return GlbValidationReport(
            label = label,
            sourceKind = sourceKind,
            fileSizeBytes = fileSizeBytes,
            isValid = false,
            gltfVersion = gltfVersion,
            issues = listOf("Chunk JSON vacío.")
        )

        val asset = root["asset"] as? Map<String, Any?>
        val assetVersion = asset?.get("version")?.toString().orEmpty()
        val generator = asset?.get("generator")?.toString().orEmpty()
        if (assetVersion.isNotBlank() && !assetVersion.startsWith("2")) {
            issues += "asset.version '$assetVersion' no es glTF 2.x."
        }

        val scenes = root["scenes"] as? List<*> ?: emptyList<Any>()
        val nodes = root["nodes"] as? List<*> ?: emptyList<Any>()
        val meshes = root["meshes"] as? List<*> ?: emptyList<Any>()
        val skins = root["skins"] as? List<*> ?: emptyList<Any>()
        val materials = root["materials"] as? List<*> ?: emptyList<Any>()
        val textures = root["textures"] as? List<*> ?: emptyList<Any>()
        val images = root["images"] as? List<*> ?: emptyList<Any>()
        val animations = root["animations"] as? List<*> ?: emptyList<Any>()
        val accessors = root["accessors"] as? List<*> ?: emptyList<Any>()
        val extensionsUsed = (root["extensionsUsed"] as? List<*>)
            ?.mapNotNull { it?.toString() }
            .orEmpty()

        if (meshes.isEmpty()) {
            issues += "El modelo no contiene mallas 3D (meshes == 0)."
        }

        val maxJoints = skins.maxOfOrNull { skinRaw ->
            val joints = (skinRaw as? Map<*, *>)?.get("joints") as? List<*>
            joints?.size ?: 0
        } ?: 0

        if (skins.isEmpty()) {
            warnings += "Sin esqueleto/skinning (skins == 0); no reproducirá animaciones esqueléticas."
        }

        val clipNames = animations.mapIndexed { idx, animRaw ->
            val name = (animRaw as? Map<*, *>)?.get("name")?.toString()?.takeIf { it.isNotBlank() }
            name ?: "anim_$idx"
        }
        val lowerClips = clipNames.map { it.lowercase() }.toSet()
        val missingClips = GlbPipelineSpec.REQUIRED_ANIMATION_CLIPS.filter { req ->
            lowerClips.none { it == req || it.contains(req) }
        }
        if (animations.isEmpty()) {
            warnings += "El GLB no incluye animaciones integradas."
        } else if (missingClips.isNotEmpty()) {
            warnings += "Faltan clips requeridos: ${missingClips.joinToString(", ")}"
        }

        val unsupportedExts = extensionsUsed.filter { it !in GlbPipelineSpec.SUPPORTED_EXTENSIONS }
        if (unsupportedExts.isNotEmpty()) {
            warnings += "Extensiones no verificadas: ${unsupportedExts.joinToString(", ")}"
        }

        // Compute real bounding box from mesh POSITION accessors
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        var hasBounds = false

        meshes.forEach { meshRaw ->
            val prims = (meshRaw as? Map<*, *>)?.get("primitives") as? List<*> ?: return@forEach
            prims.forEach { primRaw ->
                val attrs = (primRaw as? Map<*, *>)?.get("attributes") as? Map<*, *> ?: return@forEach
                val posIdx = (attrs["POSITION"] as? Number)?.toInt() ?: return@forEach
                val acc = accessors.getOrNull(posIdx) as? Map<*, *> ?: return@forEach
                val accMin = acc["min"] as? List<*> ?: return@forEach
                val accMax = acc["max"] as? List<*> ?: return@forEach
                if (accMin.size >= 3 && accMax.size >= 3) {
                    val x0 = (accMin[0] as? Number)?.toFloat() ?: return@forEach
                    val y0 = (accMin[1] as? Number)?.toFloat() ?: return@forEach
                    val z0 = (accMin[2] as? Number)?.toFloat() ?: return@forEach
                    val x1 = (accMax[0] as? Number)?.toFloat() ?: return@forEach
                    val y1 = (accMax[1] as? Number)?.toFloat() ?: return@forEach
                    val z1 = (accMax[2] as? Number)?.toFloat() ?: return@forEach
                    if (x0 < minX) minX = x0
                    if (y0 < minY) minY = y0
                    if (z0 < minZ) minZ = z0
                    if (x1 > maxX) maxX = x1
                    if (y1 > maxY) maxY = y1
                    if (z1 > maxZ) maxZ = z1
                    hasBounds = true
                }
            }
        }

        val height = if (hasBounds) (maxY - minY).coerceAtLeast(0f) else 0f
        val feetOffsetY = if (hasBounds) minY else 0f
        val recScale = if (height > 0.05f) (GlbPipelineSpec.TARGET_HEIGHT_METERS / height) else 1f

        if (hasBounds) {
            if (height < GlbPipelineSpec.HEIGHT_WARN_MIN_METERS || height > GlbPipelineSpec.HEIGHT_WARN_MAX_METERS) {
                warnings += "Altura ${"%.2f".format(height)} m fuera del rango recomendado (1.45–2.25 m); se escalará a 1.85 m."
            }
            if (abs(feetOffsetY) > GlbPipelineSpec.FEET_GROUND_TOLERANCE_METERS) {
                warnings += "Origen vertical en y=${"%.2f".format(feetOffsetY)} m (ideal: pies en y=0.0 m)."
            }
        } else {
            warnings += "No se encontraron límites POSITION en los accessors."
        }

        return GlbValidationReport(
            label = label,
            sourceKind = sourceKind,
            fileSizeBytes = fileSizeBytes,
            isValid = issues.isEmpty(),
            gltfVersion = gltfVersion,
            assetVersion = assetVersion,
            generator = generator,
            scenesCount = scenes.size,
            nodesCount = nodes.size,
            meshesCount = meshes.size,
            skinsCount = skins.size,
            jointsCount = maxJoints,
            materialsCount = materials.size,
            texturesCount = textures.size,
            imagesCount = images.size,
            animationsCount = animations.size,
            animationClips = clipNames,
            missingRequiredClips = missingClips,
            extensionsUsed = extensionsUsed,
            boundsMin = if (hasBounds) floatArrayOf(minX, minY, minZ) else null,
            boundsMax = if (hasBounds) floatArrayOf(maxX, maxY, maxZ) else null,
            heightMeters = height,
            feetOffsetY = feetOffsetY,
            recommendedScaleToTarget = recScale,
            issues = issues,
            warnings = warnings
        )
    }

    /**
     * Determines the Y-axis rotation (degrees) needed so a humanoid GLB faces `+Z`
     * (towards the lobby camera). In a right-handed Y-up frame facing `+Z`, the
     * character's left foot sits at `+X` and right foot at `-X` (`0°`). If left sits
     * at `-X` (typical VRM export facing `-Z`), returns `180°`.
     */
    @Suppress("UNCHECKED_CAST")
    fun detectFrontYawDeg(file: File, fallbackDeg: Float = 180f): Float {
        if (!file.exists() || !file.isFile || file.length() < 20L) return fallbackDeg
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(20)
                if (input.readFullyCompat(header) < 20) return fallbackDeg
                val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                val magic = bb.int
                val version = bb.int
                bb.int // declaredLen
                val jsonChunkLen = bb.int
                val jsonChunkType = bb.int
                if (magic != GlbPipelineSpec.GLB_MAGIC_UINT32 ||
                    version != GlbPipelineSpec.GLB_VERSION_SUPPORTED ||
                    jsonChunkType != GlbPipelineSpec.GLB_CHUNK_JSON ||
                    jsonChunkLen <= 0 ||
                    jsonChunkLen > 16 * 1024 * 1024
                ) return fallbackDeg
                val jsonBytes = ByteArray(jsonChunkLen)
                if (input.readFullyCompat(jsonBytes) < jsonChunkLen) return fallbackDeg
                val jsonStr = String(jsonBytes, Charsets.UTF_8).trimEnd('\u0000', ' ')
                val root = mapAdapter.fromJson(jsonStr) ?: return fallbackDeg
                val nodes = root["nodes"] as? List<Map<String, Any?>> ?: return fallbackDeg
                val parentOf = HashMap<Int, Int>(nodes.size)
                nodes.forEachIndexed { idx, node ->
                    val children = node["children"] as? List<*> ?: return@forEachIndexed
                    children.forEach { childAny ->
                        val childIdx = (childAny as? Number)?.toInt() ?: return@forEach
                        parentOf[childIdx] = idx
                    }
                }
                fun worldX(nodeIdx: Int): Float {
                    var x = 0f
                    var cur: Int? = nodeIdx
                    var guard = 0
                    while (cur != null && guard < 128) {
                        val tr = nodes.getOrNull(cur)?.get("translation") as? List<*>
                        if (tr != null && tr.isNotEmpty()) {
                            x += (tr[0] as? Number)?.toFloat() ?: 0f
                        }
                        cur = parentOf[cur]
                        guard++
                    }
                    return x
                }
                var leftFootIdx: Int? = null
                var rightFootIdx: Int? = null
                nodes.forEachIndexed { idx, node ->
                    val name = node["name"]?.toString()?.lowercase().orEmpty()
                    if (leftFootIdx == null && (name == "footl" || name == "j_bip_l_foot" || name.contains("leftfoot"))) {
                        leftFootIdx = idx
                    }
                    if (rightFootIdx == null && (name == "footr" || name == "j_bip_r_foot" || name.contains("rightfoot"))) {
                        rightFootIdx = idx
                    }
                }
                if (leftFootIdx != null && rightFootIdx != null) {
                    val lx = worldX(leftFootIdx!!)
                    val rx = worldX(rightFootIdx!!)
                    if (lx > rx) 0f else 180f
                } else {
                    fallbackDeg
                }
            }
        } catch (_: Exception) {
            fallbackDeg
        }
    }

    private fun java.io.InputStream.readFullyCompat(target: ByteArray): Int {
        var offset = 0
        while (offset < target.size) {
            val count = read(target, offset, target.size - offset)
            if (count == -1) break
            offset += count
        }
        return offset
    }
}
