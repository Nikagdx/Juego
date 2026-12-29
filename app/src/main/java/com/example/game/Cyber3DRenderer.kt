package com.example.game

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.data.model.CharacterDef
import com.example.data.model.CharacterId
import com.example.data.model.GraphicsQuality
import com.example.data.model.MapId
import com.example.data.model.PetDef
import com.example.data.model.PetKind
import com.example.data.model.PreviewAnimMode
import com.example.data.model.SkinDef
import com.example.data.model.WeaponCategory
import com.example.data.model.WeaponDef
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * CYBERCLUB ULTRA EVOLUTION 4.0 Hardware-accelerated OpenGL ES 2.0 3D renderer.
 * Features:
 * - Procedural UV-mapped texture atlas (expressive anime faces, heterochromia, pleated skirts,
 *   gothic botanical fabric, lolita lace, and brushed carbon PBR armor).
 * - Sculpted high-poly humanoid meshes (tapered anime chin head, pleated knife skirts, billowing capes,
 *   curved horns, crystal wings, and articulated 5-finger hands).
 * - Dedicated faithful 3D builders for the 4 Cyber-Fantasy heroes (Kuroha, Seraphina/Aetheris,
 *   Noctis/LilithX, Celestia/Lumina) plus upgraded V5/Anime 3.0 skins.
 * - Hemisphere GI + dual-light Blinn-Phong + Fresnel rim shader with exponential distance fog.
 */
class Cyber3DRenderer(
    private val context: Context,
    private val mode: RenderMode,
    private val lobbyBgResId: Int? = null
) : GLSurfaceView.Renderer {

    enum class RenderMode { LOBBY, COMBAT, WEAPON_PREVIEW }

    @Volatile var combatEngine: CombatEngine? = null
    @Volatile var inputProvider: (() -> PlayerInputState)? = null
    @Volatile var onHudSnapshot: ((HudSnapshot) -> Unit)? = null
    @Volatile var onFpsSample: ((Int) -> Unit)? = null
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var shadowsEnabled: Boolean = true
    @Volatile var rainEnabled: Boolean = true

    // Lobby / preview state
    @Volatile var previewCharacter: CharacterDef? = null
    @Volatile var previewSkin: SkinDef? = null
    @Volatile var previewWeapon: WeaponDef? = null
    @Volatile var previewPet: PetDef? = null
    @Volatile var focusPetOnly: Boolean = false
    @Volatile var previewYawOffset: Float = 0f
    @Volatile var previewZoom: Float = 1.0f
    @Volatile var previewAnimMode: PreviewAnimMode = PreviewAnimMode.IDLE
    @Volatile var hideLobbyFloor: Boolean = false
    @Volatile var emotePulse: Float = 0f

    private var program3D = 0
    private var uMvp = 0
    private var uModel = 0
    private var uColor = 0
    private var uEmissive = 0
    private var uSpecular = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCamPos = 0
    private var uTex = 0
    private var uUvScale = 0
    private var aPos = 0
    private var aNormal = 0
    private var aUv = 0

    private var programBg = 0
    private var aBgPos = 0
    private var aBgUv = 0
    private var uBgTex = 0
    private var bgTextureId = 0
    private var bgBuffer: FloatBuffer? = null

    private val textures = CyberTextureAtlas()

    private class MeshBuffer(val vbo: FloatBuffer, val vertexCount: Int)

    private lateinit var cubeMesh: MeshBuffer
    private lateinit var sphereMesh: MeshBuffer
    private lateinit var headMesh: MeshBuffer
    private lateinit var capsuleMesh: MeshBuffer
    private lateinit var limbTaperMesh: MeshBuffer
    private lateinit var flaredSkirtMesh: MeshBuffer
    private lateinit var pleatedSkirtMesh: MeshBuffer
    private lateinit var capeMesh: MeshBuffer
    private lateinit var curvedHornMesh: MeshBuffer
    private lateinit var coneMesh: MeshBuffer
    private lateinit var ringMesh: MeshBuffer

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private class RainDrop(var x: Float, var y: Float, var z: Float, val speed: Float)
    private val rainDrops = List(96) {
        RainDrop(
            x = (Random.nextFloat() * 2f - 1f) * 14f,
            y = Random.nextFloat() * 12f,
            z = (Random.nextFloat() * 2f - 1f) * 12f,
            speed = 11f + Random.nextFloat() * 6f
        )
    }

    private class FloatParticle(var x: Float, var y: Float, var z: Float, val speed: Float, val phase: Float, val cyan: Boolean)
    private val lobbyParticles = List(32) {
        FloatParticle(
            x = (Random.nextFloat() * 2f - 1f) * 4.2f,
            y = Random.nextFloat() * 3.8f,
            z = (Random.nextFloat() * 2f - 1f) * 3.2f,
            speed = 0.25f + Random.nextFloat() * 0.45f,
            phase = Random.nextFloat() * 6.28f,
            cyan = it % 2 == 0
        )
    }

    private var lastFrameNs = System.nanoTime()
    private var hudAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var previewTime = 0f
    private var surfaceWidth = 1280
    private var surfaceHeight = 720

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        cubeMesh = buildCubeMesh()
        sphereMesh = buildSphereMesh(14, 20)
        headMesh = buildAnimeHeadMesh(18, 24)
        capsuleMesh = buildCylinderMesh(16, topRadius = 0.5f, botRadius = 0.5f)
        limbTaperMesh = buildCylinderMesh(16, topRadius = 0.54f, botRadius = 0.40f)
        flaredSkirtMesh = buildCylinderMesh(24, topRadius = 0.26f, botRadius = 0.52f)
        pleatedSkirtMesh = buildPleatedSkirtMesh(28, topRadius = 0.25f, botRadius = 0.50f, pleatAmp = 0.036f)
        capeMesh = buildCapeMesh(16)
        curvedHornMesh = buildCurvedHornMesh(12, 10)
        coneMesh = buildConeMesh(14)
        ringMesh = buildRingMesh(32, 0.80f, 1.0f)

        textures.initAll()
        buildShaders()
        if (lobbyBgResId != null) buildBackgroundQuad(lobbyBgResId)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        previewTime += dt
        if (emotePulse > 0f) emotePulse = (emotePulse - dt * 0.65f).coerceAtLeast(0f)

        fpsAccum += dt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            onFpsSample?.invoke((fpsFrames / fpsAccum).toInt().coerceIn(1, 120))
            fpsAccum = 0f
            fpsFrames = 0
        }

        when (mode) {
            RenderMode.LOBBY -> renderLobbyFrame(dt)
            RenderMode.WEAPON_PREVIEW -> renderWeaponPreviewFrame()
            RenderMode.COMBAT -> renderCombatFrame(dt)
        }
    }

    private fun renderLobbyFrame(dt: Float) {
        GLES20.glClearColor(0.02f, 0.03f, 0.09f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        if (bgTextureId != 0 && bgBuffer != null) drawBackgroundQuad()

        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 38f, aspect, 0.2f, 45f)
        val dist = if (focusPetOnly) 2.55f else (4.65f / previewZoom.coerceIn(0.65f, 1.8f)).coerceIn(2.4f, 6.8f)
        val camSwayX = sin(previewTime * 0.3f) * 0.12f
        val targetY = if (focusPetOnly) 0.42f else 1.06f
        val camPos = Vec3(camSwayX, if (focusPetOnly) 0.72f else 1.38f, dist)
        Matrix.setLookAtM(viewMatrix, 0, camPos.x, camPos.y, camPos.z, 0f, targetY, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        use3DShader(camPos, 0xFF060B1D, if (hideLobbyFloor) 0.006f else 0.015f)

        val charDef = previewCharacter ?: return
        val effectiveSkin = previewSkin
        val accent = effectiveSkin?.neonTrimColor ?: charDef.neonTrimColor

        if (!hideLobbyFloor) {
            drawMesh(cubeMesh, 0f, -0.22f, 0f, 0f, 0f, 24f, 0.08f, 16f, 0xFF050A18, 0.05f, 0.85f, 0.9f, textures.cyberArmorTex, 8f, 8f)
            val towers = listOf(
                Triple(-6.8f, -6.5f, 5.5f), Triple(-4.2f, -8.2f, 7.2f), Triple(-1.8f, -9.5f, 6.2f),
                Triple(2.1f, -9.0f, 7.5f), Triple(4.8f, -7.8f, 5.8f), Triple(7.2f, -6.0f, 6.4f)
            )
            towers.forEachIndexed { i, (tx, tz, h) ->
                val stripColor = if (i % 2 == 0) 0xFF00E5FF else 0xFF9D4EDD
                drawMesh(cubeMesh, tx, h * 0.5f - 0.5f, tz, 0f, 0f, 1.6f, h, 1.6f, 0xFF0B1228, 0.04f, 0.35f, 0.82f, textures.cyberArmorTex, 1f, 4f)
                drawMesh(cubeMesh, tx, h * 0.5f, tz + 0.82f, 0f, 0f, 0.09f, h * 0.85f, 0.05f, stripColor, 0.95f, 0.5f, 0.85f)
            }
            val shipX = ((previewTime * 0.85f) % 18f) - 9f
            drawAirship3D(Vec3(shipX, 4.4f, -11.5f), yaw = 1.57f, scale = 0.42f)
            drawMesh(capsuleMesh, 0f, -0.11f, 0f, 0f, 0f, 2.05f, 0.16f, 2.05f, 0xFF0E1730, 0.10f, 0.85f, 0.96f, textures.cyberArmorTex, 2f, 1f)
        }

        val auraAccent = effectiveSkin?.auraColor ?: accent
        drawMesh(ringMesh, 0f, 0.01f, 0f, previewTime * 0.55f, 0f, 1.24f, 0.028f, 1.24f, auraAccent, 0.98f, 0.7f, 0.88f)
        drawMesh(ringMesh, 0f, 0.02f, 0f, -previewTime * 0.85f, 0f, 0.94f, 0.022f, 0.94f, accent, 0.92f, 0.6f, 0.66f)
        if ((effectiveSkin?.isNewV5 == true || effectiveSkin?.isCyberFantasy4 == true || charDef.isCyberFantasy4) && !focusPetOnly) {
            val pulseScale = 1.34f + sin(previewTime * 3.0f) * 0.08f
            drawMesh(ringMesh, 0f, 0.03f, 0f, previewTime * 1.15f, 0f, pulseScale, 0.018f, pulseScale, auraAccent, 1.0f, 0.9f, 0.45f)
        }
        if (shadowsEnabled) {
            drawMesh(capsuleMesh, 0f, 0.004f, 0f, 0f, 0f, 0.72f, 0.01f, 0.58f, 0xFF02040A, 0.0f, 0.0f, 0.58f)
        }

        // Face forward (+PI) toward the +Z lobby camera so the character's front & anime eyes always greet the player
        val yaw = PI.toFloat() + previewYawOffset + sin(previewTime * 0.35f) * 0.12f
        val pet = previewPet
        if (focusPetOnly && pet != null) {
            drawPet3D(pet, Vec3(0f, 0f, 0f), yaw, previewTime, scale = 1.38f)
        } else {
            val isRunning = previewAnimMode == PreviewAnimMode.RUN
            val isJump = previewAnimMode == PreviewAnimMode.JUMP
            val isVictory = previewAnimMode == PreviewAnimMode.VICTORY || emotePulse > 0f
            val isFire = previewAnimMode == PreviewAnimMode.FIRE
            val isAbility = previewAnimMode == PreviewAnimMode.ABILITY
            val jumpY = if (isJump) kotlin.math.abs(sin(previewTime * 4.5f)) * 0.45f else 0f

            drawHumanoid3D(
                pos = Vec3(0f, jumpY, 0f),
                yaw = yaw,
                charDef = charDef,
                skin = effectiveSkin,
                weapon = if (isFire) previewWeapon else null,
                animPhase = previewTime * (if (isRunning) 9.5f else 2.2f),
                isMoving = isRunning,
                crouching = false,
                sliding = false,
                celebrating = isVictory,
                cloaked = false,
                shieldActive = isAbility,
                overcharge = isAbility || charDef.id == CharacterId.VOLT,
                hitFlash = 0f,
                recoil = if (isFire) kotlin.math.abs(sin(previewTime * 14f)) * 0.7f else 0f,
                muzzle = if (isFire && sin(previewTime * 20f) > 0.4f) 0.9f else 0f,
                sensorHighlight = false,
                openHandsPreview = !isFire
            )

            if (pet != null) {
                val petAngle = yaw + 0.12f
                val petX = 0.88f
                val petZ = 0.24f
                drawMesh(ringMesh, petX, 0.015f, petZ, -previewTime * 1.1f, 0f, 0.36f, 0.018f, 0.36f, pet.accentColor, 0.9f, 0.6f, 0.65f)
                drawPet3D(pet, Vec3(petX, 0f, petZ), petAngle, previewTime, scale = 0.86f)
            }
        }

        for (p in lobbyParticles) {
            p.y += p.speed * dt
            if (p.y > 3.8f) p.y = 0.05f
            val px = p.x + sin(previewTime * 1.2f + p.phase) * 0.15f
            val c = if (p.cyan) accent else 0xFF9D4EDD
            drawMesh(sphereMesh, px, p.y, p.z, 0f, 0f, 0.032f, 0.032f, 0.032f, c, 1.0f, 0.5f, 0.72f)
        }

        if (rainEnabled && graphicsQuality != GraphicsQuality.LOW) {
            val count = if (graphicsQuality == GraphicsQuality.ULTRA) 48 else 28
            for (i in 0 until minOf(count, rainDrops.size)) {
                val r = rainDrops[i]
                r.y -= r.speed * dt
                if (r.y < -0.2f) r.y = 9.5f
                drawMesh(cubeMesh, r.x * 0.55f, r.y, r.z * 0.45f - 1.5f, 0f, 0f, 0.012f, 0.34f, 0.012f, 0xFF7DD3FC, 0.9f, 0.2f, 0.28f)
            }
        }
    }

    private fun renderWeaponPreviewFrame() {
        GLES20.glClearColor(0.058f, 0.051f, 0.102f, 1f) // #0F0D1A matte studio backdrop
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 36f, aspect, 0.1f, 20f)
        val camPos = Vec3(0f, 0.34f, 1.85f)
        Matrix.setLookAtM(viewMatrix, 0, camPos.x, camPos.y, camPos.z, 0f, -0.02f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        use3DShader(camPos, 0xFF0F0D1A, 0.015f)
        val wep = previewWeapon ?: return
        drawMesh(ringMesh, 0f, -0.34f, 0f, previewTime * 0.35f, 0f, 0.92f, 0.022f, 0.92f, 0xFFA855F7, 0.38f, 0.4f, 0.42f)
        drawWeaponMesh(
            pos = Vec3(0f, 0.03f, 0f),
            yaw = previewTime * 0.55f + previewYawOffset,
            pitch = sin(previewTime * 1.1f) * 0.05f,
            weapon = wep,
            scale = 1.62f,
            muzzle = 0f
        )
    }

    private fun projectWorldToScreen(worldPos: Vec3): Pair<Float, Float>? {
        val vec = floatArrayOf(worldPos.x, worldPos.y, worldPos.z, 1f)
        val out = FloatArray(4)
        Matrix.multiplyMV(out, 0, vpMatrix, 0, vec, 0)
        if (out[3] <= 0.08f) return null
        val ndcX = out[0] / out[3]
        val ndcY = out[1] / out[3]
        if (ndcX < -1.05f || ndcX > 1.05f || ndcY < -1.05f || ndcY > 1.05f) return null
        return ((ndcX + 1f) * 0.5f).coerceIn(0.02f, 0.98f) to ((1f - ndcY) * 0.5f).coerceIn(0.04f, 0.94f)
    }

    private fun renderCombatFrame(dt: Float) {
        val engine = combatEngine ?: return
        val input = inputProvider?.invoke() ?: PlayerInputState()
        engine.step(dt, input)

        val map = engine.map
        val fogR = ((map.skyBottomColor shr 16) and 0xFF) / 255f
        val fogG = ((map.skyBottomColor shr 8) and 0xFF) / 255f
        val fogB = (map.skyBottomColor and 0xFF) / 255f
        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, engine.cameraFov, aspect, 0.25f, 180f)
        val cam = engine.cameraPos
        val tgt = engine.cameraTarget
        Matrix.setLookAtM(viewMatrix, 0, cam.x, cam.y, cam.z, tgt.x, tgt.y, tgt.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        hudAccum += dt
        if (hudAccum >= 0.033f) {
            hudAccum = 0f
            val projected = engine.activeDamagePopups.mapNotNull { pop ->
                val xy = projectWorldToScreen(pop.worldPos) ?: return@mapNotNull null
                ProjectedDamagePopup(
                    id = pop.id,
                    normX = xy.first,
                    normY = xy.second,
                    amount = pop.amount,
                    isCrit = pop.isCrit,
                    alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                )
            }
            onHudSnapshot?.invoke(engine.snapshot(projected))
        }

        val fogDensity = when (graphicsQuality) {
            GraphicsQuality.LOW -> 0.022f
            GraphicsQuality.MEDIUM -> 0.015f
            GraphicsQuality.HIGH -> 0.010f
            GraphicsQuality.ULTRA -> 0.008f
        }
        use3DShader(cam, map.fogColor, fogDensity)

        val floorSpec = if (graphicsQuality == GraphicsQuality.LOW) 0.1f else 0.72f
        val floorTex = if (graphicsQuality == GraphicsQuality.LOW) textures.whiteTex else textures.cyberArmorTex
        drawMesh(cubeMesh, 0f, -0.25f, 0f, 0f, 0f, map.halfSize * 2f + 12f, 0.5f, map.halfSize * 2f + 12f, map.floorColor, 0.05f, floorSpec, 1f, floorTex, 26f, 26f)

        val gridStep = when (graphicsQuality) {
            GraphicsQuality.LOW -> 12
            GraphicsQuality.MEDIUM -> 8
            GraphicsQuality.HIGH -> 6
            GraphicsQuality.ULTRA -> 4
        }
        val hs = map.halfSize
        var i = -hs.toInt()
        while (i <= hs.toInt()) {
            drawMesh(cubeMesh, i.toFloat(), 0.008f, 0f, 0f, 0f, 0.06f, 0.01f, hs * 2f, map.gridColor, 0.55f, 0.3f, 0.7f)
            drawMesh(cubeMesh, 0f, 0.008f, i.toFloat(), 0f, 0f, hs * 2f, 0.01f, 0.06f, map.gridColor, 0.55f, 0.3f, 0.7f)
            i += gridStep
        }

        val showTrim = graphicsQuality != GraphicsQuality.LOW
        val blockTex = if (showTrim) textures.cyberArmorTex else textures.whiteTex
        for (block in map.blocks) {
            drawMesh(cubeMesh, block.cx, block.cy, block.cz, 0f, 0f, block.hx * 2f, block.hy * 2f, block.hz * 2f, block.color, 0.07f, 0.42f, 1f, blockTex, 2f, 2f)
            if (showTrim && block.hasNeonTrim) {
                drawMesh(
                    cubeMesh, block.cx, block.maxY - 0.14f, block.cz, 0f, 0f,
                    block.hx * 2f + 0.06f, 0.12f, block.hz * 2f + 0.06f,
                    block.trimColor, 0.94f, 0.5f, 0.95f
                )
                if (graphicsQuality.ordinal >= GraphicsQuality.HIGH.ordinal && block.hy >= 2.2f) {
                    drawMesh(
                        cubeMesh, block.cx + block.hx + 0.02f, block.cy, block.cz + block.hz + 0.02f,
                        0f, 0f, 0.08f, block.hy * 1.9f, 0.08f, block.trimColor, 0.88f, 0.6f, 0.85f
                    )
                }
            }
        }

        val patrolYaw = previewTime * 0.10f
        drawAirship3D(
            pos = Vec3(cos(patrolYaw) * 28f, 24f, sin(patrolYaw) * 28f),
            yaw = -patrolYaw,
            scale = 1.15f
        )

        if (engine.brPhase == com.example.data.model.BrPhase.DROPSHIP) {
            val sp = engine.dropshipPos
            drawMesh(cubeMesh, sp.x, sp.y, sp.z, 0f, 0f, 3.2f, 1.4f, 8.6f, 0xFF1E293B, 0.15f, 0.85f, 1f)
            drawMesh(cubeMesh, sp.x, sp.y - 0.2f, sp.z, 0f, 0f, 11.5f, 0.25f, 2.2f, 0xFF0F172A, 0.2f, 0.75f, 1f)
            drawMesh(cubeMesh, sp.x, sp.y + 0.6f, sp.z - 2.2f, 0f, 0f, 2.4f, 0.55f, 2.2f, 0xFF00E5FF, 0.95f, 0.9f, 0.85f)
            drawMesh(sphereMesh, sp.x - 1.3f, sp.y - 0.2f, sp.z + 4.4f, 0f, 0f, 0.9f, 0.9f, 1.4f, 0xFF9D4EDD, 1.0f, 0.5f, 0.85f)
            drawMesh(sphereMesh, sp.x + 1.3f, sp.y - 0.2f, sp.z + 4.4f, 0f, 0f, 0.9f, 0.9f, 1.4f, 0xFF00E5FF, 1.0f, 0.5f, 0.85f)
        }

        if (engine.mode.isBattleRoyale) {
            val zr = engine.safeZoneRadius.coerceAtLeast(2f)
            val zc = engine.safeZoneCenter
            drawMesh(ringMesh, zc.x, 0.22f, zc.z, previewTime * 0.08f, 0f, zr * 1.12f, 0.4f, zr * 1.12f, 0xFF00E5FF, 0.95f, 0.5f, 0.85f)
            drawMesh(capsuleMesh, zc.x, 7.5f, zc.z, 0f, 0f, zr * 2.0f, 15.0f, zr * 2.0f, 0xFF9D4EDD, 0.75f, 0.1f, 0.10f)
        }

        for (loot in engine.lootItems) {
            if (loot.picked) continue
            val bob = sin(previewTime * 3.2f + loot.id) * 0.08f
            val col = loot.colorHex
            if (loot.isChest) {
                drawMesh(cubeMesh, loot.pos.x, 0.45f + bob * 0.3f, loot.pos.z, previewTime * 0.4f, 0f, 1.25f, 0.82f, 0.85f, 0xFF1E293B, 0.2f, 0.7f, 1f)
                drawMesh(cubeMesh, loot.pos.x, 0.88f + bob * 0.3f, loot.pos.z, previewTime * 0.4f, 0f, 1.32f, 0.14f, 0.92f, 0xFFFFC83D, 0.98f, 0.8f, 0.95f)
            } else {
                drawMesh(cubeMesh, loot.pos.x, 0.36f + bob, loot.pos.z, previewTime * 1.8f, 0f, 0.48f, 0.42f, 0.48f, col, 0.92f, 0.6f, 0.95f)
                drawMesh(ringMesh, loot.pos.x, 0.06f, loot.pos.z, previewTime * 1.2f, 0f, 0.72f, 0.03f, 0.72f, col, 0.9f, 0.5f, 0.65f)
            }
        }

        for (v in engine.vehicles) {
            val c = cos(v.yaw)
            val s = sin(v.yaw)
            drawMesh(cubeMesh, v.pos.x, 0.55f, v.pos.z, v.yaw, 0f, 1.85f, 0.72f, 3.3f, 0xFF141E38, 0.15f, 0.85f, 1f, textures.cyberArmorTex, 2f, 2f)
            drawMesh(cubeMesh, v.pos.x, 1.05f, v.pos.z + 0.15f, v.yaw, 0f, 1.5f, 0.48f, 1.6f, 0xFF00E5FF, 0.85f, 0.9f, 0.62f)
            for (wx in listOf(-0.98f, 0.98f)) {
                for (wz in listOf(-1.05f, 1.05f)) {
                    val px = v.pos.x + wx * c + wz * s
                    val pz = v.pos.z - wx * s + wz * c
                    drawMesh(sphereMesh, px, 0.34f, pz, v.yaw, 0f, 0.38f, 0.68f, 0.68f, 0xFF0B0F1A, 0.1f, 0.5f, 1f)
                }
            }
            drawMesh(cubeMesh, v.pos.x - s * 1.68f, 0.55f, v.pos.z - c * 1.68f, v.yaw, 0f, 1.55f, 0.14f, 0.12f, 0xFFFF2A85, 1.0f, 0.5f, 0.95f)
        }

        val p = engine.player
        val playerSkin = previewSkin
        if (p.alive && engine.brPhase != com.example.data.model.BrPhase.DROPSHIP) {
            drawHumanoid3D(
                pos = p.pos, yaw = p.yaw, charDef = p.character, skin = playerSkin, weapon = p.weapon,
                animPhase = p.animPhase, isMoving = p.vel.lengthSq() > 0.25f, crouching = p.crouching,
                sliding = p.slideTimer > 0f, celebrating = false, cloaked = p.isCloaked,
                shieldActive = p.shield > 0f, overcharge = p.character.id == CharacterId.VOLT && p.abilityActiveSec > 0f,
                hitFlash = p.hitFlash, recoil = p.recoilKick, muzzle = p.muzzleFlash, sensorHighlight = false
            )
            if (engine.brPhase == com.example.data.model.BrPhase.PARACHUTE) {
                val g = com.example.data.model.GameCatalog.glider(engine.selectedGliderId)
                drawMesh(cubeMesh, p.pos.x, p.pos.y + 2.65f, p.pos.z, p.yaw, 0f, 3.8f, 0.16f, 1.75f, g.primaryColor, 0.35f, 0.6f, 0.96f)
                drawMesh(cubeMesh, p.pos.x, p.pos.y + 2.75f, p.pos.z, p.yaw, 0f, 4.0f, 0.09f, 0.22f, g.trimColor, 0.98f, 0.8f, 0.95f)
            }
        }

        for (b in engine.bots) {
            if (!b.alive) continue
            val botSkin = b.skinId?.let { com.example.data.model.GameCatalog.skin(it) }
            drawHumanoid3D(
                pos = b.pos, yaw = b.yaw, charDef = b.character, skin = botSkin, weapon = if (b.isDummy) null else b.weapon,
                animPhase = b.animPhase, isMoving = b.vel.lengthSq() > 0.25f || b.isMovingDummy,
                crouching = b.crouching || b.downed, sliding = b.slideTimer > 0f, celebrating = false, cloaked = false,
                shieldActive = b.isDummy || b.shield > 0f || b.downed, overcharge = false, hitFlash = b.hitFlash,
                recoil = b.recoilKick, muzzle = b.muzzleFlash, sensorHighlight = b.sensorHighlightSec > 0f
            )
            if (b.downed) {
                drawMesh(ringMesh, b.pos.x, 0.08f, b.pos.z, previewTime * 2f, 0f, 1.1f, 0.06f, 1.1f, 0xFFFFC83D, 1.0f, 0.5f, 0.85f)
            }
        }

        for (h in engine.holograms) {
            drawHumanoid3D(
                pos = h.pos, yaw = h.yaw, charDef = h.character, skin = null, weapon = null,
                animPhase = previewTime * 2f, isMoving = false, crouching = false, sliding = false,
                celebrating = false, cloaked = true, shieldActive = true, overcharge = false,
                hitFlash = 0f, recoil = 0f, muzzle = 0f, sensorHighlight = false
            )
        }

        for (z in engine.activeZones) {
            val fade = (z.life / z.maxLife).coerceIn(0.15f, 1f)
            when (z.kind) {
                ZoneKind.PLASMA_DOME -> {
                    drawMesh(sphereMesh, z.center.x, 0.2f, z.center.z, previewTime * 0.3f, 0f, z.radius * 2f, z.radius * 1.4f, z.radius * 2f, z.colorHex, 0.85f, 0.5f, fade * 0.22f)
                    drawMesh(ringMesh, z.center.x, 0.06f, z.center.z, previewTime * 0.6f, 0f, z.radius * 1.05f, 0.08f, z.radius * 1.05f, z.colorHex, 0.95f, 0.5f, fade * 0.72f)
                }
                ZoneKind.TOXIC_CLOUD, ZoneKind.TOXIC_STORM -> {
                    drawMesh(sphereMesh, z.center.x, 1.1f, z.center.z, 0f, 0f, z.radius * 1.9f, 2.4f, z.radius * 1.9f, z.colorHex, 0.65f, 0.1f, fade * 0.26f)
                    drawMesh(ringMesh, z.center.x, 0.06f, z.center.z, -previewTime * 0.5f, 0f, z.radius * 1.02f, 0.07f, z.radius * 1.02f, z.colorHex, 0.92f, 0.4f, fade * 0.7f)
                }
                ZoneKind.GHOST_ZONE -> {
                    drawMesh(capsuleMesh, z.center.x, 1.7f, z.center.z, previewTime * 0.35f, 0f, z.radius * 2f, 3.4f, z.radius * 2f, z.colorHex, 0.8f, 0.3f, fade * 0.20f)
                }
                ZoneKind.QUANTUM_FIELD -> {
                    drawMesh(ringMesh, z.center.x, 0.08f, z.center.z, previewTime * 1.4f, 0f, z.radius * 1.02f, 0.09f, z.radius * 1.02f, z.colorHex, 1.0f, 0.7f, fade * 0.75f)
                    drawMesh(ringMesh, z.center.x, 0.55f, z.center.z, -previewTime * 1.2f, 0f, z.radius * 0.72f, 0.06f, z.radius * 0.72f, 0xFF00E5FF, 0.95f, 0.7f, fade * 0.5f)
                }
                ZoneKind.SENSOR_TRAP -> {
                    drawMesh(ringMesh, z.center.x, 0.06f, z.center.z, previewTime * 2f, 0f, z.radius, 0.06f, z.radius, z.colorHex, 0.95f, 0.5f, 0.65f)
                    drawMesh(coneMesh, z.center.x, 0.22f, z.center.z, 0f, 0f, 0.35f, 0.42f, 0.35f, z.colorHex, 0.95f, 0.6f, 0.92f)
                }
                ZoneKind.BEACON_MARKER -> {
                    drawMesh(capsuleMesh, z.center.x, 4.5f, z.center.z, 0f, 0f, 0.22f, 9f, 0.22f, z.colorHex, 1.0f, 0.5f, fade * 0.58f)
                    drawMesh(ringMesh, z.center.x, 0.08f, z.center.z, previewTime * 1.5f, 0f, 1.6f, 0.08f, 1.6f, z.colorHex, 1.0f, 0.6f, fade * 0.85f)
                }
            }
        }

        for (pin in engine.mapPins) {
            drawMesh(capsuleMesh, pin.x, 5.5f, pin.z, 0f, 0f, 0.14f, 11f, 0.14f, 0xFFFFC83D, 1.0f, 0.5f, 0.55f)
            drawMesh(ringMesh, pin.x, 0.12f, pin.z, previewTime * 2f, 0f, 1.3f, 0.08f, 1.3f, 0xFFFFC83D, 1.0f, 0.5f, 0.85f)
        }

        for (pulse in engine.sensorPulses) {
            val a = (pulse.life / pulse.maxLife).coerceIn(0f, 1f) * 0.72f
            drawMesh(ringMesh, pulse.center.x, 0.06f, pulse.center.z, 0f, 0f, pulse.radius, 0.08f, pulse.radius, pulse.colorHex, 0.95f, 0.6f, a)
        }

        for (w in engine.glooWalls) {
            val h = w.height * w.spawnProgress.coerceIn(0.05f, 1f)
            val wallColor = if (w.hitFlash > 0.2f) 0xFFFFFFFF else 0xFF00E5FF
            val hpRatio = (w.hp / w.maxHp).coerceIn(0.25f, 1f)
            drawMesh(cubeMesh, w.cx, h * 0.5f, w.cz, w.yaw, 0f, w.width, h, w.thickness * 0.6f, wallColor, 0.72f, 0.8f, 0.38f + hpRatio * 0.28f)
            drawMesh(cubeMesh, w.cx, h - 0.08f, w.cz, w.yaw, 0f, w.width + 0.08f, 0.14f, w.thickness, 0xFF80F5FF, 0.95f, 0.6f, 0.88f)
        }

        for (t in engine.tracers) {
            val mid = (t.start + t.end) * 0.5f
            val delta = t.end - t.start
            val len = delta.length()
            val yaw = atan2(delta.x, delta.z)
            val a = (t.life / t.maxLife).coerceIn(0f, 1f)
            drawMesh(cubeMesh, mid.x, mid.y, mid.z, yaw, 0f, 0.055f, 0.055f, len, t.color, 1.0f, 0.4f, a * 0.92f)
        }

        val maxParticles = when (graphicsQuality) {
            GraphicsQuality.LOW -> 20
            GraphicsQuality.MEDIUM -> 45
            GraphicsQuality.HIGH -> 70
            GraphicsQuality.ULTRA -> 90
        }
        val count = minOf(engine.particles.size, maxParticles)
        for (idx in 0 until count) {
            val pt = engine.particles[idx]
            val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawMesh(sphereMesh, pt.pos.x, pt.pos.y, pt.pos.z, 0f, 0f, pt.size * 1.4f, pt.size * 1.4f, pt.size * 1.4f, pt.color, 1.0f, 0.4f, a)
        }

        if (rainEnabled && engine.mapId == MapId.NEON_CITY && graphicsQuality.ordinal >= GraphicsQuality.HIGH.ordinal) {
            val dropCount = if (graphicsQuality == GraphicsQuality.ULTRA) 65 else 38
            for (k in 0 until minOf(dropCount, rainDrops.size)) {
                val r = rainDrops[k]
                r.y -= r.speed * dt
                if (r.y < 0f) r.y = 11f
                drawMesh(cubeMesh, p.pos.x + r.x, r.y, p.pos.z + r.z, 0f, 0f, 0.018f, 0.48f, 0.018f, 0xFF7DD3FC, 0.9f, 0.1f, 0.25f)
            }
        }
    }

    /**
     * Master humanoid dispatcher: routes Cyber-Fantasy 4 heroes/skins to dedicated high-fidelity textured builders,
     * and renders all upgraded V5 / Evolution 3.0 / Classic heroes with natural anime proportions and PBR armor.
     */
    private fun drawHumanoid3D(
        pos: Vec3,
        yaw: Float,
        charDef: CharacterDef,
        skin: SkinDef?,
        weapon: WeaponDef?,
        animPhase: Float,
        isMoving: Boolean,
        crouching: Boolean,
        sliding: Boolean,
        celebrating: Boolean,
        cloaked: Boolean,
        shieldActive: Boolean,
        overcharge: Boolean,
        hitFlash: Float,
        recoil: Float,
        muzzle: Float,
        sensorHighlight: Boolean,
        openHandsPreview: Boolean = false
    ) {
        val effectiveSkin = skin
        val accessory = effectiveSkin?.accessoryTag ?: charDef.accessoryTag
        if (accessory in setOf("CF_KUROHA", "CF_AETHERIS", "CF_LILITHX", "CF_LUMINA")) {
            drawCyberFantasyHero3D(
                variant = accessory,
                pos = pos,
                yaw = yaw,
                charDef = charDef,
                skin = effectiveSkin,
                weapon = weapon,
                animPhase = animPhase,
                isMoving = isMoving,
                crouching = crouching,
                sliding = sliding,
                celebrating = celebrating,
                cloaked = cloaked,
                shieldActive = shieldActive,
                hitFlash = hitFlash,
                recoil = recoil,
                muzzle = muzzle,
                sensorHighlight = sensorHighlight,
                openHandsPreview = openHandsPreview
            )
            return
        }

        val alpha = if (cloaked) 0.28f else 1.0f
        val crouchDrop = if (sliding) 0.45f else if (crouching) 0.28f else 0f
        val breath = sin(animPhase) * (if (isMoving) 0.036f else 0.014f)
        val swing = if (isMoving) sin(animPhase) * 0.42f else 0f
        val bodyBaseY = pos.y - crouchDrop + breath

        val primary = when {
            hitFlash > 0.25f -> 0xFFFFFFFF
            sensorHighlight -> 0xFFFF2A85
            else -> effectiveSkin?.primaryColor ?: charDef.suitPrimaryColor
        }
        val secondary = if (sensorHighlight) 0xFFFF2A85 else (effectiveSkin?.secondaryColor ?: charDef.suitSecondaryColor)
        val trim = when {
            overcharge -> 0xFF7DD3FC
            sensorHighlight -> 0xFFFF2A85
            else -> effectiveSkin?.neonTrimColor ?: charDef.neonTrimColor
        }
        val hairCol = effectiveSkin?.hairColor ?: charDef.hairColor
        val visorCol = effectiveSkin?.visorColor ?: charDef.visorColor
        val emTrim = if (overcharge || sensorHighlight) 1.0f else 0.92f
        val armorTex = if (graphicsQuality != GraphicsQuality.LOW) textures.cyberArmorTex else textures.whiteTex

        val c = cos(yaw)
        val s = sin(yaw)
        fun w(lx: Float, ly: Float, lz: Float): Vec3 =
            Vec3(pos.x + lx * c + lz * s, bodyBaseY + ly, pos.z - lx * s + lz * c)

        // Articulated Cyber Sneakers
        val lFootZ = if (sliding) -0.44f else swing * 0.44f
        val rFootZ = if (sliding) 0.18f else -swing * 0.44f
        val lSole = w(-0.14f, 0.045f, lFootZ - 0.04f)
        val rSole = w(0.14f, 0.045f, rFootZ - 0.04f)
        drawMesh(capsuleMesh, lSole.x, lSole.y, lSole.z, yaw, 0f, 0.18f, 0.07f, 0.29f, 0xFFF1F5F9, 0.12f, 0.68f, alpha)
        drawMesh(capsuleMesh, rSole.x, rSole.y, rSole.z, yaw, 0f, 0.18f, 0.07f, 0.29f, 0xFFF1F5F9, 0.12f, 0.68f, alpha)
        val lToe = w(-0.14f, 0.092f, lFootZ - 0.09f)
        val rToe = w(0.14f, 0.092f, rFootZ - 0.09f)
        drawMesh(sphereMesh, lToe.x, lToe.y, lToe.z, yaw, 0f, 0.17f, 0.11f, 0.23f, trim, 0.55f, 0.72f, alpha)
        drawMesh(sphereMesh, rToe.x, rToe.y, rToe.z, yaw, 0f, 0.17f, 0.11f, 0.23f, trim, 0.55f, 0.72f, alpha)

        // Tapered Legs + Knee Spheres + Thighs
        val lKnee = w(-0.14f, 0.44f, lFootZ * 0.52f - 0.02f)
        val rKnee = w(0.14f, 0.44f, rFootZ * 0.52f - 0.02f)
        val lShin = w(-0.14f, 0.27f, lFootZ * 0.72f)
        val rShin = w(0.14f, 0.27f, rFootZ * 0.72f)
        val lThigh = w(-0.14f, 0.64f, lFootZ * 0.25f)
        val rThigh = w(0.14f, 0.64f, rFootZ * 0.25f)
        drawMesh(limbTaperMesh, lShin.x, lShin.y, lShin.z, yaw, 0f, 0.15f, 0.36f, 0.16f, secondary, 0.06f, 0.48f, alpha, armorTex)
        drawMesh(limbTaperMesh, rShin.x, rShin.y, rShin.z, yaw, 0f, 0.15f, 0.36f, 0.16f, secondary, 0.06f, 0.48f, alpha, armorTex)
        drawMesh(sphereMesh, lKnee.x, lKnee.y, lKnee.z, yaw, 0f, 0.16f, 0.14f, 0.16f, primary, 0.10f, 0.62f, alpha)
        drawMesh(sphereMesh, rKnee.x, rKnee.y, rKnee.z, yaw, 0f, 0.16f, 0.14f, 0.16f, primary, 0.10f, 0.62f, alpha)
        drawMesh(limbTaperMesh, lThigh.x, lThigh.y, lThigh.z, yaw, 0f, 0.19f, 0.38f, 0.20f, secondary, 0.06f, 0.45f, alpha, armorTex)
        drawMesh(limbTaperMesh, rThigh.x, rThigh.y, rThigh.z, yaw, 0f, 0.19f, 0.38f, 0.20f, secondary, 0.06f, 0.45f, alpha, armorTex)

        val lStripe = w(-0.23f, 0.56f, lFootZ * 0.25f)
        val rStripe = w(0.23f, 0.56f, rFootZ * 0.25f)
        drawMesh(capsuleMesh, lStripe.x, lStripe.y, lStripe.z, yaw, 0f, 0.028f, 0.32f, 0.055f, trim, 0.88f, 0.7f, alpha)
        drawMesh(capsuleMesh, rStripe.x, rStripe.y, rStripe.z, yaw, 0f, 0.028f, 0.32f, 0.055f, trim, 0.88f, 0.7f, alpha)

        if (effectiveSkin?.longCoat == true) {
            val lCoat = w(-0.20f, 0.56f, 0.16f + sin(animPhase * 0.5f) * 0.025f)
            val rCoat = w(0.20f, 0.56f, 0.16f - sin(animPhase * 0.5f) * 0.025f)
            drawMesh(capsuleMesh, lCoat.x, lCoat.y, lCoat.z, yaw, 0.08f, 0.24f, 0.74f, 0.09f, primary, 0.12f, 0.55f, alpha, armorTex)
            drawMesh(capsuleMesh, rCoat.x, rCoat.y, rCoat.z, yaw, -0.08f, 0.24f, 0.74f, 0.09f, primary, 0.12f, 0.55f, alpha, armorTex)
            val coatTrim = w(0f, 0.23f, 0.21f)
            drawMesh(cubeMesh, coatTrim.x, coatTrim.y, coatTrim.z, yaw, 0f, 0.56f, 0.04f, 0.04f, trim, 0.94f, 0.8f, alpha)
        }

        // Torso
        val pelvis = w(0f, 0.84f, 0f)
        val waist = w(0f, 1.00f, 0f)
        val chest = w(0f, 1.24f, 0f)
        drawMesh(sphereMesh, pelvis.x, pelvis.y, pelvis.z, yaw, 0f, 0.41f, 0.20f, 0.27f, secondary, 0.08f, 0.55f, alpha, armorTex)
        drawMesh(capsuleMesh, waist.x, waist.y, waist.z, yaw, 0f, 0.33f, 0.28f, 0.23f, primary, 0.10f, 0.62f, alpha, armorTex)
        drawMesh(sphereMesh, chest.x, chest.y, chest.z, yaw, 0f, 0.52f, 0.43f, 0.32f, primary, 0.12f, 0.70f, alpha, armorTex)

        val belt = w(0f, 0.88f, 0f)
        drawMesh(capsuleMesh, belt.x, belt.y, belt.z, yaw, 0f, 0.38f, 0.07f, 0.26f, secondary, 0.10f, 0.7f, alpha)
        val buckle = w(0f, 0.88f, -0.145f)
        drawMesh(cubeMesh, buckle.x, buckle.y, buckle.z, yaw, 0f, 0.11f, 0.055f, 0.03f, trim, 0.92f, 0.85f, alpha)

        if (effectiveSkin?.reactorCore == true) {
            val coreOuter = w(0f, 1.24f, -0.165f)
            val coreInner = w(0f, 1.24f, -0.18f)
            drawMesh(ringMesh, coreOuter.x, coreOuter.y, coreOuter.z, yaw, 1.57f, 0.13f, 0.04f, 0.13f, secondary, 0.4f, 0.9f, alpha)
            drawMesh(sphereMesh, coreInner.x, coreInner.y, coreInner.z, yaw, 0f, 0.13f, 0.13f, 0.06f, trim, 1.0f, 0.95f, alpha)
        } else {
            val lapelL = w(-0.12f, 1.24f, -0.16f)
            val lapelR = w(0.12f, 1.24f, -0.16f)
            val crest = w(0f, 1.30f, -0.168f)
            drawMesh(cubeMesh, lapelL.x, lapelL.y, lapelL.z, yaw, 0.28f, 0.035f, 0.34f, 0.025f, trim, emTrim, 0.85f, alpha)
            drawMesh(cubeMesh, lapelR.x, lapelR.y, lapelR.z, yaw, -0.28f, 0.035f, 0.34f, 0.025f, trim, emTrim, 0.85f, alpha)
            drawMesh(sphereMesh, crest.x, crest.y, crest.z, yaw, 0f, 0.09f, 0.09f, 0.03f, trim, emTrim, 0.95f, alpha)
        }

        val neck = w(0f, 1.50f, 0f)
        drawMesh(capsuleMesh, neck.x, neck.y, neck.z, yaw, 0f, 0.125f, 0.16f, 0.125f, charDef.skinColor, 0.04f, 0.25f, alpha)
        effectiveSkin?.scarfColor?.let { sCol ->
            val collar = w(0f, 1.46f, 0f)
            drawMesh(capsuleMesh, collar.x, collar.y, collar.z, yaw, 0f, 0.34f, 0.11f, 0.30f, sCol, 0.45f, 0.5f, alpha)
            val tail = w(0.14f, 1.28f, 0.20f + swing * 0.12f)
            drawMesh(cubeMesh, tail.x, tail.y, tail.z, yaw, -0.24f, 0.11f, 0.42f, 0.04f, sCol, 0.55f, 0.45f, alpha)
        }

        // Articulated Arms + Sculpted 5-finger Hands
        val armRaise = if (celebrating) 0.42f else 0f
        val lShoulder = w(-0.32f, 1.38f, 0f)
        val rShoulder = w(0.32f, 1.38f, 0f)
        drawMesh(sphereMesh, lShoulder.x, lShoulder.y, lShoulder.z, yaw, 0f, 0.18f, 0.18f, 0.18f, primary, 0.14f, 0.65f, alpha)
        drawMesh(sphereMesh, rShoulder.x, rShoulder.y, rShoulder.z, yaw, 0f, 0.18f, 0.18f, 0.18f, primary, 0.14f, 0.65f, alpha)

        val lUpper = w(-0.35f, 1.22f + armRaise * 0.25f, -swing * 0.18f)
        val rUpper = w(0.35f, 1.22f + armRaise * 0.55f, -0.04f + recoil * 0.08f)
        drawMesh(limbTaperMesh, lUpper.x, lUpper.y, lUpper.z, yaw, 0.08f, 0.135f, 0.30f, 0.135f, primary, 0.10f, 0.55f, alpha, armorTex)
        drawMesh(limbTaperMesh, rUpper.x, rUpper.y, rUpper.z, yaw, -0.08f, 0.135f, 0.30f, 0.135f, primary, 0.10f, 0.55f, alpha, armorTex)

        val lElbow = w(-0.36f, 1.06f + armRaise * 0.35f, -swing * 0.24f)
        val rElbow = w(0.36f, 1.06f + armRaise * 0.72f, -0.08f + recoil * 0.10f)
        drawMesh(sphereMesh, lElbow.x, lElbow.y, lElbow.z, yaw, 0f, 0.125f, 0.125f, 0.125f, trim, 0.72f, 0.8f, alpha)
        drawMesh(sphereMesh, rElbow.x, rElbow.y, rElbow.z, yaw, 0f, 0.125f, 0.125f, 0.125f, trim, 0.72f, 0.8f, alpha)

        val lForearm = w(-0.36f, 0.90f + armRaise * 0.4f, -0.06f - swing * 0.28f)
        val rForearm = w(0.36f, 0.92f + armRaise * 0.9f, -0.14f + recoil * 0.12f)
        drawMesh(limbTaperMesh, lForearm.x, lForearm.y, lForearm.z, yaw, 0.04f, 0.12f, 0.28f, 0.12f, secondary, 0.12f, 0.65f, alpha, armorTex)
        drawMesh(limbTaperMesh, rForearm.x, rForearm.y, rForearm.z, yaw, -0.04f, 0.12f, 0.28f, 0.12f, secondary, 0.12f, 0.65f, alpha, armorTex)

        val lHandPos = w(-0.36f, 0.74f + armRaise * 0.45f, -0.08f - swing * 0.30f)
        val rHandPos = w(0.36f, 0.76f + armRaise * 1.05f, -0.18f + recoil * 0.14f)
        drawArticulatedHand(lHandPos, yaw, -1f, charDef.skinColor, alpha, openSpread = openHandsPreview)
        drawArticulatedHand(rHandPos, yaw, 1f, charDef.skinColor, alpha, openSpread = openHandsPreview)

        if (effectiveSkin?.broadShoulders == true) {
            val lPad = w(-0.39f, 1.43f, 0f)
            val rPad = w(0.39f, 1.43f, 0f)
            drawMesh(sphereMesh, lPad.x, lPad.y, lPad.z, yaw, 0.24f, 0.28f, 0.18f, 0.28f, secondary, 0.18f, 0.88f, alpha, armorTex)
            drawMesh(sphereMesh, rPad.x, rPad.y, rPad.z, yaw, -0.24f, 0.28f, 0.18f, 0.28f, secondary, 0.18f, 0.88f, alpha, armorTex)
            val lLight = w(-0.42f, 1.49f, -0.06f)
            val rLight = w(0.42f, 1.49f, -0.06f)
            drawMesh(cubeMesh, lLight.x, lLight.y, lLight.z, yaw, 0.24f, 0.16f, 0.045f, 0.16f, trim, 1.0f, 0.9f, alpha)
            drawMesh(cubeMesh, rLight.x, rLight.y, rLight.z, yaw, -0.24f, 0.16f, 0.045f, 0.16f, trim, 1.0f, 0.9f, alpha)
        }

        val back = w(0f, 1.22f, 0.19f)
        if (accessory == "CAPE" || accessory == "DEMON_CROWN") {
            drawMesh(capeMesh, back.x, back.y - 0.28f, back.z + 0.06f, yaw, 0f, 0.62f, 1.12f, 0.28f, trim, 0.35f, 0.48f, alpha)
        } else {
            drawMesh(capsuleMesh, back.x, back.y, back.z, yaw, 0f, 0.30f, 0.44f, 0.16f, secondary, 0.14f, 0.7f, alpha, armorTex)
            drawMesh(sphereMesh, back.x, back.y + 0.05f, back.z + 0.08f, yaw, 0f, 0.14f, 0.18f, 0.05f, trim, 0.94f, 0.8f, alpha)
        }

        if (effectiveSkin?.energyWings == true) {
            val flap = sin(previewTime * 2.8f + animPhase * 0.3f) * 0.14f
            val wingSpread = if (accessory == "ANGEL_FINS" || accessory == "HIKARI_HALO" || accessory == "REAPER_WINGS") 0.58f else 0.44f
            val wingH = if (accessory == "REAPER_WINGS") 0.98f else 0.72f
            val lWing = w(-wingSpread, 1.38f, 0.26f)
            val rWing = w(wingSpread, 1.38f, 0.26f)
            drawMesh(cubeMesh, lWing.x, lWing.y, lWing.z, yaw, 0.52f + flap, 0.08f, wingH, 0.24f, trim, 0.96f, 0.9f, alpha * 0.88f)
            drawMesh(cubeMesh, rWing.x, rWing.y, rWing.z, yaw, -0.52f - flap, 0.08f, wingH, 0.24f, trim, 0.96f, 0.9f, alpha * 0.88f)
            val lWingTip = w(-(wingSpread + 0.22f), 1.56f, 0.30f)
            val rWingTip = w(wingSpread + 0.22f, 1.56f, 0.30f)
            drawMesh(coneMesh, lWingTip.x, lWingTip.y, lWingTip.z, yaw, 0.95f + flap, 0.12f, 0.48f, 0.12f, trim, 1.0f, 0.9f, alpha * 0.82f)
            drawMesh(coneMesh, rWingTip.x, rWingTip.y, rWingTip.z, yaw, -0.95f - flap, 0.12f, 0.48f, 0.12f, trim, 1.0f, 0.9f, alpha * 0.82f)
        }

        if (accessory == "KITSUNE_TAILS") {
            val wave = sin(previewTime * 2.4f) * 0.14f
            for (ti in -1..1) {
                val tx = ti * 0.20f
                val tail = w(tx, 0.94f + (if (ti == 0) 0.08f else 0f), 0.30f)
                drawMesh(coneMesh, tail.x, tail.y, tail.z, yaw + ti * 0.35f, -0.85f + wave * ti, 0.18f, 0.62f, 0.18f, 0xFFF8FAFC, 0.55f, 0.5f, alpha)
                val tip = w(tx * 1.45f, 1.12f, 0.46f)
                drawMesh(sphereMesh, tip.x, tip.y, tip.z, yaw, 0f, 0.12f, 0.14f, 0.12f, trim, 0.98f, 0.7f, alpha)
            }
        }

        // Textured Sculpted Anime Head (UV-mapped eyes/lashes/blush + tapered chin)
        val head = w(0f, 1.72f, 0f)
        drawMesh(headMesh, head.x, head.y, head.z, yaw, 0f, 0.36f, 0.40f, 0.35f, 0xFFFFFFFF, 0.08f, 0.22f, alpha, textures.faceDefaultTex)

        // Stylized Layered Anime Hair
        val hairCap = w(0f, 1.81f, 0.02f)
        drawMesh(sphereMesh, hairCap.x, hairCap.y, hairCap.z, yaw, 0f, 0.40f, 0.28f, 0.39f, hairCol, if (effectiveSkin?.isNewV5 == true) 0.18f else 0.08f, 0.52f, alpha)
        val backHair = w(0f, 1.72f, 0.12f)
        drawMesh(capsuleMesh, backHair.x, backHair.y, backHair.z, yaw, 0f, 0.34f, 0.28f, 0.20f, hairCol, 0.10f, 0.45f, alpha)
        for (hx in listOf(-0.14f, -0.04f, 0.06f, 0.15f)) {
            val spike = w(hx, 1.94f, -0.02f)
            drawMesh(coneMesh, spike.x, spike.y, spike.z, yaw, hx * 0.7f, 0.15f, 0.20f, 0.16f, hairCol, if (effectiveSkin?.isNewV5 == true) 0.22f else 0.08f, 0.5f, alpha)
        }
        val bang = w(0f, 1.84f, -0.16f)
        drawMesh(sphereMesh, bang.x, bang.y, bang.z, yaw, 0f, 0.35f, 0.11f, 0.09f, hairCol, 0.14f, 0.5f, alpha)

        when (accessory) {
            "MASK", "SENPAI_DARK" -> {
                val mask = w(0f, 1.63f, -0.12f)
                drawMesh(capsuleMesh, mask.x, mask.y, mask.z, yaw, 0f, 0.35f, 0.14f, 0.20f, if (accessory == "SENPAI_DARK") 0xFF1A0910 else 0xFF0B101D, 0.12f, 0.55f, alpha)
                if (accessory == "SENPAI_DARK") {
                    val mTrim = w(0f, 1.65f, -0.22f)
                    drawMesh(cubeMesh, mTrim.x, mTrim.y, mTrim.z, yaw, 0f, 0.20f, 0.03f, 0.02f, trim, 1.0f, 0.9f, alpha)
                }
            }
            "NEKO_EARS" -> {
                val lEar = w(-0.14f, 2.00f, -0.02f)
                val rEar = w(0.14f, 2.00f, -0.02f)
                drawMesh(coneMesh, lEar.x, lEar.y, lEar.z, yaw, 0.28f, 0.13f, 0.24f, 0.10f, hairCol, 0.25f, 0.6f, alpha)
                drawMesh(coneMesh, rEar.x, rEar.y, rEar.z, yaw, -0.28f, 0.13f, 0.24f, 0.10f, hairCol, 0.25f, 0.6f, alpha)
                val lInner = w(-0.14f, 1.99f, -0.055f)
                val rInner = w(0.14f, 1.99f, -0.055f)
                drawMesh(coneMesh, lInner.x, lInner.y, lInner.z, yaw, 0.28f, 0.07f, 0.15f, 0.05f, trim, 0.98f, 0.8f, alpha)
                drawMesh(coneMesh, rInner.x, rInner.y, rInner.z, yaw, -0.28f, 0.07f, 0.15f, 0.05f, trim, 0.98f, 0.8f, alpha)
            }
            "IZUMI_RIBBON" -> {
                val lTail = w(-0.26f, 1.56f, 0.08f)
                val rTail = w(0.26f, 1.56f, 0.08f)
                drawMesh(coneMesh, lTail.x, lTail.y, lTail.z, yaw, 2.95f, 0.13f, 0.56f, 0.13f, trim, 0.68f, 0.7f, alpha)
                drawMesh(coneMesh, rTail.x, rTail.y, rTail.z, yaw, -2.95f, 0.13f, 0.56f, 0.13f, trim, 0.68f, 0.7f, alpha)
            }
            "KITSUNE_TAILS" -> {
                val fMask = w(0.16f, 1.84f, -0.06f)
                drawMesh(sphereMesh, fMask.x, fMask.y, fMask.z, yaw + 0.35f, 0.2f, 0.18f, 0.18f, 0.10f, 0xFFF8FAFC, 0.35f, 0.7f, alpha)
                val lEar = w(-0.14f, 2.01f, -0.02f)
                val rEar = w(0.14f, 2.01f, -0.02f)
                drawMesh(coneMesh, lEar.x, lEar.y, lEar.z, yaw, 0.22f, 0.12f, 0.26f, 0.10f, trim, 0.9f, 0.7f, alpha)
                drawMesh(coneMesh, rEar.x, rEar.y, rEar.z, yaw, -0.22f, 0.12f, 0.26f, 0.10f, trim, 0.9f, 0.7f, alpha)
            }
            "CROWN", "DEMON_CROWN" -> {
                val crown = w(0f, 1.98f, 0f)
                val col = if (accessory == "DEMON_CROWN") trim else 0xFFFFD84D
                drawMesh(ringMesh, crown.x, crown.y, crown.z, previewTime * 0.8f, 0f, 0.24f, 0.05f, 0.24f, col, 0.95f, 0.9f, alpha)
                if (accessory == "DEMON_CROWN") {
                    val lHorn = w(-0.16f, 2.02f, -0.04f)
                    val rHorn = w(0.16f, 2.02f, -0.04f)
                    drawMesh(curvedHornMesh, lHorn.x, lHorn.y, lHorn.z, yaw, 0.30f, 0.12f, 0.34f, 0.12f, trim, 0.85f, 0.9f, alpha)
                    drawMesh(curvedHornMesh, rHorn.x, rHorn.y, rHorn.z, yaw, -0.30f, -0.12f, 0.34f, 0.12f, trim, 0.85f, 0.9f, alpha)
                }
            }
            "HORNS" -> {
                val lHorn = w(-0.15f, 1.99f, 0f)
                val rHorn = w(0.15f, 1.99f, 0f)
                drawMesh(curvedHornMesh, lHorn.x, lHorn.y, lHorn.z, yaw, 0.25f, 0.11f, 0.30f, 0.11f, trim, 0.92f, 0.85f, alpha)
                drawMesh(curvedHornMesh, rHorn.x, rHorn.y, rHorn.z, yaw, -0.25f, -0.11f, 0.30f, 0.11f, trim, 0.92f, 0.85f, alpha)
            }
            "HOOD", "SHADOW_HOOD" -> {
                val hood = w(0f, 1.79f, 0.09f)
                drawMesh(sphereMesh, hood.x, hood.y, hood.z, yaw, 0f, 0.46f, 0.44f, 0.36f, primary, 0.14f, 0.55f, alpha)
            }
            "HELMET", "GLASSES", "VISOR_TECH" -> {
                val visor = w(0f, 1.74f, -0.18f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.33f, 0.085f, 0.07f, visorCol, 0.96f, 0.95f, alpha * 0.78f)
            }
            "SAKURA_CREST" -> {
                val crest = w(0f, 2.02f, -0.04f)
                drawMesh(coneMesh, crest.x, crest.y, crest.z, yaw, -0.15f, 0.16f, 0.30f, 0.22f, 0xFFFF5FA2, 0.92f, 0.75f, alpha)
                val visor = w(0f, 1.74f, -0.18f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.32f, 0.08f, 0.06f, visorCol, 1.0f, 0.95f, alpha * 0.78f)
            }
            "COAT" -> {
                val collar = w(0f, 1.50f, 0.05f)
                drawMesh(capsuleMesh, collar.x, collar.y, collar.z, yaw, 0f, 0.44f, 0.16f, 0.32f, primary, 0.14f, 0.6f, alpha)
                val visor = w(0f, 1.74f, -0.18f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.32f, 0.07f, 0.05f, visorCol, 0.96f, 0.95f, alpha * 0.78f)
            }
            "ONI_HELMET" -> {
                val helm = w(0f, 1.80f, 0.02f)
                drawMesh(sphereMesh, helm.x, helm.y, helm.z, yaw, 0f, 0.43f, 0.36f, 0.42f, primary, 0.25f, 0.85f, alpha, armorTex)
                val lHorn = w(-0.18f, 2.05f, -0.06f)
                val rHorn = w(0.18f, 2.05f, -0.06f)
                drawMesh(curvedHornMesh, lHorn.x, lHorn.y, lHorn.z, yaw, 0.32f, 0.11f, 0.36f, 0.11f, trim, 1.0f, 0.88f, alpha)
                drawMesh(curvedHornMesh, rHorn.x, rHorn.y, rHorn.z, yaw, -0.32f, -0.11f, 0.36f, 0.11f, trim, 1.0f, 0.88f, alpha)
                val mask = w(0f, 1.63f, -0.15f)
                drawMesh(capsuleMesh, mask.x, mask.y, mask.z, yaw, 0f, 0.35f, 0.13f, 0.14f, secondary, 0.24f, 0.7f, alpha)
            }
            "ANGEL_FINS", "HIKARI_HALO" -> {
                val halo = w(0f, 2.08f, 0.02f)
                drawMesh(ringMesh, halo.x, halo.y, halo.z, previewTime * 1.4f, 0f, 0.32f, 0.028f, 0.32f, trim, 1.0f, 0.95f, alpha)
                val visor = w(0f, 1.74f, -0.18f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.32f, 0.07f, 0.05f, visorCol, 0.96f, 0.95f, alpha * 0.75f)
            }
            "REAPER_WINGS" -> {
                val hood = w(0f, 1.78f, 0.06f)
                drawMesh(sphereMesh, hood.x, hood.y, hood.z, yaw, 0f, 0.44f, 0.40f, 0.38f, primary, 0.20f, 0.65f, alpha)
                val halo = w(0f, 2.06f, 0f)
                drawMesh(ringMesh, halo.x, halo.y, halo.z, -previewTime * 1.1f, 0f, 0.28f, 0.024f, 0.28f, trim, 0.98f, 0.9f, alpha)
            }
            "FROST_PLATE" -> {
                val helm = w(0f, 1.85f, 0f)
                drawMesh(sphereMesh, helm.x, helm.y, helm.z, yaw, 0f, 0.43f, 0.26f, 0.42f, primary, 0.32f, 0.95f, alpha)
                val visor = w(0f, 1.74f, -0.18f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.34f, 0.085f, 0.06f, visorCol, 1.0f, 0.95f, alpha * 0.8f)
            }
            "LIGHTNING_CREST" -> {
                val crest = w(0f, 2.04f, -0.04f)
                drawMesh(coneMesh, crest.x, crest.y, crest.z, yaw, 0f, 0.12f, 0.36f, 0.22f, trim, 1.0f, 0.9f, alpha)
                val lBolt = w(-0.16f, 1.96f, -0.03f)
                val rBolt = w(0.16f, 1.96f, -0.03f)
                drawMesh(coneMesh, lBolt.x, lBolt.y, lBolt.z, yaw, 0.65f, 0.08f, 0.22f, 0.10f, trim, 1.0f, 0.9f, alpha)
                drawMesh(coneMesh, rBolt.x, rBolt.y, rBolt.z, yaw, -0.65f, 0.08f, 0.22f, 0.10f, trim, 1.0f, 0.9f, alpha)
                val visor = w(0f, 1.74f, -0.18f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.33f, 0.08f, 0.05f, visorCol, 1.0f, 0.95f, alpha * 0.78f)
            }
            "SCARF_PACK" -> {
                val goggles = w(0f, 1.76f, -0.18f)
                drawMesh(capsuleMesh, goggles.x, goggles.y, goggles.z, yaw, 0f, 0.34f, 0.085f, 0.06f, visorCol, 0.9f, 0.85f, alpha * 0.78f)
                val hood = w(0f, 1.82f, 0.08f)
                drawMesh(sphereMesh, hood.x, hood.y, hood.z, yaw, 0f, 0.43f, 0.34f, 0.36f, primary, 0.08f, 0.35f, alpha)
            }
            "NINJA_FIN" -> {
                val band = w(0f, 1.82f, 0f)
                drawMesh(ringMesh, band.x, band.y, band.z, yaw, 0f, 0.21f, 0.04f, 0.21f, trim, 1.0f, 0.9f, alpha)
                val lFin = w(-0.22f, 1.86f, 0.08f)
                val rFin = w(0.22f, 1.86f, 0.08f)
                drawMesh(coneMesh, lFin.x, lFin.y, lFin.z, yaw, 0.95f, 0.08f, 0.32f, 0.12f, trim, 0.96f, 0.9f, alpha)
                drawMesh(coneMesh, rFin.x, rFin.y, rFin.z, yaw, -0.95f, 0.08f, 0.32f, 0.12f, trim, 0.96f, 0.9f, alpha)
                val mask = w(0f, 1.63f, -0.14f)
                drawMesh(capsuleMesh, mask.x, mask.y, mask.z, yaw, 0f, 0.34f, 0.13f, 0.14f, secondary, 0.10f, 0.5f, alpha)
            }
            "MECHA_CORE" -> {
                val helm = w(0f, 1.74f, 0f)
                drawMesh(sphereMesh, helm.x, helm.y, helm.z, yaw, 0f, 0.40f, 0.42f, 0.38f, primary, 0.18f, 0.9f, alpha, armorTex)
                val visor = w(0f, 1.75f, -0.19f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.34f, 0.105f, 0.05f, visorCol, 1.0f, 0.95f, alpha * 0.85f)
                val ant = w(0.18f, 2.02f, 0.06f)
                drawMesh(coneMesh, ant.x, ant.y, ant.z, yaw, 0f, 0.05f, 0.28f, 0.05f, trim, 0.95f, 0.9f, alpha)
            }
            "ECLIPSE_CROWN" -> {
                val helm = w(0f, 1.84f, 0f)
                drawMesh(sphereMesh, helm.x, helm.y, helm.z, yaw, 0f, 0.42f, 0.24f, 0.40f, primary, 0.28f, 0.92f, alpha, armorTex)
                for (cx in listOf(-0.14f, 0f, 0.14f)) {
                    val spike = w(cx, 2.04f, -0.06f)
                    drawMesh(coneMesh, spike.x, spike.y, spike.z, yaw, -cx * 0.4f, 0.10f, if (cx == 0f) 0.32f else 0.22f, 0.10f, trim, 1.0f, 0.95f, alpha)
                }
                val visor = w(0f, 1.74f, -0.185f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.33f, 0.08f, 0.05f, visorCol, 1.0f, 0.95f, alpha * 0.82f)
            }
        }

        if (weapon != null) {
            val gunPos = w(0.36f, 0.90f + armRaise * 0.85f, -0.34f + recoil * 0.14f)
            drawWeaponMesh(gunPos, yaw, 0f, weapon, 0.72f, muzzle)
        }

        if (shieldActive) {
            val shieldCenter = w(0f, 1.05f, 0f)
            drawMesh(sphereMesh, shieldCenter.x, shieldCenter.y, shieldCenter.z, yaw + previewTime * 0.4f, 0f, 1.1f, 1.95f, 1.1f, trim, 0.88f, 0.8f, 0.16f)
        }
    }

    /**
     * Dedicated high-fidelity 3D anime character builder for the 4 Cyber-Fantasy heroes:
     * - CF_KUROHA (vtmU4x.png): Navy sweater vest w/ gold trim + pale shirt + red neck bow + pleated gold-stripe skirt + knee socks + loafers + yellow neck halo + Saturn drone + yellow katana.
     * - CF_AETHERIS (iOSFWg.png): Silver-white bob w/ twin cyan crests + translucent cyan LED visor + heterochromatic eyes + cyan halo + crystal wings + cyan katana + V-cut bodysuit + hip criss-cross ribbons + gradient fingerless sleeves w/ wrist/bicep rings + gradient platform boots.
     * - CF_LILITHX (2ND2fH.png): Purple bob + silver clip + curved pink-tipped black horns + puff sleeves + silver filigree indigo gothic dress w/ crimson botanical leaves + dark cape + patterned dark tights + white X-strap platform heels.
     * - CF_LUMINA (ZgNn7P.png): Cream-blonde hair + mint highlight lock + side ponytail + dark spiked crown w/ pink halo + ivory/pink lolita bodice w/ gold buttons & ruffled cuffs + split cream overskirt over pink scalloped floral skirt + gold diamond tassels + deep violet cape + pink thigh-highs w/ gold crosses + pink platform heels + purple crystal staff.
     */
    private fun drawCyberFantasyHero3D(
        variant: String,
        pos: Vec3,
        yaw: Float,
        charDef: CharacterDef,
        skin: SkinDef?,
        weapon: WeaponDef?,
        animPhase: Float,
        isMoving: Boolean,
        crouching: Boolean,
        sliding: Boolean,
        celebrating: Boolean,
        cloaked: Boolean,
        shieldActive: Boolean,
        hitFlash: Float,
        recoil: Float,
        muzzle: Float,
        sensorHighlight: Boolean,
        openHandsPreview: Boolean
    ) {
        val alpha = if (cloaked) 0.28f else 1.0f
        val crouchDrop = if (sliding) 0.44f else if (crouching) 0.26f else 0f
        val breath = sin(animPhase) * (if (isMoving) 0.032f else 0.012f)
        val swing = if (isMoving) sin(animPhase) * 0.40f else 0f
        val baseY = pos.y - crouchDrop + breath

        val tintAll = when {
            hitFlash > 0.25f -> 0xFFFFDDDD
            sensorHighlight -> 0xFFFF66AA
            else -> 0xFFFFFFFF
        }
        val skinCol = when {
            hitFlash > 0.25f -> 0xFFFFFFFF
            variant == "CF_KUROHA" -> 0xFFFADDD0
            variant == "CF_AETHERIS" -> 0xFFFCE0D5
            variant == "CF_LILITHX" -> 0xFFFCDBD0
            else -> 0xFFFCE2D6
        }

        val c = cos(yaw)
        val s = sin(yaw)
        fun w(lx: Float, ly: Float, lz: Float): Vec3 =
            Vec3(pos.x + lx * c + lz * s, baseY + ly, pos.z - lx * s + lz * c)

        val lFootZ = if (sliding) -0.42f else swing * 0.42f
        val rFootZ = if (sliding) 0.16f else -swing * 0.42f

        // --- 1. LEGS, SOCKS, TIGHTS & FOOTWEAR ---
        val lX = -0.105f
        val rX = 0.105f
        val lShoe = w(lX, 0.048f, lFootZ - 0.03f)
        val rShoe = w(rX, 0.048f, rFootZ - 0.03f)
        val lToe = w(lX, 0.055f, lFootZ - 0.085f)
        val rToe = w(rX, 0.055f, rFootZ - 0.085f)
        val lShin = w(lX, 0.28f, lFootZ * 0.72f)
        val rShin = w(rX, 0.28f, rFootZ * 0.72f)
        val lKnee = w(lX, 0.47f, lFootZ * 0.50f - 0.01f)
        val rKnee = w(rX, 0.47f, rFootZ * 0.50f - 0.01f)
        val lThigh = w(lX, 0.68f, lFootZ * 0.24f)
        val rThigh = w(rX, 0.68f, rFootZ * 0.24f)

        when (variant) {
            "CF_KUROHA" -> {
                // Dark brown school loafers
                drawMesh(capsuleMesh, lShoe.x, lShoe.y, lShoe.z, yaw, 0f, 0.12f, 0.075f, 0.23f, 0xFF4A2B1D, 0.05f, 0.65f, alpha)
                drawMesh(capsuleMesh, rShoe.x, rShoe.y, rShoe.z, yaw, 0f, 0.12f, 0.075f, 0.23f, 0xFF4A2B1D, 0.05f, 0.65f, alpha)
                drawMesh(sphereMesh, lToe.x, lToe.y, lToe.z, yaw, 0f, 0.115f, 0.085f, 0.14f, 0xFF5C3726, 0.06f, 0.72f, alpha)
                drawMesh(sphereMesh, rToe.x, rToe.y, rToe.z, yaw, 0f, 0.115f, 0.085f, 0.14f, 0xFF5C3726, 0.06f, 0.72f, alpha)
                // Dark brown-charcoal knee-high socks + fair upper thighs
                drawMesh(limbTaperMesh, lShin.x, lShin.y, lShin.z, yaw, 0f, 0.115f, 0.41f, 0.12f, 0xFF332D32, 0.04f, 0.25f, alpha)
                drawMesh(limbTaperMesh, rShin.x, rShin.y, rShin.z, yaw, 0f, 0.115f, 0.41f, 0.12f, 0xFF332D32, 0.04f, 0.25f, alpha)
                drawMesh(sphereMesh, lKnee.x, lKnee.y, lKnee.z, yaw, 0f, 0.115f, 0.10f, 0.115f, 0xFF332D32, 0.04f, 0.22f, alpha)
                drawMesh(sphereMesh, rKnee.x, rKnee.y, rKnee.z, yaw, 0f, 0.115f, 0.10f, 0.115f, 0xFF332D32, 0.04f, 0.22f, alpha)
                drawMesh(limbTaperMesh, lThigh.x, lThigh.y, lThigh.z, yaw, 0f, 0.145f, 0.39f, 0.15f, skinCol, 0.04f, 0.22f, alpha)
                drawMesh(limbTaperMesh, rThigh.x, rThigh.y, rThigh.z, yaw, 0f, 0.145f, 0.39f, 0.15f, skinCol, 0.04f, 0.22f, alpha)
            }
            "CF_AETHERIS" -> {
                // Gradient cyan-to-indigo platform boots + glowing cyan soles
                drawMesh(cubeMesh, lShoe.x, lShoe.y - 0.01f, lShoe.z, yaw, 0f, 0.11f, 0.06f, 0.21f, 0xFF38BDF8, 0.72f, 0.85f, alpha)
                drawMesh(cubeMesh, rShoe.x, rShoe.y - 0.01f, rShoe.z, yaw, 0f, 0.11f, 0.06f, 0.21f, 0xFF38BDF8, 0.72f, 0.85f, alpha)
                drawMesh(limbTaperMesh, lShin.x, lShin.y, lShin.z, yaw, 0f, 0.115f, 0.42f, 0.12f, 0xFF1E1B5E, 0.12f, 0.82f, alpha)
                drawMesh(limbTaperMesh, rShin.x, rShin.y, rShin.z, yaw, 0f, 0.115f, 0.42f, 0.12f, 0xFF1E1B5E, 0.12f, 0.82f, alpha)
                drawMesh(limbTaperMesh, lKnee.x, lKnee.y + 0.05f, lKnee.z, yaw, 0f, 0.13f, 0.22f, 0.135f, 0xFF0E7490, 0.24f, 0.78f, alpha)
                drawMesh(limbTaperMesh, rKnee.x, rKnee.y + 0.05f, rKnee.z, yaw, 0f, 0.13f, 0.22f, 0.135f, 0xFF0E7490, 0.24f, 0.78f, alpha)
                drawMesh(limbTaperMesh, lThigh.x, lThigh.y + 0.04f, lThigh.z, yaw, 0f, 0.145f, 0.34f, 0.15f, skinCol, 0.04f, 0.24f, alpha)
                drawMesh(limbTaperMesh, rThigh.x, rThigh.y + 0.04f, rThigh.z, yaw, 0f, 0.145f, 0.34f, 0.15f, skinCol, 0.04f, 0.24f, alpha)
                // Diagonal cyber thigh band on viewer's right (character left leg lX)
                val band = w(lX, 0.72f, -0.01f)
                drawMesh(ringMesh, band.x, band.y, band.z, yaw, 0.24f, 0.095f, 0.025f, 0.095f, 0xFF00F6FF, 0.85f, 0.85f, alpha)
            }
            "CF_LILITHX" -> {
                // White X-strap platform heels + patterned dark sheer tights
                drawMesh(cubeMesh, lShoe.x, lShoe.y, lShoe.z, yaw, 0f, 0.105f, 0.08f, 0.19f, 0xFFF8FAFC, 0.15f, 0.78f, alpha)
                drawMesh(cubeMesh, rShoe.x, rShoe.y, rShoe.z, yaw, 0f, 0.105f, 0.08f, 0.19f, 0xFFF8FAFC, 0.15f, 0.78f, alpha)
                val lSoleP = w(lX, 0.018f, lFootZ - 0.03f)
                val rSoleP = w(rX, 0.018f, rFootZ - 0.03f)
                drawMesh(cubeMesh, lSoleP.x, lSoleP.y, lSoleP.z, yaw, 0f, 0.108f, 0.03f, 0.20f, 0xFF1F2248, 0.12f, 0.85f, alpha)
                drawMesh(cubeMesh, rSoleP.x, rSoleP.y, rSoleP.z, yaw, 0f, 0.108f, 0.03f, 0.20f, 0xFF1F2248, 0.12f, 0.85f, alpha)
                drawMesh(limbTaperMesh, lShin.x, lShin.y, lShin.z, yaw, 0f, 0.115f, 0.42f, 0.12f, tintAll, 0.06f, 0.35f, alpha, textures.lilithTightsTex)
                drawMesh(limbTaperMesh, rShin.x, rShin.y, rShin.z, yaw, 0f, 0.115f, 0.42f, 0.12f, tintAll, 0.06f, 0.35f, alpha, textures.lilithTightsTex)
                drawMesh(limbTaperMesh, lThigh.x, lThigh.y, lThigh.z, yaw, 0f, 0.145f, 0.38f, 0.15f, tintAll, 0.06f, 0.35f, alpha, textures.lilithTightsTex)
                drawMesh(limbTaperMesh, rThigh.x, rThigh.y, rThigh.z, yaw, 0f, 0.145f, 0.38f, 0.15f, tintAll, 0.06f, 0.35f, alpha, textures.lilithTightsTex)
            }
            else -> { // CF_LUMINA
                // Pastel pink platform heels + blush-pink thigh-high stockings with gold crosses
                drawMesh(cubeMesh, lShoe.x, lShoe.y, lShoe.z, yaw, 0f, 0.105f, 0.082f, 0.19f, 0xFFF3B8DA, 0.18f, 0.78f, alpha)
                drawMesh(cubeMesh, rShoe.x, rShoe.y, rShoe.z, yaw, 0f, 0.105f, 0.082f, 0.19f, 0xFFF3B8DA, 0.18f, 0.78f, alpha)
                drawMesh(limbTaperMesh, lShin.x, lShin.y, lShin.z, yaw, 0f, 0.115f, 0.42f, 0.12f, tintAll, 0.10f, 0.35f, alpha, textures.luminaStockingsTex)
                drawMesh(limbTaperMesh, rShin.x, rShin.y, rShin.z, yaw, 0f, 0.115f, 0.42f, 0.12f, tintAll, 0.10f, 0.35f, alpha, textures.luminaStockingsTex)
                drawMesh(limbTaperMesh, lThigh.x, lThigh.y - 0.04f, lThigh.z, yaw, 0f, 0.14f, 0.34f, 0.145f, tintAll, 0.10f, 0.35f, alpha, textures.luminaStockingsTex)
                drawMesh(limbTaperMesh, rThigh.x, rThigh.y - 0.04f, rThigh.z, yaw, 0f, 0.14f, 0.34f, 0.145f, tintAll, 0.10f, 0.35f, alpha, textures.luminaStockingsTex)
            }
        }

        // --- 2. TORSO, SKIRT, BODICE, RIBBONS & CAPES ---
        val pelvis = w(0f, 0.88f, 0f)
        val waist = w(0f, 1.04f, 0f)
        val chest = w(0f, 1.24f, 0f)

        when (variant) {
            "CF_KUROHA" -> {
                // Pleated dark navy skirt with gold stripes
                val skirtPos = w(0f, 0.82f, 0f)
                drawMesh(pleatedSkirtMesh, skirtPos.x, skirtPos.y, skirtPos.z, yaw, 0f, 0.46f, 0.30f, 0.42f, tintAll, 0.08f, 0.32f, alpha, textures.kurohaSkirtTex)
                // Navy sweater vest with gold hem & pale shirt V-collar
                drawMesh(capsuleMesh, waist.x, waist.y, waist.z, yaw, 0f, 0.31f, 0.32f, 0.22f, tintAll, 0.08f, 0.28f, alpha, textures.kurohaVestTex)
                drawMesh(sphereMesh, chest.x, chest.y, chest.z, yaw, 0f, 0.39f, 0.34f, 0.26f, tintAll, 0.08f, 0.28f, alpha, textures.kurohaVestTex)
                // Pale blue collar + crisp red neck bow
                val collar = w(0f, 1.43f, -0.02f)
                drawMesh(capsuleMesh, collar.x, collar.y, collar.z, yaw, 0f, 0.24f, 0.08f, 0.18f, 0xFFB8CBF4, 0.12f, 0.3f, alpha)
                val bowCenter = w(0f, 1.37f, -0.145f)
                drawMesh(sphereMesh, bowCenter.x, bowCenter.y, bowCenter.z, yaw, 0f, 0.055f, 0.045f, 0.04f, 0xFFDC2626, 0.22f, 0.4f, alpha)
                val bowL = w(-0.06f, 1.37f, -0.14f)
                val bowR = w(0.06f, 1.37f, -0.14f)
                drawMesh(coneMesh, bowL.x, bowL.y, bowL.z, yaw, 1.57f, 0.065f, 0.10f, 0.03f, 0xFFEF4444, 0.22f, 0.4f, alpha)
                drawMesh(coneMesh, bowR.x, bowR.y, bowR.z, yaw, -1.57f, 0.065f, 0.10f, 0.03f, 0xFFEF4444, 0.22f, 0.4f, alpha)
                // Dark shoulder pauldrons/collar straps under neck halo
                val shBar = w(0f, 1.43f, 0.02f)
                drawMesh(capsuleMesh, shBar.x, shBar.y, shBar.z, yaw, 1.57f, 0.12f, 0.56f, 0.13f, 0xFF1A1D2B, 0.12f, 0.85f, alpha)
                // Glowing golden neck halo ring
                val neckHalo = w(0f, 1.46f, 0f)
                drawMesh(ringMesh, neckHalo.x, neckHalo.y, neckHalo.z, previewTime * 0.9f, 0f, 0.22f, 0.024f, 0.22f, 0xFFFFE033, 1.0f, 0.95f, alpha)
            }
            "CF_AETHERIS" -> {
                // Sleeveless V-cut bodysuit + textured cyan cyber chest chevron
                drawMesh(sphereMesh, pelvis.x, pelvis.y, pelvis.z, yaw, 0f, 0.30f, 0.20f, 0.23f, tintAll, 0.16f, 0.78f, alpha, textures.aetherisSuitTex)
                drawMesh(capsuleMesh, waist.x, waist.y, waist.z, yaw, 0f, 0.26f, 0.32f, 0.20f, tintAll, 0.16f, 0.78f, alpha, textures.aetherisSuitTex)
                drawMesh(sphereMesh, chest.x, chest.y, chest.z, yaw, 0f, 0.35f, 0.33f, 0.24f, tintAll, 0.16f, 0.82f, alpha, textures.aetherisSuitTex)
                val neckStrap = w(0f, 1.44f, 0f)
                drawMesh(capsuleMesh, neckStrap.x, neckStrap.y, neckStrap.z, yaw, 0f, 0.15f, 0.07f, 0.14f, 0xFF1D4ED8, 0.35f, 0.8f, alpha)
                // Iconic floating waist & hip criss-cross ribbons + side tail fins
                val ribL = w(-0.14f, 0.86f, -0.15f)
                val ribR = w(0.14f, 0.86f, -0.15f)
                drawMesh(cubeMesh, ribL.x, ribL.y, ribL.z, yaw, -0.72f, 0.055f, 0.44f, 0.03f, 0xFFBAE6FD, 0.65f, 0.8f, alpha)
                drawMesh(cubeMesh, ribR.x, ribR.y, ribR.z, yaw, 0.72f, 0.055f, 0.44f, 0.03f, 0xFFBAE6FD, 0.65f, 0.8f, alpha)
                val hipFlapL = w(-0.27f, 0.76f, 0.04f)
                val hipFlapR = w(0.27f, 0.76f, 0.04f)
                drawMesh(coneMesh, hipFlapL.x, hipFlapL.y, hipFlapL.z, yaw, 2.85f, 0.13f, 0.44f, 0.06f, 0xFF1E3A8A, 0.40f, 0.82f, alpha)
                drawMesh(coneMesh, hipFlapR.x, hipFlapR.y, hipFlapR.z, yaw, -2.85f, 0.13f, 0.44f, 0.06f, 0xFF1E3A8A, 0.40f, 0.82f, alpha)
            }
            "CF_LILITHX" -> {
                // Flared indigo/violet botanical-print gothic skirt + silver chest filigree bodice + purple waist bow
                val skirtPos = w(0f, 0.78f, 0f)
                drawMesh(flaredSkirtMesh, skirtPos.x, skirtPos.y, skirtPos.z, yaw, 0f, 0.68f, 0.46f, 0.64f, tintAll, 0.10f, 0.48f, alpha, textures.lilithDressTex)
                drawMesh(capsuleMesh, waist.x, waist.y + 0.02f, waist.z, yaw, 0f, 0.27f, 0.28f, 0.21f, tintAll, 0.10f, 0.48f, alpha, textures.lilithDressTex)
                drawMesh(sphereMesh, chest.x, chest.y + 0.01f, chest.z, yaw, 0f, 0.36f, 0.34f, 0.25f, tintAll, 0.12f, 0.52f, alpha, textures.lilithDressTex)
                // Thin purple waist belt & front bow ribbon
                val belt = w(0f, 0.99f, 0f)
                drawMesh(capsuleMesh, belt.x, belt.y, belt.z, yaw, 0f, 0.29f, 0.04f, 0.22f, 0xFF6D28D9, 0.45f, 0.75f, alpha)
                val bow = w(0f, 0.99f, -0.14f)
                drawMesh(sphereMesh, bow.x, bow.y, bow.z, yaw, 0f, 0.06f, 0.04f, 0.04f, 0xFF7C3AED, 0.55f, 0.8f, alpha)
                // Flowing dark gothic cape behind shoulders
                val capePos = w(0f, 0.94f, 0.21f)
                drawMesh(capeMesh, capePos.x, capePos.y, capePos.z, yaw, 0f, 0.92f, 1.16f, 0.34f, 0xFF151626, 0.08f, 0.55f, alpha)
            }
            else -> { // CF_LUMINA
                // Lolita white-pink bodice + pink scalloped floral skirt + split cream gold-buttoned overskirt + hanging diamond tassels + deep violet cape
                val underSkirt = w(0f, 0.67f, 0f)
                drawMesh(pleatedSkirtMesh, underSkirt.x, underSkirt.y, underSkirt.z, yaw, 0f, 0.64f, 0.22f, 0.60f, 0xFFFDF2F8, 0.16f, 0.35f, alpha)
                val pinkSkirt = w(0f, 0.78f, 0f)
                drawMesh(flaredSkirtMesh, pinkSkirt.x, pinkSkirt.y, pinkSkirt.z, yaw, 0f, 0.66f, 0.38f, 0.62f, tintAll, 0.14f, 0.42f, alpha, textures.luminaSkirtTex)
                // Cream split side-overskirt flaps with gold diamond tassels
                val lOverskirt = w(-0.22f, 0.80f, 0.05f)
                val rOverskirt = w(0.22f, 0.80f, 0.05f)
                drawMesh(cubeMesh, lOverskirt.x, lOverskirt.y, lOverskirt.z, yaw, 0.26f, 0.24f, 0.44f, 0.28f, 0xFFFAF0E6, 0.12f, 0.45f, alpha)
                drawMesh(cubeMesh, rOverskirt.x, rOverskirt.y, rOverskirt.z, yaw, -0.26f, 0.24f, 0.44f, 0.28f, 0xFFFAF0E6, 0.12f, 0.45f, alpha)
                val lTassel = w(-0.34f, 0.58f, -0.02f)
                val rTassel = w(0.34f, 0.58f, -0.02f)
                drawMesh(sphereMesh, lTassel.x, lTassel.y, lTassel.z, yaw, 0.78f, 0.055f, 0.075f, 0.04f, 0xFFFBBF24, 0.65f, 0.9f, alpha)
                drawMesh(sphereMesh, rTassel.x, rTassel.y, rTassel.z, yaw, 0.78f, 0.055f, 0.075f, 0.04f, 0xFFFBBF24, 0.65f, 0.9f, alpha)
                // Ivory lolita bodice + violet collar gem
                drawMesh(capsuleMesh, waist.x, waist.y + 0.02f, waist.z, yaw, 0f, 0.27f, 0.30f, 0.21f, tintAll, 0.14f, 0.42f, alpha, textures.luminaBodiceTex)
                drawMesh(sphereMesh, chest.x, chest.y + 0.02f, chest.z, yaw, 0f, 0.36f, 0.33f, 0.25f, tintAll, 0.14f, 0.42f, alpha, textures.luminaBodiceTex)
                val collarGem = w(0f, 1.40f, -0.145f)
                drawMesh(sphereMesh, collarGem.x, collarGem.y, collarGem.z, yaw, 0.78f, 0.055f, 0.07f, 0.04f, 0xFFFBBF24, 0.72f, 0.95f, alpha)
                // Deep indigo-violet cape behind shoulders
                val capePos = w(0f, 0.94f, 0.21f)
                drawMesh(capeMesh, capePos.x, capePos.y, capePos.z, yaw, 0f, 0.92f, 1.15f, 0.34f, 0xFF1E1348, 0.12f, 0.58f, alpha)
            }
        }

        // --- 3. NECK & ARMS (SLEEVES, GLOVES, RINGS & ARTICULATED 5-FINGER HANDS) ---
        val neck = w(0f, 1.50f, 0f)
        drawMesh(capsuleMesh, neck.x, neck.y, neck.z, yaw, 0f, 0.105f, 0.16f, 0.105f, skinCol, 0.04f, 0.22f, alpha)

        // Pose arms gracefully outward (~30 deg) on character preview, or tactical weapon stance during combat
        val armSpread = if (openHandsPreview) 0.52f else 0.18f
        val armRaise = if (celebrating) 0.38f else 0f
        val lSh = w(-0.22f, 1.38f, 0f)
        val rSh = w(0.22f, 1.38f, 0f)
        val lUp = w(-0.28f - armSpread * 0.16f, 1.25f + armRaise * 0.22f, -swing * 0.16f)
        val rUp = w(0.28f + armSpread * 0.16f, 1.25f + armRaise * 0.45f, -0.02f + recoil * 0.06f)
        val lElb = w(-0.34f - armSpread * 0.32f, 1.12f + armRaise * 0.35f, -swing * 0.22f)
        val rElb = w(0.34f + armSpread * 0.32f, 1.12f + armRaise * 0.65f, -0.05f + recoil * 0.08f)
        val lFore = w(-0.40f - armSpread * 0.45f, 0.98f + armRaise * 0.42f, -0.03f - swing * 0.25f)
        val rFore = w(0.40f + armSpread * 0.45f, 0.98f + armRaise * 0.80f, -0.09f + recoil * 0.10f)
        val lHandPos = w(-0.45f - armSpread * 0.56f, 0.86f + armRaise * 0.48f, -0.04f - swing * 0.28f)
        val rHandPos = w(0.45f + armSpread * 0.56f, 0.86f + armRaise * 0.95f, -0.11f + recoil * 0.12f)

        val lTilt = armSpread + 0.18f
        val rTilt = -(armSpread + 0.18f)

        when (variant) {
            "CF_KUROHA" -> {
                // Pale-blue short shirt sleeves + bare slim forearms
                drawMesh(sphereMesh, lSh.x, lSh.y, lSh.z, yaw, 0f, 0.12f, 0.11f, 0.12f, 0xFF9FB4E8, 0.08f, 0.3f, alpha)
                drawMesh(sphereMesh, rSh.x, rSh.y, rSh.z, yaw, 0f, 0.12f, 0.11f, 0.12f, 0xFF9FB4E8, 0.08f, 0.3f, alpha)
                drawMesh(limbTaperMesh, lUp.x, lUp.y, lUp.z, yaw, lTilt, 0.125f, 0.24f, 0.125f, 0xFF9FB4E8, 0.08f, 0.32f, alpha)
                drawMesh(limbTaperMesh, rUp.x, rUp.y, rUp.z, yaw, rTilt, 0.125f, 0.24f, 0.125f, 0xFF9FB4E8, 0.08f, 0.32f, alpha)
                drawMesh(limbTaperMesh, lFore.x, lFore.y, lFore.z, yaw, lTilt, 0.085f, 0.26f, 0.085f, skinCol, 0.04f, 0.22f, alpha)
                drawMesh(limbTaperMesh, rFore.x, rFore.y, rFore.z, yaw, rTilt, 0.085f, 0.26f, 0.085f, skinCol, 0.04f, 0.22f, alpha)
                drawArticulatedHand(lHandPos, yaw, -1f, skinCol, alpha, openSpread = openHandsPreview)
                drawArticulatedHand(rHandPos, yaw, 1f, skinCol, alpha, openSpread = openHandsPreview)
            }
            "CF_AETHERIS" -> {
                // Bare shoulders + cyan-to-navy fingerless long arm sleeves + floating cyan wrist & bicep rings
                drawMesh(sphereMesh, lSh.x, lSh.y, lSh.z, yaw, 0f, 0.095f, 0.095f, 0.095f, skinCol, 0.04f, 0.25f, alpha)
                drawMesh(sphereMesh, rSh.x, rSh.y, rSh.z, yaw, 0f, 0.095f, 0.095f, 0.095f, skinCol, 0.04f, 0.25f, alpha)
                drawMesh(limbTaperMesh, lUp.x, lUp.y, lUp.z, yaw, lTilt, 0.09f, 0.24f, 0.09f, skinCol, 0.04f, 0.25f, alpha)
                drawMesh(limbTaperMesh, rUp.x, rUp.y, rUp.z, yaw, rTilt, 0.09f, 0.24f, 0.09f, skinCol, 0.04f, 0.25f, alpha)
                // Bicep rings
                drawMesh(ringMesh, lElb.x, lElb.y, lElb.z, yaw, lTilt, 0.078f, 0.025f, 0.078f, 0xFF7DD3FC, 0.85f, 0.9f, alpha)
                drawMesh(ringMesh, rElb.x, rElb.y, rElb.z, yaw, rTilt, 0.078f, 0.025f, 0.078f, 0xFF7DD3FC, 0.85f, 0.9f, alpha)
                // Cyan-to-purple fingerless forearm sleeves
                drawMesh(limbTaperMesh, lFore.x, lFore.y, lFore.z, yaw, lTilt, 0.092f, 0.28f, 0.088f, 0xFF1E3A8A, 0.22f, 0.78f, alpha)
                drawMesh(limbTaperMesh, rFore.x, rFore.y, rFore.z, yaw, rTilt, 0.092f, 0.28f, 0.088f, 0xFF1E3A8A, 0.22f, 0.78f, alpha)
                drawMesh(ringMesh, lHandPos.x, lHandPos.y + 0.05f, lHandPos.z, yaw, lTilt, 0.074f, 0.026f, 0.074f, 0xFFBAE6FD, 0.92f, 0.9f, alpha)
                drawMesh(ringMesh, rHandPos.x, rHandPos.y + 0.05f, rHandPos.z, yaw, rTilt, 0.074f, 0.026f, 0.074f, 0xFFBAE6FD, 0.92f, 0.9f, alpha)
                drawArticulatedHand(lHandPos, yaw, -1f, skinCol, alpha, gloveColor = 0xFF1E1B4B, openSpread = openHandsPreview)
                drawArticulatedHand(rHandPos, yaw, 1f, skinCol, alpha, gloveColor = 0xFF1E1B4B, openSpread = openHandsPreview)
            }
            "CF_LILITHX" -> {
                // Dark indigo puff sleeves + flared sleeve cuffs
                drawMesh(sphereMesh, lSh.x, lSh.y, lSh.z, yaw, 0f, 0.14f, 0.13f, 0.14f, 0xFF18182C, 0.08f, 0.48f, alpha)
                drawMesh(sphereMesh, rSh.x, rSh.y, rSh.z, yaw, 0f, 0.14f, 0.13f, 0.14f, 0xFF18182C, 0.08f, 0.48f, alpha)
                drawMesh(sphereMesh, lUp.x, lUp.y, lUp.z, yaw, lTilt, 0.145f, 0.24f, 0.145f, 0xFF282658, 0.10f, 0.50f, alpha)
                drawMesh(sphereMesh, rUp.x, rUp.y, rUp.z, yaw, rTilt, 0.145f, 0.24f, 0.145f, 0xFF282658, 0.10f, 0.50f, alpha)
                drawMesh(sphereMesh, lFore.x, lFore.y, lFore.z, yaw, lTilt, 0.13f, 0.24f, 0.13f, 0xFF333072, 0.12f, 0.52f, alpha)
                drawMesh(sphereMesh, rFore.x, rFore.y, rFore.z, yaw, rTilt, 0.13f, 0.24f, 0.13f, 0xFF333072, 0.12f, 0.52f, alpha)
                drawMesh(coneMesh, lHandPos.x, lHandPos.y + 0.06f, lHandPos.z, yaw, lTilt, 0.14f, 0.10f, 0.14f, 0xFF25245E, 0.16f, 0.6f, alpha)
                drawMesh(coneMesh, rHandPos.x, rHandPos.y + 0.06f, rHandPos.z, yaw, rTilt, 0.14f, 0.10f, 0.14f, 0xFF25245E, 0.16f, 0.6f, alpha)
                drawArticulatedHand(lHandPos, yaw, -1f, skinCol, alpha, openSpread = openHandsPreview)
                drawArticulatedHand(rHandPos, yaw, 1f, skinCol, alpha, openSpread = openHandsPreview)
            }
            else -> { // CF_LUMINA
                // White puff sleeves with pastel pink ruffled cuffs
                drawMesh(sphereMesh, lSh.x, lSh.y, lSh.z, yaw, 0f, 0.14f, 0.13f, 0.14f, 0xFFFDF2F8, 0.14f, 0.42f, alpha)
                drawMesh(sphereMesh, rSh.x, rSh.y, rSh.z, yaw, 0f, 0.14f, 0.13f, 0.14f, 0xFFFDF2F8, 0.14f, 0.42f, alpha)
                drawMesh(sphereMesh, lUp.x, lUp.y, lUp.z, yaw, lTilt, 0.135f, 0.24f, 0.135f, 0xFFFBF0F6, 0.12f, 0.40f, alpha)
                drawMesh(sphereMesh, rUp.x, rUp.y, rUp.z, yaw, rTilt, 0.135f, 0.24f, 0.135f, 0xFFFBF0F6, 0.12f, 0.40f, alpha)
                drawMesh(sphereMesh, lFore.x, lFore.y, lFore.z, yaw, lTilt, 0.135f, 0.24f, 0.135f, 0xFFFBF0F6, 0.12f, 0.40f, alpha)
                drawMesh(sphereMesh, rFore.x, rFore.y, rFore.z, yaw, rTilt, 0.135f, 0.24f, 0.135f, 0xFFFBF0F6, 0.12f, 0.40f, alpha)
                drawMesh(coneMesh, lHandPos.x, lHandPos.y + 0.055f, lHandPos.z, yaw, lTilt, 0.15f, 0.11f, 0.15f, 0xFFF4B6D8, 0.20f, 0.48f, alpha)
                drawMesh(coneMesh, rHandPos.x, rHandPos.y + 0.055f, rHandPos.z, yaw, rTilt, 0.15f, 0.11f, 0.15f, 0xFFF4B6D8, 0.20f, 0.48f, alpha)
                drawArticulatedHand(lHandPos, yaw, -1f, skinCol, alpha, openSpread = openHandsPreview)
                drawArticulatedHand(rHandPos, yaw, 1f, skinCol, alpha, openSpread = openHandsPreview)
            }
        }

        // --- 4. EXPRESSIVE ANIME HEAD, HAIR, HALOS, HORNS, CROWN & VISOR ---
        val head = w(0f, 1.71f, 0f)
        val faceTex = when (variant) {
            "CF_KUROHA" -> textures.faceKurohaTex
            "CF_AETHERIS" -> textures.faceAetherisTex
            "CF_LILITHX" -> textures.faceLilithTex
            else -> textures.faceLuminaTex
        }
        drawMesh(headMesh, head.x, head.y, head.z, yaw, 0f, 0.34f, 0.37f, 0.33f, tintAll, 0.12f, 0.20f, alpha, faceTex)

        when (variant) {
            "CF_KUROHA" -> {
                val hairCol = 0xFF231F4E
                val cap = w(0f, 1.78f, 0.02f)
                drawMesh(sphereMesh, cap.x, cap.y, cap.z, yaw, 0f, 0.38f, 0.28f, 0.37f, hairCol, 0.12f, 0.55f, alpha)
                val bobBack = w(0f, 1.67f, 0.10f)
                drawMesh(capsuleMesh, bobBack.x, bobBack.y, bobBack.z, yaw, 0f, 0.37f, 0.28f, 0.22f, hairCol, 0.10f, 0.48f, alpha)
                // Side framing bob strands + straight bangs
                val lSide = w(-0.165f, 1.67f, -0.05f)
                val rSide = w(0.165f, 1.67f, -0.05f)
                drawMesh(limbTaperMesh, lSide.x, lSide.y, lSide.z, yaw, 0.06f, 0.07f, 0.24f, 0.10f, hairCol, 0.12f, 0.52f, alpha)
                drawMesh(limbTaperMesh, rSide.x, rSide.y, rSide.z, yaw, -0.06f, 0.07f, 0.24f, 0.10f, hairCol, 0.12f, 0.52f, alpha)
                for (bx in listOf(-0.10f, -0.03f, 0.04f, 0.11f)) {
                    val bangLock = w(bx, 1.81f, -0.155f)
                    drawMesh(coneMesh, bangLock.x, bangLock.y, bangLock.z, yaw, 3.14f, 0.08f, 0.15f, 0.06f, hairCol, 0.14f, 0.55f, alpha)
                }
                // Iconic red hairclip on character's left (viewer's right)
                val clip = w(-0.12f, 1.83f, -0.135f)
                drawMesh(cubeMesh, clip.x, clip.y, clip.z, yaw, -0.42f, 0.065f, 0.018f, 0.025f, 0xFFEF4444, 0.65f, 0.85f, alpha)
                // Orbiting black/yellow Saturn drone orb above right shoulder (viewer's left, lx > 0)
                val orbHover = sin(previewTime * 2.5f) * 0.04f
                val orbPos = w(0.32f, 1.72f + orbHover, -0.02f)
                drawMesh(sphereMesh, orbPos.x, orbPos.y, orbPos.z, yaw, 0f, 0.14f, 0.14f, 0.14f, 0xFF0B0E17, 0.12f, 0.90f, alpha)
                drawMesh(sphereMesh, orbPos.x, orbPos.y, orbPos.z - 0.04f, yaw, 0f, 0.06f, 0.06f, 0.06f, 0xFFFFE033, 1.0f, 0.95f, alpha)
                drawMesh(ringMesh, orbPos.x, orbPos.y, orbPos.z, previewTime * 1.6f, 0.25f, 0.14f, 0.016f, 0.14f, 0xFFFFE033, 1.0f, 0.95f, alpha)
                // Diagonal glowing yellow katana on back
                drawBackKatana(baseY, pos, yaw, c, s, bladeColor = 0xFFFFE633, hiltColor = 0xFF0F131E, alpha = alpha)
            }
            "CF_AETHERIS" -> {
                val hairCol = 0xFFECEFF4
                val cap = w(0f, 1.79f, 0.02f)
                drawMesh(sphereMesh, cap.x, cap.y, cap.z, yaw, 0f, 0.38f, 0.28f, 0.37f, hairCol, 0.20f, 0.58f, alpha)
                val bobBack = w(0f, 1.69f, 0.10f)
                drawMesh(capsuleMesh, bobBack.x, bobBack.y, bobBack.z, yaw, 0f, 0.36f, 0.25f, 0.22f, hairCol, 0.18f, 0.52f, alpha)
                for (bx in listOf(-0.11f, -0.04f, 0.04f, 0.11f)) {
                    val bangLock = w(bx, 1.81f, -0.155f)
                    drawMesh(coneMesh, bangLock.x, bangLock.y, bangLock.z, yaw, 3.14f, 0.085f, 0.16f, 0.06f, hairCol, 0.20f, 0.55f, alpha)
                }
                // Twin cyan cyber wing-crests on temples
                val lCrest = w(-0.16f, 1.94f, -0.02f)
                val rCrest = w(0.16f, 1.94f, -0.02f)
                drawMesh(coneMesh, lCrest.x, lCrest.y, lCrest.z, yaw, 0.28f, 0.055f, 0.16f, 0.07f, 0xFF00F6FF, 0.85f, 0.9f, alpha)
                drawMesh(coneMesh, rCrest.x, rCrest.y, rCrest.z, yaw, -0.28f, 0.055f, 0.16f, 0.07f, 0xFF00F6FF, 0.85f, 0.9f, alpha)
                // Translucent glowing cyan LED visor strip across face
                val visor = w(0f, 1.745f, -0.178f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.33f, 0.065f, 0.06f, 0xFF00F6FF, 0.96f, 0.95f, alpha * 0.58f)
                // Floating cyan halo above head
                val halo = w(0f, 2.06f, 0f)
                drawMesh(ringMesh, halo.x, halo.y, halo.z, previewTime * 1.1f, 0f, 0.28f, 0.024f, 0.28f, 0xFF00F6FF, 1.0f, 0.95f, alpha)
                // Crystal cyan multi-fin back wings + cyan katana
                val flap = sin(previewTime * 2.4f) * 0.07f
                for (side in listOf(-1f, 1f)) {
                    val w1 = w(side * 0.42f, 1.48f, 0.22f)
                    val w2 = w(side * 0.52f, 1.32f, 0.24f)
                    drawMesh(coneMesh, w1.x, w1.y, w1.z, yaw, -side * (0.95f + flap), 0.10f, 0.78f, 0.05f, 0xFF00F6FF, 0.96f, 0.95f, alpha * 0.88f)
                    drawMesh(coneMesh, w2.x, w2.y, w2.z, yaw, -side * (1.25f + flap), 0.08f, 0.60f, 0.04f, 0xFF38BDF8, 0.92f, 0.92f, alpha * 0.82f)
                }
                drawBackKatana(baseY, pos, yaw, c, s, bladeColor = 0xFF00F6FF, hiltColor = 0xFF0E131D, alpha = alpha)
            }
            "CF_LILITHX" -> {
                val hairCol = 0xFF421C68
                val cap = w(0f, 1.79f, 0.02f)
                drawMesh(sphereMesh, cap.x, cap.y, cap.z, yaw, 0f, 0.38f, 0.28f, 0.37f, hairCol, 0.14f, 0.56f, alpha)
                val bobBack = w(0f, 1.67f, 0.10f)
                drawMesh(capsuleMesh, bobBack.x, bobBack.y, bobBack.z, yaw, 0f, 0.37f, 0.28f, 0.22f, hairCol, 0.12f, 0.50f, alpha)
                for (bx in listOf(-0.10f, -0.03f, 0.04f, 0.11f)) {
                    val bangLock = w(bx, 1.81f, -0.155f)
                    drawMesh(coneMesh, bangLock.x, bangLock.y, bangLock.z, yaw, 3.14f, 0.08f, 0.15f, 0.06f, hairCol, 0.14f, 0.55f, alpha)
                }
                // Silver hairclip on character's left (viewer's right)
                val clip = w(-0.12f, 1.82f, -0.135f)
                drawMesh(cubeMesh, clip.x, clip.y, clip.z, yaw, -0.4f, 0.06f, 0.018f, 0.025f, 0xFFE2E8F0, 0.55f, 0.92f, alpha)
                // Glossy black curved devil horns with glowing pink tips
                val lHorn = w(-0.14f, 1.92f, -0.01f)
                val rHorn = w(0.14f, 1.92f, -0.01f)
                drawMesh(curvedHornMesh, lHorn.x, lHorn.y, lHorn.z, yaw, 0.22f, 0.10f, 0.28f, 0.10f, 0xFF141320, 0.12f, 0.95f, alpha)
                drawMesh(curvedHornMesh, rHorn.x, rHorn.y, rHorn.z, yaw, -0.22f, -0.10f, 0.28f, 0.10f, 0xFF141320, 0.12f, 0.95f, alpha)
                val lTip = w(-0.16f, 2.16f, -0.01f)
                val rTip = w(0.16f, 2.16f, -0.01f)
                drawMesh(coneMesh, lTip.x, lTip.y, lTip.z, yaw, 0.22f, 0.035f, 0.07f, 0.035f, 0xFFFF66B2, 0.92f, 0.9f, alpha)
                drawMesh(coneMesh, rTip.x, rTip.y, rTip.z, yaw, -0.22f, 0.035f, 0.07f, 0.035f, 0xFFFF66B2, 0.92f, 0.9f, alpha)
            }
            else -> { // CF_LUMINA
                val hairCol = 0xFFF5E6C4
                val cap = w(0f, 1.79f, 0.02f)
                drawMesh(sphereMesh, cap.x, cap.y, cap.z, yaw, 0f, 0.38f, 0.28f, 0.37f, hairCol, 0.16f, 0.50f, alpha)
                val bobBack = w(0f, 1.68f, 0.10f)
                drawMesh(capsuleMesh, bobBack.x, bobBack.y, bobBack.z, yaw, 0f, 0.36f, 0.26f, 0.22f, hairCol, 0.15f, 0.48f, alpha)
                for (bx in listOf(-0.11f, -0.04f, 0.04f, 0.11f)) {
                    val bangLock = w(bx, 1.81f, -0.155f)
                    drawMesh(coneMesh, bangLock.x, bangLock.y, bangLock.z, yaw, 3.14f, 0.082f, 0.15f, 0.06f, hairCol, 0.16f, 0.50f, alpha)
                }
                // High side ponytail on viewer's right (lx < 0) + mint-teal highlight lock
                val pony = w(-0.22f, 1.72f, 0.06f)
                drawMesh(limbTaperMesh, pony.x, pony.y, pony.z, yaw, 0.24f, 0.15f, 0.34f, 0.15f, hairCol, 0.16f, 0.50f, alpha)
                val mintLock = w(-0.17f, 1.68f, -0.02f)
                drawMesh(limbTaperMesh, mintLock.x, mintLock.y, mintLock.z, yaw, 0.14f, 0.045f, 0.34f, 0.045f, 0xFF2DD4BF, 0.32f, 0.6f, alpha)
                // Dark spiked gothic crown + glowing pastel-pink halo
                val crownBase = w(0f, 1.94f, 0f)
                drawMesh(ringMesh, crownBase.x, crownBase.y, crownBase.z, yaw, 0f, 0.19f, 0.03f, 0.19f, 0xFF1F1638, 0.18f, 0.9f, alpha)
                for (cx in listOf(-0.13f, -0.06f, 0f, 0.06f, 0.13f)) {
                    val spk = w(cx, 1.99f, -0.11f)
                    drawMesh(coneMesh, spk.x, spk.y, spk.z, yaw, 0f, 0.035f, 0.095f, 0.035f, 0xFF221840, 0.22f, 0.9f, alpha)
                }
                val pinkHalo = w(0f, 2.04f, 0f)
                drawMesh(ringMesh, pinkHalo.x, pinkHalo.y, pinkHalo.z, previewTime * 1.1f, 0f, 0.25f, 0.024f, 0.25f, 0xFFF9A8D4, 0.98f, 0.92f, alpha)
                // Glowing violet-pink crystal staff diagonally behind back
                val staffShaft = w(-0.08f, 1.46f, 0.20f)
                drawMesh(capsuleMesh, staffShaft.x, staffShaft.y, staffShaft.z, yaw, 0.38f, 0.038f, 1.25f, 0.038f, 0xFF1F163A, 0.18f, 0.85f, alpha)
                val staffRing = w(-0.28f, 2.02f, 0.22f)
                drawMesh(ringMesh, staffRing.x, staffRing.y, staffRing.z, yaw, 1.57f, 0.13f, 0.03f, 0.13f, 0xFF312258, 0.45f, 0.9f, alpha)
                drawMesh(sphereMesh, staffRing.x, staffRing.y, staffRing.z, yaw, 0f, 0.09f, 0.14f, 0.09f, 0xFFF5D0FE, 1.0f, 0.95f, alpha)
            }
        }

        if (weapon != null) {
            val gunPos = w(0.36f, 0.92f + armRaise * 0.85f, -0.34f + recoil * 0.14f)
            drawWeaponMesh(gunPos, yaw, 0f, weapon, 0.70f, muzzle)
        }

        if (shieldActive) {
            val shieldCenter = w(0f, 1.05f, 0f)
            val aura = skin?.auraColor ?: charDef.neonTrimColor
            drawMesh(sphereMesh, shieldCenter.x, shieldCenter.y, shieldCenter.z, yaw + previewTime * 0.4f, 0f, 1.05f, 1.92f, 1.05f, aura, 0.88f, 0.8f, 0.16f)
        }
    }

    private fun drawBackKatana(
        baseY: Float,
        pos: Vec3,
        yaw: Float,
        c: Float,
        s: Float,
        bladeColor: Long,
        hiltColor: Long,
        alpha: Float
    ) {
        fun kb(lx: Float, ly: Float, lz: Float): Vec3 =
            Vec3(pos.x + lx * c + lz * s, baseY + ly, pos.z - lx * s + lz * c)
        val hilt = kb(0.24f, 1.72f, 0.18f)
        drawMesh(capsuleMesh, hilt.x, hilt.y, hilt.z, yaw, -0.52f, 0.045f, 0.34f, 0.045f, hiltColor, 0.18f, 0.85f, alpha)
        val guard = kb(0.14f, 1.56f, 0.18f)
        drawMesh(cubeMesh, guard.x, guard.y, guard.z, yaw, -0.52f, 0.14f, 0.025f, 0.08f, hiltColor, 0.30f, 0.9f, alpha)
        val blade = kb(-0.08f, 1.18f, 0.19f)
        drawMesh(cubeMesh, blade.x, blade.y, blade.z, yaw, -0.52f, 0.055f, 0.96f, 0.022f, bladeColor, 0.98f, 0.95f, alpha)
    }

    private fun drawArticulatedHand(
        handPos: Vec3,
        yaw: Float,
        sideSign: Float,
        skinColor: Long,
        alpha: Float,
        gloveColor: Long? = null,
        openSpread: Boolean
    ) {
        val col = gloveColor ?: skinColor
        drawMesh(sphereMesh, handPos.x, handPos.y, handPos.z, yaw, 0f, 0.072f, 0.080f, 0.045f, col, 0.04f, 0.25f, alpha)
        if (!openSpread && graphicsQuality == GraphicsQuality.LOW) return
        val c = cos(yaw)
        val s = sin(yaw)
        fun offset(lx: Float, ly: Float, lz: Float) =
            Vec3(handPos.x + lx * c + lz * s, handPos.y + ly, handPos.z - lx * s + lz * c)
        // Thumb + 4 delicate fingers fanned slightly outward
        val thumb = offset(-sideSign * 0.036f, -0.015f, -0.018f)
        drawMesh(limbTaperMesh, thumb.x, thumb.y, thumb.z, yaw, sideSign * 0.65f, 0.020f, 0.058f, 0.020f, skinColor, 0.04f, 0.22f, alpha)
        val fingerOffsets = listOf(-0.022f to 0.062f, -0.007f to 0.072f, 0.008f to 0.068f, 0.022f to 0.055f)
        for ((fx, len) in fingerOffsets) {
            val fPos = offset(sideSign * (0.012f + fx), -0.058f, 0f)
            drawMesh(limbTaperMesh, fPos.x, fPos.y, fPos.z, yaw, -sideSign * (0.28f + fx * 3f), 0.016f, len, 0.016f, skinColor, 0.04f, 0.22f, alpha)
        }
    }

    private fun drawPet3D(pet: PetDef, basePos: Vec3, yaw: Float, time: Float, scale: Float) {
        val c = cos(yaw)
        val s = sin(yaw)
        val bob = sin(time * 2.6f) * 0.04f * scale
        fun pw(lx: Float, ly: Float, lz: Float): Vec3 = Vec3(
            basePos.x + (lx * c + lz * s) * scale,
            basePos.y + ly * scale + bob,
            basePos.z + (-lx * s + lz * c) * scale
        )

        when (pet.kind) {
            PetKind.KITSUNE, PetKind.WOLF -> {
                val torso = pw(0f, 0.24f, 0.03f)
                drawMesh(sphereMesh, torso.x, torso.y, torso.z, yaw, 0f, 0.26f * scale, 0.24f * scale, 0.38f * scale, pet.primaryColor, 0.14f, 0.55f, 1f)
                for (lx in listOf(-0.08f, 0.08f)) {
                    for (lz in listOf(-0.10f, 0.10f)) {
                        val leg = pw(lx, 0.09f, lz)
                        drawMesh(capsuleMesh, leg.x, leg.y, leg.z, yaw, 0f, 0.065f * scale, 0.18f * scale, 0.065f * scale, pet.primaryColor, 0.10f, 0.4f, 1f)
                    }
                }
                val head = pw(0f, 0.39f, -0.14f)
                drawMesh(sphereMesh, head.x, head.y, head.z, yaw, 0f, 0.23f * scale, 0.22f * scale, 0.23f * scale, pet.primaryColor, 0.18f, 0.6f, 1f)
                val snout = pw(0f, 0.36f, -0.25f)
                drawMesh(coneMesh, snout.x, snout.y, snout.z, yaw, 0f, 0.10f * scale, 0.12f * scale, 0.10f * scale, pet.secondaryColor, 0.55f, 0.6f, 1f)
                val lEye = pw(-0.055f, 0.41f, -0.245f)
                val rEye = pw(0.055f, 0.41f, -0.245f)
                drawMesh(sphereMesh, lEye.x, lEye.y, lEye.z, yaw, 0f, 0.036f * scale, 0.036f * scale, 0.02f * scale, pet.accentColor, 1.0f, 0.9f, 1f)
                drawMesh(sphereMesh, rEye.x, rEye.y, rEye.z, yaw, 0f, 0.036f * scale, 0.036f * scale, 0.02f * scale, pet.accentColor, 1.0f, 0.9f, 1f)
                val lEar = pw(-0.08f, 0.53f, -0.12f)
                val rEar = pw(0.08f, 0.53f, -0.12f)
                drawMesh(coneMesh, lEar.x, lEar.y, lEar.z, yaw, 0.25f, 0.08f * scale, 0.16f * scale, 0.08f * scale, pet.secondaryColor, 0.85f, 0.7f, 1f)
                drawMesh(coneMesh, rEar.x, rEar.y, rEar.z, yaw, -0.25f, 0.08f * scale, 0.16f * scale, 0.08f * scale, pet.secondaryColor, 0.85f, 0.7f, 1f)
                val tailCount = if (pet.kind == PetKind.KITSUNE) listOf(-1, 0, 1) else listOf(0)
                for (ti in tailCount) {
                    val wag = sin(time * 3.5f + ti) * 0.15f
                    val tPos = pw(ti * 0.09f, 0.32f, 0.24f)
                    drawMesh(coneMesh, tPos.x, tPos.y, tPos.z, yaw + ti * 0.32f + wag, -0.75f, 0.10f * scale, 0.30f * scale, 0.10f * scale, pet.primaryColor, 0.35f, 0.5f, 1f)
                    val tipPos = pw(ti * 0.14f, 0.42f, 0.32f)
                    drawMesh(sphereMesh, tipPos.x, tipPos.y, tipPos.z, yaw, 0f, 0.065f * scale, 0.075f * scale, 0.065f * scale, pet.secondaryColor, 0.96f, 0.8f, 1f)
                }
            }
            PetKind.DRONE -> {
                val center = pw(0f, 0.44f, 0f)
                drawMesh(sphereMesh, center.x, center.y, center.z, yaw, 0f, 0.26f * scale, 0.22f * scale, 0.26f * scale, pet.primaryColor, 0.2f, 0.88f, 1f)
                drawMesh(ringMesh, center.x, center.y, center.z, time * 2.2f, 0.35f, 0.24f * scale, 0.025f * scale, 0.24f * scale, pet.accentColor, 0.98f, 0.9f, 0.9f)
                drawMesh(ringMesh, center.x, center.y, center.z, -time * 1.8f, -0.35f, 0.20f * scale, 0.020f * scale, 0.20f * scale, pet.secondaryColor, 0.95f, 0.9f, 0.85f)
                val eye = pw(0f, 0.44f, -0.13f)
                drawMesh(sphereMesh, eye.x, eye.y, eye.z, yaw, 0f, 0.09f * scale, 0.09f * scale, 0.05f * scale, pet.accentColor, 1.0f, 0.95f, 1f)
            }
            PetKind.ONI -> {
                val body = pw(0f, 0.42f, 0f)
                drawMesh(sphereMesh, body.x, body.y, body.z, yaw, 0f, 0.30f * scale, 0.30f * scale, 0.28f * scale, pet.primaryColor, 0.24f, 0.78f, 1f)
                val lH = pw(-0.10f, 0.59f, -0.02f)
                val rH = pw(0.10f, 0.59f, -0.02f)
                drawMesh(curvedHornMesh, lH.x, lH.y, lH.z, yaw, 0.30f, 0.07f * scale, 0.16f * scale, 0.07f * scale, pet.accentColor, 0.95f, 0.9f, 1f)
                drawMesh(curvedHornMesh, rH.x, rH.y, rH.z, yaw, -0.30f, -0.07f * scale, 0.16f * scale, 0.07f * scale, pet.accentColor, 0.95f, 0.9f, 1f)
                val visor = pw(0f, 0.44f, -0.14f)
                drawMesh(capsuleMesh, visor.x, visor.y, visor.z, yaw, 0f, 0.20f * scale, 0.06f * scale, 0.04f * scale, pet.accentColor, 1.0f, 0.95f, 1f)
            }
        }
    }

    private fun drawAirship3D(pos: Vec3, yaw: Float, scale: Float) {
        drawMesh(sphereMesh, pos.x, pos.y, pos.z, yaw, 0f, 2.2f * scale, 1.6f * scale, 6.4f * scale, 0xFF101935, 0.22f, 0.8f, 0.95f, textures.cyberArmorTex, 3f, 2f)
        drawMesh(cubeMesh, pos.x, pos.y - 0.85f * scale, pos.z, yaw, 0f, 0.75f * scale, 0.48f * scale, 2.8f * scale, 0xFF0A1024, 0.25f, 0.75f, 1f)
        drawMesh(cubeMesh, pos.x, pos.y - 0.45f * scale, pos.z, yaw, 0f, 2.25f * scale, 0.12f * scale, 4.6f * scale, 0xFF00E5FF, 0.96f, 0.9f, 0.95f)
        drawMesh(cubeMesh, pos.x, pos.y + 0.15f * scale, pos.z + 2.9f * scale, yaw, 0f, 2.6f * scale, 0.12f * scale, 1.1f * scale, 0xFF9D4EDD, 0.92f, 0.8f, 0.9f)
    }

    private fun drawWeaponMesh(pos: Vec3, yaw: Float, pitch: Float, weapon: WeaponDef, scale: Float, muzzle: Float) {
        val len = weapon.modelLength * scale
        val c = cos(yaw)
        val s = sin(yaw)
        // Local offset helper along weapon forward axis (-sin(yaw), 0, -cos(yaw)) and up (+Y)
        fun part(
            mesh: MeshBuffer,
            fwd: Float,
            up: Float,
            sx: Float,
            sy: Float,
            sz: Float,
            colorHex: Long,
            emissive: Float = 0.04f,
            specular: Float = 0.55f,
            texId: Int = textures.whiteTex
        ) {
            drawMesh(
                mesh,
                pos.x - s * fwd,
                pos.y + up,
                pos.z - c * fwd,
                yaw,
                0f,
                sx,
                sy,
                sz,
                colorHex,
                emissive,
                specular,
                1f,
                texId
            )
        }

        val gunmetal = 0xFF2B313B
        val steel = 0xFF4F5968
        val polymer = 0xFF14181F
        val darkGrip = 0xFF1E232B
        val woodStock = 0xFF6B452A
        val accent = weapon.accentColor

        when (weapon.category) {
            WeaponCategory.PISTOL -> {
                val u = scale * 0.12f
                // Upper slide
                part(cubeMesh, 0.15f * u, 0.35f * u, 0.48f * u, 0.56f * u, 3.0f * u, gunmetal, 0.06f, 0.72f, textures.cyberArmorTex)
                // Lower frame + rail
                part(cubeMesh, 0.12f * u, -0.05f * u, 0.42f * u, 0.36f * u, 2.75f * u, polymer, 0.03f, 0.45f)
                // Grip
                part(cubeMesh, -0.82f * u, -0.92f * u, 0.40f * u, 1.55f * u, 0.76f * u, darkGrip, 0.03f, 0.35f)
                // Trigger guard
                part(cubeMesh, 0.05f * u, -0.45f * u, 0.24f * u, 0.42f * u, 0.78f * u, polymer, 0.02f, 0.35f)
                // Barrel tip & iron sights
                part(cubeMesh, 1.72f * u, 0.38f * u, 0.24f * u, 0.24f * u, 0.42f * u, steel, 0.08f, 0.85f)
                part(cubeMesh, -1.18f * u, 0.72f * u, 0.34f * u, 0.20f * u, 0.22f * u, steel, 0.08f, 0.8f)
                part(cubeMesh, 1.42f * u, 0.70f * u, 0.16f * u, 0.18f * u, 0.18f * u, accent, 0.7f, 0.8f)
                // Subtle side rail accent
                part(cubeMesh, 0.75f * u, 0.14f * u, 0.52f * u, 0.08f * u, 1.35f * u, accent, 0.45f, 0.75f)
            }

            WeaponCategory.SMG -> {
                val u = scale * 0.115f
                // Compact boxy receiver
                part(cubeMesh, 0.10f * u, 0.22f * u, 0.56f * u, 0.78f * u, 3.1f * u, gunmetal, 0.06f, 0.70f, textures.cyberArmorTex)
                // Folding wire stock
                part(cubeMesh, -2.15f * u, 0.34f * u, 0.16f * u, 0.14f * u, 1.65f * u, steel, 0.05f, 0.75f)
                part(cubeMesh, -2.15f * u, -0.05f * u, 0.16f * u, 0.14f * u, 1.65f * u, steel, 0.05f, 0.75f)
                part(cubeMesh, -2.92f * u, 0.14f * u, 0.24f * u, 0.72f * u, 0.20f * u, polymer, 0.03f, 0.4f)
                // Barrel + perforated shroud
                part(cubeMesh, 2.05f * u, 0.24f * u, 0.34f * u, 0.36f * u, 1.15f * u, steel, 0.08f, 0.82f)
                part(cubeMesh, 2.85f * u, 0.24f * u, 0.20f * u, 0.20f * u, 0.90f * u, gunmetal, 0.08f, 0.85f)
                // Pistol grip + long straight vertical magazine
                part(cubeMesh, -0.95f * u, -0.78f * u, 0.38f * u, 1.35f * u, 0.56f * u, darkGrip, 0.03f, 0.35f)
                part(cubeMesh, 0.75f * u, -1.12f * u, 0.30f * u, 1.98f * u, 0.48f * u, polymer, 0.04f, 0.50f)
                // Top rail & accent sight strip
                part(cubeMesh, 0.15f * u, 0.68f * u, 0.28f * u, 0.14f * u, 2.2f * u, steel, 0.08f, 0.80f)
                part(cubeMesh, 0.15f * u, 0.79f * u, 0.16f * u, 0.08f * u, 1.6f * u, accent, 0.52f, 0.8f)
            }

            WeaponCategory.SHOTGUN -> {
                val u = scale * 0.115f
                // Heavy steel receiver
                part(cubeMesh, -0.15f * u, 0.18f * u, 0.56f * u, 0.72f * u, 2.25f * u, gunmetal, 0.06f, 0.72f, textures.cyberArmorTex)
                // Wood-accented tactical stock
                part(cubeMesh, -2.15f * u, -0.05f * u, 0.44f * u, 0.74f * u, 2.1f * u, woodStock, 0.03f, 0.32f)
                part(cubeMesh, -3.22f * u, -0.16f * u, 0.48f * u, 0.96f * u, 0.28f * u, polymer, 0.03f, 0.35f)
                // Pistol grip under receiver
                part(cubeMesh, -1.18f * u, -0.58f * u, 0.38f * u, 0.95f * u, 0.52f * u, darkGrip, 0.03f, 0.35f)
                // Upper barrel + lower magazine tube
                part(cubeMesh, 2.45f * u, 0.36f * u, 0.32f * u, 0.32f * u, 3.35f * u, steel, 0.08f, 0.84f)
                part(cubeMesh, 2.15f * u, -0.02f * u, 0.26f * u, 0.26f * u, 2.75f * u, gunmetal, 0.06f, 0.75f)
                // Ribbed pump forend
                part(cubeMesh, 1.85f * u, -0.06f * u, 0.56f * u, 0.46f * u, 1.48f * u, polymer, 0.04f, 0.45f)
                // Accent barrel ring & front sight bead
                part(cubeMesh, 3.92f * u, 0.56f * u, 0.14f * u, 0.20f * u, 0.22f * u, accent, 0.65f, 0.8f)
                part(cubeMesh, 0.0f, 0.59f * u, 0.26f * u, 0.10f * u, 1.5f * u, accent, 0.38f, 0.75f)
            }

            WeaponCategory.SNIPER -> {
                val u = scale * 0.11f
                // Skeletonized precision stock with cheek riser
                part(cubeMesh, -2.55f * u, 0.04f * u, 0.40f * u, 0.26f * u, 2.35f * u, polymer, 0.03f, 0.45f)
                part(cubeMesh, -2.65f * u, -0.42f * u, 0.36f * u, 0.24f * u, 2.15f * u, polymer, 0.03f, 0.45f)
                part(cubeMesh, -3.72f * u, -0.18f * u, 0.44f * u, 1.02f * u, 0.32f * u, darkGrip, 0.03f, 0.35f)
                part(cubeMesh, -2.45f * u, 0.26f * u, 0.38f * u, 0.24f * u, 0.92f * u, woodStock, 0.03f, 0.30f)
                // Machined receiver & bolt handle
                part(cubeMesh, -0.15f * u, 0.16f * u, 0.52f * u, 0.68f * u, 2.65f * u, gunmetal, 0.06f, 0.74f, textures.cyberArmorTex)
                part(cubeMesh, -0.95f * u, -0.62f * u, 0.36f * u, 1.05f * u, 0.48f * u, darkGrip, 0.03f, 0.35f)
                // Magazine
                part(cubeMesh, 0.52f * u, -0.78f * u, 0.30f * u, 1.15f * u, 0.68f * u, polymer, 0.04f, 0.50f)
                // Long slim handguard + fluted barrel + muzzle brake
                part(cubeMesh, 2.25f * u, 0.20f * u, 0.42f * u, 0.44f * u, 2.25f * u, polymer, 0.04f, 0.45f)
                part(cubeMesh, 4.15f * u, 0.22f * u, 0.20f * u, 0.20f * u, 2.35f * u, steel, 0.08f, 0.88f)
                part(cubeMesh, 5.38f * u, 0.22f * u, 0.30f * u, 0.32f * u, 0.58f * u, gunmetal, 0.08f, 0.85f)
                // Telescopic scope + dual mount rings + glowing lens trim
                part(cubeMesh, -0.35f * u, 0.66f * u, 0.22f * u, 0.34f * u, 0.22f * u, steel, 0.08f, 0.8f)
                part(cubeMesh, 0.65f * u, 0.66f * u, 0.22f * u, 0.34f * u, 0.22f * u, steel, 0.08f, 0.8f)
                part(cubeMesh, 0.20f * u, 0.92f * u, 0.40f * u, 0.40f * u, 2.15f * u, gunmetal, 0.07f, 0.84f)
                part(cubeMesh, 1.25f * u, 0.92f * u, 0.48f * u, 0.48f * u, 0.38f * u, steel, 0.09f, 0.88f)
                part(cubeMesh, 1.46f * u, 0.92f * u, 0.34f * u, 0.34f * u, 0.08f * u, accent, 0.85f, 0.9f)
            }

            WeaponCategory.SPECIAL -> {
                val u = scale * 0.115f
                // Heavy bullpup launcher / electromagnetic railgun
                part(cubeMesh, -0.85f * u, 0.10f * u, 0.72f * u, 0.95f * u, 2.95f * u, gunmetal, 0.08f, 0.78f, textures.cyberArmorTex)
                part(cubeMesh, -2.55f * u, 0.05f * u, 0.58f * u, 0.92f * u, 0.48f * u, polymer, 0.03f, 0.4f)
                // Dual parallel magnetic rails
                part(cubeMesh, 1.95f * u, 0.42f * u, 0.38f * u, 0.26f * u, 3.05f * u, steel, 0.10f, 0.88f)
                part(cubeMesh, 1.95f * u, -0.18f * u, 0.38f * u, 0.26f * u, 3.05f * u, steel, 0.10f, 0.88f)
                // Glowing core rail channel
                part(cubeMesh, 1.65f * u, 0.12f * u, 0.24f * u, 0.20f * u, 2.85f * u, accent, 0.90f, 0.92f)
                // Rear grip + forward vertical grip
                part(cubeMesh, -0.35f * u, -0.82f * u, 0.38f * u, 1.15f * u, 0.52f * u, darkGrip, 0.03f, 0.35f)
                part(cubeMesh, 1.65f * u, -0.78f * u, 0.30f * u, 0.98f * u, 0.34f * u, polymer, 0.03f, 0.4f)
                // Top optic unit
                part(cubeMesh, -0.25f * u, 0.80f * u, 0.40f * u, 0.44f * u, 1.45f * u, polymer, 0.06f, 0.65f)
            }

            WeaponCategory.MELEE -> {
                val u = scale * 0.12f
                // Wrapped hilt (tsuka)
                part(cubeMesh, -2.0f * u, -0.08f * u, 0.22f * u, 0.30f * u, 1.85f * u, polymer, 0.04f, 0.35f)
                // Round guard (tsuba)
                part(cubeMesh, -0.95f * u, -0.05f * u, 0.64f * u, 0.68f * u, 0.16f * u, gunmetal, 0.08f, 0.88f)
                // Metallic blade spine + glowing cyber edge
                part(cubeMesh, 1.85f * u, 0.02f * u, 0.10f * u, 0.34f * u, 5.45f * u, steel, 0.12f, 0.95f)
                part(cubeMesh, 1.85f * u, -0.14f * u, 0.07f * u, 0.10f * u, 5.38f * u, accent, 0.85f, 0.95f)
            }

            WeaponCategory.GRENADE -> {
                val u = scale * 0.16f
                part(sphereMesh, 0f, -0.05f * u, 0.95f * u, 1.18f * u, 0.95f * u, gunmetal, 0.08f, 0.72f)
                part(cubeMesh, 0f, 0.08f * u, 1.02f * u, 0.16f * u, 1.02f * u, accent, 0.80f, 0.9f)
                part(cubeMesh, 0f, -0.26f * u, 1.02f * u, 0.16f * u, 1.02f * u, accent, 0.80f, 0.9f)
                part(cubeMesh, 0f, 0.68f * u, 0.42f * u, 0.34f * u, 0.42f * u, steel, 0.1f, 0.85f)
                part(cubeMesh, 0.32f * u, 0.56f * u, 0.14f * u, 0.62f * u, 0.16f * u, steel, 0.1f, 0.8f)
            }

            WeaponCategory.ASSAULT_RIFLE -> {
                val u = scale * 0.115f
                // Tactical buttstock + buffer tube
                part(cubeMesh, -2.55f * u, 0.04f * u, 0.34f * u, 0.34f * u, 1.15f * u, steel, 0.06f, 0.78f)
                part(cubeMesh, -3.25f * u, -0.08f * u, 0.44f * u, 1.02f * u, 1.15f * u, polymer, 0.03f, 0.42f)
                // Upper & lower receiver
                part(cubeMesh, -0.35f * u, 0.24f * u, 0.54f * u, 0.52f * u, 2.35f * u, gunmetal, 0.06f, 0.76f, textures.cyberArmorTex)
                part(cubeMesh, -0.30f * u, -0.14f * u, 0.48f * u, 0.36f * u, 2.05f * u, darkGrip, 0.04f, 0.50f)
                // Pistol grip + curved magazine
                part(cubeMesh, -1.12f * u, -0.78f * u, 0.36f * u, 1.18f * u, 0.50f * u, darkGrip, 0.03f, 0.35f)
                part(cubeMesh, 0.48f * u, -0.92f * u, 0.32f * u, 1.48f * u, 0.58f * u, polymer, 0.04f, 0.52f)
                // Ribbed handguard + top rail + carry handle / optic
                part(cubeMesh, 1.75f * u, 0.20f * u, 0.46f * u, 0.48f * u, 1.98f * u, polymer, 0.04f, 0.48f)
                part(cubeMesh, -0.30f * u, 0.66f * u, 0.28f * u, 0.34f * u, 1.55f * u, gunmetal, 0.06f, 0.72f)
                // Front triangle sight post + barrel + muzzle brake
                part(cubeMesh, 2.95f * u, 0.56f * u, 0.16f * u, 0.52f * u, 0.24f * u, steel, 0.08f, 0.85f)
                part(cubeMesh, 3.45f * u, 0.24f * u, 0.20f * u, 0.20f * u, 1.65f * u, steel, 0.08f, 0.88f)
                part(cubeMesh, 4.35f * u, 0.24f * u, 0.26f * u, 0.28f * u, 0.42f * u, gunmetal, 0.08f, 0.85f)
                // Crisp minimal tactical rail trim
                part(cubeMesh, 1.72f * u, 0.46f * u, 0.22f * u, 0.07f * u, 1.62f * u, accent, 0.48f, 0.82f)
            }
        }

        if (muzzle > 0.2f) {
            val fx = pos.x - s * (len * 0.60f)
            val fz = pos.z - c * (len * 0.60f)
            drawMesh(sphereMesh, fx, pos.y + 0.02f * scale, fz, yaw, 0f, 0.24f * scale, 0.24f * scale, 0.28f * scale, 0xFFFFE57F, 1.0f, 0.4f, muzzle * 0.9f)
        }
    }

    private fun drawMesh(
        mesh: MeshBuffer,
        x: Float, y: Float, z: Float,
        yawRad: Float, tiltZRad: Float,
        sx: Float, sy: Float, sz: Float,
        colorHex: Long, emissive: Float, specular: Float, alpha: Float,
        texId: Int = textures.whiteTex,
        uvScaleX: Float = 1f,
        uvScaleY: Float = 1f
    ) {
        mesh.vbo.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 32, mesh.vbo)
        mesh.vbo.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 32, mesh.vbo)
        mesh.vbo.position(6)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 32, mesh.vbo)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform2f(uUvScale, uvScaleX, uvScaleY)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawRad != 0f) Matrix.rotateM(modelMatrix, 0, Math.toDegrees(yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
        if (tiltZRad != 0f) Matrix.rotateM(modelMatrix, 0, Math.toDegrees(tiltZRad.toDouble()).toFloat(), 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val b = (colorHex and 0xFF) / 255f
        GLES20.glUniform4f(uColor, r, g, b, alpha)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uSpecular, specular)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun use3DShader(camPos: Vec3, fogColorHex: Long, fogDensity: Float) {
        GLES20.glUseProgram(program3D)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glUniform3f(
            uFogColor,
            ((fogColorHex shr 16) and 0xFF) / 255f,
            ((fogColorHex shr 8) and 0xFF) / 255f,
            (fogColorHex and 0xFF) / 255f
        )
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform3f(uCamPos, camPos.x, camPos.y, camPos.z)
    }

    private fun drawBackgroundQuad() {
        val buf = bgBuffer ?: return
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(programBg)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bgTextureId)
        GLES20.glUniform1i(uBgTex, 0)
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aBgPos)
        GLES20.glVertexAttribPointer(aBgPos, 2, GLES20.GL_FLOAT, false, 16, buf)
        buf.position(2)
        GLES20.glEnableVertexAttribArray(aBgUv)
        GLES20.glVertexAttribPointer(aBgUv, 2, GLES20.GL_FLOAT, false, 16, buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(aBgPos)
        GLES20.glDisableVertexAttribArray(aBgUv)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun buildShaders() {
        val vs3D = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val fs3D = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform float uSpecular;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            uniform sampler2D uTex;
            uniform vec2 uUvScale;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            varying vec2 vUv;
            void main() {
                vec4 texel = texture2D(uTex, vUv * uUvScale);
                vec3 albedo = uColor.rgb * texel.rgb;
                vec3 n = normalize(vNormal);
                vec3 viewDir = normalize(uCamPos - vWorldPos);
                vec3 keyDir = normalize(vec3(0.42, 0.85, 0.55));
                vec3 fillDir = normalize(vec3(-0.65, 0.38, -0.55));
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.28, 0.24, 0.38), vec3(0.58, 0.64, 0.78), hemi);
                float diff = max(dot(n, keyDir), 0.0);
                float fill = max(dot(n, fillDir), 0.0) * 0.35;
                vec3 halfVec = normalize(keyDir + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0), 28.0) * uSpecular * 0.55;
                float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 2.8) * 0.36 * uSpecular;
                vec3 lit = albedo * (ambient * 0.88 + diff * 0.62)
                         + vec3(0.42, 0.28, 0.88) * fill * 0.55
                         + vec3(0.25, 0.86, 1.0) * fresnel * (1.0 - uEmissive * 0.5)
                         + vec3(0.92, 0.96, 1.0) * spec;
                vec3 finalRgb = mix(lit, albedo, uEmissive);
                float dist = length(vWorldPos - uCamPos);
                float fog = clamp(1.0 - exp(-uFogDensity * uFogDensity * dist * dist), 0.0, 0.90);
                finalRgb = mix(finalRgb, uFogColor, fog);
                gl_FragColor = vec4(finalRgb, uColor.a * texel.a);
            }
        """.trimIndent()

        program3D = linkProgram(vs3D, fs3D)
        uMvp = GLES20.glGetUniformLocation(program3D, "uMvp")
        uModel = GLES20.glGetUniformLocation(program3D, "uModel")
        uColor = GLES20.glGetUniformLocation(program3D, "uColor")
        uEmissive = GLES20.glGetUniformLocation(program3D, "uEmissive")
        uSpecular = GLES20.glGetUniformLocation(program3D, "uSpecular")
        uFogColor = GLES20.glGetUniformLocation(program3D, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program3D, "uFogDensity")
        uCamPos = GLES20.glGetUniformLocation(program3D, "uCamPos")
        uTex = GLES20.glGetUniformLocation(program3D, "uTex")
        uUvScale = GLES20.glGetUniformLocation(program3D, "uUvScale")
        aPos = GLES20.glGetAttribLocation(program3D, "aPos")
        aNormal = GLES20.glGetAttribLocation(program3D, "aNormal")
        aUv = GLES20.glGetAttribLocation(program3D, "aUv")

        val vsBg = """
            attribute vec2 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = vec4(aPos, 0.999, 1.0);
            }
        """.trimIndent()
        val fsBg = """
            precision mediump float;
            uniform sampler2D uTex;
            varying vec2 vUv;
            void main() {
                vec3 tex = texture2D(uTex, vUv).rgb;
                gl_FragColor = vec4(tex * 0.72, 1.0);
            }
        """.trimIndent()
        programBg = linkProgram(vsBg, fsBg)
        aBgPos = GLES20.glGetAttribLocation(programBg, "aPos")
        aBgUv = GLES20.glGetAttribLocation(programBg, "aUv")
        uBgTex = GLES20.glGetUniformLocation(programBg, "uTex")
    }

    private fun buildBackgroundQuad(resId: Int) {
        val quad = floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f)
        bgBuffer = ByteBuffer.allocateDirect(quad.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(quad)
            position(0)
        }
        val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        bgTextureId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, bgTextureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
    }

    private fun toMeshBuffer(verts: List<Float>): MeshBuffer {
        val arr = verts.toFloatArray()
        val buf = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr)
            position(0)
        }
        return MeshBuffer(buf, arr.size / 8)
    }

    private fun pushVert(out: MutableList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float = 0.5f, v: Float = 0.5f) {
        out.add(x); out.add(y); out.add(z)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(v)
    }

    private fun buildCubeMesh(): MeshBuffer {
        val s = 0.5f
        val verts = floatArrayOf(
            -s,-s,s, 0f,0f,1f,0f,1f,   s,-s,s, 0f,0f,1f,1f,1f,   s,s,s, 0f,0f,1f,1f,0f,
            -s,-s,s, 0f,0f,1f,0f,1f,   s,s,s, 0f,0f,1f,1f,0f,   -s,s,s, 0f,0f,1f,0f,0f,
            s,-s,-s, 0f,0f,-1f,0f,1f, -s,-s,-s, 0f,0f,-1f,1f,1f, -s,s,-s, 0f,0f,-1f,1f,0f,
            s,-s,-s, 0f,0f,-1f,0f,1f, -s,s,-s, 0f,0f,-1f,1f,0f,  s,s,-s, 0f,0f,-1f,0f,0f,
            -s,-s,-s,-1f,0f,0f,0f,1f, -s,-s,s,-1f,0f,0f,1f,1f,  -s,s,s,-1f,0f,0f,1f,0f,
            -s,-s,-s,-1f,0f,0f,0f,1f, -s,s,s,-1f,0f,0f,1f,0f,   -s,s,-s,-1f,0f,0f,0f,0f,
            s,-s,s, 1f,0f,0f,0f,1f,    s,-s,-s, 1f,0f,0f,1f,1f,  s,s,-s, 1f,0f,0f,1f,0f,
            s,-s,s, 1f,0f,0f,0f,1f,    s,s,-s, 1f,0f,0f,1f,0f,   s,s,s, 1f,0f,0f,0f,0f,
            -s,s,s, 0f,1f,0f,0f,1f,    s,s,s, 0f,1f,0f,1f,1f,    s,s,-s, 0f,1f,0f,1f,0f,
            -s,s,s, 0f,1f,0f,0f,1f,    s,s,-s, 0f,1f,0f,1f,0f,   -s,s,-s, 0f,1f,0f,0f,0f,
            -s,-s,-s, 0f,-1f,0f,0f,1f, s,-s,-s, 0f,-1f,0f,1f,1f, s,-s,s, 0f,-1f,0f,1f,0f,
            -s,-s,-s, 0f,-1f,0f,0f,1f, s,-s,s, 0f,-1f,0f,1f,0f,  -s,-s,s, 0f,-1f,0f,0f,0f
        )
        return toMeshBuffer(verts.toList())
    }

    private fun buildSphereMesh(stacks: Int, slices: Int): MeshBuffer {
        val out = ArrayList<Float>(stacks * slices * 48)
        val r = 0.5f
        for (i in 0 until stacks) {
            val phi1 = (PI * i / stacks).toFloat()
            val phi2 = (PI * (i + 1) / stacks).toFloat()
            val v1 = i.toFloat() / stacks
            val v2 = (i + 1).toFloat() / stacks
            for (j in 0 until slices) {
                val u1 = j.toFloat() / slices
                val u2 = (j + 1).toFloat() / slices
                val th1 = (0.5 * PI + 2.0 * PI * j / slices).toFloat()
                val th2 = (0.5 * PI + 2.0 * PI * (j + 1) / slices).toFloat()
                val p1 = floatArrayOf(sin(phi1) * cos(th1), cos(phi1), sin(phi1) * sin(th1))
                val p2 = floatArrayOf(sin(phi2) * cos(th1), cos(phi2), sin(phi2) * sin(th1))
                val p3 = floatArrayOf(sin(phi2) * cos(th2), cos(phi2), sin(phi2) * sin(th2))
                val p4 = floatArrayOf(sin(phi1) * cos(th2), cos(phi1), sin(phi1) * sin(th2))
                pushVert(out, p1[0] * r, p1[1] * r, p1[2] * r, p1[0], p1[1], p1[2], u1, v1)
                pushVert(out, p2[0] * r, p2[1] * r, p2[2] * r, p2[0], p2[1], p2[2], u1, v2)
                pushVert(out, p3[0] * r, p3[1] * r, p3[2] * r, p3[0], p3[1], p3[2], u2, v2)
                pushVert(out, p1[0] * r, p1[1] * r, p1[2] * r, p1[0], p1[1], p1[2], u1, v1)
                pushVert(out, p3[0] * r, p3[1] * r, p3[2] * r, p3[0], p3[1], p3[2], u2, v2)
                pushVert(out, p4[0] * r, p4[1] * r, p4[2] * r, p4[0], p4[1], p4[2], u2, v1)
            }
        }
        return toMeshBuffer(out)
    }

    /**
     * Sculpted anime head: slightly narrower tapered jaw/chin in lower hemisphere and crisp front UV mapping
     * on the -Z facial region so eyes/lashes/blush project without distortion or duplication on the back.
     */
    private fun buildAnimeHeadMesh(stacks: Int, slices: Int): MeshBuffer {
        val out = ArrayList<Float>(stacks * slices * 48)
        val r = 0.5f
        fun vertex(phi: Float, th: Float): FloatArray {
            val nx = sin(phi) * cos(th)
            val ny = cos(phi)
            val nz = sin(phi) * sin(th)
            val jawTaper = if (ny < -0.10f) 1f - ((-0.10f - ny) * 0.22f) else 1f
            val px = nx * jawTaper * r
            val py = ny * r
            val pz = nz * (if (ny < -0.10f) 1f - ((-0.10f - ny) * 0.14f) else 1f) * r
            val (u, v) = if (nz < -0.12f) {
                (0.5f - nx * 0.62f).coerceIn(0.05f, 0.95f) to (0.48f - ny * 0.58f).coerceIn(0.05f, 0.95f)
            } else {
                0.04f to 0.04f
            }
            return floatArrayOf(px, py, pz, nx, ny, nz, u, v)
        }
        for (i in 0 until stacks) {
            val phi1 = (PI * i / stacks).toFloat()
            val phi2 = (PI * (i + 1) / stacks).toFloat()
            for (j in 0 until slices) {
                val th1 = (2.0 * PI * j / slices).toFloat()
                val th2 = (2.0 * PI * (j + 1) / slices).toFloat()
                val a = vertex(phi1, th1)
                val b = vertex(phi2, th1)
                val c = vertex(phi2, th2)
                val d = vertex(phi1, th2)
                pushVert(out, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7])
                pushVert(out, b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7])
                pushVert(out, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
                pushVert(out, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7])
                pushVert(out, c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
                pushVert(out, d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7])
            }
        }
        return toMeshBuffer(out)
    }

    private fun buildCylinderMesh(slices: Int, topRadius: Float, botRadius: Float): MeshBuffer {
        val out = ArrayList<Float>(slices * 96)
        val h = 0.5f
        for (j in 0 until slices) {
            val u1 = j.toFloat() / slices
            val u2 = (j + 1).toFloat() / slices
            // Start angle at +Z (PI/2) so u = 0.5 lands directly on -Z front center!
            val th1 = (0.5 * PI + 2.0 * PI * j / slices).toFloat()
            val th2 = (0.5 * PI + 2.0 * PI * (j + 1) / slices).toFloat()
            val x1 = cos(th1); val z1 = sin(th1)
            val x2 = cos(th2); val z2 = sin(th2)
            pushVert(out, x1 * botRadius, -h, z1 * botRadius, x1, 0f, z1, u1, 1f)
            pushVert(out, x2 * botRadius, -h, z2 * botRadius, x2, 0f, z2, u2, 1f)
            pushVert(out, x2 * topRadius, h, z2 * topRadius, x2, 0f, z2, u2, 0f)
            pushVert(out, x1 * botRadius, -h, z1 * botRadius, x1, 0f, z1, u1, 1f)
            pushVert(out, x2 * topRadius, h, z2 * topRadius, x2, 0f, z2, u2, 0f)
            pushVert(out, x1 * topRadius, h, z1 * topRadius, x1, 0f, z1, u1, 0f)
            // Top cap
            pushVert(out, 0f, h, 0f, 0f, 1f, 0f, 0.5f, 0.05f)
            pushVert(out, x1 * topRadius, h, z1 * topRadius, 0f, 1f, 0f, u1, 0.05f)
            pushVert(out, x2 * topRadius, h, z2 * topRadius, 0f, 1f, 0f, u2, 0.05f)
            // Bottom cap
            pushVert(out, 0f, -h, 0f, 0f, -1f, 0f, 0.5f, 0.95f)
            pushVert(out, x2 * botRadius, -h, z2 * botRadius, 0f, -1f, 0f, u2, 0.95f)
            pushVert(out, x1 * botRadius, -h, z1 * botRadius, 0f, -1f, 0f, u1, 0.95f)
        }
        return toMeshBuffer(out)
    }

    private fun buildPleatedSkirtMesh(slices: Int, topRadius: Float, botRadius: Float, pleatAmp: Float): MeshBuffer {
        val out = ArrayList<Float>(slices * 48)
        val h = 0.5f
        for (j in 0 until slices) {
            val u1 = j.toFloat() / slices
            val u2 = (j + 1).toFloat() / slices
            val th1 = (0.5 * PI + 2.0 * PI * j / slices).toFloat()
            val th2 = (0.5 * PI + 2.0 * PI * (j + 1) / slices).toFloat()
            val p1 = if (j % 2 == 0) pleatAmp else -pleatAmp
            val p2 = if ((j + 1) % 2 == 0) pleatAmp else -pleatAmp
            val rB1 = botRadius + p1
            val rB2 = botRadius + p2
            val x1 = cos(th1); val z1 = sin(th1)
            val x2 = cos(th2); val z2 = sin(th2)
            pushVert(out, x1 * rB1, -h, z1 * rB1, x1, 0.15f, z1, u1, 1f)
            pushVert(out, x2 * rB2, -h, z2 * rB2, x2, 0.15f, z2, u2, 1f)
            pushVert(out, x2 * topRadius, h, z2 * topRadius, x2, 0.15f, z2, u2, 0f)
            pushVert(out, x1 * rB1, -h, z1 * rB1, x1, 0.15f, z1, u1, 1f)
            pushVert(out, x2 * topRadius, h, z2 * topRadius, x2, 0.15f, z2, u2, 0f)
            pushVert(out, x1 * topRadius, h, z1 * topRadius, x1, 0.15f, z1, u1, 0f)
        }
        return toMeshBuffer(out)
    }

    private fun buildCapeMesh(segs: Int): MeshBuffer {
        val out = ArrayList<Float>(segs * 48)
        for (j in 0 until segs) {
            val t1 = j.toFloat() / segs
            val t2 = (j + 1).toFloat() / segs
            val a1 = (-0.85f + 1.7f * t1)
            val a2 = (-0.85f + 1.7f * t2)
            val topW = 0.24f
            val botW = 0.50f
            val x1t = sin(a1) * topW; val z1t = cos(a1) * 0.10f - 0.10f
            val x2t = sin(a2) * topW; val z2t = cos(a2) * 0.10f - 0.10f
            val x1b = sin(a1) * botW; val z1b = cos(a1) * 0.24f
            val x2b = sin(a2) * botW; val z2b = cos(a2) * 0.24f
            pushVert(out, x1b, -0.5f, z1b, sin(a1), 0f, cos(a1), t1, 1f)
            pushVert(out, x2b, -0.5f, z2b, sin(a2), 0f, cos(a2), t2, 1f)
            pushVert(out, x2t, 0.5f, z2t, sin(a2), 0f, cos(a2), t2, 0f)
            pushVert(out, x1b, -0.5f, z1b, sin(a1), 0f, cos(a1), t1, 1f)
            pushVert(out, x2t, 0.5f, z2t, sin(a2), 0f, cos(a2), t2, 0f)
            pushVert(out, x1t, 0.5f, z1t, sin(a1), 0f, cos(a1), t1, 0f)
        }
        return toMeshBuffer(out)
    }

    private fun buildCurvedHornMesh(segs: Int, slices: Int): MeshBuffer {
        val out = ArrayList<Float>(segs * slices * 48)
        for (i in 0 until segs) {
            val t1 = i.toFloat() / segs
            val t2 = (i + 1).toFloat() / segs
            val r1 = (1f - t1 * 0.88f) * 0.48f
            val r2 = (1f - t2 * 0.88f) * 0.48f
            val cx1 = sin(t1 * 1.35f) * 0.34f
            val cy1 = t1
            val cx2 = sin(t2 * 1.35f) * 0.34f
            val cy2 = t2
            for (j in 0 until slices) {
                val th1 = (2.0 * PI * j / slices).toFloat()
                val th2 = (2.0 * PI * (j + 1) / slices).toFloat()
                val c1 = cos(th1); val s1 = sin(th1)
                val c2 = cos(th2); val s2 = sin(th2)
                pushVert(out, cx1 + c1 * r1, cy1, s1 * r1, c1, 0.25f, s1)
                pushVert(out, cx1 + c2 * r1, cy1, s2 * r1, c2, 0.25f, s2)
                pushVert(out, cx2 + c2 * r2, cy2, s2 * r2, c2, 0.25f, s2)
                pushVert(out, cx1 + c1 * r1, cy1, s1 * r1, c1, 0.25f, s1)
                pushVert(out, cx2 + c2 * r2, cy2, s2 * r2, c2, 0.25f, s2)
                pushVert(out, cx2 + c1 * r2, cy2, s1 * r2, c1, 0.25f, s1)
            }
        }
        return toMeshBuffer(out)
    }

    private fun buildConeMesh(slices: Int): MeshBuffer {
        val out = ArrayList<Float>(slices * 24)
        val r = 0.5f
        val h = 0.5f
        for (j in 0 until slices) {
            val th1 = (2.0 * PI * j / slices).toFloat()
            val th2 = (2.0 * PI * (j + 1) / slices).toFloat()
            val x1 = cos(th1); val z1 = sin(th1)
            val x2 = cos(th2); val z2 = sin(th2)
            pushVert(out, 0f, h, 0f, (x1 + x2) * 0.5f, 0.5f, (z1 + z2) * 0.5f, 0.5f, 0f)
            pushVert(out, x1 * r, -h, z1 * r, x1, 0.35f, z1, 0f, 1f)
            pushVert(out, x2 * r, -h, z2 * r, x2, 0.35f, z2, 1f, 1f)
        }
        return toMeshBuffer(out)
    }

    private fun buildRingMesh(slices: Int, innerR: Float, outerR: Float): MeshBuffer {
        val out = ArrayList<Float>(slices * 48)
        for (j in 0 until slices) {
            val th1 = (2.0 * PI * j / slices).toFloat()
            val th2 = (2.0 * PI * (j + 1) / slices).toFloat()
            val c1 = cos(th1); val s1 = sin(th1)
            val c2 = cos(th2); val s2 = sin(th2)
            pushVert(out, c1 * innerR, 0f, s1 * innerR, 0f, 1f, 0f)
            pushVert(out, c1 * outerR, 0f, s1 * outerR, 0f, 1f, 0f)
            pushVert(out, c2 * outerR, 0f, s2 * outerR, 0f, 1f, 0f)
            pushVert(out, c1 * innerR, 0f, s1 * innerR, 0f, 1f, 0f)
            pushVert(out, c2 * outerR, 0f, s2 * outerR, 0f, 1f, 0f)
            pushVert(out, c2 * innerR, 0f, s2 * innerR, 0f, 1f, 0f)
        }
        return toMeshBuffer(out)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun linkProgram(vs: String, fs: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        return GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, v)
            GLES20.glAttachShader(it, f)
            GLES20.glLinkProgram(it)
        }
    }
}
