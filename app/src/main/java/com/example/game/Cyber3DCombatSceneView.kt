package com.example.game

import android.opengl.Matrix
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CharacterId
import com.example.data.model.BrPhase
import com.example.data.model.GameCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.MapId
import com.example.data.model.SkinDef
import com.example.data.model.WeaponCategory
import com.example.data.model.WeaponDef
import com.example.ui.theme.VoidBlack
import com.google.android.filament.IndirectLight
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Skybox
import com.google.android.filament.View
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.RenderQuality
import io.github.sceneview.SceneView
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.math.Size
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.node.CubeNode as RawCubeNode
import io.github.sceneview.node.ModelNode as RawModelNode
import io.github.sceneview.node.Node as RawNode
import io.github.sceneview.node.SphereNode as RawSphereNode
import io.github.sceneview.node.TorusNode as RawTorusNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberRenderInvalidator
import io.github.sceneview.rememberView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

private const val MAX_LOOT_NODES = 32
private const val MAX_VEHICLE_NODES = 6
private const val MAX_GLOO_NODES = 12
private const val MAX_TRACER_NODES = 24
private const val MAX_SPARK_NODES = 36
private const val MAX_ZONE_NODES = 10
private const val MAX_PIN_NODES = 6
private const val MAX_HOLO_SLOTS = 2
private const val COMBAT_FOV_DEG = 62f

private data class CombatInstancePlan(
    val playerSlot: Pair<GlbHeroModel, Int>,
    val botSlots: Map<String, Pair<GlbHeroModel, Int>>,
    val holoSlots: List<Pair<GlbHeroModel, Int>>,
    val counts: Map<GlbHeroModel, Int>
)

private fun buildInstancePlan(engine: CombatEngine, playerSkin: SkinDef?): CombatInstancePlan {
    val counts = linkedMapOf<GlbHeroModel, Int>()
    fun allocate(model: GlbHeroModel): Pair<GlbHeroModel, Int> {
        val idx = counts[model] ?: 0
        counts[model] = idx + 1
        return model to idx
    }

    val effectivePlayerSkin = playerSkin ?: GameCatalog.skin(GameCatalog.DEFAULT_SKIN_ID)
    val playerModel = GlbCharacterResolver.resolve(engine.player.character, effectivePlayerSkin)
    val playerSlot = allocate(playerModel)

    val botSlots = linkedMapOf<String, Pair<GlbHeroModel, Int>>()
    for (bot in engine.bots) {
        val botSkin = GameCatalog.skin(GameCatalog.normalizeSkinId(bot.skinId))
        val botModel = GlbCharacterResolver.resolve(bot.character, botSkin)
        botSlots[bot.id] = allocate(botModel)
    }

    val holoCount = if (engine.player.character.id == CharacterId.LYRA) MAX_HOLO_SLOTS else 0
    val holoSlots = (0 until holoCount).map { allocate(playerModel) }

    return CombatInstancePlan(
        playerSlot = playerSlot,
        botSlots = botSlots,
        holoSlots = holoSlots,
        counts = counts
    )
}

private enum class GlbAnim(val clipName: String, val loop: Boolean, val holdLastFrame: Boolean = false) {
    IDLE("idle", loop = true),
    WALK("walk", loop = true),
    RUN("run", loop = true),
    JUMP("jump", loop = false),
    SHOOT("shoot", loop = true),
    RUN_SHOOT("run_shoot", loop = true),
    RELOAD("reload", loop = true),
    HEAL("heal", loop = true),
    CROUCH("crouch", loop = true),
    SLIDE("slide", loop = true),
    DEATH("death", loop = false, holdLastFrame = true)
}

private const val SLIDE_ANIM_DURATION_SEC = 0.8f
private const val SHOOT_HOLD_MIN_SEC = 0.22f
private const val RUN_ENTER_SPEED_SQ = 26f
private const val RUN_EXIT_SPEED_SQ = 16f

private fun resolveFighterAnim(
    entity: FighterEntity,
    state: ActorAnimState
): GlbAnim {
    if (!entity.alive) return GlbAnim.DEATH
    if (entity.slideTimer > 0f) return GlbAnim.SLIDE
    if (entity.healAnimTimer > 0f) return GlbAnim.HEAL
    if (entity.reloadingSec > 0f) return GlbAnim.RELOAD
    if (!entity.grounded) return GlbAnim.JUMP

    val speedSq = entity.vel.x * entity.vel.x + entity.vel.z * entity.vel.z
    val wasMoving = state.current == GlbAnim.WALK || state.current == GlbAnim.RUN || state.current == GlbAnim.RUN_SHOOT
    val moveThreshold = if (wasMoving) 0.14f else 0.30f
    val isMoving = speedSq > moveThreshold || entity.isMovingDummy

    val isShooting = entity.shootAnimTimer > 0f || entity.muzzleFlash > 0.08f
    val keepShootHold = (state.current == GlbAnim.SHOOT || state.current == GlbAnim.RUN_SHOOT) &&
        state.stateElapsedSec < SHOOT_HOLD_MIN_SEC
    if (isShooting || keepShootHold) {
        return if (isMoving) GlbAnim.RUN_SHOOT else GlbAnim.SHOOT
    }
    if (entity.crouching || entity.downed) return GlbAnim.CROUCH
    if (isMoving) {
        val wasRunning = state.current == GlbAnim.RUN || state.current == GlbAnim.SLIDE
        val runThreshold = if (wasRunning) RUN_EXIT_SPEED_SQ else RUN_ENTER_SPEED_SQ
        return if (entity.sprinting || speedSq > runThreshold) GlbAnim.RUN else GlbAnim.WALK
    }
    return GlbAnim.IDLE
}

private class ActorAnimState(
    var current: GlbAnim? = null,
    var elapsedSec: Float = 0f,
    var stateElapsedSec: Float = 0f,
    var clipIndex: Int = -1,
    var clipDurationSec: Float = 0f,
    var frozenAtEnd: Boolean = false,
    var pausedByCulling: Boolean = false,
    var lastSpeedScale: Float = 1f,
    var wasGrounded: Boolean = true,
    var landSquash: Float = 0f,
    var leanPitchDeg: Float = 0f,
    var leanRollDeg: Float = 0f,
    var muzzleSeed: Float = 0f
)

private fun computeAnimPlaySpeed(
    desired: GlbAnim,
    clipDurationSec: Float,
    entity: FighterEntity
): Float {
    val speed = sqrt((entity.vel.x * entity.vel.x + entity.vel.z * entity.vel.z).coerceAtLeast(0f))
    return when (desired) {
        GlbAnim.SLIDE -> if (clipDurationSec > 0f) (clipDurationSec / SLIDE_ANIM_DURATION_SEC).coerceIn(0.35f, 2.8f) else 1f
        GlbAnim.RELOAD -> {
            val target = entity.weapon.reloadSec.coerceAtLeast(0.6f)
            if (clipDurationSec > 0f) (clipDurationSec / target).coerceIn(0.45f, 2.4f) else 1f
        }
        GlbAnim.WALK -> (speed / 4.2f).coerceIn(0.72f, 1.35f)
        GlbAnim.RUN -> (speed / 7.2f).coerceIn(0.78f, 1.45f)
        GlbAnim.RUN_SHOOT -> (speed / 6.2f).coerceIn(0.82f, 1.30f)
        GlbAnim.DEATH -> 1f
        else -> 1f
    }
}

private fun updateModelAnimation(
    node: RawModelNode?,
    state: ActorAnimState,
    desired: GlbAnim,
    dt: Float,
    targetSpeed: Float = 1f
) {
    if (node == null) return
    try {
        if (state.current != desired) {
            state.current = desired
            state.elapsedSec = 0f
            state.stateElapsedSec = 0f
            state.frozenAtEnd = false
            state.clipIndex = -1
            state.clipDurationSec = 0f
            state.lastSpeedScale = targetSpeed

            val count = node.animationCount
            val fallbackChain = when (desired) {
                GlbAnim.IDLE -> listOf("idle", "idle_afk", "afk_bajo")
                GlbAnim.CROUCH -> listOf("crouch", "afk_bajo", "idle_afk", "idle")
                GlbAnim.WALK -> listOf("walk", "run", "idle_afk", "idle")
                GlbAnim.RUN -> listOf("run", "walk", "idle_afk", "idle")
                GlbAnim.SLIDE -> listOf("slide", "run", "walk")
                GlbAnim.SHOOT -> listOf("shoot", "idle_afk", "idle")
                GlbAnim.RUN_SHOOT -> listOf("run_shoot", "shoot", "run", "walk")
                GlbAnim.JUMP,
                GlbAnim.RELOAD,
                GlbAnim.HEAL,
                GlbAnim.DEATH -> listOf(desired.clipName, "idle", "idle_afk", "afk_bajo")
            }
            // Exact case-insensitive match first (prevents "run" matching "run_shoot")
            for (candidate in fallbackChain) {
                for (i in 0 until count) {
                    val clipName = node.animator.getAnimationName(i) ?: ""
                    if (clipName.equals(candidate, ignoreCase = true)) {
                        state.clipIndex = i
                        state.clipDurationSec = node.animator.getAnimationDuration(i)
                        break
                    }
                }
                if (state.clipIndex >= 0) break
            }
            if (state.clipIndex < 0) {
                for (candidate in fallbackChain) {
                    for (i in 0 until count) {
                        val clipName = node.animator.getAnimationName(i) ?: ""
                        if (clipName.contains(candidate, ignoreCase = true)) {
                            state.clipIndex = i
                            state.clipDurationSec = node.animator.getAnimationDuration(i)
                            break
                        }
                    }
                    if (state.clipIndex >= 0) break
                }
            }
            node.playingAnimations.clear()
            if (state.clipIndex >= 0) {
                node.playAnimation(state.clipIndex, speed = targetSpeed, loop = desired.loop)
            } else if (count > 0) {
                state.clipIndex = 0
                state.clipDurationSec = node.animator.getAnimationDuration(0)
                node.playAnimation(0, speed = targetSpeed, loop = desired.loop)
            } else {
                node.playAnimation(desired.clipName, speed = targetSpeed, loop = desired.loop)
            }
        } else {
            state.stateElapsedSec += dt
            if (desired.holdLastFrame && !state.frozenAtEnd && state.clipIndex >= 0 && state.clipDurationSec > 0f) {
                state.elapsedSec += dt
                if (state.elapsedSec >= state.clipDurationSec) {
                    state.frozenAtEnd = true
                    node.playingAnimations.clear()
                    node.animator.applyAnimation(state.clipIndex, state.clipDurationSec)
                    node.animator.updateBoneMatrices()
                }
            } else if (
                desired == GlbAnim.WALK || desired == GlbAnim.RUN || desired == GlbAnim.RUN_SHOOT
            ) {
                val blended = state.lastSpeedScale + (targetSpeed - state.lastSpeedScale) * (dt * 8f).coerceIn(0f, 1f)
                if (abs(blended - state.lastSpeedScale) > 0.08f && state.clipIndex >= 0) {
                    state.lastSpeedScale = blended
                    node.playingAnimations[state.clipIndex]?.speed = blended
                }
            }
        }
    } catch (_: Exception) {
        // Ignore if model node is being torn down during screen exit
    }
}

private class WeaponRigNodes {
    var root: RawNode? = null
    var body: RawCubeNode? = null
    var barrel: RawCubeNode? = null
    var mag: RawCubeNode? = null
    var accent: RawCubeNode? = null
    var muzzleCore: RawSphereNode? = null
    var muzzleCrossH: RawCubeNode? = null
    var muzzleCrossV: RawCubeNode? = null
    var lastWeaponId: String = ""
    var lastAccentColor: Long = -1L
}

private data class WeaponShape(
    val bodySx: Float,
    val bodySy: Float,
    val bodySz: Float,
    val barrelSy: Float,
    val barrelSz: Float,
    val magScale: Float
)

private fun syncWeaponRig(
    rig: WeaponRigNodes,
    entity: FighterEntity,
    materials: CombatMaterialBank,
    totalTime: Float,
    visible: Boolean
) {
    val root = rig.root ?: return
    val show = visible && entity.alive
    root.isVisible = show
    if (!show) return

    val weapon: WeaponDef = entity.weapon
    if (rig.lastWeaponId != weapon.id || rig.lastAccentColor != weapon.accentColor) {
        rig.lastWeaponId = weapon.id
        rig.lastAccentColor = weapon.accentColor
        val accentMat = materials.unlit(weapon.accentColor)
        rig.accent?.materialInstance = accentMat

        val shape = when (weapon.category) {
            WeaponCategory.PISTOL -> WeaponShape(0.07f, 0.09f, 0.24f, 0.045f, 0.16f, 0.6f)
            WeaponCategory.SMG -> WeaponShape(0.08f, 0.11f, 0.34f, 0.05f, 0.22f, 1.0f)
            WeaponCategory.ASSAULT_RIFLE -> WeaponShape(0.085f, 0.115f, 0.44f, 0.05f, 0.36f, 1.0f)
            WeaponCategory.SHOTGUN -> WeaponShape(0.095f, 0.12f, 0.46f, 0.068f, 0.38f, 0.0f)
            WeaponCategory.SNIPER -> WeaponShape(0.085f, 0.12f, 0.56f, 0.05f, 0.58f, 1.0f)
            WeaponCategory.SPECIAL -> WeaponShape(0.10f, 0.13f, 0.46f, 0.065f, 0.34f, 1.0f)
            WeaponCategory.MELEE -> WeaponShape(0.045f, 0.06f, 0.22f, 0.025f, 0.88f, 0.0f)
            WeaponCategory.GRENADE -> WeaponShape(0.11f, 0.13f, 0.11f, 0.0f, 0.0f, 0.0f)
        }
        val bodySx = shape.bodySx
        val bodySy = shape.bodySy
        val bodySz = shape.bodySz
        val barrelSy = shape.barrelSy
        val barrelSz = shape.barrelSz
        val magVisible = shape.magScale
        rig.body?.scale = Scale(bodySx, bodySy, bodySz)
        rig.barrel?.let { b ->
            b.isVisible = barrelSz > 0.01f
            b.scale = Scale(if (weapon.category == WeaponCategory.MELEE) 0.02f else barrelSy, barrelSy.coerceAtLeast(0.04f), barrelSz.coerceAtLeast(0.01f))
            b.position = Position(0f, if (weapon.category == WeaponCategory.MELEE) 0.03f else 0.02f, -(bodySz * 0.5f + barrelSz * 0.45f))
        }
        rig.mag?.let { m ->
            m.isVisible = magVisible > 0.1f
            m.position = Position(0f, -0.09f, 0.02f)
            m.scale = Scale(0.05f, 0.14f * magVisible.coerceAtLeast(0.5f), 0.07f)
        }
        rig.accent?.let { a ->
            a.position = Position(0f, bodySy * 0.52f, -bodySz * 0.10f)
            a.scale = Scale(bodySx * 0.65f, 0.022f, (bodySz + barrelSz * 0.3f) * 0.82f)
        }
        val tipZ = -(bodySz * 0.5f + barrelSz * 0.92f)
        rig.muzzleCore?.position = Position(0f, 0.02f, tipZ)
        rig.muzzleCrossH?.position = Position(0f, 0.02f, tipZ)
        rig.muzzleCrossV?.position = Position(0f, 0.02f, tipZ)
    }

    val speed = sqrt((entity.vel.x * entity.vel.x + entity.vel.z * entity.vel.z).coerceAtLeast(0f))
    val moving = speed > 0.5f
    val swayX = if (moving) sin(totalTime * (if (entity.sprinting) 11f else 7f)) * 0.018f else sin(totalTime * 1.8f) * 0.005f
    val swayY = if (moving) abs(cos(totalTime * (if (entity.sprinting) 11f else 7f))) * 0.018f else cos(totalTime * 1.8f) * 0.006f

    val recoil = entity.recoilKick.coerceIn(0f, 1f)
    val baseX = when {
        entity.aiming -> 0.22f
        entity.crouching || entity.downed -> 0.28f
        else -> 0.30f
    }
    val baseY = when {
        entity.slideTimer > 0f -> 0.72f
        entity.crouching || entity.downed -> 0.84f
        entity.aiming -> 1.24f
        entity.healAnimTimer > 0f -> 0.92f
        else -> 1.12f
    }
    val baseZ = when {
        entity.aiming -> -0.34f
        entity.reloadingSec > 0f -> -0.22f
        else -> -0.28f
    }

    var rotX = recoil * 18f
    var rotY = -3f
    var rotZ = 0f
    var extraZ = recoil * 0.14f
    var extraY = recoil * 0.03f

    if (weapon.category == WeaponCategory.MELEE && entity.shootAnimTimer > 0f) {
        val swingT = (1f - (entity.shootAnimTimer / 0.35f).coerceIn(0f, 1f))
        rotY = -60f + swingT * 130f
        rotX = -15f + swingT * 20f
        rotZ = -35f
        extraZ = -0.14f
    } else if (entity.reloadingSec > 0f) {
        val reloadBob = sin(totalTime * 14f) * 0.025f
        rotX = -28f
        rotZ = -32f
        extraY -= 0.08f + reloadBob
    } else if (entity.healAnimTimer > 0f) {
        rotX = -42f
        rotZ = 18f
        extraY -= 0.12f
    } else if (entity.sprinting && moving && !entity.aiming && entity.shootAnimTimer <= 0f) {
        rotX = -16f
        rotY = -28f
        rotZ = 12f
    } else if (!entity.grounded) {
        rotX = -8f
    }

    root.position = Position(baseX + swayX, baseY + swayY + extraY, baseZ + extraZ)
    root.rotation = Rotation(x = rotX, y = rotY, z = rotZ)

    val flash = entity.muzzleFlash.coerceIn(0f, 1f)
    val showFlash = flash > 0.06f && weapon.category != WeaponCategory.MELEE && weapon.category != WeaponCategory.GRENADE
    rig.muzzleCore?.isVisible = showFlash
    rig.muzzleCrossH?.isVisible = showFlash
    rig.muzzleCrossV?.isVisible = showFlash
    if (showFlash) {
        val pulse = (0.65f + flash * 1.15f) * (0.85f + 0.3f * abs(sin(totalTime * 57f + entity.yaw)))
        val roll = (totalTime * 720f + entity.yaw * 57f) % 180f
        rig.muzzleCore?.scale = Scale(pulse * 1.1f)
        rig.muzzleCrossH?.let { h ->
            h.scale = Scale(0.32f * pulse, 0.055f * pulse, 0.055f * pulse)
            h.rotation = Rotation(z = roll)
        }
        rig.muzzleCrossV?.let { v ->
            v.scale = Scale(0.055f * pulse, 0.32f * pulse, 0.055f * pulse)
            v.rotation = Rotation(z = roll)
        }
    }
}

private class CombatDynamicNodes {
    var playerWrap: RawNode? = null
    var playerModelNode: RawModelNode? = null
    val playerAnim = ActorAnimState()
    var playerWing: RawCubeNode? = null
    val playerWeapon = WeaponRigNodes()
    val botWraps = HashMap<String, RawNode>()
    val botModelNodes = HashMap<String, RawModelNode>()
    val botAnims = HashMap<String, ActorAnimState>()
    val botWeapons = HashMap<String, WeaponRigNodes>()
    val botDownedRings = HashMap<String, RawTorusNode>()
    val holoWraps = arrayOfNulls<RawNode>(MAX_HOLO_SLOTS)
    val holoModelNodes = arrayOfNulls<RawModelNode>(MAX_HOLO_SLOTS)
    val holoAnims = Array(MAX_HOLO_SLOTS) { ActorAnimState() }

    var dropshipWrap: RawNode? = null
    var safeZoneRing: RawTorusNode? = null
    var patrolAirship: RawNode? = null

    val lootBoxes = arrayOfNulls<RawCubeNode>(MAX_LOOT_NODES)
    val lootRings = arrayOfNulls<RawTorusNode>(MAX_LOOT_NODES)
    val vehicleWraps = arrayOfNulls<RawNode>(MAX_VEHICLE_NODES)
    val glooBodies = arrayOfNulls<RawCubeNode>(MAX_GLOO_NODES)
    val glooTops = arrayOfNulls<RawCubeNode>(MAX_GLOO_NODES)
    val tracerNodes = arrayOfNulls<RawCubeNode>(MAX_TRACER_NODES)
    val tracerLastColors = LongArray(MAX_TRACER_NODES) { -1L }
    val sparkNodes = arrayOfNulls<RawSphereNode>(MAX_SPARK_NODES)
    val sparkLastColors = LongArray(MAX_SPARK_NODES) { -1L }
    val zoneRings = arrayOfNulls<RawTorusNode>(MAX_ZONE_NODES)
    val pinBeacons = arrayOfNulls<RawCubeNode>(MAX_PIN_NODES)
    val pinRings = arrayOfNulls<RawTorusNode>(MAX_PIN_NODES)
}

private class CombatMaterialBank(private val loader: MaterialLoader) {
    private val lit = HashMap<Long, MaterialInstance>()
    private val unlit = HashMap<Long, MaterialInstance>()

    fun lit(argb: Long, metallic: Float = 0.08f, roughness: Float = 0.55f): MaterialInstance {
        val mByte = (metallic.coerceIn(0f, 1f) * 255f).toLong() and 0xFFL
        val rByte = (roughness.coerceIn(0f, 1f) * 255f).toLong() and 0xFFL
        val key = (argb and 0xFFFFFFFFL) or (mByte shl 32) or (rByte shl 40)
        return lit.getOrPut(key) {
            loader.createColorInstance(Color(argb), metallic = metallic, roughness = roughness)
        }
    }

    fun unlit(argb: Long): MaterialInstance =
        unlit.getOrPut(argb and 0xFFFFFFFFL) { loader.createUnlitColorInstance(Color(argb)) }

    fun destroyAll() {
        lit.values.forEach { inst -> runCatching { loader.destroyMaterialInstance(inst) } }
        unlit.values.forEach { inst -> runCatching { loader.destroyMaterialInstance(inst) } }
        lit.clear()
        unlit.clear()
    }
}

@Composable
internal fun Cyber3DCombatSceneView(
    engine: CombatEngine,
    quality: GraphicsQuality,
    inputProvider: () -> PlayerInputState,
    onHudSnapshot: (HudSnapshot) -> Unit,
    onFpsSample: (Int) -> Unit,
    modifier: Modifier = Modifier,
    skin: SkinDef? = null,
    shadowsEnabled: Boolean = true
) {
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current

    val currentInputProvider by rememberUpdatedState(inputProvider)
    val currentOnHud by rememberUpdatedState(onHudSnapshot)
    val currentOnFps by rememberUpdatedState(onFpsSample)

    val effectivePlayerSkin = remember(skin?.id) {
        GameCatalog.skin(GameCatalog.normalizeSkinId(skin?.id))
    }
    val plan = remember(engine, effectivePlayerSkin.id) {
        buildInstancePlan(engine, effectivePlayerSkin)
    }

    var retryToken by remember { mutableIntStateOf(0) }
    var resolvedUris by remember(plan) { mutableStateOf<Map<GlbHeroModel, String>?>(null) }
    var loadError by remember(plan) { mutableStateOf<String?>(null) }

    LaunchedEffect(plan, retryToken, inPreview) {
        if (inPreview) return@LaunchedEffect
        loadError = null
        val models = plan.counts.keys.toList()
        val cached = models.mapNotNull { m ->
            GlbModelCache.getCachedUriIfValid(context, m)?.let { m to it }
        }.toMap()
        if (cached.size == models.size) {
            resolvedUris = cached
            return@LaunchedEffect
        }
        resolvedUris = null
        val results = coroutineScope {
            models.map { m ->
                async { m to GlbModelCache.getOrDownloadModelUri(context, m) }
            }.awaitAll()
        }
        val firstErr = results.firstOrNull { it.second.isFailure }
        if (firstErr != null) {
            val err = firstErr.second.exceptionOrNull()
            loadError = err?.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Error al descargar ${firstErr.first.fileName}"
        } else {
            resolvedUris = results.associate { (m, r) -> m to r.getOrThrow() }
        }
    }

    Box(modifier = modifier.background(VoidBlack)) {
        if (inPreview) {
            CharacterModelLoadingOverlay(
                progressFraction = null,
                modifier = Modifier.align(Alignment.Center)
            )
            return@Box
        }

        val errorMsg = loadError
        val uris = resolvedUris
        when {
            errorMsg != null -> {
                CharacterModelErrorOverlay(
                    message = errorMsg,
                    onRetry = { retryToken++ },
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            uris == null -> {
                CharacterModelLoadingOverlay(
                    progressFraction = null,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            else -> {
                CombatInstancedScene(
                    engine = engine,
                    plan = plan,
                    uris = uris,
                    quality = quality,
                    shadowsEnabled = shadowsEnabled,
                    onRetry = { retryToken++ },
                    getInput = { currentInputProvider() },
                    onHud = { currentOnHud(it) },
                    onFps = { currentOnFps(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun CombatInstancedScene(
    engine: CombatEngine,
    plan: CombatInstancePlan,
    uris: Map<GlbHeroModel, String>,
    quality: GraphicsQuality,
    shadowsEnabled: Boolean,
    onRetry: () -> Unit,
    getInput: () -> PlayerInputState,
    onHud: (HudSnapshot) -> Unit,
    onFps: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val svEngine = rememberEngine()
    val svView = rememberView(svEngine)
    val invalidator = rememberRenderInvalidator()
    val modelLoader = rememberModelLoader(svEngine)
    val materialLoader = rememberMaterialLoader(svEngine)
    val materials = remember(materialLoader) { CombatMaterialBank(materialLoader) }

    val envContext = LocalContext.current
    val isLowQuality = quality == GraphicsQuality.LOW || quality == GraphicsQuality.MEDIUM

    val kenneyPlacements = remember(isLowQuality) {
        KenneyCityMapLayout.placements.filter { !it.detailOnly || !isLowQuality }
    }
    val kenneyCounts = remember(isLowQuality) {
        KenneyCityMapLayout.instanceCounts(includeDetail = !isLowQuality)
    }
    var kenneyInstances by remember(kenneyCounts) { mutableStateOf<Map<KenneyPiece, List<ModelInstance>>>(emptyMap()) }
    var mapLoadNotice by remember(kenneyCounts) { mutableStateOf<String?>(null) }

    val mainLightNode = rememberMainLightNode(svEngine) {
        intensity = 185_000f
        isShadowCaster = false
    }
    val bermudaSkybox = remember(svEngine) {
        runCatching { Skybox.Builder().color(0.36f, 0.66f, 0.91f, 1.0f).build(svEngine) }.getOrNull()
    }
    val bermudaIndirectLight = remember(svEngine) {
        runCatching {
            IndirectLight.Builder()
                .irradiance(1, floatArrayOf(0.95f, 0.98f, 1.05f))
                .intensity(48_000f)
                .build(svEngine)
        }.getOrNull()
    }
    DisposableEffect(svEngine, bermudaSkybox, bermudaIndirectLight, materials) {
        onDispose {
            runCatching { bermudaSkybox?.let { svEngine.destroySkybox(it) } }
            runCatching { bermudaIndirectLight?.let { svEngine.destroyIndirectLight(it) } }
            materials.destroyAll()
        }
    }

    // Load bundled Kenney GLB street/house/building pieces (+ sibling Textures/colormap.png) and GPU-instance repeated pieces
    LaunchedEffect(envContext, modelLoader, kenneyCounts) {
        mapLoadNotice = "Cargando mapa urbano (.glb)..."
        val urisRes = KenneyAssetCache.preparePieces(envContext, kenneyCounts.keys)
        val urisMap = urisRes.getOrNull()
        if (urisMap == null) {
            mapLoadNotice = "Error al cargar piezas del mapa: ${urisRes.exceptionOrNull()?.localizedMessage.orEmpty()}"
            return@LaunchedEffect
        }
        val loaded = linkedMapOf<KenneyPiece, List<ModelInstance>>()
        var failedCount = 0
        for ((piece, needed) in kenneyCounts) {
            val uri = urisMap[piece] ?: continue
            val insts = runCatching { modelLoader.loadInstancedModel(uri, needed) }.getOrDefault(emptyList())
            if (insts.isNotEmpty()) {
                loaded[piece] = insts
            } else {
                failedCount++
            }
        }
        kenneyInstances = loaded
        mapLoadNotice = if (failedCount > 0) "No se pudieron instanciar $failedCount piezas del mapa" else null
        invalidator.requestRender()
    }

    val cameraNode = rememberCameraNode(svEngine) {
        position = Position(engine.cameraPos.x, engine.cameraPos.y, engine.cameraPos.z)
    }

    var instancesMap by remember(plan, uris) { mutableStateOf<Map<GlbHeroModel, List<ModelInstance>>?>(null) }
    var instancingError by remember(plan, uris) { mutableStateOf<String?>(null) }

    LaunchedEffect(modelLoader, plan, uris) {
        instancingError = null
        instancesMap = null
        val loaded = linkedMapOf<GlbHeroModel, List<ModelInstance>>()
        for ((model, needed) in plan.counts) {
            val uri = uris[model]
            if (uri == null) {
                instancingError = "Falta ruta local para ${model.fileName}"
                return@LaunchedEffect
            }
            val list = modelLoader.loadInstancedModel(uri, needed)
            if (list.size < needed) {
                instancingError = "No se pudo instanciar ${model.fileName} (${list.size}/$needed)"
                return@LaunchedEffect
            }
            loaded[model] = list
        }
        instancesMap = loaded
    }

    val nodes = remember(engine) { CombatDynamicNodes() }
    var viewportW by remember { mutableIntStateOf(1280) }
    var viewportH by remember { mutableIntStateOf(720) }

    val frameState = remember(engine) {
        object {
            var lastNs = 0L
            var totalTime = 0f
            var hudAccum = 0f
            var fpsAccum = 0f
            var fpsFrames = 0
            var lastProjFov = -1f
            var lastProjAspect = -1f
            var lastProjFar = -1.0
            val viewMat = FloatArray(16)
            val projMat = FloatArray(16)
            val vpMat = FloatArray(16)
            val inVec = FloatArray(4)
            val outVec = FloatArray(4)
            val popupBuffer = ArrayList<ProjectedDamagePopup>(16)
        }
    }

    val renderQuality = RenderQuality.Performance
    val farClip = if (isLowQuality) 280.0 else 420.0
    val hudIntervalSec = if (isLowQuality) 0.050f else 0.033f

    val readyInstances = instancesMap
    Box(
        modifier = modifier.onSizeChanged { sz ->
            if (sz.width > 0 && sz.height > 0) {
                viewportW = sz.width
                viewportH = sz.height
            }
        }
    ) {
        if (readyInstances != null) {
            SceneView(
                modifier = Modifier.fillMaxSize(),
                engine = svEngine,
                view = svView,
                renderInvalidator = invalidator,
                modelLoader = modelLoader,
                materialLoader = materialLoader,
                cameraNode = cameraNode,
                mainLightNode = mainLightNode,
                cameraManipulator = null,
                autoCenterContent = false,
                isOpaque = true,
                renderQuality = renderQuality,
                frameRatePolicy = FrameRatePolicy.Continuous(),
                onAnimationFrame = { nowNs ->
                    val dt = if (frameState.lastNs == 0L) {
                        1f / 60f
                    } else {
                        ((nowNs - frameState.lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    }
                    frameState.lastNs = nowNs
                    frameState.totalTime += dt

                    engine.step(dt, getInput())

                    val cam = engine.cameraPos
                    val tgt = engine.cameraTarget
                    val aspect = (viewportW.toFloat() / viewportH.coerceAtLeast(1).toFloat()).coerceIn(0.5f, 3f)
                    val fov = engine.cameraFov.coerceIn(32f, 82f)
                    cameraNode.position = Position(cam.x, cam.y, cam.z)
                    cameraNode.lookAt(Position(tgt.x, tgt.y, tgt.z))
                    if (
                        abs(fov - frameState.lastProjFov) > 0.05f ||
                        abs(aspect - frameState.lastProjAspect) > 0.01f ||
                        frameState.lastProjFar != farClip
                    ) {
                        frameState.lastProjFov = fov
                        frameState.lastProjAspect = aspect
                        frameState.lastProjFar = farClip
                        runCatching {
                            cameraNode.setProjection(fov.toDouble(), aspect.toDouble(), 0.25, farClip, com.google.android.filament.Camera.Fov.VERTICAL)
                        }
                    }

                    syncDynamicCombatNodes(engine, nodes, materials, frameState.totalTime, dt, isLowQuality)

                    frameState.fpsAccum += dt
                    frameState.fpsFrames++
                    if (frameState.fpsAccum >= 0.5f) {
                        val fps = (frameState.fpsFrames / frameState.fpsAccum).toInt().coerceIn(1, 120)
                        onFps(fps)
                        frameState.fpsAccum = 0f
                        frameState.fpsFrames = 0
                    }

                    frameState.hudAccum += dt
                    if (frameState.hudAccum >= hudIntervalSec) {
                        frameState.hudAccum = 0f
                        val popups = engine.activeDamagePopups
                        frameState.popupBuffer.clear()
                        if (popups.isNotEmpty()) {
                            Matrix.perspectiveM(frameState.projMat, 0, fov, aspect, 0.25f, farClip.toFloat())
                            Matrix.setLookAtM(frameState.viewMat, 0, cam.x, cam.y, cam.z, tgt.x, tgt.y, tgt.z, 0f, 1f, 0f)
                            Matrix.multiplyMM(frameState.vpMat, 0, frameState.projMat, 0, frameState.viewMat, 0)
                            for (pop in popups) {
                                val v = frameState.inVec
                                val o = frameState.outVec
                                v[0] = pop.worldPos.x
                                v[1] = pop.worldPos.y
                                v[2] = pop.worldPos.z
                                v[3] = 1f
                                Matrix.multiplyMV(o, 0, frameState.vpMat, 0, v, 0)
                                if (o[3] <= 0.1f) continue
                                val ndcX = o[0] / o[3]
                                val ndcY = o[1] / o[3]
                                if (ndcX < -1.1f || ndcX > 1.1f || ndcY < -1.1f || ndcY > 1.1f) continue
                                frameState.popupBuffer.add(
                                    ProjectedDamagePopup(
                                        id = pop.id,
                                        normX = (ndcX * 0.5f + 0.5f).coerceIn(0.02f, 0.98f),
                                        normY = (-ndcY * 0.5f + 0.5f).coerceIn(0.05f, 0.95f),
                                        amount = pop.amount,
                                        isCrit = pop.isCrit,
                                        alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                                    )
                                )
                            }
                        }
                        onHud(engine.snapshot(if (frameState.popupBuffer.isEmpty()) emptyList() else frameState.popupBuffer.toList()))
                    }
                }
            ) {
                // Instanced modular Kenney City Kit GLB street map (reuses repeated pieces for smooth mobile FPS)
                val kenneyCursor = HashMap<KenneyPiece, Int>()
                for (p in kenneyPlacements) {
                    val pool = kenneyInstances[p.piece] ?: continue
                    val idx = kenneyCursor[p.piece] ?: 0
                    if (idx >= pool.size) continue
                    kenneyCursor[p.piece] = idx + 1
                    ModelNode(
                        modelInstance = pool[idx],
                        autoAnimate = false,
                        position = Position(p.x, p.y, p.z),
                        rotation = Rotation(y = p.rotYDeg),
                        scale = Scale(p.scale)
                    )
                }

                // Ambient patrol airship
                Node(apply = { nodes.patrolAirship = this }) {
                    CubeNode(size = Size(3.6f, 1.3f, 7.6f), materialInstance = materials.lit(0xFF1E293B, 0.2f, 0.5f))
                    CubeNode(size = Size(9.4f, 0.22f, 1.8f), position = Position(0f, -0.2f, 0f), materialInstance = materials.lit(0xFF0F172A, 0.25f, 0.55f))
                    CubeNode(size = Size(2.0f, 0.4f, 2.2f), position = Position(0f, 0.5f, -1.8f), materialInstance = materials.unlit(0xFF00E5FF))
                }

                // BR Dropship
                Node(apply = { nodes.dropshipWrap = this; isVisible = false }) {
                    CubeNode(size = Size(3.2f, 1.4f, 8.6f), materialInstance = materials.lit(0xFF1E293B, 0.25f, 0.45f))
                    CubeNode(size = Size(11.5f, 0.25f, 2.2f), position = Position(0f, -0.2f, 0f), materialInstance = materials.lit(0xFF0F172A, 0.25f, 0.5f))
                    CubeNode(size = Size(2.4f, 0.55f, 2.2f), position = Position(0f, 0.6f, -2.2f), materialInstance = materials.unlit(0xFF00E5FF))
                    SphereNode(radius = 0.7f, position = Position(-1.3f, -0.2f, 4.4f), materialInstance = materials.unlit(0xFF9D4EDD))
                    SphereNode(radius = 0.7f, position = Position(1.3f, -0.2f, 4.4f), materialInstance = materials.unlit(0xFF00E5FF))
                }

                // BR Safe zone ring
                TorusNode(
                    majorRadius = 1.0f,
                    minorRadius = 0.03f,
                    majorSegments = 48,
                    minorSegments = 8,
                    materialInstance = materials.unlit(0xFF00E5FF),
                    apply = { nodes.safeZoneRing = this; isVisible = engine.mode.isBattleRoyale }
                )

                // Player GLB instance (animations driven by fighter state + visible 3D weapon rig)
                val playerInstance = readyInstances[plan.playerSlot.first]?.get(plan.playerSlot.second)
                if (playerInstance != null) {
                    val glider = GameCatalog.glider(engine.selectedGliderId)
                    Node(apply = { nodes.playerWrap = this }) {
                        ModelNode(
                            modelInstance = playerInstance,
                            autoAnimate = false,
                            scaleToUnits = GlbPipelineSpec.TARGET_HEIGHT_METERS,
                            centerOrigin = Position(x = 0f, y = -1f, z = 0f),
                            apply = {
                                nodes.playerModelNode = this
                            }
                        )
                        // Visible 3D Weapon + Muzzle Flash Rig
                        Node(apply = { nodes.playerWeapon.root = this }) {
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.lit(0xFF1F2937, 0.55f, 0.35f),
                                apply = { nodes.playerWeapon.body = this }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.lit(0xFF0F172A, 0.72f, 0.28f),
                                apply = { nodes.playerWeapon.barrel = this }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.lit(0xFF334155, 0.35f, 0.45f),
                                apply = { nodes.playerWeapon.mag = this }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.unlit(engine.player.weapon.accentColor),
                                apply = { nodes.playerWeapon.accent = this }
                            )
                            SphereNode(
                                radius = 0.08f,
                                stacks = 6,
                                slices = 8,
                                materialInstance = materials.unlit(0xFFFFF8D6),
                                apply = { nodes.playerWeapon.muzzleCore = this; isVisible = false }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.unlit(0xFFFFD54F),
                                apply = { nodes.playerWeapon.muzzleCrossH = this; isVisible = false }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.unlit(0xFFFFA726),
                                apply = { nodes.playerWeapon.muzzleCrossV = this; isVisible = false }
                            )
                        }
                        CubeNode(
                            size = Size(3.8f, 0.16f, 1.75f),
                            position = Position(0f, 2.65f, 0f),
                            materialInstance = materials.lit(glider.primaryColor, 0.25f, 0.45f),
                            apply = { nodes.playerWing = this; isVisible = false }
                        )
                    }
                }

                // Bots / Allies GLB instances (reusing loaded models + visible 3D weapon rigs)
                for (bot in engine.bots) {
                    val slot = plan.botSlots[bot.id] ?: continue
                    val botInst = readyInstances[slot.first]?.get(slot.second) ?: continue
                    val botRig = remember(bot.id) { nodes.botWeapons.getOrPut(bot.id) { WeaponRigNodes() } }
                    Node(apply = { nodes.botWraps[bot.id] = this }) {
                        ModelNode(
                            modelInstance = botInst,
                            autoAnimate = false,
                            scaleToUnits = 1.85f,
                            centerOrigin = Position(x = 0f, y = -1f, z = 0f),
                            apply = { nodes.botModelNodes[bot.id] = this }
                        )
                        Node(apply = { botRig.root = this }) {
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.lit(0xFF1F2937, 0.55f, 0.35f),
                                apply = { botRig.body = this }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.lit(0xFF0F172A, 0.72f, 0.28f),
                                apply = { botRig.barrel = this }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.lit(0xFF334155, 0.35f, 0.45f),
                                apply = { botRig.mag = this }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.unlit(bot.weapon.accentColor),
                                apply = { botRig.accent = this }
                            )
                            SphereNode(
                                radius = 0.08f,
                                stacks = 6,
                                slices = 8,
                                materialInstance = materials.unlit(0xFFFFF8D6),
                                apply = { botRig.muzzleCore = this; isVisible = false }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.unlit(0xFFFFD54F),
                                apply = { botRig.muzzleCrossH = this; isVisible = false }
                            )
                            CubeNode(
                                size = Size(1f, 1f, 1f),
                                materialInstance = materials.unlit(0xFFFFA726),
                                apply = { botRig.muzzleCrossV = this; isVisible = false }
                            )
                        }
                        TorusNode(
                            majorRadius = 0.85f,
                            minorRadius = 0.05f,
                            majorSegments = 20,
                            minorSegments = 6,
                            position = Position(0f, 0.08f, 0f),
                            materialInstance = materials.unlit(0xFFFFC83D),
                            apply = { nodes.botDownedRings[bot.id] = this; isVisible = false }
                        )
                    }
                }

                // Hologram decoys reusing player's GLB model (only allocated when player is Lyra)
                for (i in plan.holoSlots.indices) {
                    val slot = plan.holoSlots[i]
                    val holoInst = readyInstances[slot.first]?.get(slot.second) ?: continue
                    Node(apply = { nodes.holoWraps[i] = this; isVisible = false }) {
                        ModelNode(
                            modelInstance = holoInst,
                            autoAnimate = false,
                            scaleToUnits = 1.85f,
                            centerOrigin = Position(x = 0f, y = -1f, z = 0f),
                            apply = { nodes.holoModelNodes[i] = this }
                        )
                    }
                }

                // Pooled Loot Nodes
                for (i in 0 until MAX_LOOT_NODES) {
                    CubeNode(
                        size = Size(0.5f, 0.45f, 0.5f),
                        materialInstance = materials.unlit(0xFFFFC83D),
                        apply = { nodes.lootBoxes[i] = this; isVisible = false }
                    )
                    TorusNode(
                        majorRadius = 0.65f,
                        minorRadius = 0.03f,
                        majorSegments = 16,
                        minorSegments = 6,
                        materialInstance = materials.unlit(0xFF00E5FF),
                        apply = { nodes.lootRings[i] = this; isVisible = false }
                    )
                }

                // Pooled Vehicle Nodes
                for (i in 0 until MAX_VEHICLE_NODES) {
                    Node(apply = { nodes.vehicleWraps[i] = this; isVisible = false }) {
                        CubeNode(size = Size(1.85f, 0.72f, 3.3f), position = Position(0f, 0.55f, 0f), materialInstance = materials.lit(0xFF141E38, 0.35f, 0.4f))
                        CubeNode(size = Size(1.5f, 0.48f, 1.6f), position = Position(0f, 1.05f, 0.15f), materialInstance = materials.unlit(0xFF00E5FF))
                        CubeNode(size = Size(1.55f, 0.14f, 0.12f), position = Position(0f, 0.55f, -1.68f), materialInstance = materials.unlit(0xFFFF2A85))
                    }
                }

                // Pooled Gloo Walls
                for (i in 0 until MAX_GLOO_NODES) {
                    CubeNode(
                        size = Size(1f, 1f, 1f),
                        materialInstance = materials.lit(0xFF00E5FF, 0.25f, 0.3f),
                        apply = { nodes.glooBodies[i] = this; isVisible = false }
                    )
                    CubeNode(
                        size = Size(1f, 1f, 1f),
                        materialInstance = materials.unlit(0xFF80F5FF),
                        apply = { nodes.glooTops[i] = this; isVisible = false }
                    )
                }

                // Pooled Tracers & Sparks
                for (i in 0 until MAX_TRACER_NODES) {
                    CubeNode(
                        size = Size(0.06f, 0.06f, 1f),
                        materialInstance = materials.unlit(0xFF00F6FF),
                        apply = { nodes.tracerNodes[i] = this; isVisible = false }
                    )
                }
                for (i in 0 until MAX_SPARK_NODES) {
                    SphereNode(
                        radius = 0.09f,
                        stacks = 6,
                        slices = 8,
                        materialInstance = materials.unlit(0xFFFFD54F),
                        apply = { nodes.sparkNodes[i] = this; isVisible = false }
                    )
                }

                // Pooled Ability Zones & Map Pins
                for (i in 0 until MAX_ZONE_NODES) {
                    TorusNode(
                        majorRadius = 1.0f,
                        minorRadius = 0.06f,
                        majorSegments = 24,
                        minorSegments = 6,
                        materialInstance = materials.unlit(0xFF00E5FF),
                        apply = { nodes.zoneRings[i] = this; isVisible = false }
                    )
                }
                for (i in 0 until MAX_PIN_NODES) {
                    CubeNode(
                        size = Size(0.14f, 11f, 0.14f),
                        materialInstance = materials.unlit(0xFFFFC83D),
                        apply = { nodes.pinBeacons[i] = this; isVisible = false }
                    )
                    TorusNode(
                        majorRadius = 1.3f,
                        minorRadius = 0.07f,
                        majorSegments = 18,
                        minorSegments = 6,
                        materialInstance = materials.unlit(0xFFFFC83D),
                        apply = { nodes.pinRings[i] = this; isVisible = false }
                    )
                }
            }
        }

        val err = instancingError
        when {
            err != null -> CharacterModelErrorOverlay(
                message = err,
                onRetry = onRetry,
                modifier = Modifier.align(Alignment.Center)
            )
            readyInstances == null -> CharacterModelLoadingOverlay(
                progressFraction = null,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        val envNotice = mapLoadNotice
        if (envNotice != null) {
            Text(
                text = envNotice,
                color = Color(0xFFE2E8F0),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .background(Color(0xAA020617), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }

    // Apply after SceneView so renderQuality preset cannot re-enable shadows, post-processing, or full resolution
    LaunchedEffect(svView, mainLightNode, isLowQuality, readyInstances, bermudaSkybox, bermudaIndirectLight) {
        mainLightNode?.isShadowCaster = false
        mainLightNode?.intensity = 185_000f
        try {
            svView.scene?.let { sc ->
                if (bermudaSkybox != null) sc.skybox = bermudaSkybox
                if (bermudaIndirectLight != null) sc.indirectLight = bermudaIndirectLight
            }
            svView.isShadowingEnabled = false
            svView.isPostProcessingEnabled = false
            svView.antiAliasing = View.AntiAliasing.NONE
            svView.multiSampleAntiAliasingOptions = svView.multiSampleAntiAliasingOptions.apply {
                enabled = false
            }
            svView.ambientOcclusionOptions = svView.ambientOcclusionOptions.apply {
                enabled = false
            }
            svView.bloomOptions = svView.bloomOptions.apply {
                enabled = false
            }
            svView.depthOfFieldOptions = svView.depthOfFieldOptions.apply {
                enabled = false
            }
            svView.vignetteOptions = svView.vignetteOptions.apply {
                enabled = false
            }
            svView.dynamicResolutionOptions = svView.dynamicResolutionOptions.apply {
                enabled = true
                homogeneousScaling = true
                this.quality = View.QualityLevel.LOW
                minScale = if (isLowQuality) 0.45f else 0.70f
                maxScale = if (isLowQuality) 0.60f else 0.85f
            }
            invalidator.requestRender()
        } catch (_: Exception) {
            // Ignore if Filament view is tearing down
        }
    }
}

private fun isAnimCulled(
    camX: Float, camY: Float, camZ: Float,
    fwdX: Float, fwdY: Float, fwdZ: Float,
    targetPos: Vec3,
    maxDistSq: Float
): Boolean {
    val dx = targetPos.x - camX
    val dy = (targetPos.y + 0.9f) - camY
    val dz = targetPos.z - camZ
    val distSq = dx * dx + dy * dy + dz * dz
    if (distSq > maxDistSq) return true
    if (distSq <= 16f) return false
    val invLen = 1f / sqrt(distSq)
    val dot = (dx * fwdX + dy * fwdY + dz * fwdZ) * invLen
    return dot < 0.05f
}

private fun computeBodyDynamics(
    entity: FighterEntity,
    state: ActorAnimState,
    dt: Float
) {
    // Landing squash/recovery bounce
    if (entity.grounded && !state.wasGrounded) {
        state.landSquash = 0.12f
    }
    state.wasGrounded = entity.grounded
    state.landSquash = (state.landSquash - dt * 0.8f).coerceAtLeast(0f)

    val speedSq = entity.vel.x * entity.vel.x + entity.vel.z * entity.vel.z
    val targetPitch = when {
        !entity.alive -> 0f
        entity.slideTimer > 0f -> 22f
        entity.hitFlash > 0f -> entity.hitFlash * 8f
        entity.sprinting && speedSq > 16f && entity.shootAnimTimer <= 0f -> -7f
        entity.grounded && speedSq > 6f -> -3.5f
        else -> 0f
    }
    val blend = (dt * 12f).coerceIn(0f, 1f)
    state.leanPitchDeg += (targetPitch - state.leanPitchDeg) * blend
    state.leanRollDeg += (0f - state.leanRollDeg) * blend
}

private fun syncDynamicCombatNodes(
    engine: CombatEngine,
    nodes: CombatDynamicNodes,
    materials: CombatMaterialBank,
    totalTime: Float,
    dt: Float,
    isLowQuality: Boolean
) {
    val radToDeg = 180f / PI.toFloat()
    val cam = engine.cameraPos
    val tgt = engine.cameraTarget
    val fdx = tgt.x - cam.x
    val fdy = tgt.y - cam.y
    val fdz = tgt.z - cam.z
    val fInv = 1f / sqrt((fdx * fdx + fdy * fdy + fdz * fdz).coerceAtLeast(0.0001f))
    val fwdX = fdx * fInv
    val fwdY = fdy * fInv
    val fwdZ = fdz * fInv
    val maxAnimDistSq = if (isLowQuality) 24f * 24f else 42f * 42f

    // Player (stays visible when dead so death animation finishes and holds its last pose)
    val p = engine.player
    val pVisible = engine.brPhase != BrPhase.DROPSHIP
    val pParachuting = engine.brPhase == BrPhase.PARACHUTE
    nodes.playerWrap?.let { wrap ->
        wrap.isVisible = pVisible
        if (pVisible) {
            computeBodyDynamics(p, nodes.playerAnim, dt)
            val squashY = 1f - nodes.playerAnim.landSquash
            val squashXZ = 1f + nodes.playerAnim.landSquash * 0.45f
            wrap.position = Position(p.pos.x, p.pos.y, p.pos.z)
            wrap.rotation = Rotation(
                x = nodes.playerAnim.leanPitchDeg,
                y = p.yaw * radToDeg,
                z = nodes.playerAnim.leanRollDeg
            )
            wrap.scale = Scale(squashXZ, squashY, squashXZ)
            val desired = resolveFighterAnim(p, nodes.playerAnim)
            val playSpeed = computeAnimPlaySpeed(desired, nodes.playerAnim.clipDurationSec, p)
            updateModelAnimation(nodes.playerModelNode, nodes.playerAnim, desired, dt, playSpeed)
            syncWeaponRig(nodes.playerWeapon, p, materials, totalTime, visible = pVisible && !pParachuting)
        }
    }
    nodes.playerWing?.isVisible = p.alive && pParachuting

    // Bots (skip animating distant or off-camera alive bots; dead bots finish death pose once and freeze)
    for (b in engine.bots) {
        val wrap = nodes.botWraps[b.id] ?: continue
        wrap.isVisible = true
        val animState = nodes.botAnims.getOrPut(b.id) { ActorAnimState() }
        computeBodyDynamics(b, animState, dt)
        val squashY = 1f - animState.landSquash
        val squashXZ = 1f + animState.landSquash * 0.45f
        wrap.position = Position(b.pos.x, b.pos.y, b.pos.z)
        wrap.rotation = Rotation(
            x = animState.leanPitchDeg,
            y = b.yaw * radToDeg,
            z = animState.leanRollDeg
        )
        wrap.scale = Scale(squashXZ, squashY, squashXZ)
        val botNode = nodes.botModelNodes[b.id]
        val culled = b.alive && isAnimCulled(cam.x, cam.y, cam.z, fwdX, fwdY, fwdZ, b.pos, maxAnimDistSq)
        if (culled) {
            if (!animState.pausedByCulling) {
                animState.pausedByCulling = true
                try {
                    botNode?.playingAnimations?.clear()
                } catch (_: Exception) {
                }
            }
            nodes.botWeapons[b.id]?.root?.isVisible = false
        } else {
            if (animState.pausedByCulling) {
                animState.pausedByCulling = false
                animState.current = null
            }
            val desired = resolveFighterAnim(b, animState)
            val playSpeed = computeAnimPlaySpeed(desired, animState.clipDurationSec, b)
            updateModelAnimation(botNode, animState, desired, dt, playSpeed)
            nodes.botWeapons[b.id]?.let { rig ->
                syncWeaponRig(rig, b, materials, totalTime, visible = b.alive)
            }
        }
        nodes.botDownedRings[b.id]?.let { ring ->
            val showRing = b.alive && b.downed
            if (ring.isVisible != showRing) ring.isVisible = showRing
            if (showRing) {
                ring.rotation = Rotation(y = totalTime * 120f)
            }
        }
    }

    // Holograms
    val holos = engine.holograms
    for (i in 0 until MAX_HOLO_SLOTS) {
        val wrap = nodes.holoWraps[i] ?: continue
        if (i < holos.size) {
            val h = holos[i]
            wrap.isVisible = true
            wrap.position = Position(h.pos.x, h.pos.y, h.pos.z)
            wrap.rotation = Rotation(y = h.yaw * radToDeg)
            val holoState = nodes.holoAnims[i]
            val holoNode = nodes.holoModelNodes[i]
            val culled = isAnimCulled(cam.x, cam.y, cam.z, fwdX, fwdY, fwdZ, h.pos, maxAnimDistSq)
            if (culled) {
                if (!holoState.pausedByCulling) {
                    holoState.pausedByCulling = true
                    try {
                        holoNode?.playingAnimations?.clear()
                    } catch (_: Exception) {
                    }
                }
            } else {
                if (holoState.pausedByCulling) {
                    holoState.pausedByCulling = false
                    holoState.current = null
                }
                updateModelAnimation(holoNode, holoState, GlbAnim.IDLE, dt)
            }
        } else {
            wrap.isVisible = false
        }
    }

    // Ambient patrol airship
    val patrolYaw = totalTime * 0.10f
    nodes.patrolAirship?.let { ship ->
        ship.position = Position(cos(patrolYaw) * 28f, 24f, sin(patrolYaw) * 28f)
        ship.rotation = Rotation(y = -patrolYaw * radToDeg)
    }

    // Dropship
    nodes.dropshipWrap?.let { ds ->
        val show = engine.brPhase == BrPhase.DROPSHIP
        ds.isVisible = show
        if (show) {
            val sp = engine.dropshipPos
            ds.position = Position(sp.x, sp.y, sp.z)
        }
    }

    // Safe zone ring
    nodes.safeZoneRing?.let { ring ->
        ring.isVisible = engine.mode.isBattleRoyale
        if (engine.mode.isBattleRoyale) {
            val zr = engine.safeZoneRadius.coerceAtLeast(2f)
            val zc = engine.safeZoneCenter
            ring.position = Position(zc.x, 0.22f, zc.z)
            ring.scale = Scale(zr, 1f, zr)
        }
    }

    // Loot
    var lootIdx = 0
    for (loot in engine.lootItems) {
        if (loot.picked || lootIdx >= MAX_LOOT_NODES) continue
        val bob = sin(totalTime * 3.2f + loot.id) * 0.08f
        nodes.lootBoxes[lootIdx]?.let { box ->
            box.isVisible = true
            box.position = Position(loot.pos.x, if (loot.isChest) 0.45f else 0.36f + bob, loot.pos.z)
            box.rotation = Rotation(y = (totalTime * (if (loot.isChest) 24f else 95f)))
            box.scale = if (loot.isChest) Scale(2.4f, 1.8f, 1.7f) else Scale(1f)
        }
        nodes.lootRings[lootIdx]?.let { ring ->
            ring.isVisible = !loot.isChest
            if (!loot.isChest) {
                ring.position = Position(loot.pos.x, 0.06f, loot.pos.z)
            }
        }
        lootIdx++
    }
    for (i in lootIdx until MAX_LOOT_NODES) {
        nodes.lootBoxes[i]?.isVisible = false
        nodes.lootRings[i]?.isVisible = false
    }

    // Vehicles
    val vehicles = engine.vehicles
    for (i in 0 until MAX_VEHICLE_NODES) {
        val wrap = nodes.vehicleWraps[i] ?: continue
        if (i < vehicles.size) {
            val v = vehicles[i]
            wrap.isVisible = true
            wrap.position = Position(v.pos.x, v.pos.y, v.pos.z)
            wrap.rotation = Rotation(y = v.yaw * radToDeg)
        } else {
            wrap.isVisible = false
        }
    }

    // Gloo walls
    val gloos = engine.glooWalls
    for (i in 0 until MAX_GLOO_NODES) {
        val body = nodes.glooBodies[i] ?: continue
        val top = nodes.glooTops[i] ?: continue
        if (i < gloos.size) {
            val w = gloos[i]
            val h = w.height * w.spawnProgress.coerceIn(0.05f, 1f)
            val yRot = w.yaw * radToDeg
            body.isVisible = true
            body.position = Position(w.cx, h * 0.5f, w.cz)
            body.rotation = Rotation(y = yRot)
            body.scale = Scale(w.width, h, w.thickness * 0.6f)
            top.isVisible = true
            top.position = Position(w.cx, h - 0.08f, w.cz)
            top.rotation = Rotation(y = yRot)
            top.scale = Scale(w.width + 0.08f, 0.14f, w.thickness)
        } else {
            body.isVisible = false
            top.isVisible = false
        }
    }

    // Tracers (3D-pitched along real bullet ray + weapon-colored + life taper + cached material bind)
    val tracers = engine.tracers
    for (i in 0 until MAX_TRACER_NODES) {
        val node = nodes.tracerNodes[i] ?: continue
        if (i < tracers.size) {
            val t = tracers[i]
            val mid = (t.start + t.end) * 0.5f
            val delta = t.end - t.start
            val len = delta.length().coerceAtLeast(0.1f)
            val horiz = sqrt((delta.x * delta.x + delta.z * delta.z).coerceAtLeast(0.0001f))
            val yaw = atan2(delta.x, delta.z) * radToDeg
            val pitch = -atan2(delta.y, horiz) * radToDeg
            val lifeFrac = (t.life / t.maxLife.coerceAtLeast(0.01f)).coerceIn(0.15f, 1f)
            if (!node.isVisible) node.isVisible = true
            val colorKey = t.color and 0xFFFFFFFFL
            if (nodes.tracerLastColors[i] != colorKey) {
                nodes.tracerLastColors[i] = colorKey
                node.materialInstance = materials.unlit(t.color)
            }
            node.position = Position(mid.x, mid.y, mid.z)
            node.rotation = Rotation(x = pitch, y = yaw)
            node.scale = Scale(lifeFrac * 1.15f, lifeFrac * 1.15f, len)
        } else if (node.isVisible) {
            node.isVisible = false
        }
    }

    // Sparks (impact-colored + cached material bind to avoid JNI churn)
    val sparks = engine.particles
    for (i in 0 until MAX_SPARK_NODES) {
        val node = nodes.sparkNodes[i] ?: continue
        if (i < sparks.size) {
            val sp = sparks[i]
            val lifeFrac = (sp.life / sp.maxLife.coerceAtLeast(0.01f)).coerceIn(0.15f, 1f)
            val s = lifeFrac * (sp.size * 5.8f).coerceIn(0.65f, 2.5f)
            if (!node.isVisible) node.isVisible = true
            val colorKey = sp.color and 0xFFFFFFFFL
            if (nodes.sparkLastColors[i] != colorKey) {
                nodes.sparkLastColors[i] = colorKey
                node.materialInstance = materials.unlit(sp.color)
            }
            node.position = Position(sp.pos.x, sp.pos.y, sp.pos.z)
            node.scale = Scale(s)
        } else if (node.isVisible) {
            node.isVisible = false
        }
    }

    // Active zones
    val zones = engine.activeZones
    for (i in 0 until MAX_ZONE_NODES) {
        val node = nodes.zoneRings[i] ?: continue
        if (i < zones.size) {
            val z = zones[i]
            node.isVisible = true
            node.position = Position(z.center.x, 0.08f, z.center.z)
            node.scale = Scale(z.radius.coerceAtLeast(0.5f), 1f, z.radius.coerceAtLeast(0.5f))
        } else {
            node.isVisible = false
        }
    }

    // Map pins
    val pins = engine.mapPins
    for (i in 0 until MAX_PIN_NODES) {
        val beacon = nodes.pinBeacons[i] ?: continue
        val ring = nodes.pinRings[i] ?: continue
        if (i < pins.size) {
            val pin = pins[i]
            beacon.isVisible = true
            beacon.position = Position(pin.x, 5.5f, pin.z)
            ring.isVisible = true
            ring.position = Position(pin.x, 0.12f, pin.z)
        } else {
            beacon.isVisible = false
            ring.isVisible = false
        }
    }
}
