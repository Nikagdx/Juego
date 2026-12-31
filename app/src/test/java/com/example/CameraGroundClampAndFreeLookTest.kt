package com.example

import com.example.data.model.BrPhase
import com.example.data.model.BrTeamSize
import com.example.data.model.CharacterId
import com.example.data.model.GameMode
import com.example.data.model.MapId
import com.example.game.CombatEngine
import com.example.game.PlayerInputState
import com.example.game.Vec3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraGroundClampAndFreeLookTest {

    @Test
    fun cameraNeverDivesUndergroundWhenLookingUp() {
        val engine = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, CharacterId.KAIRO, "cyber_ar")
        engine.player.pos = Vec3(0f, 0f, 5f)
        engine.player.yaw = 0f

        // Rotate straight up beyond max clamp -> should clamp at 1.02 rad (~58 deg)
        engine.rotateCamera(0f, 2.5f)
        assertEquals(1.02f, engine.player.pitch, 0.001f)

        // Normal stance
        repeat(40) {
            engine.step(0.05f, PlayerInputState())
            assertTrue(
                "Camera Y must remain >= 0.45f when looking up (got ${engine.cameraPos.y})",
                engine.cameraPos.y >= 0.45f
            )
        }
        assertTrue(
            "Camera target must point well above the camera to show the sky",
            engine.cameraTarget.y > engine.cameraPos.y + 5f
        )

        // Aiming stance while looking up
        repeat(30) {
            engine.step(0.05f, PlayerInputState(aiming = true))
            assertTrue(
                "Camera Y must remain >= 0.45f when aiming up (got ${engine.cameraPos.y})",
                engine.cameraPos.y >= 0.45f
            )
        }

        // Crouching stance while looking up
        repeat(30) {
            engine.step(0.05f, PlayerInputState(crouching = true))
            assertTrue(
                "Camera Y must remain >= 0.45f when crouching and looking up (got ${engine.cameraPos.y})",
                engine.cameraPos.y >= 0.45f
            )
        }
    }

    @Test
    fun cameraNeverDivesUndergroundInBattleRoyaleVehicleOrParachute() {
        val br = CombatEngine(
            mode = GameMode.BATTLE_ROYALE,
            mapId = MapId.NEON_CITY,
            playerCharacterId = CharacterId.KAIRO,
            primaryWeaponId = "cyber_ar",
            brTeamSize = BrTeamSize.SOLO
        )
        // Advance past lobby wait into dropship, then jump
        repeat(65) { br.step(0.05f, PlayerInputState()) }
        assertEquals(BrPhase.DROPSHIP, br.brPhase)
        assertTrue(br.jumpFromDropship())
        assertEquals(BrPhase.PARACHUTE, br.brPhase)

        // Look straight up during parachute descent
        br.rotateCamera(0f, 2.5f)
        repeat(30) {
            br.step(0.05f, PlayerInputState())
            assertTrue(
                "Parachute camera Y must remain >= 0.45f (got ${br.cameraPos.y})",
                br.cameraPos.y >= 0.45f
            )
        }

        // Finish landing and mount a vehicle while looking straight up
        repeat(180) { br.step(0.05f, PlayerInputState(moveY = -1f)) }
        assertEquals(BrPhase.ACTIVE, br.brPhase)
        val veh = br.vehicles.first()
        br.player.pos = veh.pos.copy()
        assertTrue(br.toggleVehicle())
        br.rotateCamera(0f, 2.5f)
        repeat(40) {
            br.step(0.05f, PlayerInputState())
            assertTrue(
                "Vehicle camera Y must remain >= 0.45f (got ${br.cameraPos.y})",
                br.cameraPos.y >= 0.45f
            )
        }
    }

    @Test
    fun frontCameraAndFreeLookOrbitWithoutChangingAim() {
        val engine = CombatEngine(GameMode.DUEL_1V1, MapId.CYBER_ARENA, CharacterId.NOVA, "cyber_ar")
        engine.player.pos = Vec3(0f, 0f, 5f)
        engine.player.yaw = 0.35f
        engine.player.pitch = 0.12f

        val aimYawBefore = engine.player.yaw
        val aimPitchBefore = engine.player.pitch
        val forwardDir = Vec3(-sin(aimYawBefore), 0f, -cos(aimYawBefore)).normalized()

        // Toggle locked front view
        assertTrue(engine.toggleFrontCamera())
        assertTrue(engine.freeLookFrontLocked)
        repeat(50) { engine.step(0.05f, PlayerInputState()) }

        // Camera should sit in front of the player along forwardDir
        val camFromPlayer = engine.cameraPos - engine.player.pos
        val forwardDot = camFromPlayer.x * forwardDir.x + camFromPlayer.z * forwardDir.z
        assertTrue(
            "Front camera must sit in front of player (dot=$forwardDot)",
            forwardDot > 1.5f
        )
        assertEquals("Aim yaw must not change in front view", aimYawBefore, engine.player.yaw, 0.0001f)
        assertEquals("Aim pitch must not change in front view", aimPitchBefore, engine.player.pitch, 0.0001f)

        // Dragging camera while front-locked orbits free-look instead of rotating player aim
        engine.rotateCamera(0.45f, -0.2f)
        assertEquals("Aim yaw must stay locked when rotating front view", aimYawBefore, engine.player.yaw, 0.0001f)
        assertEquals("Aim pitch must stay locked when rotating front view", aimPitchBefore, engine.player.pitch, 0.0001f)

        // Disable front lock -> camera springs smoothly back behind player
        assertFalse(engine.toggleFrontCamera())
        repeat(45) { engine.step(0.05f, PlayerInputState()) }
        assertTrue(
            "Free-look yaw offset should decay back toward 0 (got ${engine.freeLookYawOffset})",
            abs(engine.freeLookYawOffset) < 0.05f
        )
        assertTrue(
            "Free-look pitch offset should decay back toward 0 (got ${engine.freeLookPitchOffset})",
            abs(engine.freeLookPitchOffset) < 0.05f
        )
    }

    @Test
    fun freeLookHoldDragAndReleaseReturnsSmoothly() {
        val engine = CombatEngine(GameMode.TRAINING, MapId.CYBER_ARENA, CharacterId.KAIRO, "cyber_ar")
        val initialYaw = engine.player.yaw
        val initialPitch = engine.player.pitch

        engine.rotateFreeLook(PI.toFloat(), 0.2f)
        assertTrue(engine.freeLookActive)
        assertEquals(initialYaw, engine.player.yaw, 0.0001f)
        assertEquals(initialPitch, engine.player.pitch, 0.0001f)

        repeat(20) { engine.step(0.05f, PlayerInputState()) }
        // Still holding -> stays orbited
        assertTrue(abs(engine.freeLookYawOffset) > 2.5f)

        // Release -> springs back toward 0 without moving aim
        engine.setFreeLookActive(false)
        repeat(45) { engine.step(0.05f, PlayerInputState()) }
        assertTrue(
            "Free-look offset should smoothly return after release (got ${engine.freeLookYawOffset})",
            abs(engine.freeLookYawOffset) < 0.05f
        )
        assertEquals(initialYaw, engine.player.yaw, 0.0001f)
        assertEquals(initialPitch, engine.player.pitch, 0.0001f)
    }
}
