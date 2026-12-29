package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AimAssistLevel
import com.example.data.model.BotDifficulty
import com.example.data.model.ControlConfig
import com.example.data.model.GraphicsQuality
import com.example.data.model.LobbyMusicTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cyberclubDataStore by preferencesDataStore(name = "cyberclub_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val JOY_SCALE = floatPreferencesKey("joy_scale")
        val JOY_OFFSET_X = floatPreferencesKey("joy_offset_x")
        val JOY_OFFSET_Y = floatPreferencesKey("joy_offset_y")
        val BTN_SCALE = floatPreferencesKey("btn_scale")
        val BTN_OFFSET_X = floatPreferencesKey("btn_offset_x")
        val BTN_OFFSET_Y = floatPreferencesKey("btn_offset_y")
        val SENS_H = floatPreferencesKey("sens_h")
        val SENS_V = floatPreferencesKey("sens_v")
        val CAM_DIST = floatPreferencesKey("cam_dist")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val MUSIC_TRACK = stringPreferencesKey("music_track")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val FPS_CAP = intPreferencesKey("fps_cap")
        val SHADOWS = booleanPreferencesKey("shadows_enabled")
        val TEX_QUALITY = intPreferencesKey("tex_quality")
        val AIM_ASSIST = stringPreferencesKey("aim_assist_level")
        val AIM_ASSIST_ENABLED = booleanPreferencesKey("aim_assist_enabled")
        val BOT_DIFF = stringPreferencesKey("bot_difficulty")
        val BR_TEAM_SIZE = stringPreferencesKey("br_team_size")
        val BR_AUTO_LOOT = booleanPreferencesKey("br_auto_loot")
        val REPLAY_HISTORY = stringPreferencesKey("match_replay_history_json")
    }

    val graphicsQualityFlow: Flow<GraphicsQuality> = context.cyberclubDataStore.data.map { prefs ->
        val raw = prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.LOW.name
        GraphicsQuality.entries.firstOrNull { it.name == raw } ?: GraphicsQuality.LOW
    }

    val controlConfigFlow: Flow<ControlConfig> = context.cyberclubDataStore.data.map { prefs ->
        ControlConfig(
            joystickScale = prefs[Keys.JOY_SCALE] ?: 1f,
            joystickOffsetX = prefs[Keys.JOY_OFFSET_X] ?: 0f,
            joystickOffsetY = prefs[Keys.JOY_OFFSET_Y] ?: 0f,
            buttonsScale = prefs[Keys.BTN_SCALE] ?: 1f,
            buttonsOffsetX = prefs[Keys.BTN_OFFSET_X] ?: 0f,
            buttonsOffsetY = prefs[Keys.BTN_OFFSET_Y] ?: 0f,
            horizontalSensitivity = prefs[Keys.SENS_H] ?: 1.0f,
            verticalSensitivity = prefs[Keys.SENS_V] ?: 0.85f,
            cameraDistance = prefs[Keys.CAM_DIST] ?: 3.85f,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.48f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.90f,
            lobbyMusicTrack = LobbyMusicTrack.fromRaw(prefs[Keys.MUSIC_TRACK]),
            showFps = prefs[Keys.SHOW_FPS] ?: true,
            fpsCap = prefs[Keys.FPS_CAP] ?: 60,
            shadowsEnabled = prefs[Keys.SHADOWS] ?: false,
            textureQuality = prefs[Keys.TEX_QUALITY] ?: 2,
            aimAssistEnabled = prefs[Keys.AIM_ASSIST_ENABLED] ?: true,
            aimAssistLevel = AimAssistLevel.fromRaw(prefs[Keys.AIM_ASSIST]),
            botDifficulty = BotDifficulty.fromRaw(prefs[Keys.BOT_DIFF]),
            brTeamSize = com.example.data.model.BrTeamSize.fromRaw(prefs[Keys.BR_TEAM_SIZE]),
            brAutoLoot = prefs[Keys.BR_AUTO_LOOT] ?: true
        )
    }

    val localReplaysFlow: Flow<List<com.example.data.model.MatchReplayRecord>> =
        context.cyberclubDataStore.data.map { prefs ->
            decodeReplays(prefs[Keys.REPLAY_HISTORY] ?: "[]")
        }

    suspend fun saveMatchReplay(record: com.example.data.model.MatchReplayRecord) {
        context.cyberclubDataStore.edit { prefs ->
            val current = decodeReplays(prefs[Keys.REPLAY_HISTORY] ?: "[]")
            val next = (listOf(record) + current.filterNot { it.id == record.id }).take(10)
            prefs[Keys.REPLAY_HISTORY] = encodeReplays(next)
        }
    }

    private fun decodeReplays(raw: String): List<com.example.data.model.MatchReplayRecord> = runCatching {
        val arr = org.json.JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val evArr = obj.optJSONArray("events") ?: org.json.JSONArray()
                val events = buildList {
                    for (j in 0 until evArr.length()) {
                        val eo = evArr.getJSONObject(j)
                        val type = com.example.data.model.ReplayEventType.entries.firstOrNull {
                            it.name == eo.optString("type")
                        } ?: com.example.data.model.ReplayEventType.MATCH_START
                        add(
                            com.example.data.model.ReplayEventRecord(
                                timeSec = eo.optInt("timeSec", 0),
                                type = type,
                                label = eo.optString("label", ""),
                                weaponId = eo.optString("weaponId", "")
                            )
                        )
                    }
                }
                add(
                    com.example.data.model.MatchReplayRecord(
                        id = obj.optString("id"),
                        modeLabel = obj.optString("modeLabel"),
                        mapLabel = obj.optString("mapLabel"),
                        characterName = obj.optString("characterName"),
                        victory = obj.optBoolean("victory", false),
                        kills = obj.optInt("kills", 0),
                        damage = obj.optInt("damage", 0),
                        durationSec = obj.optInt("durationSec", 0),
                        events = events
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun encodeReplays(list: List<com.example.data.model.MatchReplayRecord>): String {
        val arr = org.json.JSONArray()
        for (r in list) {
            val evArr = org.json.JSONArray()
            for (e in r.events) {
                evArr.put(org.json.JSONObject().apply {
                    put("timeSec", e.timeSec)
                    put("type", e.type.name)
                    put("label", e.label)
                    put("weaponId", e.weaponId)
                })
            }
            arr.put(org.json.JSONObject().apply {
                put("id", r.id)
                put("modeLabel", r.modeLabel)
                put("mapLabel", r.mapLabel)
                put("characterName", r.characterName)
                put("victory", r.victory)
                put("kills", r.kills)
                put("damage", r.damage)
                put("durationSec", r.durationSec)
                put("events", evArr)
            })
        }
        return arr.toString()
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.cyberclubDataStore.edit { it[Keys.GRAPHICS_QUALITY] = quality.name }
    }

    suspend fun updateControlConfig(config: ControlConfig) {
        context.cyberclubDataStore.edit { prefs ->
            prefs[Keys.JOY_SCALE] = config.joystickScale.coerceIn(0.7f, 1.45f)
            prefs[Keys.JOY_OFFSET_X] = config.joystickOffsetX.coerceIn(-48f, 80f)
            prefs[Keys.JOY_OFFSET_Y] = config.joystickOffsetY.coerceIn(-80f, 32f)
            prefs[Keys.BTN_SCALE] = config.buttonsScale.coerceIn(0.7f, 1.45f)
            prefs[Keys.BTN_OFFSET_X] = config.buttonsOffsetX.coerceIn(-80f, 48f)
            prefs[Keys.BTN_OFFSET_Y] = config.buttonsOffsetY.coerceIn(-80f, 32f)
            prefs[Keys.SENS_H] = config.horizontalSensitivity.coerceIn(0.35f, 2.2f)
            prefs[Keys.SENS_V] = config.verticalSensitivity.coerceIn(0.35f, 2.0f)
            prefs[Keys.CAM_DIST] = config.cameraDistance.coerceIn(2.6f, 5.2f)
            prefs[Keys.SOUND_ENABLED] = config.soundEnabled
            prefs[Keys.MASTER_VOL] = config.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOL] = config.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOL] = config.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_TRACK] = config.lobbyMusicTrack.id
            prefs[Keys.SHOW_FPS] = config.showFps
            prefs[Keys.FPS_CAP] = config.fpsCap.coerceIn(30, 60)
            prefs[Keys.SHADOWS] = config.shadowsEnabled
            prefs[Keys.TEX_QUALITY] = config.textureQuality.coerceIn(0, 2)
            prefs[Keys.AIM_ASSIST_ENABLED] = config.aimAssistEnabled
            prefs[Keys.AIM_ASSIST] = config.aimAssistLevel.id
            prefs[Keys.BOT_DIFF] = config.botDifficulty.id
            prefs[Keys.BR_TEAM_SIZE] = config.brTeamSize.id
            prefs[Keys.BR_AUTO_LOOT] = config.brAutoLoot
        }
    }
}
