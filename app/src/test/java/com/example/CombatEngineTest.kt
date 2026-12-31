package com.example

import com.example.data.model.BadgeType
import com.example.data.model.CharacterId
import com.example.data.model.GameMode
import com.example.data.model.MapId
import com.example.data.model.PlayerRole
import com.example.game.CombatEngine
import com.example.game.CombatTeam
import com.example.game.PlayerInputState
import com.example.game.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatEngineTest {

    @Test
    fun playerMovesAndCameraRotatesAndFollows() {
        val engine = CombatEngine(GameMode.TRAINING, MapId.NEON_CITY, CharacterId.KAIRO, "cyber_ar")
        val startZ = engine.player.pos.z
        val startCamZ = engine.cameraPos.z

        // Rotate camera horizontally and vertically
        engine.rotateCamera(0.25f, 0.1f)
        assertTrue(engine.player.yaw > 0f)
        assertTrue(engine.player.pitch > -0.04f)

        // Reset yaw and move forward (negative moveY in joystick coords)
        engine.rotateCamera(-0.25f, -0.1f)
        repeat(20) {
            engine.step(0.05f, PlayerInputState(moveX = 0f, moveY = -1f, sprint = true))
        }
        assertTrue("Player should advance forward", engine.player.pos.z < startZ - 1.5f)
        assertTrue("Over-the-shoulder camera should follow player", engine.cameraPos.z < startCamZ - 1.0f)
    }

    @Test
    fun weaponsFireDealDamageAndReload() {
        val engine = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.VOLT, "cyber_ar")
        val dummy = engine.bots.first { it.id == "dummy_1" } // directly ahead at (0, 0, -9)
        // Clear unobstructed lane past central monolith (which spans z = -2.6..2.6)
        engine.player.pos = Vec3(0f, 0f, -3.5f)
        engine.player.yaw = 0f
        engine.player.pitch = 0f
        val startHp = dummy.hp
        val startAmmo = engine.player.ammoInMag

        // Aim and fire burst
        repeat(12) {
            engine.step(0.05f, PlayerInputState(firing = true, aiming = true))
        }
        assertTrue("Weapon should consume ammo when firing", engine.player.ammoInMag < startAmmo)
        assertTrue("Shots should damage enemy dummy", dummy.hp < startHp || !dummy.alive)
        assertTrue("Damage counter should increase", engine.totalDamage > 0)

        engine.startReload()
        assertTrue("Reload timer should start", engine.player.reloadingSec > 0f)
    }

    @Test
    fun glooWallDeploysBlocksPlayerAndBlocksBullets() {
        val engine = CombatEngine(GameMode.TRAINING, MapId.BLACK_FACTORY, CharacterId.AEGIS, "cyber_ar")
        engine.player.pos = Vec3(0f, 0f, 5f)
        engine.player.yaw = 0f
        engine.player.pitch = 0f

        assertTrue("Gloo wall should deploy", engine.deployGlooWall())
        assertEquals(1, engine.glooWalls.size)
        val wall = engine.glooWalls.first()
        // Advance spawn animation
        repeat(10) { engine.step(0.05f, PlayerInputState()) }
        val wallStartHp = wall.hp

        // Fire directly into wall
        repeat(10) {
            engine.step(0.05f, PlayerInputState(firing = true, aiming = true))
        }
        assertTrue("Gloo wall should absorb gunfire and lose durability", wall.hp < wallStartHp)
    }

    @Test
    fun allSixAbilitiesActivateAndApplyEffects() {
        // Kairo: Camuflaje
        val kairo = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, CharacterId.KAIRO, "cyber_ar")
        assertTrue(kairo.activateAbility())
        assertTrue(kairo.player.isCloaked)

        // Aegis: Barrera (spawns barrier wall + grants +30 shield)
        val aegis = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, CharacterId.AEGIS, "cyber_ar")
        assertTrue(aegis.activateAbility())
        assertTrue(aegis.glooWalls.isNotEmpty())
        assertTrue(aegis.player.shield >= 30f)

        // Nova: Sensor
        val nova = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, CharacterId.NOVA, "cyber_ar")
        assertTrue(nova.activateAbility())
        assertTrue(nova.sensorPulses.isNotEmpty())
        assertTrue(nova.bots.filter { it.team == CombatTeam.ENEMY }.all { it.sensorHighlightSec > 0f })

        // Volt, Lyra, Blitz activation
        for (id in listOf(CharacterId.VOLT, CharacterId.LYRA, CharacterId.BLITZ)) {
            val e = CombatEngine(GameMode.DUEL_1V1, MapId.NEON_CITY, id, "cyber_ar")
            assertTrue("${id.name} ability should activate", e.activateAbility())
            assertTrue(e.player.abilityActiveSec > 0f)
        }
    }

    @Test
    fun botsCombatAndMapsHaveSolidCollisions() {
        val duel2v2 = CombatEngine(GameMode.DUEL_2V2, MapId.NEON_CITY, CharacterId.BLITZ, "volt_smg")
        assertEquals(3, duel2v2.bots.size)
        val botStart = duel2v2.bots.first().pos
        repeat(40) { duel2v2.step(0.05f, PlayerInputState()) }
        val botMoved = duel2v2.bots.first().pos.horizontalDistTo(botStart) > 0.1f
        assertTrue("Bots should move actively during match", botMoved)

        for (mapId in MapId.entries) {
            val e = CombatEngine(GameMode.DUEL_1V1, mapId, CharacterId.KAIRO, "cyber_ar")
            assertTrue("${mapId.label} must contain solid collision blocks", e.map.blocks.count { it.blocksPlayer } >= 8)
        }
    }

    @Test
    fun badgeRulesAndAdminRolePermissions() {
        val creatorBadges = BadgeType.normalize(listOf("CREATOR"))
        assertTrue("CREATOR must automatically include VERIFIED", BadgeType.VERIFIED in creatorBadges)
        assertTrue(BadgeType.CREATOR in creatorBadges)

        val multi = BadgeType.normalize(listOf("VERIFIED_VIP", "VERIFIED_ELITE", "CREATOR"))
        assertEquals(4, multi.size)

        assertTrue(PlayerRole.OWNER.canAccessAdminPanel)
        assertTrue(PlayerRole.ADMIN.canAccessAdminPanel)
        assertFalse(PlayerRole.CREATOR.canAccessAdminPanel)
        assertFalse(PlayerRole.VERIFIED.canAccessAdminPanel)
        assertFalse(PlayerRole.PLAYER.canAccessAdminPanel)
    }

    @Test
    fun v3AllHeroPrimarySecondaryAndUltimateConsumeEnergyAndStartCooldown() {
        for (id in CharacterId.entries) {
            val engine = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, id, "cyber_ar")
            engine.player.energy = 100f
            val beforePrimary = engine.player.energy
            assertTrue("${id.name} primary should activate", engine.activatePrimary())
            assertTrue("${id.name} primary should consume energy", engine.player.energy < beforePrimary)
            assertTrue("${id.name} primary cooldown should start", engine.player.abilityCooldownSec > 0f)

            engine.player.energy = 100f
            val beforeSec = engine.player.energy
            assertTrue("${id.name} secondary should activate", engine.activateSecondary())
            assertTrue("${id.name} secondary should consume energy", engine.player.energy < beforeSec)
            assertTrue("${id.name} secondary cooldown should start", engine.player.secondaryCooldownSec > 0f)

            engine.player.energy = 100f
            val beforeUlt = engine.player.energy
            assertTrue("${id.name} ultimate should activate", engine.activateUltimate())
            assertTrue("${id.name} ultimate should consume energy", engine.player.energy < beforeUlt)
            assertTrue("${id.name} ultimate cooldown should start", engine.player.ultimateCooldownSec > 0f)
        }
    }

    @Test
    fun v3BotDifficultyDefaultsAndFairness() {
        val easy = com.example.data.model.BotDifficulty.EASY
        val extreme = com.example.data.model.BotDifficulty.EXTREME
        assertEquals(easy, com.example.data.model.BotDifficulty.fromRaw(null))
        assertTrue("Easy bot reaction delay should be > 1.0s", easy.reactionDelaySec > 1.0f)
        assertTrue("Easy bot aim spread should be > 10 deg", easy.aimSpreadDeg > 10f)
        assertFalse("Easy bots must not use cover", easy.usesCover)
        assertFalse("Easy bots must not see through cloak", easy.seesThroughCloak)
        assertFalse("Extreme bots must not see through cloak", extreme.seesThroughCloak)
        assertTrue("Extreme reacts faster than Easy", extreme.reactionDelaySec < easy.reactionDelaySec)
        assertTrue("Extreme spread tighter than Easy", extreme.aimSpreadDeg < easy.aimSpreadDeg)
    }

    @Test
    fun v3SoftAimAssistSteersWithoutAutoFiring() {
        val engine = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.KAIRO, "cyber_ar")
        val dummy = engine.bots.first { it.id == "dummy_1" }
        engine.player.pos = Vec3(0f, 0f, -3.5f)
        dummy.pos = Vec3(0f, 0f, -12f)
        // Slight yaw offset within aim assist cone
        val startYaw = 0.06f
        engine.player.yaw = startYaw
        engine.player.pitch = 0f
        val startAmmo = engine.player.ammoInMag

        repeat(6) { engine.applySoftAimAssist(0.05f) }
        assertTrue(
            "Soft aim assist should pull yaw closer to target (0f), got ${engine.player.yaw}",
            kotlin.math.abs(engine.player.yaw) < kotlin.math.abs(startYaw)
        )
        assertEquals("Soft aim assist must NEVER auto-fire", startAmmo, engine.player.ammoInMag)
    }

    @Test
    fun v3TrainingDummiesMoveAndOffensiveFilterWorks() {
        val engine = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.NOVA, "cyber_ar")
        val movingDummy = engine.bots.first { it.isMovingDummy }
        val startPos = movingDummy.pos
        repeat(40) { engine.step(0.05f, PlayerInputState()) }
        assertTrue("Training dummy should move over time", movingDummy.pos.horizontalDistTo(startPos) > 0.05f)

        val offensive = com.example.data.model.GameCatalog.offensiveWords
        assertTrue("Offensive word filter list should be populated", offensive.isNotEmpty())
        assertTrue("Filter should flag bad words case-insensitively", offensive.any { "bad_hack_admin".contains(it) || "idiota123".contains(it) })
    }

    @Test
    fun v4BattleRoyaleModesDropshipLootAndVehicles() {
        val solo = CombatEngine(GameMode.BATTLE_ROYALE, MapId.NEON_CITY, CharacterId.KAIRO, "cyber_ar", brTeamSize = com.example.data.model.BrTeamSize.SOLO)
        assertEquals(com.example.data.model.BrPhase.LOBBY_WAIT, solo.brPhase)
        assertTrue("BR should spawn loot crates", solo.lootItems.isNotEmpty())
        assertTrue("BR should spawn vehicles", solo.vehicles.isNotEmpty())

        // Advance past wait timer into DROPSHIP
        repeat(65) { solo.step(0.05f, PlayerInputState()) }
        assertEquals(com.example.data.model.BrPhase.DROPSHIP, solo.brPhase)

        // Jump from dropship -> PARACHUTE -> ACTIVE
        assertTrue("Should jump from dropship", solo.jumpFromDropship())
        assertEquals(com.example.data.model.BrPhase.PARACHUTE, solo.brPhase)
        repeat(160) { solo.step(0.05f, PlayerInputState(moveY = -1f)) }
        assertEquals(com.example.data.model.BrPhase.ACTIVE, solo.brPhase)

        // Loot pickup
        val loot = solo.lootItems.first { !it.picked }
        solo.player.pos = loot.pos.copy()
        assertTrue("Should pick up nearby loot", solo.pickupNearbyLoot())
        assertTrue("Loot item should be marked picked", loot.picked)

        // Vehicle mount & dismount
        val veh = solo.vehicles.first()
        solo.player.pos = veh.pos.copy()
        assertTrue("Should enter nearby vehicle", solo.toggleVehicle())
        assertTrue("HUD should report inVehicle", solo.snapshot().inVehicle)
        assertTrue("Should exit vehicle", solo.toggleVehicle())
        assertFalse("HUD should report not inVehicle", solo.snapshot().inVehicle)

        // Squad BR creates 3 allies + enemies
        val squad = CombatEngine(GameMode.BATTLE_ROYALE, MapId.BLACK_FACTORY, CharacterId.SOLAR, "cyber_ar", brTeamSize = com.example.data.model.BrTeamSize.SQUAD)
        assertEquals(3, squad.bots.count { it.team == CombatTeam.PLAYER })
        assertTrue(squad.totalBrPlayers >= 12)
    }

    @Test
    fun v4MeleeAndGrenadeAndAttachmentsWork() {
        val base = com.example.data.model.GameCatalog.weapon("cyber_ar")
        val modded = com.example.data.model.GameCatalog.applyAttachments(base, listOf("scope_thermal", "mag_ext", "grip_tac"))
        assertTrue("Extended mag increases capacity", modded.magSize > base.magSize)
        assertTrue("Thermal scope increases range", modded.range > base.range)
        assertTrue("Grip & scope tighten spread", modded.spreadDeg < base.spreadDeg)

        val melee = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.VOLT, "neon_katana")
        val dummy = melee.bots.first()
        melee.player.pos = dummy.pos + Vec3(0f, 0f, 2.0f)
        melee.player.yaw = 0f
        melee.player.pitch = 0f
        val startHp = dummy.hp
        repeat(6) { melee.step(0.05f, PlayerInputState(firing = true)) }
        assertTrue("Katana melee should damage nearby dummy", dummy.hp < startHp || !dummy.alive)

        val grenade = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.NOVA, "emp_grenade")
        val gDummy = grenade.bots.first()
        grenade.player.pos = gDummy.pos + Vec3(0f, 0f, 8.0f)
        grenade.player.yaw = 0f
        grenade.player.pitch = 0f
        val gStartAmmo = grenade.player.ammoInMag
        grenade.step(0.05f, PlayerInputState(firing = true))
        assertTrue("EMP grenade should fire", grenade.player.ammoInMag < gStartAmmo)
    }

    @Test
    fun v4PermanentOwnerCannotBeDowngradedByVisualRole() {
        val owner = com.example.data.model.UserProfile(
            userId = "owner_1",
            role = "ADMIN",
            displayRole = "PLAYER",
            permanentOwner = true
        )
        assertEquals("Real roleEnum must stay OWNER when permanentOwner is true", PlayerRole.OWNER, owner.roleEnum)
        assertEquals("Visual displayRoleEnum should show PLAYER", PlayerRole.PLAYER, owner.displayRoleEnum)
        assertTrue(owner.hasOwnerPanelAccess(com.example.data.model.OwnerSecurity.PERMANENT_OWNER_EMAIL, emailVerified = true))
        assertTrue(owner.hasAdminPanelAccess(com.example.data.model.OwnerSecurity.PERMANENT_OWNER_EMAIL, emailVerified = true))

        val normalAdmin = com.example.data.model.UserProfile(
            userId = "admin_1",
            role = "ADMIN",
            displayRole = "ADMIN",
            permanentOwner = false
        )
        assertFalse(normalAdmin.hasOwnerPanelAccess("mod@example.com", emailVerified = true))
        assertTrue(normalAdmin.hasAdminPanelAccess("mod@example.com", emailVerified = true))
    }

    @Test
    fun v4RankTiersBattlePassAndCharactersCatalog() {
        assertEquals(15, com.example.data.model.GameCatalog.characters.size)
        assertEquals(20, com.example.data.model.GameCatalog.battlePassTiers.size)
        assertEquals(com.example.data.model.RankTier.BRONZE, com.example.data.model.RankTier.fromPoints(0))
        assertEquals(com.example.data.model.RankTier.LEGEND, com.example.data.model.RankTier.fromPoints(10000))
    }

    @Test
    fun v5NewSkinsCatalogShopAndBotVariety() {
        val expectedIds = listOf(
            "kael_ronin",
            "nova_valkyrie",
            "lyra_archmage",
            "shade_demon",
            "kira",
            "nova",
            "kira_demonio"
        )
        assertEquals("All 7 registered GLB skins must exist in GameCatalog.skins", expectedIds, com.example.data.model.GameCatalog.skins.map { it.id })
        assertEquals("kael_ronin", com.example.data.model.GameCatalog.DEFAULT_SKIN_ID)
        assertEquals("kael_ronin", com.example.data.model.GameCatalog.normalizeSkinId("ice_warrior"))
        assertEquals("kael_ronin", com.example.data.model.GameCatalog.normalizeSkinId("default_cyber"))
        assertEquals("nova_valkyrie", com.example.data.model.GameCatalog.normalizeSkinId("nova_valkyrie"))
        assertEquals("kira_demonio", com.example.data.model.GameCatalog.normalizeSkinId("kira_demonio"))
        assertEquals(
            listOf("kael_ronin", "shade_demon"),
            com.example.data.model.GameCatalog.normalizeOwnedSkins(listOf("ice_warrior", "shade_demon", "cf_kuroha"))
        )

        val shopSkinIds = com.example.data.model.GameCatalog.defaultShopItems
            .filter { it.itemType == "skin" }
            .map { it.itemRefId }
            .toSet()
        assertEquals("Shop must sell only the 3 non-free GLB skins", setOf("nova_valkyrie", "lyra_archmage", "shade_demon"), shopSkinIds)

        val tiers = com.example.data.model.GameCatalog.battlePassTiers
        assertEquals("nova_valkyrie", tiers.first { it.level == 5 }.freeSkinId)
        assertEquals("lyra_archmage", tiers.first { it.level == 5 }.premiumSkinId)
        assertEquals("shade_demon", tiers.first { it.level == 20 }.premiumSkinId)
        assertEquals(null, tiers.first { it.level == 20 }.freeSkinId)
        assertTrue("Level 20 free should grant diamonds instead of deleted skin", tiers.first { it.level == 20 }.freeDiamonds > 0L)

        val br = CombatEngine(GameMode.BATTLE_ROYALE, MapId.NEON_CITY, CharacterId.KAIRO, "cyber_ar")
        val botSkins = br.bots.mapNotNull { it.skinId }.toSet()
        val expectedBotIds = setOf("kael_ronin", "nova_valkyrie", "lyra_archmage", "shade_demon")
        assertEquals("BR bots should strictly use the 4 bundled GLB skins", expectedBotIds, botSkins)
    }

    @Test
    fun ultraEvolution3CatalogCustomRoomsAndDamagePopups() {
        // 1. Catalog Integrity: 60 unique achievements across 9 categories
        val achs = com.example.data.model.EvolutionCatalog.achievements60
        assertEquals(60, achs.size)
        assertEquals(60, achs.map { it.id }.toSet().size)
        assertEquals(9, com.example.data.model.AchievementCategory.entries.size)
        assertEquals(60, com.example.data.model.GameCatalog.achievements.size)

        // 2. Registered GLB skins catalog
        val glbIds = listOf("kael_ronin", "nova_valkyrie", "lyra_archmage", "shade_demon", "kira", "nova", "kira_demonio")
        for (id in glbIds) {
            assertEquals(id, com.example.data.model.GameCatalog.skin(id).id)
        }
        assertEquals(7, com.example.data.model.GameCatalog.skins.size)

        // 3. Pets (4), Titles (10), Frames (6), Tournament rounds (3)
        assertEquals(4, com.example.data.model.EvolutionCatalog.pets.size)
        assertEquals(10, com.example.data.model.EvolutionCatalog.titles.size)
        assertEquals(7, com.example.data.model.EvolutionCatalog.frames.size)
        assertEquals(3, com.example.data.model.EvolutionCatalog.tournamentRounds.size)

        // 4. Achievement progress & Mastery helper check
        val sampleProfile = com.example.data.model.UserProfile(
            kills = 120L,
            wins = 12L,
            matchesPlayed = 35L,
            weaponKillsMap = mapOf("cyber_ar" to 20L),
            characterWinsMap = mapOf("KAIRO" to 5L),
            mapsPlayed = listOf("NEON_CITY", "DESERT", "CYBER_PORT", "MILITARY_BASE"),
            tournamentsWon = 1L
        )
        assertEquals(120, com.example.data.model.EvolutionCatalog.achievementProgress(achs.first { it.id == "ach_combat_100" }, sampleProfile))
        assertTrue(com.example.data.model.EvolutionCatalog.isTitleUnlocked("title_champion", sampleProfile))
        assertTrue(com.example.data.model.EvolutionCatalog.isFrameUnlocked("frame_starlight", sampleProfile))
        assertEquals("Plata", com.example.data.model.EvolutionCatalog.weaponMastery(com.example.data.model.GameCatalog.weapon("cyber_ar"), sampleProfile).tierLabel)

        // 5. CustomRoomConfig bot count, infinite gloo, low gravity, and damage popups
        val customCfg = com.example.data.model.CustomRoomConfig(
            roomName = "Sala Test",
            mapId = MapId.CYBER_ARENA,
            mode = GameMode.CUSTOM,
            botCount = 5,
            infiniteGloo = true,
            lowGravity = true,
            fastZone = true
        )
        val customBrEng = CombatEngine(
            mode = customCfg.mode,
            mapId = customCfg.mapId,
            playerCharacterId = CharacterId.KAIRO,
            primaryWeaponId = "cyber_ar",
            customConfig = customCfg
        )
        assertEquals(5, customBrEng.bots.size)
        assertTrue(customBrEng.deployGlooWall())
        assertEquals("Infinite gloo should preserve gloo charges", 4, customBrEng.glooCharges)

        // Jump in low gravity gives higher peak (use DUEL_1V1 so both start grounded)
        val lowGravDuel = CombatEngine(
            mode = GameMode.DUEL_1V1,
            mapId = MapId.CYBER_ARENA,
            playerCharacterId = CharacterId.KAIRO,
            primaryWeaponId = "cyber_ar",
            customConfig = customCfg.copy(mode = GameMode.DUEL_1V1)
        )
        val normalEng = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, CharacterId.KAIRO, "cyber_ar")
        lowGravDuel.jump()
        normalEng.jump()
        repeat(8) {
            lowGravDuel.step(0.05f, PlayerInputState())
            normalEng.step(0.05f, PlayerInputState())
        }
        assertTrue("Low gravity custom room should jump higher", lowGravDuel.player.pos.y > normalEng.player.pos.y)

        // Damage popups emitted on hit
        val dummyEng = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.VOLT, "cyber_ar")
        dummyEng.player.pos = Vec3(0f, 0f, -3.5f)
        dummyEng.player.yaw = 0f
        dummyEng.player.pitch = 0f
        repeat(8) { dummyEng.step(0.05f, PlayerInputState(firing = true, aiming = true)) }
        assertTrue("Damage popups should spawn on hitting target", dummyEng.activeDamagePopups.isNotEmpty())
    }

    @Test
    fun ultraEvolution4CyberFantasyAndReplayTimeline() {
        val cfIds = listOf(CharacterId.KUROHA, CharacterId.AETHERIS, CharacterId.LILITHX, CharacterId.LUMINA)
        for (id in cfIds) {
            val ch = com.example.data.model.GameCatalog.character(id)
            assertEquals(id, ch.id)
            assertTrue("${id.name} must be flagged isCyberFantasy4", ch.isCyberFantasy4)
        }

        val validGlbSkins = setOf("kael_ronin", "nova_valkyrie", "lyra_archmage", "shade_demon", "kira", "nova", "kira_demonio")
        assertEquals(validGlbSkins, com.example.data.model.GameCatalog.VALID_SKIN_IDS)
        assertEquals("kael_ronin", com.example.data.model.GameCatalog.skin("cf_kuroha").id)

        assertTrue("Season 4.0 news should be populated", com.example.data.model.EvolutionCatalog.seasonNews.size >= 3)
        val clan = com.example.data.model.ClanInfo(id = "c1", name = "Cyber", tag = "CYB", memberUids = listOf("u1", "u2"), totalWins = 5L)
        assertEquals(690L, com.example.data.model.EvolutionCatalog.clanWarScore(clan))

        // Replay timeline emits match start, ability, and victory events
        val repEng = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.AETHERIS, "cyber_ar")
        assertTrue(repEng.activatePrimary())
        val result = repEng.exitTrainingToResults()
        assertTrue("Replay timeline should capture start, ability, and finish events", result.replayEvents.size >= 3)
        assertEquals(com.example.data.model.ReplayEventType.MATCH_START, result.replayEvents.first().type)
        assertEquals(com.example.data.model.ReplayEventType.VICTORY, result.replayEvents.last().type)
    }

    @Test
    fun lowQualityBattleRoyaleSpawnsSixTotalPlayers() {
        val lowBr = CombatEngine(
            mode = GameMode.BATTLE_ROYALE,
            mapId = MapId.NEON_CITY,
            playerCharacterId = CharacterId.KAIRO,
            primaryWeaponId = "cyber_ar",
            brTeamSize = com.example.data.model.BrTeamSize.SOLO,
            lowQualityMatch = true
        )
        assertEquals(5, lowBr.bots.size) // 1 player + 5 bots = 6 players total

        val highBr = CombatEngine(
            mode = GameMode.BATTLE_ROYALE,
            mapId = MapId.NEON_CITY,
            playerCharacterId = CharacterId.KAIRO,
            primaryWeaponId = "cyber_ar",
            brTeamSize = com.example.data.model.BrTeamSize.SOLO,
            lowQualityMatch = false
        )
        assertEquals(11, highBr.bots.size) // 1 player + 11 bots = 12 players total
    }
}
