package com.example.game

import com.example.data.model.AbilityDef
import com.example.data.model.AbilityKind
import com.example.data.model.AbilitySlot
import com.example.data.model.AimAssistLevel
import com.example.data.model.BotDifficulty
import com.example.data.model.BrPhase
import com.example.data.model.BrTeamSize
import com.example.data.model.CharacterDef
import com.example.data.model.CharacterId
import com.example.data.model.CustomRoomConfig
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.HeroBalanceOverride
import com.example.data.model.MapId
import com.example.data.model.MatchResult
import com.example.data.model.ReplayEventRecord
import com.example.data.model.ReplayEventType
import com.example.data.model.WeaponCategory
import com.example.data.model.WeaponDef
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class CombatTeam { PLAYER, ENEMY }

enum class MatchPhase { PLAYING, ROUND_END, MATCH_END }

enum class ZoneKind {
    TOXIC_CLOUD,
    TOXIC_STORM,
    GHOST_ZONE,
    PLASMA_DOME,
    QUANTUM_FIELD,
    SENSOR_TRAP,
    BEACON_MARKER
}

enum class LootKind(val label: String, val colorHex: Long) {
    MEDKIT("Botiquín", 0xFF00F5A0),
    BANDAGE("Venda", 0xFF4ADE80),
    ENERGY_DRINK("Bebida Energía", 0xFF38BDF8),
    AMMO("Munición", 0xFFFFC83D),
    ARMOR("Chaleco", 0xFF60A5FA),
    HELMET("Casco", 0xFFA855F7),
    BACKPACK("Mochila", 0xFF00E5FF),
    WEAPON("Arma", 0xFFFF2A85)
}

data class LootItem(
    val id: Int,
    val kind: LootKind,
    val pos: Vec3,
    val level: Int = 1,
    val weaponId: String? = null,
    val isChest: Boolean = false,
    var picked: Boolean = false
) {
    val colorHex: Long get() = if (isChest) 0xFFFFC83D else kind.colorHex
}

data class BrVehicle(
    val id: Int,
    var pos: Vec3,
    var yaw: Float = 0f,
    var speed: Float = 0f,
    var occupiedByPlayer: Boolean = false
)

data class EliminationEvent(
    val id: Int,
    val text: String,
    var life: Float = 4.5f
)

data class ActiveZone(
    val id: Int,
    val kind: ZoneKind,
    val team: CombatTeam,
    val center: Vec3,
    val radius: Float,
    var life: Float,
    val maxLife: Float,
    val colorHex: Long
)

data class HologramDecoy(
    val id: Int,
    val team: CombatTeam,
    val character: CharacterDef,
    var pos: Vec3,
    val yaw: Float,
    var life: Float,
    val maxLife: Float
)

data class FighterEntity(
    val id: String,
    val name: String,
    val team: CombatTeam,
    val character: CharacterDef,
    var weapon: WeaponDef,
    var pos: Vec3,
    val skinId: String? = null,
    var vel: Vec3 = Vec3.ZERO,
    var yaw: Float = 0f,
    var pitch: Float = 0f,
    var hp: Float = 100f,
    val maxHp: Float = 100f,
    var shield: Float = 0f,
    var alive: Boolean = true,
    var downed: Boolean = false,
    var bleedTimer: Float = 0f,
    var squadGroup: Int = 0,
    var crouching: Boolean = false,
    var sprinting: Boolean = false,
    var grounded: Boolean = true,
    var aiming: Boolean = false,
    var animPhase: Float = 0f,
    var recoilKick: Float = 0f,
    var hitFlash: Float = 0f,
    var muzzleFlash: Float = 0f,
    var shootAnimTimer: Float = 0f,
    var healAnimTimer: Float = 0f,
    var abilityActiveSec: Float = 0f,
    var abilityCooldownSec: Float = 0f,
    var secondaryCooldownSec: Float = 0f,
    var ultimateCooldownSec: Float = 0f,
    var energy: Float = 100f,
    var slideTimer: Float = 0f,
    var slideCooldown: Float = 0f,
    var slideDir: Vec3 = Vec3.ZERO,
    var timeSinceDamaged: Float = 5f,
    var ammoInMag: Int = weapon.magSize,
    var reserveAmmo: Int = weapon.reserveAmmo,
    var reloadingSec: Float = 0f,
    var fireCooldownSec: Float = 0f,
    var isDummy: Boolean = false,
    var isMovingDummy: Boolean = false,
    var dummyOrigin: Vec3 = pos.copy(),
    var dummyPhase: Float = 0f,
    var respawnTimer: Float = 0f,
    var botCoverTarget: Vec3? = null,
    var botStrafeDir: Float = 1f,
    var botDecisionTimer: Float = 0f,
    var botReactionTimer: Float = 0f,
    var botBurstShotsLeft: Int = 0,
    var sensorHighlightSec: Float = 0f,
    var isCloaked: Boolean = false,
    var shieldFromBarrier: Boolean = false
)

data class GlooWall(
    val id: Int,
    val team: CombatTeam,
    val cx: Float,
    val cz: Float,
    val yaw: Float,
    val width: Float = 3.4f,
    val height: Float = 2.35f,
    val thickness: Float = 0.42f,
    var hp: Float = 180f,
    val maxHp: Float = 180f,
    var spawnProgress: Float = 0f,
    var hitFlash: Float = 0f
) {
    fun intersectsCylinder(px: Float, pyBottom: Float, pyTop: Float, pz: Float, radius: Float): Boolean {
        val currentH = height * spawnProgress.coerceIn(0.1f, 1f)
        if (pyTop <= 0f || pyBottom >= currentH) return false
        val dx = px - cx
        val dz = pz - cz
        val c = cos(-yaw)
        val s = sin(-yaw)
        val localX = dx * c - dz * s
        val localZ = dx * s + dz * c
        val nearX = localX.coerceIn(-width * 0.5f, width * 0.5f)
        val nearZ = localZ.coerceIn(-thickness * 0.5f, thickness * 0.5f)
        val rx = localX - nearX
        val rz = localZ - nearZ
        return (rx * rx + rz * rz) < (radius * radius)
    }

    fun rayIntersect(origin: Vec3, dir: Vec3, maxDist: Float): Float {
        val c = cos(-yaw)
        val s = sin(-yaw)
        val ox = origin.x - cx
        val oz = origin.z - cz
        val localOrigin = Vec3(ox * c - oz * s, origin.y, ox * s + oz * c)
        val localDir = Vec3(dir.x * c - dir.z * s, dir.y, dir.x * s + dir.z * c)
        val currentH = height * spawnProgress.coerceIn(0.1f, 1f)
        val box = AABB(0f, currentH * 0.5f, 0f, width * 0.5f, currentH * 0.5f, thickness * 0.5f)
        return box.rayIntersect(localOrigin, localDir, maxDist)
    }
}

data class BulletTracer(
    val start: Vec3,
    val end: Vec3,
    val color: Long,
    var life: Float,
    val maxLife: Float
)

data class SparkParticle(
    var pos: Vec3,
    var vel: Vec3,
    val color: Long,
    val size: Float,
    var life: Float,
    val maxLife: Float
)

data class SensorPulse(
    val center: Vec3,
    var radius: Float,
    val maxRadius: Float,
    var life: Float,
    val maxLife: Float,
    val colorHex: Long = 0xFFC084FC
)

data class MinimapDot(
    val normX: Float,
    val normZ: Float,
    val team: CombatTeam,
    val isPlayer: Boolean,
    val isVisible: Boolean,
    val yaw: Float
)

data class DamagePopup(
    val id: Int,
    var worldPos: Vec3,
    val amount: Int,
    val isCrit: Boolean,
    var life: Float,
    val maxLife: Float
)

data class ProjectedDamagePopup(
    val id: Int,
    val normX: Float,
    val normY: Float,
    val amount: Int,
    val isCrit: Boolean,
    val alpha: Float
)

data class PlayerInputState(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val sprint: Boolean = false,
    val firing: Boolean = false,
    val aiming: Boolean = false,
    val crouching: Boolean = false
)

data class HudSnapshot(
    val hp: Int = 100,
    val maxHp: Int = 100,
    val shield: Int = 0,
    val energy: Float = 100f,
    val maxEnergy: Float = 100f,
    val weaponName: String = "",
    val weaponId: String = "",
    val secondaryWeaponName: String = "",
    val ammoInMag: Int = 30,
    val magSize: Int = 30,
    val reserveAmmo: Int = 150,
    val reloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val abilityName: String = "",
    val abilityCooldown: Float = 0f,
    val abilityMaxCooldown: Float = 18f,
    val abilityActive: Float = 0f,
    val secondaryAbilityName: String = "",
    val secondaryCooldown: Float = 0f,
    val secondaryMaxCooldown: Float = 10f,
    val ultimateAbilityName: String = "",
    val ultimateCooldown: Float = 0f,
    val ultimateMaxCooldown: Float = 30f,
    val glooCharges: Int = 3,
    val glooCooldown: Float = 0f,
    val glooMaxCooldown: Float = 6f,
    val aiming: Boolean = false,
    val crouching: Boolean = false,
    val sprinting: Boolean = false,
    val activeSlide: Boolean = false,
    val proximityAlert: Boolean = false,
    val inToxicZone: Boolean = false,
    val inGhostZone: Boolean = false,
    val inQuantumField: Boolean = false,
    val playerRounds: Int = 0,
    val enemyRounds: Int = 0,
    val roundNumber: Int = 1,
    val roundTimerSec: Int = 90,
    val kills: Int = 0,
    val deaths: Int = 0,
    val damage: Int = 0,
    val hitmarkerAlpha: Float = 0f,
    val hitmarkerHeadshot: Boolean = false,
    val hurtVignetteAlpha: Float = 0f,
    val bannerText: String = "",
    val phase: MatchPhase = MatchPhase.PLAYING,
    val matchResult: MatchResult? = null,
    val minimapDots: List<MinimapDot> = emptyList(),
    val minimapWalls: List<Pair<Float, Float>> = emptyList(),
    val playerAlive: Boolean = true,
    val enemiesAlive: Int = 1,
    val alliesAlive: Int = 1,
    val mapHalfSize: Float = 26f,
    val botDifficultyLabel: String = "Fácil",
    val paused: Boolean = false,
    // V4.0 Battle Royale fields
    val brPhase: BrPhase = BrPhase.NONE,
    val brWaitSec: Int = 0,
    val isBattleRoyale: Boolean = false,
    val aliveCount: Int = 2,
    val totalBrPlayers: Int = 2,
    val safeZoneRadiusNorm: Float = 1f,
    val safeZoneCenterNorm: Pair<Float, Float> = 0f to 0f,
    val outsideSafeZone: Boolean = false,
    val safeZoneTimerSec: Int = 0,
    val compassDegrees: Int = 0,
    val backpackLevel: Int = 1,
    val helmetLevel: Int = 0,
    val vestLevel: Int = 0,
    val medkits: Int = 1,
    val bandages: Int = 2,
    val energyDrinks: Int = 1,
    val nearbyLootLabel: String? = null,
    val nearbyVehicle: Boolean = false,
    val inVehicle: Boolean = false,
    val nearbyDownedAlly: Boolean = false,
    val elimFeed: List<String> = emptyList(),
    val spectateTargetName: String? = null,
    val equippedAttachments: List<String> = emptyList(),
    val damagePopups: List<ProjectedDamagePopup> = emptyList(),
    val recoilKick: Float = 0f,
    val moveSpeedNorm: Float = 0f
)

/**
 * Pure Kotlin 3D combat & Battle Royale simulation engine for CYBERCLUB ULTRA EVOLUTION 3.0.
 * Supports Solo/Duo/Squad Battle Royale, Classic, Custom Rooms, Tournaments, 1v1, 2v2, and Training,
 * 11 hero kits, weapon attachments, melee & EMP grenades, shrinking safe zone,
 * dropship + glider descent, loot crates/chests, vehicles, downed/revive, spectator camera,
 * map pins, elimination feed, 3D damage popups, soft aim assist, and OWNER balance overrides.
 */
class CombatEngine(
    val mode: GameMode,
    val mapId: MapId,
    playerCharacterId: CharacterId,
    primaryWeaponId: String,
    secondaryWeaponId: String = "pulse_pistol",
    val botDifficulty: BotDifficulty = BotDifficulty.EASY,
    @Volatile var aimAssistLevel: AimAssistLevel = AimAssistLevel.MEDIUM,
    @Volatile var baseCameraDistance: Float = 3.85f,
    private val heroBalanceOverrides: Map<String, HeroBalanceOverride> = emptyMap(),
    private val botAccuracyScale: Float = 1.0f,
    private val botReactionScale: Float = 1.0f,
    val brTeamSize: BrTeamSize = BrTeamSize.SOLO,
    @Volatile var selectedGliderId: String = "glider_cyber",
    equippedAttachments: List<String> = emptyList(),
    @Volatile var aimAssistEnabled: Boolean = true,
    @Volatile var brAutoLoot: Boolean = true,
    val customConfig: CustomRoomConfig? = null,
    val lowQualityMatch: Boolean = false,
    private val allyNames: List<String> = emptyList()
) {
    val map: MapGeometry = MapDefinitions.build(mapId)
    val playerCharacter: CharacterDef = GameCatalog.character(playerCharacterId)
    var equippedAttachmentIds: List<String> = equippedAttachments
        private set
    var primaryWeapon: WeaponDef = GameCatalog.applyAttachments(GameCatalog.weapon(primaryWeaponId), equippedAttachments)
        private set
    var secondaryWeapon: WeaponDef = GameCatalog.weapon(secondaryWeaponId)
        private set
    private var usingPrimarySlot: Boolean = true
    private var primaryAmmoInMag: Int = primaryWeapon.magSize
    private var primaryReserveAmmo: Int = primaryWeapon.reserveAmmo
    private var secondaryAmmoInMag: Int = secondaryWeapon.magSize
    private var secondaryReserveAmmo: Int = secondaryWeapon.reserveAmmo

    val player: FighterEntity
    val bots: MutableList<FighterEntity> = mutableListOf()
    val glooWalls: MutableList<GlooWall> = mutableListOf()
    val tracers: MutableList<BulletTracer> = mutableListOf()
    val particles: MutableList<SparkParticle> = mutableListOf()
    val sensorPulses: MutableList<SensorPulse> = mutableListOf()
    val activeZones: MutableList<ActiveZone> = mutableListOf()
    val holograms: MutableList<HologramDecoy> = mutableListOf()

    // Battle Royale world entities
    val lootItems: MutableList<LootItem> = mutableListOf()
    val vehicles: MutableList<BrVehicle> = mutableListOf()
    val mapPins: MutableList<Vec3> = mutableListOf()
    val elimFeed: MutableList<EliminationEvent> = mutableListOf()
    val activeDamagePopups: MutableList<DamagePopup> = mutableListOf()
    private val playerWeaponKills = mutableMapOf<String, Int>()
    private val replayLog = mutableListOf<ReplayEventRecord>()
    private var loggedCritCount = 0

    private fun recordReplayEvent(type: ReplayEventType, label: String, weaponId: String = "") {
        if (replayLog.size >= 40) return
        replayLog.add(ReplayEventRecord(timeSec = totalMatchSec.toInt().coerceAtLeast(0), type = type, label = label, weaponId = weaponId))
    }

    var brPhase: BrPhase = if (mode.isBattleRoyale) BrPhase.LOBBY_WAIT else BrPhase.NONE
        private set
    var brWaitTimer: Float = if (mode.isBattleRoyale) 3.0f else 0f
        private set
    var dropshipPos: Vec3 = Vec3(-map.halfSize * 0.8f, 26f, -map.halfSize * 0.7f)
        private set
    var safeZoneCenter: Vec3 = Vec3.ZERO
        private set
    var safeZoneRadius: Float = map.halfSize * 1.15f
        private set
    var safeZoneTargetRadius: Float = map.halfSize * 0.16f
        private set
    private var safeZoneTimer: Float = 18f
    private var safeZoneShrinking: Boolean = false
    private var outsideSafeZone: Boolean = false

    var totalBrPlayers: Int = 2
        private set
    var aliveCount: Int = 2
        private set
    var activeVehicleId: Int? = null
        private set

    // BR player gear & consumables
    var backpackLevel: Int = 1
        private set
    var helmetLevel: Int = 0
        private set
    var vestLevel: Int = 0
        private set
    var medkits: Int = 1
        private set
    var bandages: Int = 2
        private set
    var energyDrinks: Int = 1
        private set

    private var spectateIndex: Int = 0
    private var spectateTargetName: String? = null
    private var playerPlacement: Int = 1

    var cameraPos: Vec3 = Vec3(0f, 3f, 24f)
        private set
    var cameraTarget: Vec3 = Vec3(0f, 1.5f, 15f)
        private set
    var cameraFov: Float = 62f
        private set

    // Free-look orbit camera (lets player look 360° / front view without changing aim yaw/pitch)
    var freeLookActive: Boolean = false
        private set
    var freeLookFrontLocked: Boolean = false
        private set
    var freeLookYawOffset: Float = 0f
        private set
    var freeLookPitchOffset: Float = 0f
        private set

    var phase: MatchPhase = MatchPhase.PLAYING
        private set
    var roundNumber: Int = 1
        private set
    var playerRounds: Int = 0
        private set
    var enemyRounds: Int = 0
        private set
    var roundTimerSec: Float = 90f
        private set
    private var roundTransitionSec: Float = 0f
    private var totalMatchSec: Float = 0f
    private var bannerText: String = if (mode.isBattleRoyale) "SALA DE ESPERA · ${brTeamSize.label}" else "RONDA 1 · ${botDifficulty.label.uppercase()}"
    private var bannerTimer: Float = 2.4f

    var totalKills: Int = 0
        private set
    var totalDeaths: Int = 0
        private set
    var totalDamage: Int = 0
        private set
    var shotsFired: Int = 0
        private set
    var shotsHit: Int = 0
        private set
    var abilitiesUsed: Int = 0
        private set

    var glooCharges: Int = 4
        private set
    var glooCooldownSec: Float = 0f
        private set
    private val glooMaxCooldownSec: Float = 5.5f
    private var nextId: Int = 1

    private var hitmarkerAlpha: Float = 0f
    private var hitmarkerHeadshot: Boolean = false
    private var hurtVignetteAlpha: Float = 0f
    private var finalResult: MatchResult? = null
    private var paused: Boolean = false
    private var trainingHasBots: Boolean = false
    private var weaponSwapSpeedBonusTimer: Float = 0f
    private var celebrateTimer: Float = 0f
    private var proximityAlert: Boolean = false
    private var playerInToxicZone: Boolean = false
    private var playerInGhostZone: Boolean = false
    private var playerInQuantumField: Boolean = false
    private var footstepAccum: Float = 0f

    // Phase 3: Recoil recovery, dynamic bloom & camera shake state
    private var recoilPitchAccum: Float = 0f
    private var shotBloomDeg: Float = 0f
    private var timeSinceLastShot: Float = 5f
    private var cameraShakeIntensity: Float = 0f
    private var cameraShakeTime: Float = 0f
    private var currentCamDist: Float = baseCameraDistance

    // Audio callbacks
    var onShotEvent: ((WeaponDef) -> Unit)? = null
    var onHitEvent: (() -> Unit)? = null
    var onCritHitEvent: (() -> Unit)? = null
    var onGlooEvent: (() -> Unit)? = null
    var onAbilityEvent: (() -> Unit)? = null
    var onAbilitySlotEvent: ((AbilitySlot, AbilityKind) -> Unit)? = null
    var onReloadEvent: (() -> Unit)? = null
    var onFootstepEvent: (() -> Unit)? = null
    var onExplosionEvent: (() -> Unit)? = null
    var onMatchEndEvent: ((MatchResult) -> Unit)? = null

    init {
        player = FighterEntity(
            id = "player",
            name = "TÚ",
            team = CombatTeam.PLAYER,
            character = playerCharacter,
            weapon = primaryWeapon,
            pos = map.playerSpawns.first().copy(),
            yaw = 0f,
            pitch = -0.04f,
            hp = playerCharacter.baseHp,
            maxHp = playerCharacter.baseHp,
            squadGroup = 0
        )
        setupEntitiesForRound()
        updateCamera(0.016f)
    }

    private fun balanceFor(id: CharacterId): HeroBalanceOverride? = heroBalanceOverrides[id.id]

    private fun effectiveCooldown(def: AbilityDef, charId: CharacterId): Float {
        val ov = balanceFor(charId) ?: return def.cooldownSec
        val scale = when (def.slot) {
            AbilitySlot.PRIMARY -> ov.primaryCooldownScale
            AbilitySlot.SECONDARY -> ov.secondaryCooldownScale
            AbilitySlot.ULTIMATE -> ov.ultimateCooldownScale
        }.toFloat().coerceIn(0.4f, 2.5f)
        return (def.cooldownSec * scale).coerceAtLeast(1.5f)
    }

    private fun effectiveDamageScale(charId: CharacterId): Float =
        (balanceFor(charId)?.damageScale?.toFloat() ?: 1f).coerceIn(0.5f, 1.8f)

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun equipAttachments(ids: List<String>) {
        equippedAttachmentIds = ids
        val baseId = primaryWeapon.id
        primaryWeapon = GameCatalog.applyAttachments(GameCatalog.weapon(baseId), ids)
        if (usingPrimarySlot) {
            player.weapon = primaryWeapon
            player.ammoInMag = player.ammoInMag.coerceAtMost(primaryWeapon.magSize)
        }
    }

    fun toggleTrainingBots() {
        if (mode != GameMode.TRAINING) return
        trainingHasBots = !trainingHasBots
        setupEntitiesForRound()
        bannerText = if (trainingHasBots) "BOTS ACTIVADOS (${botDifficulty.label.uppercase()})" else "SOLO BLANCOS"
        bannerTimer = 1.8f
    }

    fun rotateCamera(deltaYawRad: Float, deltaPitchRad: Float) {
        if (paused || phase == MatchPhase.MATCH_END) return
        if (freeLookFrontLocked) {
            rotateFreeLook(deltaYawRad, deltaPitchRad)
            return
        }
        player.yaw += deltaYawRad
        player.pitch = (player.pitch + deltaPitchRad).coerceIn(-0.72f, 1.02f)
        if (deltaPitchRad < 0f && recoilPitchAccum > 0f) {
            recoilPitchAccum = max(0f, recoilPitchAccum + deltaPitchRad)
        }
    }

    fun setFreeLookActive(active: Boolean) {
        freeLookActive = active
        if (!active && !freeLookFrontLocked) {
            // Smooth spring back handled inside updateCamera(dt)
        }
    }

    fun rotateFreeLook(deltaYawRad: Float, deltaPitchRad: Float) {
        if (paused || phase == MatchPhase.MATCH_END) return
        freeLookActive = true
        freeLookYawOffset += deltaYawRad
        // Wrap cleanly within [-PI, PI] for smooth return
        val twoPi = 2f * PI.toFloat()
        while (freeLookYawOffset > PI.toFloat()) freeLookYawOffset -= twoPi
        while (freeLookYawOffset < -PI.toFloat()) freeLookYawOffset += twoPi
        freeLookPitchOffset = (freeLookPitchOffset + deltaPitchRad).coerceIn(-0.55f, 0.85f)
    }

    fun toggleFrontCamera(): Boolean {
        freeLookFrontLocked = !freeLookFrontLocked
        if (freeLookFrontLocked) {
            freeLookActive = true
            freeLookYawOffset = PI.toFloat()
            freeLookPitchOffset = -0.06f
        } else {
            freeLookActive = false
        }
        return freeLookFrontLocked
    }

    fun resetFreeLook() {
        freeLookActive = false
        freeLookFrontLocked = false
        freeLookYawOffset = 0f
        freeLookPitchOffset = 0f
    }

    fun jump() {
        if (paused || !player.alive || phase != MatchPhase.PLAYING) return
        if (brPhase == BrPhase.DROPSHIP) {
            jumpFromDropship()
            return
        }
        if (brPhase == BrPhase.PARACHUTE || activeVehicleId != null) return
        if (player.grounded) {
            player.vel = player.vel.copy(y = 7.6f)
            player.grounded = false
            player.crouching = false
            player.slideTimer = 0f
        }
    }

    fun jumpFromDropship(): Boolean {
        if (!mode.isBattleRoyale || brPhase != BrPhase.DROPSHIP) return false
        brPhase = BrPhase.PARACHUTE
        player.pos = Vec3(
            dropshipPos.x.coerceIn(-map.halfSize + 4f, map.halfSize - 4f),
            19.5f,
            dropshipPos.z.coerceIn(-map.halfSize + 4f, map.halfSize - 4f)
        )
        player.grounded = false
        player.vel = Vec3(0f, -2.5f, 0f)
        bannerText = "DESPLIEGUE EN PARACAÍDAS"
        bannerTimer = 2.0f
        return true
    }

    fun slide(): Boolean {
        if (paused || !player.alive || phase != MatchPhase.PLAYING || brPhase == BrPhase.DROPSHIP || brPhase == BrPhase.PARACHUTE || activeVehicleId != null) return false
        if (!player.grounded || player.slideCooldown > 0f || player.slideTimer > 0f) return false
        val forward = Vec3(-sin(player.yaw), 0f, -cos(player.yaw))
        player.slideDir = forward
        player.slideTimer = 0.8f
        player.slideCooldown = if (player.character.id == CharacterId.KAIRO || player.character.id == CharacterId.SHADOW) 1.3f else 2.1f
        player.crouching = true
        spawnSparks(player.pos + Vec3(0f, 0.1f, 0f), player.character.neonTrimColor, 6)
        return true
    }

    fun startReload() {
        if (paused || !player.alive || phase != MatchPhase.PLAYING || player.weapon.category == WeaponCategory.MELEE) return
        if (player.reloadingSec > 0f) return
        if (player.ammoInMag >= player.weapon.magSize || player.reserveAmmo <= 0) return
        var speedFactor = 1.0f
        if (player.character.id == CharacterId.BLITZ) speedFactor *= 0.78f
        if (weaponSwapSpeedBonusTimer > 0f) speedFactor *= 0.85f
        if (playerInQuantumField) speedFactor *= 0.72f
        player.reloadingSec = player.weapon.reloadSec * speedFactor
        onReloadEvent?.invoke()
    }

    fun swapWeapon() {
        if (paused || !player.alive || phase != MatchPhase.PLAYING) return
        // Preserve real ammo for the slot we are leaving
        if (usingPrimarySlot) {
            primaryAmmoInMag = player.ammoInMag
            primaryReserveAmmo = player.reserveAmmo
        } else {
            secondaryAmmoInMag = player.ammoInMag
            secondaryReserveAmmo = player.reserveAmmo
        }
        usingPrimarySlot = !usingPrimarySlot
        player.weapon = if (usingPrimarySlot) primaryWeapon else secondaryWeapon
        player.ammoInMag = if (usingPrimarySlot) primaryAmmoInMag else secondaryAmmoInMag
        player.reserveAmmo = if (usingPrimarySlot) primaryReserveAmmo else secondaryReserveAmmo
        player.reloadingSec = 0f
        shotBloomDeg = 0f
        val isBlitz = player.character.id == CharacterId.BLITZ
        player.fireCooldownSec = if (isBlitz) 0.16f else 0.25f
        if (isBlitz) weaponSwapSpeedBonusTimer = 2.5f
        onReloadEvent?.invoke()
    }

    fun equipTrainingWeapon(weaponId: String) {
        val next = GameCatalog.applyAttachments(GameCatalog.weapon(weaponId), equippedAttachmentIds)
        primaryWeapon = next
        primaryAmmoInMag = next.magSize
        primaryReserveAmmo = next.reserveAmmo
        usingPrimarySlot = true
        player.weapon = next
        player.ammoInMag = next.magSize
        player.reserveAmmo = next.reserveAmmo
        player.reloadingSec = 0f
        shotBloomDeg = 0f
    }

    // --- BR Consumables & Interactions ---
    fun useMedkit(): Boolean {
        if (!player.alive || medkits <= 0 || player.hp >= player.maxHp) return false
        medkits--
        player.hp = min(player.maxHp, player.hp + 70f)
        player.healAnimTimer = 1.15f
        spawnSparks(player.pos + Vec3(0f, 1.0f, 0f), 0xFF00F5A0, 10)
        bannerText = "+70 VIDA (BOTIQUÍN)"
        bannerTimer = 1.2f
        onAbilityEvent?.invoke()
        return true
    }

    fun useBandage(): Boolean {
        if (!player.alive || bandages <= 0 || player.hp >= player.maxHp) return false
        bandages--
        player.hp = min(player.maxHp, player.hp + 30f)
        player.healAnimTimer = 1.0f
        spawnSparks(player.pos + Vec3(0f, 1.0f, 0f), 0xFF4ADE80, 6)
        bannerText = "+30 VIDA (VENDA)"
        bannerTimer = 1.0f
        return true
    }

    fun useEnergyDrink(): Boolean {
        if (!player.alive || energyDrinks <= 0) return false
        energyDrinks--
        player.energy = min(100f, player.energy + 45f)
        player.shield = min(100f, player.shield + 25f)
        player.healAnimTimer = 0.95f
        spawnSparks(player.pos + Vec3(0f, 1.1f, 0f), 0xFF38BDF8, 8)
        bannerText = "+ENERGÍA Y ESCUDO"
        bannerTimer = 1.1f
        return true
    }

    fun pickupNearbyLoot(): Boolean {
        if (!player.alive || brPhase == BrPhase.DROPSHIP) return false
        val item = lootItems.firstOrNull { !it.picked && it.pos.horizontalDistTo(player.pos) <= 3.0f } ?: return false
        applyLoot(item)
        return true
    }

    private fun applyLoot(item: LootItem) {
        item.picked = true
        if (item.isChest) {
            medkits += 1
            bandages += 2
            energyDrinks += 1
            helmetLevel = max(helmetLevel, 2)
            vestLevel = max(vestLevel, 2)
            backpackLevel = max(backpackLevel, 2)
            player.shield = min(100f, player.shield + 50f)
            player.reserveAmmo += 60
            bannerText = "¡COFRE DE SUMINISTROS!"
            bannerTimer = 1.6f
            spawnSparks(item.pos + Vec3(0f, 0.8f, 0f), 0xFFFFC83D, 14)
            onAbilityEvent?.invoke()
            return
        }
        when (item.kind) {
            LootKind.MEDKIT -> { medkits++; bannerText = "+1 BOTIQUÍN" }
            LootKind.BANDAGE -> { bandages += 2; bannerText = "+2 VENDAS" }
            LootKind.ENERGY_DRINK -> { energyDrinks++; bannerText = "+1 BEBIDA ENERGÍA" }
            LootKind.AMMO -> { player.reserveAmmo += 45; bannerText = "+45 MUNICIÓN" }
            LootKind.ARMOR -> {
                vestLevel = max(vestLevel, item.level)
                player.shield = min(100f, player.shield + 35f * item.level)
                bannerText = "CHALECO NV.$vestLevel"
            }
            LootKind.HELMET -> {
                helmetLevel = max(helmetLevel, item.level)
                bannerText = "CASCO NV.$helmetLevel"
            }
            LootKind.BACKPACK -> {
                backpackLevel = max(backpackLevel, item.level)
                player.reserveAmmo += 30
                bannerText = "MOCHILA NV.$backpackLevel"
            }
            LootKind.WEAPON -> {
                val wId = item.weaponId ?: "cyber_ar"
                val w = GameCatalog.applyAttachments(GameCatalog.weapon(wId), equippedAttachmentIds)
                primaryWeapon = w
                primaryAmmoInMag = w.magSize
                primaryReserveAmmo += w.magSize * 2
                if (usingPrimarySlot) {
                    player.weapon = w
                    player.ammoInMag = w.magSize
                    player.reserveAmmo += w.magSize * 2
                }
                bannerText = "EQUIPADA: ${w.name}"
            }
        }
        bannerTimer = 1.3f
        spawnSparks(item.pos + Vec3(0f, 0.6f, 0f), item.colorHex, 8)
        onReloadEvent?.invoke()
    }

    fun toggleVehicle(): Boolean {
        if (!player.alive || brPhase == BrPhase.DROPSHIP || brPhase == BrPhase.PARACHUTE) return false
        if (activeVehicleId != null) {
            val v = vehicles.firstOrNull { it.id == activeVehicleId }
            v?.occupiedByPlayer = false
            v?.speed = 0f
            activeVehicleId = null
            player.pos = player.pos + Vec3(1.6f, 0f, 0f)
            bannerText = "BAJASTE DEL VEHÍCULO"
            bannerTimer = 1.0f
            return true
        }
        val nearby = vehicles.firstOrNull { it.pos.horizontalDistTo(player.pos) <= 4.2f } ?: return false
        nearby.occupiedByPlayer = true
        activeVehicleId = nearby.id
        player.pos = nearby.pos.copy()
        player.yaw = nearby.yaw
        bannerText = "CYBER-ROVER ACTIVO"
        bannerTimer = 1.2f
        return true
    }

    fun reviveNearbyTeammate(): Boolean {
        if (!player.alive) return false
        val ally = bots.firstOrNull { it.team == CombatTeam.PLAYER && it.alive && it.downed && it.pos.horizontalDistTo(player.pos) <= 3.6f }
            ?: return false
        ally.downed = false
        ally.hp = 55f
        ally.bleedTimer = 0f
        spawnSparks(ally.pos + Vec3(0f, 1.0f, 0f), 0xFF00F5A0, 12)
        bannerText = "¡${ally.name} REANIMADO!"
        bannerTimer = 1.6f
        pushElim("${ally.name} fue reanimado")
        onAbilityEvent?.invoke()
        return true
    }

    fun dropMapPin() {
        val fwd = Vec3(-sin(player.yaw), 0f, -cos(player.yaw))
        val pin = safeForwardSpot(player.pos, fwd, 12f)
        if (mapPins.size >= 3) mapPins.removeAt(0)
        mapPins.add(pin)
        bannerText = "MARCADOR COLOCADO"
        bannerTimer = 1.0f
    }

    fun cycleSpectator() {
        val aliveList = bots.filter { it.alive && !it.isDummy }
        if (aliveList.isEmpty()) return
        spectateIndex = (spectateIndex + 1) % aliveList.size
        spectateTargetName = aliveList[spectateIndex].name
    }

    // Backwards-compatible wrapper for primary ability
    fun activateAbility(): Boolean = activatePrimary()
    fun activatePrimary(): Boolean = executeAbility(player.character.primaryAbility)
    fun activateSecondary(): Boolean = executeAbility(player.character.secondaryAbility)
    fun activateUltimate(): Boolean = executeAbility(player.character.ultimateAbility)

    private fun executeAbility(ability: AbilityDef): Boolean {
        if (paused || !player.alive || phase != MatchPhase.PLAYING || brPhase == BrPhase.DROPSHIP) return false
        val cd = when (ability.slot) {
            AbilitySlot.PRIMARY -> player.abilityCooldownSec
            AbilitySlot.SECONDARY -> player.secondaryCooldownSec
            AbilitySlot.ULTIMATE -> player.ultimateCooldownSec
        }
        if (cd > 0f) return false
        val cost = if (mode == GameMode.TRAINING) 0f else ability.energyCost
        if (player.energy < cost) return false

        player.energy = (player.energy - cost).coerceAtLeast(0f)
        val effCd = if (mode == GameMode.TRAINING) min(3.5f, effectiveCooldown(ability, player.character.id) * 0.35f)
        else effectiveCooldown(ability, player.character.id)

        when (ability.slot) {
            AbilitySlot.PRIMARY -> {
                player.abilityCooldownSec = effCd
                player.abilityActiveSec = max(player.abilityActiveSec, ability.durationSec)
            }
            AbilitySlot.SECONDARY -> player.secondaryCooldownSec = effCd
            AbilitySlot.ULTIMATE -> {
                player.ultimateCooldownSec = effCd
                player.abilityActiveSec = max(player.abilityActiveSec, ability.durationSec)
                celebrateTimer = 0.6f
            }
        }

        val forward = Vec3(-sin(player.yaw), 0f, -cos(player.yaw))
        val dmgScale = effectiveDamageScale(player.character.id)

        when (ability.kind) {
            AbilityKind.CAMOUFLAGE -> {
                player.isCloaked = true
                spawnSparks(player.pos + Vec3(0f, 1.0f, 0f), 0xFF00E5FF, 12)
            }
            AbilityKind.DASH -> {
                dashEntityForward(player, forward, 6.2f)
                spawnSparks(player.pos + Vec3(0f, 0.7f, 0f), 0xFF00E5FF, 10)
            }
            AbilityKind.SHADOW_STRIKE -> {
                dashEntityForward(player, forward, 10.5f)
                player.isCloaked = true
                damageEnemiesInRadius(player.pos, 4.2f, 34f * dmgScale, knockback = 4f)
                sensorPulses.add(SensorPulse(player.pos.copy(y = 0.2f), 0.5f, 5.2f, 0.55f, 0.55f, 0xFF00E5FF))
            }
            AbilityKind.SCANNER -> {
                sensorPulses.add(SensorPulse(player.pos.copy(y = 0.2f), 0.8f, 38f, 0.9f, 0.9f, 0xFFC084FC))
                bots.filter { it.team == CombatTeam.ENEMY && it.alive }.forEach {
                    it.sensorHighlightSec = ability.durationSec
                }
            }
            AbilityKind.HOLOGRAM -> {
                val decoyPos = safeForwardSpot(player.pos, forward, 3.2f)
                if (holograms.size >= 3) holograms.removeAt(0)
                holograms.add(
                    HologramDecoy(nextId++, CombatTeam.PLAYER, player.character, decoyPos, player.yaw, ability.durationSec, ability.durationSec)
                )
                spawnSparks(decoyPos + Vec3(0f, 1f, 0f), 0xFFC084FC, 10)
            }
            AbilityKind.GHOST_ZONE -> {
                addZone(ZoneKind.GHOST_ZONE, player.pos + forward * 5f, 7.2f, ability.durationSec, 0xFFC084FC)
                bots.filter { it.team == CombatTeam.ENEMY && it.alive }.forEach {
                    if (it.pos.horizontalDistTo(player.pos + forward * 5f) < 7.5f) {
                        it.sensorHighlightSec = ability.durationSec
                    }
                }
            }
            AbilityKind.ENERGY_SHIELD -> {
                player.shield = (player.shield + 55f).coerceAtMost(95f)
                spawnSparks(player.pos + Vec3(0f, 1.1f, 0f), 0xFF38BDF8, 10)
            }
            AbilityKind.NEON_SLASH -> {
                val hitCenter = player.pos + forward * 2.6f
                damageEnemiesInRadius(hitCenter, 3.6f, 38f * dmgScale, knockback = 3.5f)
                tracers.add(BulletTracer(player.pos + Vec3(0f, 1.2f, 0f), hitCenter + Vec3(0f, 1.1f, 0f), 0xFF38BDF8, 0.16f, 0.16f))
                spawnSparks(hitCenter + Vec3(0f, 1.0f, 0f), 0xFF38BDF8, 14)
            }
            AbilityKind.NEON_STORM -> {
                sensorPulses.add(SensorPulse(player.pos.copy(y = 0.25f), 0.6f, 7.5f, 0.65f, 0.65f, 0xFF38BDF8))
                damageEnemiesInRadius(player.pos, 7.2f, 44f * dmgScale, knockback = 6.5f)
                player.shield = (player.shield + 35f).coerceAtMost(95f)
            }
            AbilityKind.TOXIC_CLOUD -> addZone(ZoneKind.TOXIC_CLOUD, player.pos + forward * 5.2f, 4.8f, ability.durationSec, 0xFF00F5A0)
            AbilityKind.SENSOR_TRAP -> addZone(ZoneKind.SENSOR_TRAP, player.pos + forward * 2.5f, 3.2f, ability.durationSec, 0xFF00F5A0)
            AbilityKind.TOXIC_STORM -> addZone(ZoneKind.TOXIC_STORM, player.pos + forward * 6f, 7.8f, ability.durationSec, 0xFF00F5A0)
            AbilityKind.BARRIER -> {
                spawnBarrierWall(player.pos, forward, player.yaw, 240f)
                player.shield = (player.shield + 30f).coerceAtMost(100f)
            }
            AbilityKind.SHOCK_PULSE -> {
                sensorPulses.add(SensorPulse(player.pos.copy(y = 0.25f), 0.6f, 6.8f, 0.55f, 0.55f, 0xFFFFC83D))
                damageEnemiesInRadius(player.pos, 6.6f, 20f * dmgScale, knockback = 9.0f)
            }
            AbilityKind.PLASMA_DOME -> {
                addZone(ZoneKind.PLASMA_DOME, player.pos.copy(), 5.5f, ability.durationSec, 0xFFFFC83D)
                player.shield = (player.shield + 80f).coerceAtMost(100f)
            }
            AbilityKind.SHORT_TELEPORT -> {
                dashEntityForward(player, forward, 8.2f)
                sensorPulses.add(SensorPulse(player.pos.copy(y = 0.2f), 0.4f, 2.8f, 0.4f, 0.4f, 0xFFFF2A85))
            }
            AbilityKind.BEACON_MARKER -> {
                val markPos = safeForwardSpot(player.pos, forward, 7.5f)
                addZone(ZoneKind.BEACON_MARKER, markPos, 1.8f, ability.durationSec, 0xFFFF2A85)
                bots.filter { it.team == CombatTeam.ENEMY && it.alive && it.pos.horizontalDistTo(markPos) < 8f }
                    .forEach { it.sensorHighlightSec = 5f }
            }
            AbilityKind.QUANTUM_FIELD -> addZone(ZoneKind.QUANTUM_FIELD, player.pos.copy(), 6.8f, ability.durationSec, 0xFFFF2A85)
        }

        abilitiesUsed++
        if (ability.slot != AbilitySlot.SECONDARY) {
            recordReplayEvent(ReplayEventType.ABILITY, "${ability.name} activada")
        }
        bannerText = ability.name.uppercase()
        bannerTimer = 0.9f
        onAbilityEvent?.invoke()
        onAbilitySlotEvent?.invoke(ability.slot, ability.kind)
        return true
    }

    private fun addZone(kind: ZoneKind, rawCenter: Vec3, radius: Float, duration: Float, colorHex: Long) {
        val clamped = Vec3(
            rawCenter.x.coerceIn(-map.halfSize + 1.5f, map.halfSize - 1.5f),
            0f,
            rawCenter.z.coerceIn(-map.halfSize + 1.5f, map.halfSize - 1.5f)
        )
        if (activeZones.size >= 8) activeZones.removeAt(0)
        activeZones.add(ActiveZone(nextId++, kind, CombatTeam.PLAYER, clamped, radius, duration, duration, colorHex))
        spawnSparks(clamped + Vec3(0f, 0.8f, 0f), colorHex, 10)
    }

    private fun dashEntityForward(entity: FighterEntity, dir: Vec3, distance: Float) {
        val steps = 10
        val stepLen = distance / steps
        var cur = entity.pos
        for (i in 0 until steps) {
            val nextX = (cur.x + dir.x * stepLen).coerceIn(-map.halfSize + 0.7f, map.halfSize - 0.7f)
            val nextZ = (cur.z + dir.z * stepLen).coerceIn(-map.halfSize + 0.7f, map.halfSize - 0.7f)
            if (collidesAny(nextX, cur.y, cur.y + 1.75f, nextZ, 0.48f)) break
            cur = Vec3(nextX, cur.y, nextZ)
        }
        entity.pos = cur
    }

    private fun safeForwardSpot(origin: Vec3, forward: Vec3, dist: Float): Vec3 =
        Vec3(
            (origin.x + forward.x * dist).coerceIn(-map.halfSize + 1.2f, map.halfSize - 1.2f),
            0f,
            (origin.z + forward.z * dist).coerceIn(-map.halfSize + 1.2f, map.halfSize - 1.2f)
        )

    private fun damageEnemiesInRadius(center: Vec3, radius: Float, dmg: Float, knockback: Float) {
        for (b in bots) {
            if (b.team != CombatTeam.ENEMY || !b.alive) continue
            val d = b.pos.horizontalDistTo(center)
            if (d <= radius) {
                val falloff = (1f - (d / (radius * 1.4f))).coerceIn(0.45f, 1f)
                applyDamage(b, dmg * falloff, fromPlayer = true, isHeadshot = false, attacker = player)
                if (knockback > 0f && d > 0.05f && !b.isDummy) {
                    val push = (b.pos - center).normalized()
                    val nx = (b.pos.x + push.x * knockback * 0.45f).coerceIn(-map.halfSize + 0.8f, map.halfSize - 0.8f)
                    val nz = (b.pos.z + push.z * knockback * 0.45f).coerceIn(-map.halfSize + 0.8f, map.halfSize - 0.8f)
                    if (!collidesAny(nx, b.pos.y, b.pos.y + 1.7f, nz, 0.48f)) {
                        b.pos = b.pos.copy(x = nx, z = nz)
                    }
                }
            }
        }
    }

    private fun spawnBarrierWall(pos: Vec3, forward: Vec3, yaw: Float, maxHp: Float) {
        val dist = 3.1f
        val wx = (pos.x + forward.x * dist).coerceIn(-map.halfSize + 1.5f, map.halfSize - 1.5f)
        val wz = (pos.z + forward.z * dist).coerceIn(-map.halfSize + 1.5f, map.halfSize - 1.5f)
        if (glooWalls.size >= 6) glooWalls.removeAt(0)
        glooWalls.add(GlooWall(nextId++, CombatTeam.PLAYER, wx, wz, yaw, hp = maxHp, maxHp = maxHp))
    }

    fun deployGlooWall(): Boolean {
        if (paused || !player.alive || phase != MatchPhase.PLAYING || brPhase == BrPhase.DROPSHIP) return false
        if (glooCharges <= 0 || glooCooldownSec > 0f) return false
        val forward = Vec3(-sin(player.yaw), 0f, -cos(player.yaw))
        val maxHp = if (player.character.id == CharacterId.AEGIS || player.character.id == CharacterId.SOLAR) 220f else 180f
        spawnBarrierWall(player.pos, forward, player.yaw, maxHp)
        val infinite = mode == GameMode.TRAINING || customConfig?.infiniteGloo == true
        glooCharges = if (infinite) 4 else (glooCharges - 1).coerceAtLeast(0)
        glooCooldownSec = if (infinite) 0.8f else glooMaxCooldownSec
        onGlooEvent?.invoke()
        return true
    }

    private fun pushElim(text: String) {
        elimFeed.add(0, EliminationEvent(nextId++, text))
        if (elimFeed.size > 4) elimFeed.removeAt(elimFeed.lastIndex)
    }

    fun step(rawDt: Float, input: PlayerInputState) {
        if (paused) return
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt <= 0f) return

        hitmarkerAlpha = max(0f, hitmarkerAlpha - dt * 4.5f)
        hurtVignetteAlpha = max(0f, hurtVignetteAlpha - dt * 2.4f)
        if (bannerTimer > 0f) bannerTimer = max(0f, bannerTimer - dt)
        if (glooCooldownSec > 0f) glooCooldownSec = max(0f, glooCooldownSec - dt)
        if (weaponSwapSpeedBonusTimer > 0f) weaponSwapSpeedBonusTimer = max(0f, weaponSwapSpeedBonusTimer - dt)
        if (celebrateTimer > 0f) celebrateTimer = max(0f, celebrateTimer - dt)

        elimFeed.forEach { it.life -= dt }
        elimFeed.removeAll { it.life <= 0f }

        tracers.forEach { it.life -= dt }
        tracers.removeAll { it.life <= 0f }

        particles.forEach {
            it.life -= dt
            it.pos += it.vel * dt
            it.vel = it.vel.copy(y = it.vel.y - 12f * dt)
        }
        particles.removeAll { it.life <= 0f }

        sensorPulses.forEach {
            it.life -= dt
            val prog = 1f - (it.life / it.maxLife).coerceIn(0f, 1f)
            it.radius = 0.8f + prog * it.maxRadius
        }
        sensorPulses.removeAll { it.life <= 0f }

        activeDamagePopups.forEach {
            it.life -= dt
            it.worldPos = it.worldPos + Vec3(0f, 1.05f * dt, 0f)
        }
        activeDamagePopups.removeAll { it.life <= 0f }

        holograms.forEach { it.life -= dt }
        holograms.removeAll { it.life <= 0f }

        updateZones(dt)

        glooWalls.forEach {
            it.spawnProgress = min(1f, it.spawnProgress + dt * 5.2f)
            it.hitFlash = max(0f, it.hitFlash - dt * 5f)
        }
        glooWalls.removeAll { it.hp <= 0f }

        if (phase == MatchPhase.MATCH_END) {
            updateCamera(dt)
            return
        }

        if (phase == MatchPhase.ROUND_END) {
            roundTransitionSec -= dt
            if (roundTransitionSec <= 0f) {
                roundNumber++
                setupEntitiesForRound()
                phase = MatchPhase.PLAYING
                bannerText = "RONDA $roundNumber"
                bannerTimer = 1.8f
            }
            updateCamera(dt)
            return
        }

        totalMatchSec += dt

        // --- Battle Royale Phase Progression ---
        if (mode.isBattleRoyale) {
            updateBattleRoyalePhases(dt, input)
            if (brPhase == BrPhase.LOBBY_WAIT || brPhase == BrPhase.DROPSHIP) {
                updateCamera(dt)
                return
            }
        } else if (mode != GameMode.TRAINING) {
            roundTimerSec -= dt
            if (roundTimerSec <= 0f) {
                roundTimerSec = 0f
                val pAlive = if (player.alive) 1 else 0
                val allies = bots.count { it.team == CombatTeam.PLAYER && it.alive }
                val enemies = bots.count { it.team == CombatTeam.ENEMY && it.alive }
                finishRound((pAlive + allies) >= enemies)
                return
            }
        }

        if (brPhase != BrPhase.SPECTATING) {
            updatePlayer(dt, input)
        }
        updateBots(dt)
        updatePassives(dt)

        if (mode.isBattleRoyale) {
            updateSafeZone(dt)
            updateAliveCount()
            val enemyAlive = bots.count { it.team == CombatTeam.ENEMY && it.alive }
            val friendlyAlive = (if (player.alive) 1 else 0) + bots.count { it.team == CombatTeam.PLAYER && it.alive && !it.downed }
            if (enemyAlive == 0 && (player.alive || friendlyAlive > 0)) {
                playerPlacement = 1
                finishBattleRoyale(victory = true)
            } else if (!player.alive && friendlyAlive == 0) {
                playerPlacement = (enemyAlive + 1).coerceIn(2, totalBrPlayers)
                finishBattleRoyale(victory = false)
            } else if (!player.alive && brPhase == BrPhase.ACTIVE) {
                brPhase = BrPhase.SPECTATING
                if (playerPlacement <= 1) playerPlacement = (enemyAlive + 2).coerceIn(2, totalBrPlayers)
                cycleSpectator()
            }
        } else if (mode != GameMode.TRAINING) {
            val friendlyAlive = (if (player.alive) 1 else 0) + bots.count { it.team == CombatTeam.PLAYER && it.alive }
            val enemyAlive = bots.count { it.team == CombatTeam.ENEMY && it.alive }
            if (enemyAlive == 0) {
                finishRound(playerTeamWon = true)
            } else if (friendlyAlive == 0) {
                finishRound(playerTeamWon = false)
            }
        }

        updateCamera(dt)
    }

    private fun updateBattleRoyalePhases(dt: Float, input: PlayerInputState) {
        when (brPhase) {
            BrPhase.LOBBY_WAIT -> {
                brWaitTimer -= dt
                if (brWaitTimer <= 0f) {
                    brPhase = BrPhase.DROPSHIP
                    dropshipPos = Vec3(-map.halfSize * 0.78f, 26f, -map.halfSize * 0.65f)
                    bannerText = "NAVE DE DESPLIEGUE · PULSA SALTAR"
                    bannerTimer = 3.0f
                }
            }
            BrPhase.DROPSHIP -> {
                dropshipPos = dropshipPos + Vec3(10.5f * dt, 0f, 8.8f * dt)
                player.pos = dropshipPos.copy()
                if (dropshipPos.x > map.halfSize * 0.72f || dropshipPos.z > map.halfSize * 0.72f) {
                    jumpFromDropship()
                }
            }
            BrPhase.PARACHUTE -> {
                val pilotBonus = if (player.character.id == CharacterId.PILOT) 1.25f else 1.0f
                val fwd = Vec3(-sin(player.yaw), 0f, -cos(player.yaw))
                val rgt = Vec3(cos(player.yaw), 0f, -sin(player.yaw))
                val steer = (rgt * input.moveX + fwd * (-input.moveY))
                val nx = (player.pos.x + steer.x * 9.5f * pilotBonus * dt).coerceIn(-map.halfSize + 2f, map.halfSize - 2f)
                val nz = (player.pos.z + steer.z * 9.5f * pilotBonus * dt).coerceIn(-map.halfSize + 2f, map.halfSize - 2f)
                val ny = player.pos.y - 4.8f * dt
                val groundY = findSupportingGroundY(nx, nz, player.pos.y, 0.48f)
                if (ny <= groundY) {
                    player.pos = Vec3(nx, groundY, nz)
                    player.grounded = true
                    player.vel = Vec3.ZERO
                    brPhase = BrPhase.ACTIVE
                    recordReplayEvent(ReplayEventType.DROP_LAND, "Aterrizaje en ${mapId.label}")
                    bannerText = "¡EN COMBATE! · BUSCA BOTÍN"
                    bannerTimer = 2.0f
                } else {
                    player.pos = Vec3(nx, ny, nz)
                }
            }
            else -> Unit
        }
    }

    private fun updateSafeZone(dt: Float) {
        if (brPhase != BrPhase.ACTIVE && brPhase != BrPhase.SPECTATING) return
        val fast = customConfig?.fastZone == true
        if (!safeZoneShrinking) {
            safeZoneTimer -= dt * (if (fast) 1.85f else 1.0f)
            if (safeZoneTimer <= 0f) {
                safeZoneShrinking = true
                recordReplayEvent(ReplayEventType.ZONE_SHRINK, "Reducción de zona segura (${safeZoneRadius.toInt()}m)")
                bannerText = "¡LA ZONA SEGURA SE REDUCE!"
                bannerTimer = 2.2f
            }
        } else {
            val shrinkRate = if (fast) 2.75f else 1.45f
            safeZoneRadius = max(safeZoneTargetRadius, safeZoneRadius - shrinkRate * dt)
            if (safeZoneRadius <= safeZoneTargetRadius + 0.1f) {
                safeZoneShrinking = false
                safeZoneTimer = if (fast) 8f else 15f
                safeZoneTargetRadius = max(6f, safeZoneTargetRadius * 0.65f)
            }
        }

        // Storm damage outside safe zone
        if (player.alive) {
            val d = player.pos.horizontalDistTo(safeZoneCenter)
            outsideSafeZone = d > safeZoneRadius
            if (outsideSafeZone) {
                val resistance = if (player.character.id == CharacterId.LYRA || player.character.id == CharacterId.FROST) 0.5f else 1.0f
                applyDamage(player, 3.8f * resistance * dt, fromPlayer = false, isHeadshot = false, attacker = null, isStorm = true)
            }
        } else {
            outsideSafeZone = false
        }

        for (b in bots) {
            if (!b.alive) continue
            if (b.pos.horizontalDistTo(safeZoneCenter) > safeZoneRadius) {
                applyDamage(b, 3.5f * dt, fromPlayer = false, isHeadshot = false, attacker = null, isStorm = true)
            }
        }
    }

    private fun updateAliveCount() {
        aliveCount = (if (player.alive) 1 else 0) + bots.count { it.alive }
    }

    private fun updateZones(dt: Float) {
        playerInToxicZone = false
        playerInGhostZone = false
        playerInQuantumField = false

        for (zone in activeZones) {
            zone.life -= dt
            when (zone.kind) {
                ZoneKind.TOXIC_CLOUD, ZoneKind.TOXIC_STORM -> {
                    val dps = if (zone.kind == ZoneKind.TOXIC_STORM) 13f else 8f
                    for (b in bots) {
                        if (b.team == CombatTeam.ENEMY && b.alive && b.pos.horizontalDistTo(zone.center) <= zone.radius) {
                            applyDamage(b, dps * dt, fromPlayer = true, isHeadshot = false, attacker = player)
                        }
                    }
                    if (player.pos.horizontalDistTo(zone.center) <= zone.radius) playerInToxicZone = true
                }
                ZoneKind.GHOST_ZONE -> {
                    if (player.pos.horizontalDistTo(zone.center) <= zone.radius) playerInGhostZone = true
                    for (b in bots) {
                        if (b.team == CombatTeam.ENEMY && b.alive && b.pos.horizontalDistTo(zone.center) <= zone.radius) {
                            b.sensorHighlightSec = max(b.sensorHighlightSec, 0.5f)
                        }
                    }
                }
                ZoneKind.SENSOR_TRAP -> {
                    for (b in bots) {
                        if (b.team == CombatTeam.ENEMY && b.alive && b.pos.horizontalDistTo(zone.center) <= zone.radius) {
                            b.sensorHighlightSec = 4.5f
                            applyDamage(b, 6f * dt, fromPlayer = true, isHeadshot = false, attacker = player)
                        }
                    }
                }
                ZoneKind.PLASMA_DOME -> {
                    if (player.alive && player.pos.horizontalDistTo(zone.center) <= zone.radius) {
                        player.shield = min(100f, player.shield + 8f * dt)
                    }
                }
                ZoneKind.QUANTUM_FIELD -> {
                    if (player.alive && player.pos.horizontalDistTo(zone.center) <= zone.radius) {
                        playerInQuantumField = true
                        player.energy = min(100f, player.energy + 10f * dt)
                    }
                }
                ZoneKind.BEACON_MARKER -> Unit
            }
        }
        activeZones.removeAll { it.life <= 0f }
    }

    private fun updatePassives(dt: Float) {
        proximityAlert = if ((player.character.id == CharacterId.NOVA || player.character.id == CharacterId.PILOT) && player.alive) {
            bots.any { it.team == CombatTeam.ENEMY && it.alive && !it.isDummy && it.pos.horizontalDistTo(player.pos) < 12.5f }
        } else {
            false
        }
        player.shieldFromBarrier = if ((player.character.id == CharacterId.AEGIS || player.character.id == CharacterId.SOLAR) && player.alive) {
            glooWalls.any { it.team == CombatTeam.PLAYER && Vec3(it.cx, 0f, it.cz).horizontalDistTo(player.pos) < 4.5f }
        } else {
            false
        }
        if (player.alive) {
            player.energy = min(100f, player.energy + (if (mode == GameMode.TRAINING) 22f else 6.8f) * dt)
        }
    }

    private fun updatePlayer(dt: Float, input: PlayerInputState) {
        updateFighterTimers(player, dt)
        if (!player.alive || brPhase == BrPhase.PARACHUTE) return

        // Vehicle driving mode with wall sliding & enemy ramming impact
        val activeV = activeVehicleId?.let { vid -> vehicles.firstOrNull { it.id == vid } }
        if (activeV != null) {
            val steer = -input.moveX * 2.4f * dt
            activeV.yaw += steer
            val accel = -input.moveY
            activeV.speed = (activeV.speed + accel * 18f * dt).coerceIn(-6f, 16.5f) * 0.96f
            val fwd = Vec3(-sin(activeV.yaw), 0f, -cos(activeV.yaw))
            var vx = (activeV.pos.x + fwd.x * activeV.speed * dt).coerceIn(-map.halfSize + 2.2f, map.halfSize - 2.2f)
            var vz = (activeV.pos.z + fwd.z * activeV.speed * dt).coerceIn(-map.halfSize + 2.2f, map.halfSize - 2.2f)
            val blockedX = collidesAny(vx, activeV.pos.y, activeV.pos.y + 1.5f, activeV.pos.z, 1.2f)
            if (blockedX) vx = activeV.pos.x
            val blockedZ = collidesAny(vx, activeV.pos.y, activeV.pos.y + 1.5f, vz, 1.2f)
            if (blockedZ) vz = activeV.pos.z
            if (blockedX && blockedZ) {
                activeV.speed *= -0.35f
                cameraShakeIntensity = max(cameraShakeIntensity, 0.25f)
            } else if (blockedX || blockedZ) {
                activeV.speed *= 0.85f
            }
            activeV.pos = Vec3(vx, 0f, vz)
            // Ramming damage against enemy fighters when moving fast
            if (abs(activeV.speed) > 5.5f) {
                for (b in bots) {
                    if (b.team == CombatTeam.ENEMY && b.alive && b.pos.horizontalDistTo(activeV.pos) < 2.2f) {
                        val ramDmg = (abs(activeV.speed) * 4.5f).coerceIn(22f, 80f)
                        applyDamage(b, ramDmg, fromPlayer = true, isHeadshot = false, attacker = player)
                        b.pos = b.pos + fwd * 1.8f
                        spawnSparks(b.pos + Vec3(0f, 1.0f, 0f), 0xFFFFC83D, 8)
                        cameraShakeIntensity = max(cameraShakeIntensity, 0.35f)
                        activeV.speed *= 0.65f
                    }
                }
            }
            player.pos = activeV.pos.copy()
            player.yaw = activeV.yaw
            player.vel = fwd * activeV.speed
            return
        }

        val isSliding = player.slideTimer > 0f
        player.crouching = (input.crouching || isSliding) && player.grounded
        player.aiming = input.aiming && !isSliding
        val isMoving = (input.moveX * input.moveX + input.moveY * input.moveY) > 0.04f
        player.sprinting = input.sprint && isMoving && !player.crouching && !player.aiming

        var speed = 5.4f * player.character.baseSpeedMult
        if ((player.character.id == CharacterId.KAIRO || player.character.id == CharacterId.SHADOW) && player.crouching && !isSliding) speed *= 1.12f
        if (player.sprinting) speed *= 1.40f
        if (player.crouching && !isSliding) speed *= 0.62f
        if (player.aiming) speed *= 0.72f
        if (playerInToxicZone && player.character.id != CharacterId.LYRA) speed *= 0.85f

        val moveVec = if (isSliding) {
            player.slideDir * (speed * 1.62f)
        } else {
            val forward = Vec3(-sin(player.yaw), 0f, -cos(player.yaw))
            val right = Vec3(cos(player.yaw), 0f, -sin(player.yaw))
            val wishDir = (right * input.moveX + forward * (-input.moveY))
            val len = wishDir.length()
            if (len > 0.01f) wishDir * (speed / max(1f, len)) else Vec3.ZERO
        }

        moveEntityWithCollisions(player, moveVec, dt)

        if (isMoving && player.grounded && !isSliding) {
            footstepAccum += dt * (if (player.sprinting) 2.9f else 2.0f)
            if (footstepAccum >= 1f) {
                footstepAccum = 0f
                onFootstepEvent?.invoke()
            }
        }

        if (brAutoLoot && mode.isBattleRoyale) {
            val nearby = lootItems.firstOrNull { !it.picked && it.pos.horizontalDistTo(player.pos) <= 1.9f }
            if (nearby != null) applyLoot(nearby)
        }

        if (aimAssistEnabled && (input.aiming || input.firing || isMoving)) {
            applySoftAimAssist(dt)
        }

        // Phase 3: smooth automatic recoil recovery & dynamic bloom decay
        timeSinceLastShot += dt
        if (timeSinceLastShot > 0.14f && recoilPitchAccum > 0f) {
            val recover = min(recoilPitchAccum, dt * 0.42f)
            recoilPitchAccum -= recover
            player.pitch = (player.pitch - recover).coerceIn(-0.72f, 1.02f)
        }
        shotBloomDeg = max(0f, shotBloomDeg - dt * (if (input.aiming) 7.5f else 5.0f))
        cameraShakeIntensity = max(0f, cameraShakeIntensity - dt * 1.8f)
        cameraShakeTime += dt * 42f

        if (input.firing && player.fireCooldownSec <= 0f && player.reloadingSec <= 0f) {
            fireFromFighter(player, isPlayer = true)
        }
    }

    internal fun applySoftAimAssist(dt: Float) {
        if (!aimAssistEnabled) return
        val eye = player.pos + Vec3(0f, if (player.crouching) 1.05f else 1.48f, 0f)
        val lookDir = directionFromAngles(player.yaw, player.pitch)
        val coneRad = Math.toRadians(aimAssistLevel.coneDeg.toDouble()).toFloat()
        var bestTarget: FighterEntity? = null
        var bestAngle = coneRad

        for (b in bots) {
            if (b.team != CombatTeam.ENEMY || !b.alive) continue
            val targetHeight = if (b.crouching) 0.78f else 1.15f
            val targetPt = b.pos + Vec3(0f, targetHeight, 0f)
            val delta = targetPt - eye
            val dist = delta.length()
            if (dist > 48f || dist < 1.2f) continue
            val dir = delta * (1f / dist)
            val dot = (lookDir.x * dir.x + lookDir.y * dir.y + lookDir.z * dir.z).coerceIn(-1f, 1f)
            val angle = acos(dot)
            if (angle < bestAngle && hasLineOfSight(eye, targetPt)) {
                bestAngle = angle
                bestTarget = b
            }
        }
        val target = bestTarget ?: return
        val aimY = if (target.crouching) 0.80f else 1.18f
        val delta = (target.pos + Vec3(0f, aimY, 0f)) - eye
        val horiz = sqrt(delta.x * delta.x + delta.z * delta.z).coerceAtLeast(0.01f)
        val desiredYaw = atan2(-delta.x, -delta.z)
        val desiredPitch = atan2(delta.y, horiz).coerceIn(-0.62f, 0.72f)
        val t = (aimAssistLevel.pullStrength * dt * 4.5f).coerceIn(0f, 0.25f)
        player.yaw = lerpAngle(player.yaw, desiredYaw, t)
        player.pitch += (desiredPitch - player.pitch) * t
    }

    private fun updateBots(dt: Float) {
        for (bot in bots) {
            updateFighterTimers(bot, dt)
            if (!bot.alive) {
                if (bot.isDummy) {
                    bot.respawnTimer -= dt
                    if (bot.respawnTimer <= 0f) {
                        bot.hp = bot.maxHp
                        bot.alive = true
                        bot.hitFlash = 0.5f
                    }
                }
                continue
            }
            if (bot.downed) {
                bot.bleedTimer -= dt
                if (bot.bleedTimer <= 0f) {
                    bot.alive = false
                    bot.downed = false
                    pushElim("${bot.name} fue eliminado")
                }
                continue
            }
            if (bot.isDummy) {
                if (bot.isMovingDummy) {
                    bot.dummyPhase += dt * 1.6f
                    val offset = sin(bot.dummyPhase) * 3.8f
                    bot.pos = bot.dummyOrigin.copy(x = (bot.dummyOrigin.x + offset).coerceIn(-map.halfSize + 2f, map.halfSize - 2f))
                }
                continue
            }

            // BR bots move inward if outside safe zone
            if (mode.isBattleRoyale && bot.pos.horizontalDistTo(safeZoneCenter) > safeZoneRadius * 0.9f) {
                val inward = (safeZoneCenter - bot.pos).normalized()
                bot.yaw = lerpAngle(bot.yaw, atan2(-inward.x, -inward.z), dt * 3.5f)
                moveEntityWithCollisions(bot, inward * (3.6f * botDifficulty.strafeSpeedMult), dt)
                continue
            }

            val decoy = if (bot.team == CombatTeam.ENEMY) {
                holograms.minByOrNull { it.pos.horizontalDistTo(bot.pos) }
            } else null

            val target = findClosestTarget(bot)
            if (target == null) {
                // Follow player gently if allied teammate in BR
                if (bot.team == CombatTeam.PLAYER && player.alive && bot.pos.horizontalDistTo(player.pos) > 6.5f) {
                    val toward = (player.pos - bot.pos).normalized()
                    bot.yaw = lerpAngle(bot.yaw, atan2(-toward.x, -toward.z), dt * 3.5f)
                    moveEntityWithCollisions(bot, toward * 4.2f, dt)
                }
                continue
            }

            val aimTargetPos = if (decoy != null && decoy.pos.horizontalDistTo(bot.pos) < target.pos.horizontalDistTo(bot.pos) * 0.9f) {
                decoy.pos
            } else {
                target.pos
            }

            val dist = bot.pos.horizontalDistTo(aimTargetPos)
            if (decoy == null && target.isCloaked && !botDifficulty.seesThroughCloak && dist > 8.5f) {
                bot.botDecisionTimer -= dt
                moveEntityWithCollisions(bot, Vec3(sin(bot.animPhase * 0.4f) * 1.6f, 0f, cos(bot.animPhase * 0.4f) * 1.6f), dt)
                continue
            }

            val toTarget = aimTargetPos - bot.pos
            val desiredYaw = atan2(-toTarget.x, -toTarget.z)
            val turnSpeed = when (botDifficulty) {
                BotDifficulty.EASY -> 2.8f
                BotDifficulty.NORMAL -> 4.6f
                BotDifficulty.HARD -> 6.5f
                BotDifficulty.EXTREME -> 8.2f
            }
            bot.yaw = lerpAngle(bot.yaw, desiredYaw, dt * turnSpeed)
            bot.pitch = ((aimTargetPos.y - bot.pos.y) / max(1f, dist)).coerceIn(-0.35f, 0.35f)

            bot.botDecisionTimer -= dt
            if (bot.botDecisionTimer <= 0f) {
                bot.botDecisionTimer = when (botDifficulty) {
                    BotDifficulty.EASY -> 2.2f + Random.nextFloat() * 1.8f
                    BotDifficulty.NORMAL -> 1.5f + Random.nextFloat() * 1.4f
                    BotDifficulty.HARD -> 1.1f + Random.nextFloat() * 1.0f
                    BotDifficulty.EXTREME -> 0.8f + Random.nextFloat() * 0.7f
                }
                bot.botStrafeDir = if (Random.nextBoolean()) 1f else -1f
                bot.botCoverTarget = if (botDifficulty.usesCover && bot.hp < 45f && map.coverNodes.isNotEmpty()) {
                    map.coverNodes.minByOrNull { it.horizontalDistTo(bot.pos) }
                } else null
            }

            val baseMoveSpeed = 3.5f * botDifficulty.strafeSpeedMult
            val moveDir = if (bot.botCoverTarget != null) {
                val cDir = (bot.botCoverTarget!! - bot.pos).normalized()
                Vec3(cDir.x * baseMoveSpeed, 0f, cDir.z * baseMoveSpeed)
            } else {
                val fwd = Vec3(-sin(bot.yaw), 0f, -cos(bot.yaw))
                val rgt = Vec3(cos(bot.yaw), 0f, -sin(bot.yaw))
                val advance = when {
                    dist > 15f -> 0.75f
                    dist < 7.5f -> -0.45f
                    else -> 0f
                }
                (fwd * advance + rgt * (bot.botStrafeDir * 0.72f)).normalized() * baseMoveSpeed
            }
            moveEntityWithCollisions(bot, moveDir, dt)

            val canSee = hasLineOfSight(bot.pos.copy(y = 1.4f), aimTargetPos.copy(y = 1.3f)) && dist < bot.weapon.range * 0.88f
            if (!canSee) {
                bot.botReactionTimer = botDifficulty.reactionDelaySec * botReactionScale.coerceIn(0.6f, 1.8f)
                bot.botBurstShotsLeft = 0
                continue
            }
            if (bot.botReactionTimer > 0f) {
                bot.botReactionTimer -= dt
                continue
            }

            if (bot.reloadingSec <= 0f && bot.fireCooldownSec <= 0f) {
                if (bot.ammoInMag <= 0) {
                    bot.reloadingSec = bot.weapon.reloadSec * (if (botDifficulty == BotDifficulty.EASY) 1.55f else 1.15f)
                    bot.botBurstShotsLeft = 0
                } else {
                    if (bot.botBurstShotsLeft <= 0) {
                        if (Random.nextFloat() <= botDifficulty.fireBurstChance) {
                            bot.botBurstShotsLeft = when (botDifficulty) {
                                BotDifficulty.EASY -> 1 + Random.nextInt(2)
                                BotDifficulty.NORMAL -> 2 + Random.nextInt(3)
                                BotDifficulty.HARD -> 3 + Random.nextInt(4)
                                BotDifficulty.EXTREME -> 4 + Random.nextInt(4)
                            }
                        } else {
                            bot.fireCooldownSec = 0.45f + Random.nextFloat() * 0.35f
                            continue
                        }
                    }
                    bot.botBurstShotsLeft--
                    fireFromFighter(bot, isPlayer = false)
                    if (botDifficulty == BotDifficulty.EASY) {
                        bot.fireCooldownSec = max(bot.fireCooldownSec, 0.58f)
                    } else if (botDifficulty == BotDifficulty.NORMAL) {
                        bot.fireCooldownSec = max(bot.fireCooldownSec, 0.28f)
                    }
                }
            }
        }
    }

    private fun updateFighterTimers(f: FighterEntity, dt: Float) {
        f.recoilKick = max(0f, f.recoilKick - dt * 6f)
        f.hitFlash = max(0f, f.hitFlash - dt * 5f)
        f.muzzleFlash = max(0f, f.muzzleFlash - dt * 16f)
        f.shootAnimTimer = max(0f, f.shootAnimTimer - dt)
        f.healAnimTimer = max(0f, f.healAnimTimer - dt)
        f.fireCooldownSec = max(0f, f.fireCooldownSec - dt)
        f.sensorHighlightSec = max(0f, f.sensorHighlightSec - dt)
        if (f.slideTimer > 0f) {
            f.slideTimer = max(0f, f.slideTimer - dt)
            if (f.slideTimer == 0f) {
                f.crouching = false
            }
        }
        f.slideCooldown = max(0f, f.slideCooldown - dt)
        f.timeSinceDamaged += dt

        if (f.abilityCooldownSec > 0f) f.abilityCooldownSec = max(0f, f.abilityCooldownSec - dt)
        if (f.secondaryCooldownSec > 0f) f.secondaryCooldownSec = max(0f, f.secondaryCooldownSec - dt)
        if (f.ultimateCooldownSec > 0f) f.ultimateCooldownSec = max(0f, f.ultimateCooldownSec - dt)

        if (f.abilityActiveSec > 0f) {
            f.abilityActiveSec = max(0f, f.abilityActiveSec - dt)
            if (f.abilityActiveSec <= 0f) {
                f.isCloaked = false
                if (f.character.id == CharacterId.VOLT || f.character.id == CharacterId.AEGIS) {
                    f.shield = max(0f, f.shield - 15f)
                }
            }
        }

        if (f.reloadingSec > 0f) {
            f.reloadingSec -= dt
            if (f.reloadingSec <= 0f) {
                val needed = f.weapon.magSize - f.ammoInMag
                val taken = if (mode == GameMode.TRAINING && f.id == "player") needed else min(needed, f.reserveAmmo)
                f.ammoInMag += taken
                if (mode != GameMode.TRAINING || f.id != "player") {
                    f.reserveAmmo -= taken
                }
            }
        }
    }

    private fun findSupportingGroundY(px: Float, pz: Float, curY: Float, radius: Float): Float {
        var groundY = 0f
        for (block in map.blocks) {
            if (!block.blocksPlayer) continue
            val nearX = px.coerceIn(block.minX, block.maxX)
            val nearZ = pz.coerceIn(block.minZ, block.maxZ)
            val dx = px - nearX
            val dz = pz - nearZ
            if (dx * dx + dz * dz <= radius * radius) {
                // Only treat as standable surface if entity is above or slightly below top edge (step-up)
                if (block.maxY <= curY + 0.55f && block.maxY > groundY) {
                    groundY = block.maxY
                }
            }
        }
        return groundY
    }

    private fun moveEntityWithCollisions(entity: FighterEntity, wishVel: Vec3, dt: Float) {
        val radius = 0.48f
        val height = if (entity.crouching) 1.25f else 1.85f

        // Smooth responsive horizontal acceleration & tight damping
        val accelRate = if (entity.grounded) 14f else 6.5f
        val blend = (dt * accelRate).coerceIn(0f, 1f)
        val horizVx = entity.vel.x + (wishVel.x - entity.vel.x) * blend
        val horizVz = entity.vel.z + (wishVel.z - entity.vel.z) * blend

        var nx = entity.pos.x + horizVx * dt
        var nz = entity.pos.z + horizVz * dt

        if (collidesAny(nx, entity.pos.y + 0.56f, entity.pos.y + height, entity.pos.z, radius)) nx = entity.pos.x
        if (collidesAny(nx, entity.pos.y + 0.56f, entity.pos.y + height, nz, radius)) nz = entity.pos.z

        val gravity = if (customConfig?.lowGravity == true) 10.8f else 19.5f
        var vy = entity.vel.y - gravity * dt
        var ny = entity.pos.y + vy * dt
        val groundY = findSupportingGroundY(nx, nz, entity.pos.y, radius)
        if (ny <= groundY) {
            ny = groundY
            vy = 0f
            entity.grounded = true
        } else {
            entity.grounded = false
        }

        nx = nx.coerceIn(-map.halfSize + radius + 0.2f, map.halfSize - radius - 0.2f)
        nz = nz.coerceIn(-map.halfSize + radius + 0.2f, map.halfSize - radius - 0.2f)

        val moved = abs(nx - entity.pos.x) + abs(nz - entity.pos.z)
        entity.animPhase += if (moved > 0.002f) dt * (if (entity.sprinting) 13f else 9f) else dt * 1.6f
        entity.pos = Vec3(nx, ny, nz)
        entity.vel = Vec3(horizVx, vy, horizVz)
    }

    private fun collidesAny(px: Float, pyBottom: Float, pyTop: Float, pz: Float, radius: Float): Boolean {
        for (block in map.blocks) {
            if (block.blocksPlayer && block.intersectsCylinder(px, pyBottom, pyTop, pz, radius)) return true
        }
        for (wall in glooWalls) {
            if (wall.intersectsCylinder(px, pyBottom, pyTop, pz, radius)) return true
        }
        return false
    }

    private fun fireFromFighter(shooter: FighterEntity, isPlayer: Boolean) {
        val weapon = shooter.weapon

        // Melee weapon swing (Katana Neón)
        if (weapon.category == WeaponCategory.MELEE) {
            shooter.fireCooldownSec = 1f / weapon.fireRateRps
            shooter.recoilKick = 0.5f
            shooter.shootAnimTimer = 0.35f
            if (isPlayer) {
                shotsFired++
                onShotEvent?.invoke(weapon)
                val fwd = Vec3(-sin(shooter.yaw), 0f, -cos(shooter.yaw))
                val arcCenter = shooter.pos + fwd * 2.1f
                damageEnemiesInRadius(arcCenter, 3.4f, weapon.damage * effectiveDamageScale(player.character.id), knockback = 3.0f)
                tracers.add(BulletTracer(shooter.pos + Vec3(0f, 1.2f, 0f), arcCenter + Vec3(0f, 1.1f, 0f), weapon.accentColor, 0.14f, 0.14f))
                spawnSparks(arcCenter + Vec3(0f, 1.1f, 0f), weapon.accentColor, 10)
            }
            return
        }

        if (shooter.ammoInMag <= 0) {
            if (isPlayer) startReload()
            return
        }
        shooter.ammoInMag -= 1

        // EMP Grenade blast
        if (weapon.category == WeaponCategory.GRENADE) {
            shooter.fireCooldownSec = 1f / weapon.fireRateRps
            shooter.shootAnimTimer = 0.35f
            if (isPlayer) {
                shotsFired++
                onExplosionEvent?.invoke()
                val fwd = directionFromAngles(shooter.yaw, shooter.pitch)
                val impact = safeForwardSpot(shooter.pos, fwd, 12.5f)
                sensorPulses.add(SensorPulse(impact + Vec3(0f, 0.2f, 0f), 0.5f, 6.2f, 0.55f, 0.55f, 0xFFFF6B35))
                spawnSparks(impact + Vec3(0f, 0.8f, 0f), 0xFFFF6B35, 18)
                damageEnemiesInRadius(impact, 6.2f, weapon.damage * effectiveDamageScale(player.character.id), knockback = 6f)
                if (shooter.ammoInMag == 0) startReload()
            }
            return
        }

        val quantumBoost = isPlayer && playerInQuantumField
        val rateMult = if (quantumBoost) 1.24f else 1.0f
        shooter.fireCooldownSec = 1f / (weapon.fireRateRps * rateMult)
        shooter.muzzleFlash = 1f
        shooter.shootAnimTimer = 0.28f
        shooter.recoilKick = min(1f, shooter.recoilKick + 0.35f)
        if (isPlayer) {
            shotsFired++
            timeSinceLastShot = 0f
            val crouchRecoilMult = if (shooter.crouching) 0.80f else 1.0f
            val adsRecoilMult = if (shooter.aiming) 0.60f else 1.0f
            val kickRad = Math.toRadians(weapon.recoilDeg.toDouble()).toFloat() * 0.14f * crouchRecoilMult * adsRecoilMult
            shooter.pitch = (shooter.pitch + kickRad).coerceIn(-0.72f, 1.02f)
            recoilPitchAccum = min(0.24f, recoilPitchAccum + kickRad)
            shotBloomDeg = min(weapon.spreadDeg * 1.8f + 1.2f, shotBloomDeg + weapon.recoilDeg * 0.35f)
            cameraShakeIntensity = max(cameraShakeIntensity, (weapon.recoilDeg * 0.03f).coerceIn(0.03f, 0.22f))
            onShotEvent?.invoke(weapon)
        }

        val eyeOrigin = shooter.pos + Vec3(0f, if (shooter.crouching) 1.05f else 1.48f, 0f)
        val rightVec = Vec3(cos(shooter.yaw), 0f, -sin(shooter.yaw))
        val muzzleOrigin = eyeOrigin + rightVec * 0.26f + Vec3(0f, -0.10f, 0f)
        val baseDir = directionFromAngles(shooter.yaw, shooter.pitch)
        val spreadDeg = if (isPlayer) {
            val baseSpread = if (shooter.aiming) weapon.spreadDeg * 0.35f else weapon.spreadDeg
            val crouchBonus = if (shooter.crouching) 0.78f else 1.0f
            (baseSpread + shotBloomDeg * 0.45f) * crouchBonus
        } else {
            max(weapon.spreadDeg, botDifficulty.aimSpreadDeg * (2f - botAccuracyScale.coerceIn(0.4f, 1.6f)))
        }

        val targets = if (mode.isBattleRoyale && shooter.team == CombatTeam.ENEMY) {
            buildList {
                if (player.alive) add(player)
                addAll(bots.filter { it.alive && !it.downed && it.id != shooter.id && it.squadGroup != shooter.squadGroup })
            }
        } else if (shooter.team == CombatTeam.PLAYER) {
            bots.filter { it.team == CombatTeam.ENEMY && it.alive }
        } else {
            buildList {
                if (player.alive) add(player)
                addAll(bots.filter { it.team == CombatTeam.PLAYER && it.alive && !it.downed })
            }
        }

        for (p in 0 until weapon.pellets) {
            val spreadRad = Math.toRadians(spreadDeg.toDouble()).toFloat()
            val dir = Vec3(
                baseDir.x + (Random.nextFloat() * 2f - 1f) * spreadRad,
                baseDir.y + (Random.nextFloat() * 2f - 1f) * spreadRad * 0.65f,
                baseDir.z + (Random.nextFloat() * 2f - 1f) * spreadRad
            ).normalized()

            var bestDist = weapon.range
            var hitTarget: FighterEntity? = null
            var hitHead = false
            var hitLimb = false
            var hitWall: GlooWall? = null

            for (block in map.blocks) {
                if (!block.blocksBullets) continue
                val d = block.rayIntersect(eyeOrigin, dir, bestDist)
                if (d < bestDist) bestDist = d
            }

            for (wall in glooWalls) {
                val d = wall.rayIntersect(eyeOrigin, dir, bestDist)
                if (d < bestDist) {
                    bestDist = d
                    hitWall = wall
                    hitTarget = null
                }
            }

            for (t in targets) {
                val headCenter = t.pos + Vec3(0f, if (t.crouching) 1.08f else 1.56f, 0f)
                val bodyCenter = t.pos + Vec3(0f, if (t.crouching) 0.65f else 0.98f, 0f)
                val legsCenter = t.pos + Vec3(0f, 0.36f, 0f)
                val dHead = raySphereIntersect(eyeOrigin, dir, headCenter, 0.34f, bestDist)
                if (dHead < bestDist) {
                    bestDist = dHead
                    hitTarget = t
                    hitHead = true
                    hitLimb = false
                    hitWall = null
                } else {
                    val dBody = raySphereIntersect(eyeOrigin, dir, bodyCenter, 0.56f, bestDist)
                    if (dBody < bestDist) {
                        bestDist = dBody
                        hitTarget = t
                        hitHead = false
                        hitLimb = false
                        hitWall = null
                    } else if (!t.crouching) {
                        val dLegs = raySphereIntersect(eyeOrigin, dir, legsCenter, 0.42f, bestDist)
                        if (dLegs < bestDist) {
                            bestDist = dLegs
                            hitTarget = t
                            hitHead = false
                            hitLimb = true
                            hitWall = null
                        }
                    }
                }
            }

            val endPt = eyeOrigin + dir * bestDist
            tracers.add(BulletTracer(muzzleOrigin + dir * 0.45f, endPt, weapon.accentColor, 0.085f, 0.085f))

            if (hitWall != null) {
                val wallDmg = weapon.damage * (if (isPlayer) 1f else 0.55f)
                hitWall.hp -= wallDmg
                hitWall.hitFlash = 1f
                spawnSparks(endPt, 0xFF00E5FF, 5)
            } else if (hitTarget != null) {
                val dmgFactor = if (isPlayer) effectiveDamageScale(player.character.id) else (0.48f * botDifficulty.damageMult)
                val falloffStart = when (weapon.category) {
                    WeaponCategory.SHOTGUN -> 14f
                    WeaponCategory.SMG -> 22f
                    WeaponCategory.PISTOL -> 24f
                    WeaponCategory.ASSAULT_RIFLE -> 36f
                    WeaponCategory.SNIPER -> weapon.range
                    else -> weapon.range
                }
                val falloffMult = if (bestDist <= falloffStart || weapon.range <= falloffStart) {
                    1f
                } else {
                    val tFall = ((bestDist - falloffStart) / (weapon.range - falloffStart)).coerceIn(0f, 1f)
                    1f - tFall * 0.35f
                }
                val zoneMult = when {
                    hitHead && isPlayer -> weapon.headshotMultiplier
                    hitLimb -> 0.85f
                    else -> 1f
                }
                val rawDmg = weapon.damage * zoneMult * dmgFactor * falloffMult
                applyDamage(hitTarget, rawDmg, isPlayer, hitHead, shooter)
                spawnSparks(endPt, if (hitHead) 0xFFFFC83D else 0xFFFF2A85, 6)
            } else {
                spawnSparks(endPt, weapon.accentColor, 3)
            }
        }

        if (isPlayer && shooter.ammoInMag == 0) startReload()
    }

    private fun applyDamage(
        target: FighterEntity,
        amount: Float,
        fromPlayer: Boolean,
        isHeadshot: Boolean,
        attacker: FighterEntity? = null,
        isStorm: Boolean = false
    ) {
        if (!target.alive) return
        target.timeSinceDamaged = 0f
        target.hitFlash = 1f

        var remaining = amount
        if (target.id == "player" && !isStorm) {
            if (isHeadshot && helmetLevel > 0) remaining *= (1f - 0.14f * helmetLevel)
            if (!isHeadshot && vestLevel > 0) remaining *= (1f - 0.12f * vestLevel)
            if (target.character.id == CharacterId.SOLAR && vestLevel > 0) remaining *= 0.88f
        }
        if ((target.character.id == CharacterId.VOLT || target.character.id == CharacterId.INFERNO) && target.shield > 0f) remaining *= 0.88f
        if (target.shieldFromBarrier) remaining *= 0.85f

        if (!isStorm && target.shield > 0f) {
            val absorbed = min(target.shield, remaining)
            target.shield -= absorbed
            remaining -= absorbed
        }
        target.hp -= remaining

        if (fromPlayer) {
            shotsHit++
            val dmgInt = amount.toInt().coerceAtLeast(1)
            totalDamage += dmgInt
            hitmarkerAlpha = 1f
            hitmarkerHeadshot = isHeadshot
            if (activeDamagePopups.size >= 16) activeDamagePopups.removeAt(0)
            activeDamagePopups.add(
                DamagePopup(
                    id = nextId++,
                    worldPos = target.pos + Vec3((Random.nextFloat() - 0.5f) * 0.28f, if (isHeadshot) 1.92f else 1.28f, 0f),
                    amount = dmgInt,
                    isCrit = isHeadshot || dmgInt >= 65,
                    life = 0.85f,
                    maxLife = 0.85f
                )
            )
            if (isHeadshot) {
                onCritHitEvent?.invoke()
                if (loggedCritCount < 5) {
                    loggedCritCount++
                    recordReplayEvent(ReplayEventType.HEADSHOT, "Impacto crítico (${dmgInt}) a ${target.name}", player.weapon.id)
                }
            } else {
                onHitEvent?.invoke()
            }
        } else if (target.id == "player") {
            hurtVignetteAlpha = min(1f, hurtVignetteAlpha + (if (isStorm) 0.18f else 0.55f))
            if (!isStorm) cameraShakeIntensity = max(cameraShakeIntensity, 0.24f)
        }

        if (target.hp <= 0f) {
            // Squad teammate downed mechanic in Duo/Squad BR
            if (mode.isBattleRoyale && target.team == CombatTeam.PLAYER && target.id != "player" && !target.downed && !target.isDummy) {
                target.downed = true
                target.hp = 30f
                target.bleedTimer = 18f
                pushElim("${target.name} ha caído · ¡Reanímalo!")
                return
            }
            target.hp = 0f
            target.alive = false
            spawnSparks(target.pos + Vec3(0f, 1.0f, 0f), target.character.neonTrimColor, 14)
            if (target.id == "player") {
                totalDeaths++
                pushElim("${attacker?.name ?: "ZONA"} eliminó a TÚ")
            } else if (fromPlayer && target.team == CombatTeam.ENEMY) {
                totalKills++
                val wId = player.weapon.id
                playerWeaponKills[wId] = (playerWeaponKills[wId] ?: 0) + 1
                celebrateTimer = 0.7f
                pushElim("TÚ eliminaste a ${target.name}")
                recordReplayEvent(ReplayEventType.KILL, "Eliminaste a ${target.name} con ${player.weapon.name}", wId)
            } else if (attacker != null && !target.isDummy) {
                pushElim("${attacker.name} eliminó a ${target.name}")
            }
            if (target.isDummy) target.respawnTimer = 2.4f
        }
    }

    private fun spawnSparks(pos: Vec3, color: Long, count: Int) {
        if (particles.size > 90) return
        for (i in 0 until count) {
            particles.add(
                SparkParticle(
                    pos = pos,
                    vel = Vec3(
                        (Random.nextFloat() * 2f - 1f) * 4.5f,
                        Random.nextFloat() * 5.2f + 1.2f,
                        (Random.nextFloat() * 2f - 1f) * 4.5f
                    ),
                    color = color,
                    size = 0.08f + Random.nextFloat() * 0.08f,
                    life = 0.25f + Random.nextFloat() * 0.2f,
                    maxLife = 0.45f
                )
            )
        }
    }

    private fun findClosestTarget(bot: FighterEntity): FighterEntity? {
        val candidates = if (mode.isBattleRoyale && bot.team == CombatTeam.ENEMY) {
            buildList {
                if (player.alive && brPhase == BrPhase.ACTIVE) add(player)
                addAll(bots.filter { it.alive && !it.downed && it.id != bot.id && it.squadGroup != bot.squadGroup })
            }
        } else if (bot.team == CombatTeam.ENEMY) {
            buildList {
                if (player.alive) add(player)
                addAll(bots.filter { it.team == CombatTeam.PLAYER && it.alive && !it.downed })
            }
        } else {
            bots.filter { it.team == CombatTeam.ENEMY && it.alive }
        }
        return candidates.minByOrNull { it.pos.horizontalDistTo(bot.pos) }
    }

    private fun hasLineOfSight(from: Vec3, to: Vec3): Boolean {
        val delta = to - from
        val dist = delta.length()
        if (dist < 0.2f) return true
        val dir = delta * (1f / dist)
        for (block in map.blocks) {
            if (!block.blocksBullets) continue
            if (block.rayIntersect(from, dir, dist) < dist - 0.1f) return false
        }
        for (wall in glooWalls) {
            if (wall.rayIntersect(from, dir, dist) < dist - 0.1f) return false
        }
        return true
    }

    private fun updateCamera(dt: Float) {
        if (brPhase == BrPhase.DROPSHIP) {
            val desiredCam = dropshipPos + Vec3(-12f, 8.5f, 12f)
            cameraPos = desiredCam
            cameraTarget = dropshipPos
            cameraFov = 68f
            return
        }
        if (brPhase == BrPhase.SPECTATING) {
            val aliveList = bots.filter { it.alive && !it.isDummy }
            val spec = aliveList.getOrNull(spectateIndex.coerceIn(0, (aliveList.size - 1).coerceAtLeast(0)))
            if (spec != null) {
                spectateTargetName = spec.name
                val back = directionFromAngles(spec.yaw, -0.15f) * -4.2f
                cameraPos = spec.pos + Vec3(0f, 2.3f, 0f) + back
                cameraTarget = spec.pos + Vec3(0f, 1.3f, 0f)
                cameraFov = 62f
                return
            }
        }

        // Smooth return to shoulder aim view when free-look is released
        if (!freeLookActive && !freeLookFrontLocked) {
            val returnFactor = (1f - kotlin.math.exp(-12f * dt.coerceIn(0f, 0.1f)))
            freeLookYawOffset *= (1f - returnFactor)
            freeLookPitchOffset *= (1f - returnFactor)
            if (abs(freeLookYawOffset) < 0.004f) freeLookYawOffset = 0f
            if (abs(freeLookPitchOffset) < 0.004f) freeLookPitchOffset = 0f
        }

        val orbitBlend = sin(abs(freeLookYawOffset) * 0.5f).coerceIn(0f, 1f).let { it * it }
        val baseShoulderOffset = if (player.aiming) 0.52f else if (activeVehicleId != null) 0.0f else 0.90f
        val shoulderOffset = baseShoulderOffset * (1f - orbitBlend)
        val backDist = when {
            brPhase == BrPhase.PARACHUTE -> 5.8f
            activeVehicleId != null -> 6.8f
            freeLookFrontLocked -> 3.35f
            player.aiming -> 1.92f
            else -> baseCameraDistance.coerceIn(2.6f, 5.2f)
        }
        val camHeight = if (activeVehicleId != null) 2.9f else if (player.crouching) 1.32f else 1.74f

        val camYaw = player.yaw + freeLookYawOffset
        val camPitch = if (freeLookFrontLocked) {
            freeLookPitchOffset.coerceIn(-0.62f, 0.95f)
        } else {
            (player.pitch + freeLookPitchOffset).coerceIn(-0.72f, 1.02f)
        }

        val right = Vec3(cos(player.yaw), 0f, -sin(player.yaw))
        val lookDir = directionFromAngles(camYaw, camPitch)
        val orbitCenter = player.pos + Vec3(0f, camHeight - 0.16f * orbitBlend, 0f)
        val anchor = orbitCenter + right * shoulderOffset

        val backDir = lookDir * -1f
        var safeDist = backDist
        for (block in map.blocks) {
            if (!block.blocksPlayer) continue
            val d = block.rayIntersect(anchor, backDir, safeDist)
            if (d < safeDist) safeDist = max(0.55f, d - 0.35f)
        }
        for (wall in glooWalls) {
            val d = wall.rayIntersect(anchor, backDir, safeDist)
            if (d < safeDist) safeDist = max(0.55f, d - 0.35f)
        }

        // Prevent camera from diving underground when looking up toward the sky
        val minCamY = 0.45f
        val rawEndY = anchor.y + backDir.y * safeDist
        if (rawEndY < minCamY && backDir.y < -0.001f) {
            val maxDistAboveFloor = ((anchor.y - minCamY) / (-backDir.y)).coerceAtLeast(1.15f)
            safeDist = min(safeDist, maxDistAboveFloor)
        }

        val desiredCamDist = safeDist
        val distLerp = if (desiredCamDist < currentCamDist) (dt * 28f).coerceIn(0f, 1f) else (dt * 10f).coerceIn(0f, 1f)
        currentCamDist += (desiredCamDist - currentCamDist) * distLerp
        val shakeX = if (cameraShakeIntensity > 0.005f) sin(cameraShakeTime * 1.7f) * cameraShakeIntensity * 0.22f else 0f
        val shakeY = if (cameraShakeIntensity > 0.005f) cos(cameraShakeTime * 2.3f) * cameraShakeIntensity * 0.18f else 0f
        val rawDesiredCam = anchor + backDir * currentCamDist + Vec3(shakeX, shakeY, 0f)
        val desiredCam = Vec3(rawDesiredCam.x, max(minCamY, rawDesiredCam.y), rawDesiredCam.z)
        val lerpT = (dt * 14f).coerceIn(0f, 1f)
        cameraPos = Vec3(
            cameraPos.x + (desiredCam.x - cameraPos.x) * lerpT,
            max(minCamY, cameraPos.y + (desiredCam.y - cameraPos.y) * lerpT),
            cameraPos.z + (desiredCam.z - cameraPos.z) * lerpT
        )
        // Always look straight along lookDir through anchor so looking up reveals the full sky
        // and free-look 180° centers the player from the front
        cameraTarget = anchor + lookDir * 22f
        val targetFov = when {
            player.aiming && !freeLookFrontLocked -> player.weapon.adsFov
            brPhase == BrPhase.PARACHUTE -> 72f
            player.sprinting -> 66f
            else -> 62f
        }
        cameraFov += (targetFov - cameraFov) * (dt * 11f).coerceIn(0f, 1f)
    }

    private fun finishBattleRoyale(victory: Boolean) {
        if (phase == MatchPhase.MATCH_END) return
        phase = MatchPhase.MATCH_END
        brPhase = BrPhase.FINISHED
        playerRounds = if (victory) 1 else 0
        enemyRounds = if (victory) 0 else 1
        val xp = (120L + totalKills * 45L + (if (victory) 220L else (totalBrPlayers - playerPlacement) * 15L)).coerceAtLeast(80L)
        val rp = if (victory) 55L + totalKills * 8L else (if (playerPlacement <= 5) 20L else -12L) + totalKills * 5L
        val coins = 120L + totalKills * 35L + (if (victory) 240L else 40L)
        bannerText = if (victory) "¡#1 VICTORIA ROYALE!" else "PUESTO #$playerPlacement/$totalBrPlayers"
        bannerTimer = 5f
        recordReplayEvent(
            if (victory) ReplayEventType.VICTORY else ReplayEventType.DEFEAT,
            if (victory) "¡#1 Victoria Royale!" else "Puesto #$playerPlacement/$totalBrPlayers"
        )
        val res = MatchResult(
            mode = mode,
            mapId = mapId,
            victory = victory,
            kills = totalKills,
            deaths = totalDeaths,
            damage = totalDamage,
            shotsFired = shotsFired,
            shotsHit = shotsHit,
            roundsWon = playerRounds,
            roundsLost = enemyRounds,
            durationSec = totalMatchSec.toInt().coerceAtLeast(1),
            botDifficulty = botDifficulty,
            placement = playerPlacement,
            totalPlayers = totalBrPlayers,
            xpEarned = xp,
            rpDelta = rp,
            coinsEarned = coins,
            weaponKills = playerWeaponKills.toMap(),
            characterIdUsed = playerCharacter.id,
            replayEvents = replayLog.toList()
        )
        finalResult = res
        onMatchEndEvent?.invoke(res)
    }

    private fun finishRound(playerTeamWon: Boolean) {
        if (playerTeamWon) playerRounds++ else enemyRounds++
        val targetWins = mode.roundsToWin
        if (playerRounds >= targetWins || enemyRounds >= targetWins) {
            phase = MatchPhase.MATCH_END
            val victory = playerRounds > enemyRounds
            val xp = 90L + totalKills * 35L + (if (victory) 140L else 30L)
            val rp = if (victory) 32L + totalKills * 5L else -10L + totalKills * 3L
            val coins = 80L + totalKills * 25L + (if (victory) 160L else 25L)
            bannerText = if (victory) "¡VICTORIA!" else "DERROTA"
            bannerTimer = 5f
            recordReplayEvent(
                if (victory) ReplayEventType.VICTORY else ReplayEventType.DEFEAT,
                if (victory) "Victoria ($playerRounds-$enemyRounds)" else "Derrota ($playerRounds-$enemyRounds)"
            )
            val res = MatchResult(
                mode = mode,
                mapId = mapId,
                victory = victory,
                kills = totalKills,
                deaths = totalDeaths,
                damage = totalDamage,
                shotsFired = shotsFired,
                shotsHit = shotsHit,
                roundsWon = playerRounds,
                roundsLost = enemyRounds,
                durationSec = totalMatchSec.toInt().coerceAtLeast(1),
                botDifficulty = botDifficulty,
                placement = if (victory) 1 else 2,
                totalPlayers = if (mode == GameMode.DUEL_2V2) 4 else 2,
                xpEarned = xp,
                rpDelta = rp,
                coinsEarned = coins,
                weaponKills = playerWeaponKills.toMap(),
                characterIdUsed = playerCharacter.id,
                replayEvents = replayLog.toList()
            )
            finalResult = res
            onMatchEndEvent?.invoke(res)
        } else {
            phase = MatchPhase.ROUND_END
            roundTransitionSec = 2.4f
            bannerText = if (playerTeamWon) "RONDA GANADA" else "RONDA PERDIDA"
            bannerTimer = 2.4f
        }
    }

    private fun setupEntitiesForRound() {
        glooWalls.clear()
        tracers.clear()
        particles.clear()
        sensorPulses.clear()
        activeZones.clear()
        holograms.clear()
        bots.clear()
        lootItems.clear()
        vehicles.clear()
        mapPins.clear()
        elimFeed.clear()
        activeDamagePopups.clear()
        activeVehicleId = null
        if (roundNumber == 1 && replayLog.isEmpty()) {
            recordReplayEvent(ReplayEventType.MATCH_START, "Inicio en ${mapId.label} (${mode.shortLabel}) con ${playerCharacter.name}")
        }

        roundTimerSec = if (mode.isBattleRoyale) 240f else 90f
        glooCharges = 4
        glooCooldownSec = 0f

        player.pos = map.playerSpawns.first().copy()
        player.vel = Vec3.ZERO
        player.yaw = 0f
        player.pitch = -0.04f
        player.hp = player.maxHp
        player.shield = 0f
        player.energy = 100f
        player.alive = true
        player.downed = false
        player.crouching = false
        player.isCloaked = false
        player.slideTimer = 0f
        player.slideCooldown = 0f
        player.abilityActiveSec = 0f
        player.abilityCooldownSec = 0f
        player.secondaryCooldownSec = 0f
        player.ultimateCooldownSec = 0f
        player.weapon = if (usingPrimarySlot) primaryWeapon else secondaryWeapon
        primaryAmmoInMag = primaryWeapon.magSize
        primaryReserveAmmo = primaryWeapon.reserveAmmo
        secondaryAmmoInMag = secondaryWeapon.magSize
        secondaryReserveAmmo = secondaryWeapon.reserveAmmo
        player.ammoInMag = player.weapon.magSize
        player.reserveAmmo = player.weapon.reserveAmmo
        player.reloadingSec = 0f
        recoilPitchAccum = 0f
        shotBloomDeg = 0f
        cameraShakeIntensity = 0f
        currentCamDist = baseCameraDistance

        when (mode) {
            GameMode.BATTLE_ROYALE, GameMode.CLASSIC, GameMode.CUSTOM -> {
                brPhase = BrPhase.LOBBY_WAIT
                brWaitTimer = 2.8f
                safeZoneCenter = Vec3.ZERO
                safeZoneRadius = map.halfSize * 1.15f
                safeZoneTargetRadius = map.halfSize * 0.16f
                safeZoneTimer = 18f
                safeZoneShrinking = false
                medkits = 1; bandages = 2; energyDrinks = 1
                helmetLevel = 0; vestLevel = 0; backpackLevel = 1

                val allyCount = brTeamSize.size - 1
                for (i in 0 until allyCount) {
                    val spawn = map.playerSpawns.getOrElse(i + 1) { Vec3(-3f + i * 3f, 0f, map.halfSize * 0.35f) }
                    bots.add(
                        FighterEntity(
                            id = "ally_$i",
                            name = allyNames.getOrNull(i)?.takeIf { it.isNotBlank() } ?: "ALIADO-${i + 1}",
                            team = CombatTeam.PLAYER,
                            character = GameCatalog.characters[(i + 2) % GameCatalog.characters.size],
                            weapon = GameCatalog.weapon("volt_smg"),
                            pos = spawn.copy(),
                            squadGroup = 0
                        )
                    )
                }

                val enemyCount = customConfig?.botCount?.coerceIn(1, 16) ?: if (lowQualityMatch) {
                    (6 - 1 - allyCount).coerceAtLeast(2)
                } else {
                    when (brTeamSize) {
                        BrTeamSize.SOLO -> 11
                        BrTeamSize.DUO -> 10
                        BrTeamSize.SQUAD -> 12
                    }
                }
                val botNames = listOf("NX-VEX", "KAIRO-BOT", "NOVA-X", "TITAN-9", "FROST-7", "REAPER", "SHADOW-3", "AERO-5", "LYRA-AI", "VOLT-X", "AEGIS-2", "BLITZ-8")
                val lootWeapons = listOf("cyber_ar", "volt_smg", "plasma_shotgun", "neon_sniper", "rail_nova", "neon_katana")
                val brSkinPool = listOf(
                    "kael_ronin", "nova_valkyrie", "lyra_archmage", "shade_demon"
                )
                for (i in 0 until enemyCount) {
                    val angle = (i.toFloat() / enemyCount) * (2f * PI.toFloat())
                    val dist = (map.halfSize * 0.45f) + (i % 3) * 5.5f
                    val px = (cos(angle) * dist).coerceIn(-map.halfSize + 4f, map.halfSize - 4f)
                    val pz = (sin(angle) * dist).coerceIn(-map.halfSize + 4f, map.halfSize - 4f)
                    val grp = 1 + (i / brTeamSize.size)
                    bots.add(
                        FighterEntity(
                            id = "br_enemy_$i",
                            name = botNames[i % botNames.size],
                            team = CombatTeam.ENEMY,
                            character = GameCatalog.characters[(i + 1) % GameCatalog.characters.size],
                            weapon = GameCatalog.weapon(lootWeapons[i % lootWeapons.size]),
                            pos = Vec3(px, 0f, pz),
                            skinId = brSkinPool[i % brSkinPool.size],
                            yaw = angle + PI.toFloat(),
                            squadGroup = grp,
                            botReactionTimer = botDifficulty.reactionDelaySec
                        )
                    )
                }

                // Spawn loot crates & chests
                val spawns = map.lootSpawns.ifEmpty {
                    listOf(
                        Vec3(-12f, 0f, -12f), Vec3(12f, 0f, -12f), Vec3(-12f, 0f, 12f), Vec3(12f, 0f, 12f),
                        Vec3(0f, 0f, -8f), Vec3(0f, 0f, 8f), Vec3(-8f, 0f, 0f), Vec3(8f, 0f, 0f)
                    )
                }
                val lootKinds = LootKind.entries
                spawns.forEachIndexed { idx, p ->
                    val isChest = idx % 5 == 0
                    val kind = lootKinds[idx % lootKinds.size]
                    lootItems.add(
                        LootItem(
                            id = nextId++,
                            kind = kind,
                            pos = p.copy(),
                            level = (idx % 3) + 1,
                            weaponId = if (kind == LootKind.WEAPON) lootWeapons[idx % lootWeapons.size] else null,
                            isChest = isChest
                        )
                    )
                }

                // Spawn vehicles
                val vSpawns = map.vehicleSpawns.ifEmpty { listOf(Vec3(-16f, 0f, 10f), Vec3(16f, 0f, -10f)) }
                vSpawns.forEachIndexed { idx, p ->
                    vehicles.add(BrVehicle(nextId++, p.copy(), yaw = idx * 1.5f))
                }

                totalBrPlayers = 1 + allyCount + enemyCount
                aliveCount = totalBrPlayers
                playerPlacement = totalBrPlayers
            }
            GameMode.DUEL_1V1 -> {
                brPhase = BrPhase.NONE
                bots.add(
                    FighterEntity(
                        id = "enemy_1",
                        name = "BOT-APEX",
                        team = CombatTeam.ENEMY,
                        character = GameCatalog.characters[(roundNumber + 1) % GameCatalog.characters.size],
                        weapon = GameCatalog.weapon("cyber_ar"),
                        pos = map.enemySpawns.first().copy(),
                        yaw = PI.toFloat(),
                        squadGroup = 1,
                        botReactionTimer = botDifficulty.reactionDelaySec
                    )
                )
                totalBrPlayers = 2; aliveCount = 2
            }
            GameMode.DUEL_2V2 -> {
                brPhase = BrPhase.NONE
                bots.add(
                    FighterEntity(
                        id = "ally_1", name = "ALIADO-ZERO", team = CombatTeam.PLAYER,
                        character = GameCatalog.character(CharacterId.LYRA), weapon = GameCatalog.weapon("volt_smg"),
                        pos = map.playerSpawns.getOrElse(1) { map.playerSpawns.first() + Vec3(3f, 0f, 0f) }.copy(),
                        yaw = 0f, squadGroup = 0
                    )
                )
                bots.add(
                    FighterEntity(
                        id = "enemy_1", name = "BOT-VEX", team = CombatTeam.ENEMY,
                        character = GameCatalog.character(CharacterId.VOLT), weapon = GameCatalog.weapon("cyber_ar"),
                        pos = map.enemySpawns[0].copy(), yaw = PI.toFloat(), squadGroup = 1,
                        botReactionTimer = botDifficulty.reactionDelaySec
                    )
                )
                bots.add(
                    FighterEntity(
                        id = "enemy_2", name = "BOT-ONYX", team = CombatTeam.ENEMY,
                        character = GameCatalog.character(CharacterId.BLITZ), weapon = GameCatalog.weapon("volt_smg"),
                        pos = map.enemySpawns.getOrElse(1) { map.enemySpawns.first() + Vec3(-3f, 0f, 0f) }.copy(),
                        yaw = PI.toFloat(), squadGroup = 1,
                        botReactionTimer = botDifficulty.reactionDelaySec
                    )
                )
                totalBrPlayers = 4; aliveCount = 4
            }
            GameMode.TRAINING -> {
                brPhase = BrPhase.NONE
                val spots = listOf(
                    Vec3(-6f, 0f, -6f) to false,
                    Vec3(0f, 0f, -9f) to true,
                    Vec3(6f, 0f, -6f) to false,
                    Vec3(-11f, 0f, -14f) to true,
                    Vec3(11f, 0f, -14f) to true
                )
                spots.forEachIndexed { i, (p, moving) ->
                    bots.add(
                        FighterEntity(
                            id = "dummy_$i",
                            name = if (moving) "MÓVIL ${i + 1}" else "BLANCO ${i + 1}",
                            team = CombatTeam.ENEMY,
                            character = GameCatalog.characters[i % GameCatalog.characters.size],
                            weapon = GameCatalog.weapon("pulse_pistol"),
                            pos = p, yaw = PI.toFloat(), isDummy = true, isMovingDummy = moving,
                            dummyOrigin = p.copy(), dummyPhase = i * 1.1f, squadGroup = 1
                        )
                    )
                }
                if (trainingHasBots) {
                    bots.add(
                        FighterEntity(
                            id = "train_bot_1", name = "BOT PRÁCTICA", team = CombatTeam.ENEMY,
                            character = GameCatalog.character(CharacterId.VOLT), weapon = GameCatalog.weapon("pulse_pistol"),
                            pos = Vec3(0f, 0f, -16f), yaw = PI.toFloat(), squadGroup = 1,
                            botReactionTimer = botDifficulty.reactionDelaySec * 1.4f
                        )
                    )
                }
                totalBrPlayers = bots.size + 1; aliveCount = totalBrPlayers
            }
        }
    }

    fun exitTrainingToResults(): MatchResult {
        recordReplayEvent(ReplayEventType.VICTORY, "Sesión finalizada (${totalKills} bajas)")
        val res = MatchResult(
            mode = mode,
            mapId = mapId,
            victory = false,
            kills = totalKills,
            deaths = totalDeaths,
            damage = totalDamage,
            shotsFired = shotsFired,
            shotsHit = shotsHit,
            roundsWon = 0,
            roundsLost = 0,
            durationSec = totalMatchSec.toInt().coerceAtLeast(1),
            botDifficulty = botDifficulty,
            placement = 1,
            totalPlayers = totalBrPlayers,
            xpEarned = 0L,
            rpDelta = 0L,
            coinsEarned = 0L,
            weaponKills = emptyMap(),
            characterIdUsed = playerCharacter.id,
            replayEvents = replayLog.toList()
        )
        phase = MatchPhase.MATCH_END
        finalResult = res
        return res
    }

    fun snapshot(projectedPopups: List<ProjectedDamagePopup> = emptyList()): HudSnapshot {
        val sensorActive = (player.character.id == CharacterId.NOVA || player.character.id == CharacterId.PILOT) && player.abilityActiveSec > 0f
        val dots = buildList {
            add(
                MinimapDot(
                    normX = player.pos.x / map.halfSize,
                    normZ = player.pos.z / map.halfSize,
                    team = CombatTeam.PLAYER,
                    isPlayer = true,
                    isVisible = true,
                    yaw = player.yaw
                )
            )
            for (b in bots) {
                if (!b.alive) continue
                val dist = b.pos.horizontalDistTo(player.pos)
                val visible = b.team == CombatTeam.PLAYER || b.isDummy || sensorActive ||
                    b.sensorHighlightSec > 0f || dist < 18f ||
                    player.character.id == CharacterId.NOVA || player.character.id == CharacterId.PILOT
                add(
                    MinimapDot(
                        normX = b.pos.x / map.halfSize,
                        normZ = b.pos.z / map.halfSize,
                        team = b.team,
                        isPlayer = false,
                        isVisible = visible,
                        yaw = b.yaw
                    )
                )
            }
        }
        val wallCoords = glooWalls.map { (it.cx / map.halfSize) to (it.cz / map.halfSize) }
        val reloadProgress = if (player.reloadingSec > 0f && player.weapon.reloadSec > 0f) {
            (1f - player.reloadingSec / player.weapon.reloadSec).coerceIn(0f, 1f)
        } else 0f

        val nearLoot = if (mode.isBattleRoyale && brPhase == BrPhase.ACTIVE) {
            lootItems.firstOrNull { !it.picked && it.pos.horizontalDistTo(player.pos) <= 3.0f }
                ?.let { if (it.isChest) "Cofre de Suministros" else it.kind.label }
        } else null
        val nearVehicle = mode.isBattleRoyale && brPhase == BrPhase.ACTIVE && activeVehicleId == null &&
            vehicles.any { it.pos.horizontalDistTo(player.pos) <= 4.2f }
        val nearDowned = bots.any { it.team == CombatTeam.PLAYER && it.alive && it.downed && it.pos.horizontalDistTo(player.pos) <= 3.6f }
        val compass = (((Math.toDegrees(-player.yaw.toDouble()).toInt()) % 360) + 360) % 360

        return HudSnapshot(
            hp = player.hp.toInt().coerceIn(0, player.maxHp.toInt()),
            maxHp = player.maxHp.toInt(),
            shield = player.shield.toInt(),
            energy = player.energy,
            maxEnergy = 100f,
            weaponName = player.weapon.name,
            weaponId = player.weapon.id,
            secondaryWeaponName = (if (usingPrimarySlot) secondaryWeapon else primaryWeapon).name,
            ammoInMag = player.ammoInMag,
            magSize = player.weapon.magSize,
            reserveAmmo = player.reserveAmmo,
            reloading = player.reloadingSec > 0f,
            reloadProgress = reloadProgress,
            abilityName = player.character.primaryAbility.name,
            abilityCooldown = player.abilityCooldownSec,
            abilityMaxCooldown = effectiveCooldown(player.character.primaryAbility, player.character.id),
            abilityActive = player.abilityActiveSec,
            secondaryAbilityName = player.character.secondaryAbility.name,
            secondaryCooldown = player.secondaryCooldownSec,
            secondaryMaxCooldown = effectiveCooldown(player.character.secondaryAbility, player.character.id),
            ultimateAbilityName = player.character.ultimateAbility.name,
            ultimateCooldown = player.ultimateCooldownSec,
            ultimateMaxCooldown = effectiveCooldown(player.character.ultimateAbility, player.character.id),
            glooCharges = glooCharges,
            glooCooldown = glooCooldownSec,
            glooMaxCooldown = glooMaxCooldownSec,
            aiming = player.aiming,
            crouching = player.crouching,
            sprinting = player.sprinting,
            activeSlide = player.slideTimer > 0f,
            proximityAlert = proximityAlert,
            inToxicZone = playerInToxicZone,
            inGhostZone = playerInGhostZone,
            inQuantumField = playerInQuantumField,
            playerRounds = playerRounds,
            enemyRounds = enemyRounds,
            roundNumber = roundNumber,
            roundTimerSec = roundTimerSec.toInt().coerceAtLeast(0),
            kills = totalKills,
            deaths = totalDeaths,
            damage = totalDamage,
            hitmarkerAlpha = hitmarkerAlpha,
            hitmarkerHeadshot = hitmarkerHeadshot,
            hurtVignetteAlpha = hurtVignetteAlpha,
            bannerText = if (bannerTimer > 0f) bannerText else "",
            phase = phase,
            matchResult = finalResult,
            minimapDots = dots,
            minimapWalls = wallCoords,
            playerAlive = player.alive,
            enemiesAlive = bots.count { it.team == CombatTeam.ENEMY && it.alive },
            alliesAlive = (if (player.alive) 1 else 0) + bots.count { it.team == CombatTeam.PLAYER && it.alive },
            mapHalfSize = map.halfSize,
            botDifficultyLabel = botDifficulty.label,
            paused = paused,
            brPhase = brPhase,
            brWaitSec = brWaitTimer.toInt().coerceAtLeast(0),
            isBattleRoyale = mode.isBattleRoyale,
            aliveCount = aliveCount,
            totalBrPlayers = totalBrPlayers,
            safeZoneRadiusNorm = (safeZoneRadius / map.halfSize).coerceIn(0.05f, 1.2f),
            safeZoneCenterNorm = (safeZoneCenter.x / map.halfSize) to (safeZoneCenter.z / map.halfSize),
            outsideSafeZone = outsideSafeZone,
            safeZoneTimerSec = safeZoneTimer.toInt().coerceAtLeast(0),
            compassDegrees = compass,
            backpackLevel = backpackLevel,
            helmetLevel = helmetLevel,
            vestLevel = vestLevel,
            medkits = medkits,
            bandages = bandages,
            energyDrinks = energyDrinks,
            nearbyLootLabel = nearLoot,
            nearbyVehicle = nearVehicle,
            inVehicle = activeVehicleId != null,
            nearbyDownedAlly = nearDowned,
            elimFeed = elimFeed.map { it.text },
            spectateTargetName = spectateTargetName,
            equippedAttachments = equippedAttachmentIds,
            damagePopups = projectedPopups,
            recoilKick = player.recoilKick.coerceIn(0f, 1f),
            moveSpeedNorm = (kotlin.math.hypot(player.vel.x, player.vel.z) / 10f).coerceIn(0f, 1f)
        )
    }

    private fun directionFromAngles(yaw: Float, pitch: Float): Vec3 {
        val cp = cos(pitch)
        return Vec3(-sin(yaw) * cp, sin(pitch), -cos(yaw) * cp).normalized()
    }

    private fun lerpAngle(current: Float, target: Float, t: Float): Float {
        var diff = (target - current) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return current + diff * t.coerceIn(0f, 1f)
    }
}

