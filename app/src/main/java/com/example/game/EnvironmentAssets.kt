package com.example.game

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import com.squareup.moshi.JsonReader
import okio.Buffer

/**
 * Environment-only 3D models (.glb / .gltf) with free licenses (CC0 1.0 / CC-BY).
 * Strictly separate from character models in GlbCharacterModels.kt.
 */
enum class EnvModelCategory {
    TREE,
    ROCK,
    CLIFF_MOUNTAIN,
    CRATE_BARREL,
    HOUSE
}

enum class EnvGlbModel(
    val id: String,
    val fileName: String,
    val category: EnvModelCategory,
    val polyHavenId: String?,
    val license: String,
    val attribution: String,
    val sourceUrl: String,
    val targetHeightMeters: Float
) {
    // --- Auto-downloadable CC0 1.0 Poly Haven 1K models ---
    PINE_TREE(
        id = "pine_tree_01",
        fileName = "pine_tree_01.glb",
        category = EnvModelCategory.TREE,
        polyHavenId = "pine_tree_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/pine_tree_01",
        targetHeightMeters = 9.5f
    ),
    FIR_TREE(
        id = "fir_tree_01",
        fileName = "fir_tree_01.glb",
        category = EnvModelCategory.TREE,
        polyHavenId = "fir_tree_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/fir_tree_01",
        targetHeightMeters = 10.2f
    ),
    TREE_SMALL(
        id = "tree_small_02",
        fileName = "tree_small_02.glb",
        category = EnvModelCategory.TREE,
        polyHavenId = "tree_small_02",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/tree_small_02",
        targetHeightMeters = 6.2f
    ),
    ISLAND_TREE(
        id = "island_tree_01",
        fileName = "island_tree_01.glb",
        category = EnvModelCategory.TREE,
        polyHavenId = "island_tree_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/island_tree_01",
        targetHeightMeters = 7.4f
    ),
    BOULDER(
        id = "boulder_01",
        fileName = "boulder_01.glb",
        category = EnvModelCategory.ROCK,
        polyHavenId = "boulder_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/boulder_01",
        targetHeightMeters = 3.2f
    ),
    COASTAL_CLIFF(
        id = "coastal_cliff_04",
        fileName = "coastal_cliff_04.glb",
        category = EnvModelCategory.CLIFF_MOUNTAIN,
        polyHavenId = "coastal_cliff_04",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/coastal_cliff_04",
        targetHeightMeters = 11.5f
    ),
    WOODEN_CRATE_1(
        id = "wooden_crate_01",
        fileName = "wooden_crate_01.glb",
        category = EnvModelCategory.CRATE_BARREL,
        polyHavenId = "wooden_crate_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/wooden_crate_01",
        targetHeightMeters = 1.45f
    ),
    WOODEN_CRATE_2(
        id = "wooden_crate_02",
        fileName = "wooden_crate_02.glb",
        category = EnvModelCategory.CRATE_BARREL,
        polyHavenId = "wooden_crate_02",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/wooden_crate_02",
        targetHeightMeters = 1.35f
    ),
    BARREL_METAL(
        id = "barrel_01",
        fileName = "barrel_01.glb",
        category = EnvModelCategory.CRATE_BARREL,
        polyHavenId = "barrel_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/barrel_01",
        targetHeightMeters = 1.25f
    ),
    WOODEN_BARRELS(
        id = "wooden_barrels_01",
        fileName = "wooden_barrels_01.glb",
        category = EnvModelCategory.CRATE_BARREL,
        polyHavenId = "wooden_barrels_01",
        license = "CC0 1.0",
        attribution = "Poly Haven (CC0)",
        sourceUrl = "https://polyhaven.com/a/wooden_barrels_01",
        targetHeightMeters = 1.40f
    ),

    // --- Bundled Sketchfab CC-BY models (place manually in assets/environment/) ---
    HOUSE_RURAL(
        id = "house_rural_brick",
        fileName = "house_rural_brick.glb",
        category = EnvModelCategory.HOUSE,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "Vitalii.Sandula (Sketchfab)",
        sourceUrl = "https://sketchfab.com/search?type=models&downloadable=true&licenses=by",
        targetHeightMeters = 7.6f
    ),
    HOUSE_OLD(
        id = "house_old_realistic",
        fileName = "house_old_realistic.glb",
        category = EnvModelCategory.HOUSE,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "DrFeelgood (Sketchfab)",
        sourceUrl = "https://sketchfab.com/search?type=models&downloadable=true&licenses=by",
        targetHeightMeters = 7.2f
    ),
    HOUSE_BRICK(
        id = "house_brick_lowpoly",
        fileName = "house_brick_lowpoly.glb",
        category = EnvModelCategory.HOUSE,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "Spinowalls3D (Sketchfab)",
        sourceUrl = "https://sketchfab.com/search?type=models&downloadable=true&licenses=by",
        targetHeightMeters = 6.8f
    ),
    HOUSE_SUBURBAN(
        id = "house_suburban",
        fileName = "house_suburban.glb",
        category = EnvModelCategory.HOUSE,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "Godspeed (Sketchfab)",
        sourceUrl = "https://sketchfab.com/search?type=models&downloadable=true&licenses=by",
        targetHeightMeters = 7.0f
    ),
    MOUNTAIN_TERRAIN(
        id = "mountain_terrain",
        fileName = "mountain_terrain.glb",
        category = EnvModelCategory.CLIFF_MOUNTAIN,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "rihbmag002 (Sketchfab)",
        sourceUrl = "https://sketchfab.com/3d-models/3d-mountain-terrain-3d12d4d03da44bb39ee64b88d3e8adca",
        targetHeightMeters = 18.0f
    ),
    MOUNTAIN_SNOW(
        id = "mountain_snow",
        fileName = "mountain_snow.glb",
        category = EnvModelCategory.CLIFF_MOUNTAIN,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "Dmitry / @jam3d (Sketchfab)",
        sourceUrl = "https://sketchfab.com/search?type=models&downloadable=true&licenses=by",
        targetHeightMeters = 26.0f
    ),
    MOUNTAIN_RANGE(
        id = "mountain_range",
        fileName = "mountain_range.glb",
        category = EnvModelCategory.CLIFF_MOUNTAIN,
        polyHavenId = null,
        license = "CC-BY",
        attribution = "JustBlendOut (Sketchfab)",
        sourceUrl = "https://sketchfab.com/search?type=models&downloadable=true&licenses=by",
        targetHeightMeters = 22.0f
    );

    val requiresManualBundle: Boolean
        get() = polyHavenId == null
}

enum class EnvPbrTexture(
    val id: String,
    val polyHavenId: String,
    val sourceUrl: String,
    val tileMeters: Float
) {
    GRASS("grass_ground", "grass_ground", "https://polyhaven.com/a/grass_ground", 8f),
    ASPHALT("asphalt_02", "asphalt_02", "https://polyhaven.com/a/asphalt_02", 6f),
    DIRT_LEAVES("brown_mud_leaves_01", "brown_mud_leaves_01", "https://polyhaven.com/a/brown_mud_leaves_01", 8f),
    ROCK_CLIFF("rock_boulder_dry", "rock_boulder_dry", "https://polyhaven.com/a/rock_boulder_dry", 10f),
    BEACH_SAND("coast_sand_rocks_02", "coast_sand_rocks_02", "https://polyhaven.com/a/coast_sand_rocks_02", 8f),
    GRAVEL("gravel", "gravel", "https://polyhaven.com/a/gravel", 6f)
}

data class PolyHavenFileEntry(
    val relativePath: String,
    val url: String
)

data class PolyHavenGltfBundle(
    val mainFile: PolyHavenFileEntry,
    val includes: List<PolyHavenFileEntry>
)

data class EnvironmentLoadStatus(
    val loadedModels: Int = 0,
    val totalAutoModels: Int = 0,
    val loadedTextures: Int = 0,
    val totalTextures: Int = 0,
    val missingBundledModels: List<EnvGlbModel> = emptyList(),
    val failedAutoAssets: List<String> = emptyList(),
    val loading: Boolean = false
)

/**
 * Pure JSON parsers for the official Poly Haven REST API (https://api.polyhaven.com/files/{id}).
 */
object PolyHavenApiParser {

    fun parseGltf1kBundle(json: String, preferredResolutions: List<String> = listOf("1k", "2k")): PolyHavenGltfBundle? {
        return try {
            val tiers = linkedMapOf<String, PolyHavenGltfBundle>()
            JsonReader.of(Buffer().writeUtf8(json)).use { reader ->
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return null
                reader.beginObject()
                while (reader.hasNext()) {
                    if (reader.nextName() == "gltf" && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val res = reader.nextName()
                            if (res in preferredResolutions && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                parseGltfResolutionTier(reader)?.let { tiers[res] = it }
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endObject()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
            }
            preferredResolutions.firstNotNullOfOrNull { tiers[it] }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseGltfResolutionTier(reader: JsonReader): PolyHavenGltfBundle? {
        var found: PolyHavenGltfBundle? = null
        reader.beginObject()
        while (reader.hasNext()) {
            val format = reader.nextName()
            if ((format == "gltf" || format == "glb") && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                val parsed = parseGltfEntryObject(reader)
                if (parsed != null && (found == null || format == "gltf")) {
                    found = parsed
                }
            } else {
                reader.skipValue()
            }
        }
        reader.endObject()
        return found
    }

    private fun parseGltfEntryObject(reader: JsonReader): PolyHavenGltfBundle? {
        var mainUrl = ""
        val includes = mutableListOf<PolyHavenFileEntry>()
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "url" -> mainUrl = if (reader.peek() == JsonReader.Token.STRING) reader.nextString() else { reader.skipValue(); "" }
                "include" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val relKey = reader.nextName().replace('\\', '/').trimStart('/')
                            val incUrl = if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) readUrlField(reader) else { reader.skipValue(); "" }
                            if (incUrl.startsWith("https://") && !relKey.contains("..") && relKey.isNotBlank()) {
                                includes += PolyHavenFileEntry(relKey, incUrl)
                            }
                        }
                        reader.endObject()
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (!mainUrl.startsWith("https://")) return null
        val mainName = mainUrl.substringAfterLast('/').substringBefore('?').ifBlank { "model.gltf" }
        return PolyHavenGltfBundle(PolyHavenFileEntry(mainName, mainUrl), includes)
    }

    fun parseDiffuse1kUrl(json: String, preferredResolutions: List<String> = listOf("1k", "2k")): String? {
        return try {
            val mapPriorities = listOf("Diffuse", "albedo", "Color")
            val found = linkedMapOf<String, Map<String, String>>()
            JsonReader.of(Buffer().writeUtf8(json)).use { reader ->
                if (reader.peek() != JsonReader.Token.BEGIN_OBJECT) return null
                reader.beginObject()
                while (reader.hasNext()) {
                    val mapName = reader.nextName()
                    if (mapName in mapPriorities && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                        val resUrls = linkedMapOf<String, String>()
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val res = reader.nextName()
                            if (res in preferredResolutions && reader.peek() == JsonReader.Token.BEGIN_OBJECT) {
                                parseTextureTierUrl(reader)?.let { resUrls[res] = it }
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endObject()
                        found[mapName] = resUrls
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
            }
            for (mapName in mapPriorities) {
                val tiers = found[mapName] ?: continue
                preferredResolutions.firstNotNullOfOrNull { tiers[it] }?.let { return it }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseTextureTierUrl(reader: JsonReader): String? {
        var jpgUrl = ""
        var pngUrl = ""
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "jpg" -> jpgUrl = if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) readUrlField(reader) else { reader.skipValue(); "" }
                "png" -> pngUrl = if (reader.peek() == JsonReader.Token.BEGIN_OBJECT) readUrlField(reader) else { reader.skipValue(); "" }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return when {
            jpgUrl.startsWith("https://") -> jpgUrl
            pngUrl.startsWith("https://") -> pngUrl
            else -> null
        }
    }

    private fun readUrlField(reader: JsonReader): String {
        var url = ""
        reader.beginObject()
        while (reader.hasNext()) {
            if (reader.nextName() == "url" && reader.peek() == JsonReader.Token.STRING) {
                url = reader.nextString()
            } else {
                reader.skipValue()
            }
        }
        reader.endObject()
        return url
    }
}

object EnvironmentAssetCache {

    const val ASSETS_ENV_DIR = "environment"
    const val ASSETS_TEXTURES_DIR = "environment/textures"
    private const val CACHE_MODELS_DIR = "env_assets"
    private const val CACHE_TEX_DIR = "env_textures"
    private const val POLYHAVEN_FILES_API = "https://api.polyhaven.com/files/"
    private const val USER_AGENT = "CYBERCLUB-Android/1.0"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val modelUriCache = ConcurrentHashMap<String, String>()
    private val textureFileCache = ConcurrentHashMap<String, File>()

    fun bundledAssetPath(fileName: String): String = "$ASSETS_ENV_DIR/$fileName"

    fun hasBundledAsset(context: Context, fileName: String): Boolean {
        return try {
            val list = context.applicationContext.assets.list(ASSETS_ENV_DIR) ?: return false
            fileName in list
        } catch (_: Exception) {
            false
        }
    }

    fun missingBundledModels(context: Context): List<EnvGlbModel> {
        return EnvGlbModel.entries.filter { it.requiresManualBundle && !hasBundledAsset(context, it.fileName) }
    }

    suspend fun resolveModelUri(context: Context, model: EnvGlbModel): Result<String> = withContext(Dispatchers.IO) {
        modelUriCache[model.id]?.let { cached ->
            if (File(cached.removePrefix("file://")).exists()) return@withContext Result.success(cached)
            modelUriCache.remove(model.id)
        }

        val appCtx = context.applicationContext
        val modelDir = File(appCtx.filesDir, "$CACHE_MODELS_DIR/${model.id}").apply { mkdirs() }

        // 1. Check bundled assets/environment/<fileName>
        if (hasBundledAsset(appCtx, model.fileName)) {
            val outFile = File(modelDir, model.fileName)
            if (!outFile.exists() || outFile.length() < GlbPipelineSpec.MIN_VALID_GLB_BYTES) {
                copyAssetToFile(appCtx, bundledAssetPath(model.fileName), outFile)
            }
            if (outFile.exists() && outFile.length() >= GlbPipelineSpec.MIN_VALID_GLB_BYTES) {
                val uri = "file://${outFile.absolutePath}"
                modelUriCache[model.id] = uri
                return@withContext Result.success(uri)
            }
        }

        // 2. Check already-downloaded cached .gltf or .glb
        findCachedModelFile(modelDir)?.let { existing ->
            val uri = "file://${existing.absolutePath}"
            modelUriCache[model.id] = uri
            return@withContext Result.success(uri)
        }

        // 3. If it requires manual bundling (e.g., Sketchfab CC-BY), report transparently
        val phId = model.polyHavenId
            ?: return@withContext Result.failure(
                IOException("Falta ${model.fileName} en assets/$ASSETS_ENV_DIR/ (${model.attribution}, ${model.license})")
            )

        // 4. Download CC0 1.0 1K glTF bundle from official Poly Haven API
        return@withContext try {
            val manifestJson = fetchText("$POLYHAVEN_FILES_API$phId")
            val bundle = PolyHavenApiParser.parseGltf1kBundle(manifestJson)
                ?: throw IOException("Sin paquete glTF 1K disponible para $phId")

            // Download included .bin and PBR textures first so Filament finds them beside the .gltf
            for (inc in bundle.includes) {
                val dest = File(modelDir, inc.relativePath)
                if (!dest.exists() || dest.length() == 0L) {
                    dest.parentFile?.mkdirs()
                    downloadToFile(inc.url, dest)
                }
            }
            val mainDest = File(modelDir, bundle.mainFile.relativePath)
            downloadToFile(bundle.mainFile.url, mainDest)

            val uri = "file://${mainDest.absolutePath}"
            modelUriCache[model.id] = uri
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveTextureFile(context: Context, tex: EnvPbrTexture): Result<File> = withContext(Dispatchers.IO) {
        textureFileCache[tex.id]?.let { f ->
            if (f.exists() && f.length() > 512L) return@withContext Result.success(f)
            textureFileCache.remove(tex.id)
        }

        val appCtx = context.applicationContext
        val dir = File(appCtx.filesDir, CACHE_TEX_DIR).apply { mkdirs() }
        val cachedJpg = File(dir, "${tex.id}.jpg")
        val cachedPng = File(dir, "${tex.id}.png")
        if (cachedJpg.exists() && cachedJpg.length() > 512L) {
            textureFileCache[tex.id] = cachedJpg
            return@withContext Result.success(cachedJpg)
        }
        if (cachedPng.exists() && cachedPng.length() > 512L) {
            textureFileCache[tex.id] = cachedPng
            return@withContext Result.success(cachedPng)
        }

        // Check bundled texture under assets/environment/textures/
        try {
            val bundled = appCtx.assets.list(ASSETS_TEXTURES_DIR).orEmpty()
            val match = bundled.firstOrNull { it.startsWith("${tex.id}.") }
            if (match != null) {
                val target = if (match.endsWith(".png", ignoreCase = true)) cachedPng else cachedJpg
                copyAssetToFile(appCtx, "$ASSETS_TEXTURES_DIR/$match", target)
                if (target.exists() && target.length() > 512L) {
                    textureFileCache[tex.id] = target
                    return@withContext Result.success(target)
                }
            }
        } catch (_: Exception) {
            // Fall through to remote fetch
        }

        return@withContext try {
            val manifestJson = fetchText("$POLYHAVEN_FILES_API${tex.polyHavenId}")
            val url = PolyHavenApiParser.parseDiffuse1kUrl(manifestJson)
                ?: throw IOException("Sin textura 1K Diffuse para ${tex.polyHavenId}")
            val dest = if (url.contains(".png", ignoreCase = true)) cachedPng else cachedJpg
            downloadToFile(url, dest)
            textureFileCache[tex.id] = dest
            Result.success(dest)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun findCachedModelFile(dir: File): File? {
        val files = dir.listFiles().orEmpty()
        return files.firstOrNull {
            it.isFile && (it.name.endsWith(".glb", true) || it.name.endsWith(".gltf", true)) && it.length() >= 1024L
        }
    }

    private fun copyAssetToFile(context: Context, assetPath: String, target: File) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            context.assets.open(assetPath).use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        } catch (_: Exception) {
            temp.delete()
        }
    }

    private fun fetchText(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} al consultar $url")
            return resp.body?.string() ?: throw IOException("Respuesta vacía en $url")
        }
    }

    private fun downloadToFile(url: String, target: File) {
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} al descargar $url")
                val body = resp.body ?: throw IOException("Descarga vacía: $url")
                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n == -1) break
                            output.write(buffer, 0, n)
                        }
                        output.flush()
                    }
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }
}
