package com.example.game

import android.content.Context
import com.example.data.model.CharacterDef
import com.example.data.model.CharacterId
import com.example.data.model.SkinDef
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

enum class GlbHeroModel(
    val id: String,
    val fileName: String,
    val url: String
) {
    KAEL_RONIN(
        id = "kael_ronin",
        fileName = "Kael_Ronin.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/Kael_Ronin.glb"
    ),
    NOVA_VALKYRIE(
        id = "nova_valkyrie",
        fileName = "Nova_Valkyrie.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/Nova_Valkyrie.glb"
    ),
    LYRA_ARCHMAGE(
        id = "lyra_archmage",
        fileName = "Lyra_Archmage.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/Lyra_Archmage.glb"
    ),
    SHADE_DEMON(
        id = "shade_demon",
        fileName = "Shade_Demon.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/Shade_Demon.glb"
    ),
    KIRA(
        id = "kira",
        fileName = "kira.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/kira.glb"
    ),
    NOVA(
        id = "nova",
        fileName = "nova.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/nova.glb"
    ),
    KIRA_DEMONIO(
        id = "kira_demonio",
        fileName = "kira-demonio.glb",
        url = "https://raw.githubusercontent.com/Nikagdx/Personajes/main/kira-demonio.glb"
    )
}

object GlbCharacterResolver {

    fun resolveBySkinId(skinId: String?): GlbHeroModel = when (skinId) {
        GlbHeroModel.KAEL_RONIN.id -> GlbHeroModel.KAEL_RONIN
        GlbHeroModel.NOVA_VALKYRIE.id -> GlbHeroModel.NOVA_VALKYRIE
        GlbHeroModel.LYRA_ARCHMAGE.id -> GlbHeroModel.LYRA_ARCHMAGE
        GlbHeroModel.SHADE_DEMON.id -> GlbHeroModel.SHADE_DEMON
        GlbHeroModel.KIRA.id -> GlbHeroModel.KIRA
        GlbHeroModel.NOVA.id -> GlbHeroModel.NOVA
        GlbHeroModel.KIRA_DEMONIO.id -> GlbHeroModel.KIRA_DEMONIO
        "moonlit_butterfly" -> GlbHeroModel.LYRA_ARCHMAGE
        else -> GlbHeroModel.KAEL_RONIN
    }

    fun resolve(character: CharacterDef, skin: SkinDef?): GlbHeroModel {
        val skinId = skin?.id
        GlbHeroModel.entries.firstOrNull { it.id == skinId }?.let { return it }

        if (skin != null) {
            return resolveByColor(
                trimColor = skin.neonTrimColor,
                primaryColor = skin.primaryColor,
                secondaryColor = skin.hairColor ?: skin.secondaryColor
            )
        }

        return when (character.id) {
            CharacterId.KUROHA,
            CharacterId.SOLAR -> GlbHeroModel.KAEL_RONIN
            CharacterId.AETHERIS,
            CharacterId.FROST,
            CharacterId.PILOT,
            CharacterId.VOLT,
            CharacterId.KAIRO -> GlbHeroModel.NOVA_VALKYRIE
            CharacterId.LUMINA,
            CharacterId.NOVA,
            CharacterId.AEGIS,
            CharacterId.LYRA -> GlbHeroModel.LYRA_ARCHMAGE
            CharacterId.LILITHX,
            CharacterId.INFERNO,
            CharacterId.BLITZ,
            CharacterId.SHADOW -> GlbHeroModel.SHADE_DEMON
        }
    }

    internal fun resolveByColor(trimColor: Long, primaryColor: Long, secondaryColor: Long): GlbHeroModel {
        val (h, s, v) = rgbToHsv(trimColor)
        val (ph, ps, pv) = rgbToHsv(primaryColor)
        val (_, _, sv) = rgbToHsv(secondaryColor)

        return when {
            // Cyan / Ice-White / Blue tones -> Nova Valkyrie
            (s >= 0.20f && h in 175f..242f) || (ps >= 0.20f && ph in 175f..242f) ->
                GlbHeroModel.NOVA_VALKYRIE
            // Blonde pastel / Emerald-Mint / Violet-Purple tones -> Lyra Archmage
            (s >= 0.15f && (h in 120f..174f || h in 243f..315f)) ||
                (ps >= 0.20f && (ph in 120f..174f || ph in 243f..315f)) ||
                (pv > 0.85f && sv > 0.80f) ->
                GlbHeroModel.LYRA_ARCHMAGE
            // Warm Amber / Gold / Yellow-Orange -> Kael Ronin
            (s >= 0.25f && h in 24f..65f) || (ps >= 0.25f && ph in 24f..65f) ->
                GlbHeroModel.KAEL_RONIN
            // Crimson / Red-Orange / Dark Shadow -> Shade Demon
            v < 0.22f || (s >= 0.20f && (h >= 316f || h < 24f)) ->
                GlbHeroModel.SHADE_DEMON
            else -> GlbHeroModel.NOVA_VALKYRIE
        }
    }

    private fun rgbToHsv(argb: Long): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val hue = when {
            delta < 1e-5f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val sat = if (max < 1e-5f) 0f else delta / max
        return Triple(hue, sat, max)
    }
}

object GlbModelCache {

    private const val MODELS_DIR = "glb_characters"
    private const val PREFS_NAME = "glb_model_cache_prefs"
    private const val KEY_CACHE_VERSION = "cache_version"
    private const val CACHE_VERSION = 3
    private val GLB_MAGIC = byteArrayOf(0x67, 0x6C, 0x54, 0x46) // "glTF"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<Result<String>>>()
    private val validatedUriCache = ConcurrentHashMap<String, String>()
    private val reportCache = ConcurrentHashMap<String, GlbValidationReport>()
    @Volatile private var versionChecked = false
    private val versionLock = Any()

    private fun ensureCacheVersion(context: Context) {
        if (versionChecked) return
        synchronized(versionLock) {
            if (versionChecked) return
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val stored = prefs.getInt(KEY_CACHE_VERSION, 0)
            if (stored != CACHE_VERSION) {
                validatedUriCache.clear()
                reportCache.clear()
                val dir = File(appCtx.filesDir, MODELS_DIR)
                if (dir.exists()) {
                    dir.listFiles()?.forEach { f ->
                        if (f.isFile) f.delete()
                    }
                }
                prefs.edit().putInt(KEY_CACHE_VERSION, CACHE_VERSION).commit()
            }
            versionChecked = true
        }
    }

    fun resolveModelFile(context: Context, model: GlbHeroModel): File = modelFile(context, model)

    fun getValidationReport(context: Context, model: GlbHeroModel): GlbValidationReport? {
        ensureCacheVersion(context)
        reportCache[model.id]?.let { return it }
        val file = modelFile(context, model)
        if (!file.exists()) return null
        val report = GlbPipeline.validateFile(
            file,
            sourceKind = if (GlbAssetRegistry.hasBundledAsset(context, model.fileName)) {
                GlbSourceKind.BUNDLED_ASSET
            } else {
                GlbSourceKind.CACHED_FILE
            }
        )
        if (report.isValid) {
            reportCache[model.id] = report
        }
        return report
    }

    fun getCachedUriIfValid(context: Context, model: GlbHeroModel): String? {
        ensureCacheVersion(context)
        validatedUriCache[model.id]?.let { uri ->
            val path = uri.removePrefix("file://")
            val cachedFile = File(path)
            if (cachedFile.exists() && cachedFile.length() >= 1024L) {
                return uri
            }
            validatedUriCache.remove(model.id)
        }
        val file = modelFile(context, model)
        return if (isValidGlbFile(file)) {
            val uri = "file://${file.absolutePath}"
            validatedUriCache[model.id] = uri
            uri
        } else null
    }

    suspend fun getOrDownloadModelUri(context: Context, model: GlbHeroModel): Result<String> {
        ensureCacheVersion(context)
        getCachedUriIfValid(context, model)?.let { return Result.success(it) }

        val newDeferred = CompletableDeferred<Result<String>>()
        val existing = inFlight.putIfAbsent(model.id, newDeferred)
        if (existing != null) {
            return existing.await()
        }

        val result = withContext(Dispatchers.IO) {
            downloadAndPersist(context.applicationContext, model)
        }
        inFlight.remove(model.id, newDeferred)
        newDeferred.complete(result)
        return result
    }

    private fun modelFile(context: Context, model: GlbHeroModel): File {
        val dir = File(context.applicationContext.filesDir, MODELS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, model.fileName)
    }

    private fun isValidGlbFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < GlbPipelineSpec.MIN_VALID_GLB_BYTES) return false
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(12)
                val read = input.read(header)
                if (read >= 12) {
                    GlbPipeline.isQuickGlbHeaderValid(header)
                } else {
                    read >= 4 && header.copyOfRange(0, 4).contentEquals(GLB_MAGIC)
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun copyFromBundledAssetIfPresent(context: Context, model: GlbHeroModel, target: File): Result<String>? {
        if (!GlbAssetRegistry.hasBundledAsset(context, model.fileName)) return null
        val temp = File(target.parentFile, "${model.fileName}.asset.tmp")
        return try {
            context.applicationContext.assets.open(GlbAssetRegistry.bundledAssetPath(model.fileName)).use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                    output.flush()
                }
            }
            val report = GlbPipeline.validateFile(temp, sourceKind = GlbSourceKind.BUNDLED_ASSET)
            if (!report.isValid) {
                temp.delete()
                return Result.failure(IOException(report.issues.firstOrNull() ?: "Asset GLB inválido: ${model.fileName}"))
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            val uri = "file://${target.absolutePath}"
            validatedUriCache[model.id] = uri
            reportCache[model.id] = report.copy(label = model.fileName)
            Result.success(uri)
        } catch (e: Exception) {
            temp.delete()
            Result.failure(e)
        }
    }

    private fun downloadAndPersist(context: Context, model: GlbHeroModel): Result<String> {
        val target = modelFile(context, model)
        if (isValidGlbFile(target)) {
            val report = GlbPipeline.validateFile(target, sourceKind = GlbSourceKind.CACHED_FILE)
            if (report.isValid) {
                reportCache[model.id] = report
                return Result.success("file://${target.absolutePath}")
            }
            reportCache.remove(model.id)
        }
        if (target.exists()) target.delete()

        copyFromBundledAssetIfPresent(context, model, target)?.let { return it }

        val temp = File(target.parentFile, "${model.fileName}.tmp")
        if (temp.exists()) temp.delete()

        return try {
            val request = Request.Builder().url(model.url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} al descargar ${model.fileName}")
                }
                val body = response.body ?: throw IOException("Respuesta vacía para ${model.fileName}")
                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count == -1) break
                            output.write(buffer, 0, count)
                        }
                        output.flush()
                    }
                }
            }

            val report = GlbPipeline.validateFile(temp, sourceKind = GlbSourceKind.CACHED_FILE)
            if (!report.isValid) {
                temp.delete()
                val reason = report.issues.firstOrNull()
                    ?: "El archivo ${model.fileName} descargado no es un GLB 2.0 válido"
                throw IOException(reason)
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            val uri = "file://${target.absolutePath}"
            validatedUriCache[model.id] = uri
            reportCache[model.id] = report.copy(label = model.fileName)
            Result.success(uri)
        } catch (e: Exception) {
            temp.delete()
            Result.failure(e)
        }
    }
}
