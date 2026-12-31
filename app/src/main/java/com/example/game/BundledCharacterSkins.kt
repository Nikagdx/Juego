package com.example.game

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Metadata for a bundled GLB skin located in `app/src/main/assets/models/characters/`.
 * Keeps [com.example.data.model.GameCatalog.skins] untouched (4 core catalog skins)
 * while letting the Lobby preview all 13 bundled `.glb` files.
 */
data class BundledCharacterSkin(
    val id: String,
    val fileName: String,
    val displayName: String,
    val badge: String,
    val animCount: Int,
    /** Rotation around Y axis (degrees) so the model faces +Z (towards the lobby camera). */
    val frontYawDeg: Float = 0f
) {
    val assetPath: String get() = "${BundledCharacterSkinCatalog.ASSETS_DIR}/$fileName"
    val isCoreHero: Boolean get() = animCount >= 11
}

object BundledCharacterSkinCatalog {
    const val ASSETS_DIR = "models/characters"
    private const val PREVIEW_CACHE_DIR = "glb_characters_preview"
    private const val PREFS_NAME = "cyberclub_lobby_skin_preview"
    private const val KEY_SELECTED_FILE = "selected_bundled_glb_file"

    /**
     * Exact list of the 13 verified GLB files copied from `Nikagdx/Personajes`.
     * - The 4 VRM-based hero GLBs face `-Z` (J_Bip_L_Foot.x < 0, Face.z < 0) -> `frontYawDeg = 180f`.
     * - The 9 `anime-*-animado.glb` models face `+Z` (footL.x > 0, toes > ankle) -> `frontYawDeg = 0f`.
     */
    val knownSkins: List<BundledCharacterSkin> = listOf(
        BundledCharacterSkin("kael_ronin", "Kael_Ronin.glb", "Kael Ronin", "11 ANIM", 11, frontYawDeg = 180f),
        BundledCharacterSkin("nova_valkyrie", "Nova_Valkyrie.glb", "Nova Valkyrie", "11 ANIM", 11, frontYawDeg = 180f),
        BundledCharacterSkin("lyra_archmage", "Lyra_Archmage.glb", "Lyra Archmage", "11 ANIM", 11, frontYawDeg = 180f),
        BundledCharacterSkin("shade_demon", "Shade_Demon.glb", "Shade Demon", "11 ANIM", 11, frontYawDeg = 180f),
        BundledCharacterSkin("anime_android_girl", "anime-android-girl-animado.glb", "Android Girl", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_archer_girl", "anime-archer-girl-animado.glb", "Archer Girl", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_boy_in_hoodie", "anime-boy-in-hoodie-animado.glb", "Boy Hoodie", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_demon_girl", "anime-demon-girl-animado.glb", "Demon Girl", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_mage_girl", "anime-mage-girl-animado.glb", "Mage Girl", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_ronin_swordsman", "anime-ronin-swordsman-animado.glb", "Ronin Swordsman", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_schoolgirl", "anime-schoolgirl-in-sailor-uniform-animado.glb", "Schoolgirl Sailor", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_shrine_maiden", "anime-shrine-maiden-character-animado.glb", "Shrine Maiden", "4 ANIM", 4, frontYawDeg = 0f),
        BundledCharacterSkin("anime_style_girl", "anime-style-girl-character-animado.glb", "Anime Girl", "4 ANIM", 4, frontYawDeg = 0f)
    )

    private val knownByFile: Map<String, BundledCharacterSkin> = knownSkins.associateBy { it.fileName }
    private val cachedUriByFile = ConcurrentHashMap<String, String>()

    fun forFileName(fileName: String): BundledCharacterSkin =
        knownByFile[fileName] ?: BundledCharacterSkin(
            id = fileName.removeSuffix(".glb").lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_'),
            fileName = fileName,
            displayName = formatDisplayName(fileName),
            badge = "GLB",
            animCount = 0,
            frontYawDeg = 0f
        )

    fun formatDisplayName(fileName: String): String =
        fileName
            .removeSuffix(".glb")
            .removeSuffix("-animado")
            .removePrefix("anime-")
            .replace(Regex("[-_]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
            .ifBlank { fileName }

    fun loadAvailableFromAssets(context: Context): List<BundledCharacterSkin> {
        val rawFiles = try {
            context.applicationContext.assets.list(ASSETS_DIR)
                ?.filter { it.endsWith(".glb", ignoreCase = true) }
                .orEmpty()
        } catch (_: IOException) {
            emptyList()
        }
        if (rawFiles.isEmpty()) return emptyList()
        val coreOrder = knownSkins.mapIndexed { idx, s -> s.fileName to idx }.toMap()
        return rawFiles
            .map { forFileName(it) }
            .sortedWith(compareBy({ coreOrder[it.fileName] ?: Int.MAX_VALUE }, { it.displayName }))
    }

    fun getSavedPreviewFile(context: Context): String? =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_FILE, null)

    fun savePreviewFile(context: Context, fileName: String?) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .apply {
                if (fileName.isNullOrBlank()) remove(KEY_SELECTED_FILE)
                else putString(KEY_SELECTED_FILE, fileName)
            }
            .apply()
    }

    fun getCachedPreviewUriIfValid(context: Context, fileName: String): String? {
        cachedUriByFile[fileName]?.let { uri ->
            val file = File(uri.removePrefix("file://"))
            if (file.exists() && file.length() >= GlbPipelineSpec.MIN_VALID_GLB_BYTES) {
                return uri
            }
            cachedUriByFile.remove(fileName)
        }
        val target = resolveCacheFile(context, fileName)
        if (target.exists() && target.length() >= GlbPipelineSpec.MIN_VALID_GLB_BYTES) {
            val uri = "file://${target.absolutePath}"
            cachedUriByFile[fileName] = uri
            return uri
        }
        return null
    }

    suspend fun copyBundledSkinToCache(context: Context, fileName: String): Result<String> =
        withContext(Dispatchers.IO) {
            getCachedPreviewUriIfValid(context, fileName)?.let { return@withContext Result.success(it) }
            val safeName = File(fileName).name
            val target = resolveCacheFile(context, safeName)
            val temp = File(target.parentFile, "$safeName.tmp")
            try {
                context.applicationContext.assets.open("$ASSETS_DIR/$safeName").use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output, bufferSize = 16 * 1024)
                        output.flush()
                    }
                }
                val report = GlbPipeline.validateFile(temp, sourceKind = GlbSourceKind.BUNDLED_ASSET)
                if (!report.isValid) {
                    temp.delete()
                    return@withContext Result.failure(
                        IOException(report.issues.firstOrNull() ?: "GLB inválido: $safeName")
                    )
                }
                if (!temp.renameTo(target)) {
                    temp.copyTo(target, overwrite = true)
                    temp.delete()
                }
                val uri = "file://${target.absolutePath}"
                cachedUriByFile[safeName] = uri
                Result.success(uri)
            } catch (e: Exception) {
                temp.delete()
                Result.failure(e)
            }
        }

    private fun resolveCacheFile(context: Context, fileName: String): File {
        val dir = File(context.applicationContext.filesDir, PREVIEW_CACHE_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, File(fileName).name)
    }
}
