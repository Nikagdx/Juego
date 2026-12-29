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
import com.example.data.model.GameCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.LobbyMusicTrack
import com.example.data.model.MatchHistoryRecord
import com.example.data.model.UserProfile
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
        val GUEST_PROFILE_JSON = stringPreferencesKey("guest_profile_json")
        val GUEST_HISTORY_JSON = stringPreferencesKey("guest_history_json")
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

    suspend fun loadGuestProfile(): UserProfile? {
        val raw = context.cyberclubDataStore.data.first()[Keys.GUEST_PROFILE_JSON] ?: return null
        return decodeGuestProfile(raw)
    }

    suspend fun saveGuestProfile(profile: UserProfile) {
        val encoded = encodeGuestProfile(profile)
        context.cyberclubDataStore.edit { prefs ->
            prefs[Keys.GUEST_PROFILE_JSON] = encoded
        }
    }

    suspend fun loadGuestHistory(): List<MatchHistoryRecord> {
        val raw = context.cyberclubDataStore.data.first()[Keys.GUEST_HISTORY_JSON] ?: return emptyList()
        return decodeGuestHistory(raw)
    }

    suspend fun saveGuestHistory(history: List<MatchHistoryRecord>) {
        val encoded = encodeGuestHistory(history.take(20))
        context.cyberclubDataStore.edit { prefs ->
            prefs[Keys.GUEST_HISTORY_JSON] = encoded
        }
    }

    companion object {
        fun defaultGuestProfile(): UserProfile = UserProfile(
            userId = "guest_local",
            displayName = "Invitado",
            gamerTag = "INVITADO",
            playerCode = "CC-LOCAL",
            coins = 800L,
            diamonds = 80L,
            selectedPetId = "pet_kitsune",
            ownedPets = listOf("pet_kitsune"),
            selectedTitleId = "title_rookie",
            unlockedTitles = listOf("title_rookie"),
            selectedFrameId = "frame_neon_cyan",
            unlockedFrames = listOf("frame_neon_cyan"),
            missionResetDay = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
            missionResetWeek = currentWeekKey()
        )

        fun encodeGuestProfile(profile: UserProfile): String = JSONObject().apply {
            put("userId", profile.userId.ifBlank { "guest_local" })
            put("displayName", profile.displayName)
            put("gamerTag", profile.gamerTag)
            put("playerCode", profile.playerCode)
            put("coins", profile.coins.coerceAtLeast(0L))
            put("diamonds", profile.diamonds.coerceAtLeast(0L))
            put("selectedCharacterId", profile.selectedCharacterId)
            put("selectedWeaponId", profile.selectedWeaponId)
            put("selectedSkinId", GameCatalog.normalizeSkinId(profile.selectedSkinId))
            put("selectedEmoteId", profile.selectedEmoteId)
            put("selectedGliderId", profile.selectedGliderId)
            put("selectedBackpackId", profile.selectedBackpackId)
            put("equippedAttachments", JSONArray(profile.equippedAttachments))
            if (!profile.avatarBase64.isNullOrBlank()) {
                put("avatarBase64", profile.avatarBase64)
            }
            put("ownedSkins", JSONArray(GameCatalog.normalizeOwnedSkins(profile.ownedSkins)))
            put("ownedEmotes", JSONArray(profile.ownedEmotes.distinct()))
            put("ownedWeapons", JSONArray(profile.ownedWeapons.distinct()))
            put("ownedAccessories", JSONArray(profile.ownedAccessories.distinct()))
            put("ownedGliders", JSONArray(profile.ownedGliders.distinct()))
            put("ownedBackpacks", JSONArray(profile.ownedBackpacks.distinct()))
            put("ownedAttachments", JSONArray(profile.ownedAttachments.distinct()))
            put("unlockedCharacters", JSONArray(profile.unlockedCharacters.distinct()))
            put("kills", profile.kills.coerceAtLeast(0L))
            put("wins", profile.wins.coerceAtLeast(0L))
            put("matchesPlayed", profile.matchesPlayed.coerceAtLeast(0L))
            put("level", profile.level.coerceAtLeast(1L))
            put("xp", profile.xp.coerceAtLeast(0L))
            put("rankPoints", profile.rankPoints.coerceAtLeast(0L))
            put("duelRankPoints", profile.duelRankPoints.coerceAtLeast(0L))
            put("battlePassXp", profile.battlePassXp.coerceAtLeast(0L))
            put("battlePassPremium", profile.battlePassPremium)
            put("claimedFreeTiers", JSONArray(profile.claimedFreeTiers))
            put("claimedPremiumTiers", JSONArray(profile.claimedPremiumTiers))
            put("claimedAchievements", JSONArray(profile.claimedAchievements.distinct()))
            put("claimedMissions", JSONArray(profile.claimedMissions.distinct()))
            put("missionResetDay", profile.missionResetDay)
            put("missionResetWeek", profile.missionResetWeek)
            put("loginStreak", profile.loginStreak.coerceAtLeast(1L))
            put("lastDailyClaimDay", profile.lastDailyClaimDay)
            put("selectedPetId", profile.selectedPetId)
            put("ownedPets", JSONArray(profile.ownedPets.distinct()))
            put("selectedTitleId", profile.selectedTitleId)
            put("unlockedTitles", JSONArray(profile.unlockedTitles.distinct()))
            put("selectedFrameId", profile.selectedFrameId)
            put("unlockedFrames", JSONArray(profile.unlockedFrames.distinct()))
            put("showcaseSkins", JSONArray(profile.showcaseSkins.filter { it in GameCatalog.VALID_SKIN_IDS }.take(3)))
            put("tournamentsWon", profile.tournamentsWon.coerceAtLeast(0L))
            put("weaponKillsMap", JSONObject().apply {
                profile.weaponKillsMap.forEach { (k, v) -> put(k, v.coerceAtLeast(0L)) }
            })
            put("characterWinsMap", JSONObject().apply {
                profile.characterWinsMap.forEach { (k, v) -> put(k, v.coerceAtLeast(0L)) }
            })
            put("mapsPlayed", JSONArray(profile.mapsPlayed.distinct()))
            put("royaleWonIds", JSONArray(profile.royaleWonIds.distinct().takeLast(100)))
            put("royaleExcludedByBanner", JSONObject().apply {
                profile.royaleExcludedByBanner.forEach { (bannerId, ids) ->
                    put(bannerId, JSONArray(ids.distinct().take(2)))
                }
            })
        }.toString()

        fun decodeGuestProfile(raw: String): UserProfile? = runCatching {
            val obj = JSONObject(raw)
            val defaults = defaultGuestProfile()
            UserProfile(
                userId = obj.optString("userId", defaults.userId).ifBlank { defaults.userId },
                displayName = obj.optString("displayName", defaults.displayName).ifBlank { defaults.displayName },
                gamerTag = obj.optString("gamerTag", defaults.gamerTag).ifBlank { defaults.gamerTag },
                playerCode = obj.optString("playerCode", defaults.playerCode).ifBlank { defaults.playerCode },
                coins = obj.optLong("coins", defaults.coins).coerceAtLeast(0L),
                diamonds = obj.optLong("diamonds", defaults.diamonds).coerceAtLeast(0L),
                selectedCharacterId = obj.optString("selectedCharacterId", defaults.selectedCharacterId),
                selectedWeaponId = obj.optString("selectedWeaponId", defaults.selectedWeaponId),
                selectedSkinId = GameCatalog.normalizeSkinId(obj.optString("selectedSkinId", defaults.selectedSkinId)),
                selectedEmoteId = obj.optString("selectedEmoteId", defaults.selectedEmoteId),
                selectedGliderId = obj.optString("selectedGliderId", defaults.selectedGliderId),
                selectedBackpackId = obj.optString("selectedBackpackId", defaults.selectedBackpackId),
                equippedAttachments = jsonArrayToStrings(obj.optJSONArray("equippedAttachments")),
                avatarBase64 = if (obj.has("avatarBase64") && !obj.isNull("avatarBase64")) {
                    obj.optString("avatarBase64").takeIf { it.isNotBlank() }
                } else null,
                ownedSkins = GameCatalog.normalizeOwnedSkins(
                    jsonArrayToStrings(obj.optJSONArray("ownedSkins")).ifEmpty { defaults.ownedSkins }
                ),
                ownedEmotes = jsonArrayToStrings(obj.optJSONArray("ownedEmotes")).ifEmpty { defaults.ownedEmotes },
                ownedWeapons = jsonArrayToStrings(obj.optJSONArray("ownedWeapons")).ifEmpty { defaults.ownedWeapons },
                ownedAccessories = jsonArrayToStrings(obj.optJSONArray("ownedAccessories")),
                ownedGliders = jsonArrayToStrings(obj.optJSONArray("ownedGliders")).ifEmpty { defaults.ownedGliders },
                ownedBackpacks = jsonArrayToStrings(obj.optJSONArray("ownedBackpacks")).ifEmpty { defaults.ownedBackpacks },
                ownedAttachments = jsonArrayToStrings(obj.optJSONArray("ownedAttachments")).ifEmpty { defaults.ownedAttachments },
                unlockedCharacters = jsonArrayToStrings(obj.optJSONArray("unlockedCharacters")).ifEmpty { defaults.unlockedCharacters },
                kills = obj.optLong("kills", 0L).coerceAtLeast(0L),
                wins = obj.optLong("wins", 0L).coerceAtLeast(0L),
                matchesPlayed = obj.optLong("matchesPlayed", 0L).coerceAtLeast(0L),
                level = obj.optLong("level", 1L).coerceAtLeast(1L),
                xp = obj.optLong("xp", 0L).coerceAtLeast(0L),
                rankPoints = obj.optLong("rankPoints", defaults.rankPoints).coerceAtLeast(0L),
                duelRankPoints = obj.optLong("duelRankPoints", defaults.duelRankPoints).coerceAtLeast(0L),
                battlePassXp = obj.optLong("battlePassXp", 0L).coerceAtLeast(0L),
                battlePassPremium = obj.optBoolean("battlePassPremium", false),
                claimedFreeTiers = jsonArrayToLongs(obj.optJSONArray("claimedFreeTiers")),
                claimedPremiumTiers = jsonArrayToLongs(obj.optJSONArray("claimedPremiumTiers")),
                claimedAchievements = jsonArrayToStrings(obj.optJSONArray("claimedAchievements")),
                claimedMissions = jsonArrayToStrings(obj.optJSONArray("claimedMissions")),
                missionResetDay = obj.optString("missionResetDay", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())),
                missionResetWeek = obj.optString("missionResetWeek", currentWeekKey()),
                loginStreak = obj.optLong("loginStreak", 1L).coerceAtLeast(1L),
                lastDailyClaimDay = obj.optString("lastDailyClaimDay", ""),
                selectedPetId = obj.optString("selectedPetId", defaults.selectedPetId),
                ownedPets = jsonArrayToStrings(obj.optJSONArray("ownedPets")).ifEmpty { defaults.ownedPets },
                selectedTitleId = obj.optString("selectedTitleId", defaults.selectedTitleId),
                unlockedTitles = jsonArrayToStrings(obj.optJSONArray("unlockedTitles")).ifEmpty { defaults.unlockedTitles },
                selectedFrameId = obj.optString("selectedFrameId", defaults.selectedFrameId),
                unlockedFrames = jsonArrayToStrings(obj.optJSONArray("unlockedFrames")).ifEmpty { defaults.unlockedFrames },
                showcaseSkins = jsonArrayToStrings(obj.optJSONArray("showcaseSkins"))
                    .filter { it in GameCatalog.VALID_SKIN_IDS }.take(3),
                tournamentsWon = obj.optLong("tournamentsWon", 0L).coerceAtLeast(0L),
                weaponKillsMap = jsonObjectToLongMap(obj.optJSONObject("weaponKillsMap")),
                characterWinsMap = jsonObjectToLongMap(obj.optJSONObject("characterWinsMap")),
                mapsPlayed = jsonArrayToStrings(obj.optJSONArray("mapsPlayed")),
                royaleWonIds = jsonArrayToStrings(obj.optJSONArray("royaleWonIds")).distinct().takeLast(100),
                royaleExcludedByBanner = jsonObjectToStringListMap(obj.optJSONObject("royaleExcludedByBanner"))
            )
        }.getOrNull()

        fun encodeGuestHistory(history: List<MatchHistoryRecord>): String = JSONArray().apply {
            history.take(20).forEach { record ->
                put(JSONObject().apply {
                    put("id", record.id)
                    put("mode", record.mode)
                    put("mapId", record.mapId)
                    put("victory", record.victory)
                    put("kills", record.kills.coerceAtLeast(0L))
                    put("deaths", record.deaths.coerceAtLeast(0L))
                    put("damage", record.damage.coerceAtLeast(0L))
                    put("accuracyPct", record.accuracyPct.coerceIn(0L, 100L))
                    put("roundsWon", record.roundsWon.coerceAtLeast(0L))
                    put("roundsLost", record.roundsLost.coerceAtLeast(0L))
                    put("durationSec", record.durationSec.coerceAtLeast(0L))
                    put("placement", record.placement.coerceAtLeast(1L))
                    put("rpDelta", record.rpDelta)
                    put("createdAtSeconds", record.createdAt?.seconds ?: 0L)
                    put("createdAtNanos", record.createdAt?.nanoseconds ?: 0)
                })
            }
        }.toString()

        fun decodeGuestHistory(raw: String): List<MatchHistoryRecord> = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val secs = obj.optLong("createdAtSeconds", 0L)
                    val nanos = obj.optInt("createdAtNanos", 0)
                    add(
                        MatchHistoryRecord(
                            id = obj.optString("id"),
                            mode = obj.optString("mode"),
                            mapId = obj.optString("mapId"),
                            victory = obj.optBoolean("victory", false),
                            kills = obj.optLong("kills", 0L).coerceAtLeast(0L),
                            deaths = obj.optLong("deaths", 0L).coerceAtLeast(0L),
                            damage = obj.optLong("damage", 0L).coerceAtLeast(0L),
                            accuracyPct = obj.optLong("accuracyPct", 0L).coerceIn(0L, 100L),
                            roundsWon = obj.optLong("roundsWon", 0L).coerceAtLeast(0L),
                            roundsLost = obj.optLong("roundsLost", 0L).coerceAtLeast(0L),
                            durationSec = obj.optLong("durationSec", 0L).coerceAtLeast(0L),
                            placement = obj.optLong("placement", 1L).coerceAtLeast(1L),
                            rpDelta = obj.optLong("rpDelta", 0L),
                            createdAt = if (secs > 0L) Timestamp(secs, nanos) else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())

        private fun jsonArrayToStrings(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }

        private fun jsonArrayToLongs(arr: JSONArray?): List<Long> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    add(arr.optLong(i, 0L))
                }
            }
        }

        private fun jsonObjectToLongMap(obj: JSONObject?): Map<String, Long> {
            if (obj == null) return emptyMap()
            val out = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.optLong(k, 0L).coerceAtLeast(0L)
            }
            return out
        }

        private fun jsonObjectToStringListMap(obj: JSONObject?): Map<String, List<String>> {
            if (obj == null) return emptyMap()
            val out = mutableMapOf<String, List<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = jsonArrayToStrings(obj.optJSONArray(k)).distinct().take(2)
            }
            return out
        }
        private fun currentWeekKey(): String {
            val cal = java.util.Calendar.getInstance(Locale.US)
            return "${cal.get(java.util.Calendar.YEAR)}-W${cal.get(java.util.Calendar.WEEK_OF_YEAR)}"
        }
    }
}
