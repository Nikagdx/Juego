package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CyberAudioEngine
import com.example.data.firebase.CyberclubRepository
import com.example.data.firebase.CyberclubV3Repository
import com.example.data.local.PreferencesRepository
import com.example.data.model.AchievementDef
import com.example.data.model.AdminAuditLog
import com.example.data.model.AppServerConfig
import com.example.data.model.BadgeType
import com.example.data.model.BattlePassTier
import com.example.data.model.BotDifficulty
import com.example.data.model.BrTeamSize
import com.example.data.model.CharacterId
import com.example.data.model.ChatMessage
import com.example.data.model.ClanInfo
import com.example.data.model.ControlConfig
import com.example.data.model.CurrencyTransaction
import com.example.data.model.CustomRoomConfig
import com.example.data.model.EvolutionCatalog
import com.example.data.model.FriendEntry
import com.example.data.model.GameCatalog
import com.example.data.model.GameEvent
import com.example.data.model.GameMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.HeroBalanceOverride
import com.example.data.model.MailMessage
import com.example.data.model.MapId
import com.example.data.model.MatchHistoryRecord
import com.example.data.model.MatchInvite
import com.example.data.model.MatchReplayRecord
import com.example.data.model.MatchResult
import com.example.data.model.PlayerDirectoryEntry
import com.example.data.model.PlayerRole
import com.example.data.model.RewardCode
import com.example.data.model.SeasonMission
import com.example.data.model.ShopItem
import com.example.data.model.TournamentRoundDef
import com.example.data.model.UserProfile
import com.example.game.CombatEngine
import com.example.game.HudSnapshot
import com.example.game.PlayerInputState
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppScreen {
    LOBBY,
    CHARACTERS,
    ARMORY,
    INVENTORY,
    SHOP,
    MAIL,
    PROFILE,
    EVENTS,
    FRIENDS,
    BATTLE_PASS,
    RANKING,
    SOCIAL_CLANS,
    PRIVATE_ROOM,
    TOURNAMENT,
    SETTINGS,
    ADMIN_PANEL,
    COMBAT,
    RESULTS
}

data class AdminUiState(
    val directory: List<PlayerDirectoryEntry> = emptyList(),
    val selectedProfile: UserProfile? = null,
    val rewardCodes: List<RewardCode> = emptyList(),
    val allEvents: List<GameEvent> = emptyList(),
    val statusMessage: String? = null,
    val isBusy: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class CyberclubViewModel(
    private val uid: String,
    firebaseUser: FirebaseUser?,
    val isGuest: Boolean = false,
    private val repository: CyberclubRepository,
    private val v3Repository: CyberclubV3Repository,
    private val prefsRepository: PreferencesRepository,
    context: Context
) : ViewModel() {

    val audioEngine = CyberAudioEngine()
    val authEmail: String? = firebaseUser?.email
    val authEmailVerified: Boolean = firebaseUser?.isEmailVerified == true

    private val _screen = MutableStateFlow(AppScreen.LOBBY)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.BATTLE_ROYALE)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedMap = MutableStateFlow(MapId.NEON_CITY)
    val selectedMap: StateFlow<MapId> = _selectedMap.asStateFlow()

    private val _localCharacter = MutableStateFlow(CharacterId.KAIRO)
    val localCharacter: StateFlow<CharacterId> = _localCharacter.asStateFlow()

    private val _localWeaponId = MutableStateFlow("cyber_ar")
    val localWeaponId: StateFlow<String> = _localWeaponId.asStateFlow()

    private val _localSkinId = MutableStateFlow(GameCatalog.DEFAULT_SKIN_ID)
    val localSkinId: StateFlow<String> = _localSkinId.asStateFlow()

    private val _localEmoteId = MutableStateFlow("wave_neon")
    val localEmoteId: StateFlow<String> = _localEmoteId.asStateFlow()

    private val _localGliderId = MutableStateFlow("glider_cyber")
    val localGliderId: StateFlow<String> = _localGliderId.asStateFlow()

    private val _localBackpackId = MutableStateFlow("pack_basic")
    val localBackpackId: StateFlow<String> = _localBackpackId.asStateFlow()

    private val _localAttachments = MutableStateFlow<List<String>>(emptyList())
    val localAttachments: StateFlow<List<String>> = _localAttachments.asStateFlow()

    private val _localPetId = MutableStateFlow("pet_kitsune")
    val localPetId: StateFlow<String> = _localPetId.asStateFlow()

    private val _localTitleId = MutableStateFlow("title_rookie")
    val localTitleId: StateFlow<String> = _localTitleId.asStateFlow()

    private val _localFrameId = MutableStateFlow("frame_neon_cyan")
    val localFrameId: StateFlow<String> = _localFrameId.asStateFlow()

    private val _localShowcaseSkins = MutableStateFlow<List<String>>(emptyList())
    val localShowcaseSkins: StateFlow<List<String>> = _localShowcaseSkins.asStateFlow()

    private val _customRoomConfig = MutableStateFlow(CustomRoomConfig())
    val customRoomConfig: StateFlow<CustomRoomConfig> = _customRoomConfig.asStateFlow()

    private val _tournamentRoundIndex = MutableStateFlow(0)
    val tournamentRoundIndex: StateFlow<Int> = _tournamentRoundIndex.asStateFlow()

    private val _tournamentChampion = MutableStateFlow(false)
    val tournamentChampion: StateFlow<Boolean> = _tournamentChampion.asStateFlow()

    private var activeTournamentRound: TournamentRoundDef? = null
    private var lastLaunchedConfig: CustomRoomConfig? = null

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _fps = MutableStateFlow(60)
    val fps: StateFlow<Int> = _fps.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PlayerDirectoryEntry>>(emptyList())
    val searchResults: StateFlow<List<PlayerDirectoryEntry>> = _searchResults.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<PlayerDirectoryEntry>>(emptyList())
    val leaderboard: StateFlow<List<PlayerDirectoryEntry>> = _leaderboard.asStateFlow()

    private val _missions = MutableStateFlow<List<SeasonMission>>(GameCatalog.defaultMissions)
    val missions: StateFlow<List<SeasonMission>> = _missions.asStateFlow()

    private val _chatChannel = MutableStateFlow("global")
    val chatChannel: StateFlow<String> = _chatChannel.asStateFlow()

    private val _guestProfile = MutableStateFlow(
        UserProfile(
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
            unlockedFrames = listOf("frame_neon_cyan")
        )
    )
    private val _guestHistory = MutableStateFlow<List<MatchHistoryRecord>>(emptyList())

    private fun handleStreamError(error: Throwable): Boolean {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fsError == null && error is CancellationException
    }

    val profile: StateFlow<UserProfile?> = if (isGuest) {
        _guestProfile.asStateFlow()
    } else {
        repository.observeMyProfile(uid)
            .catch { error ->
                if (handleStreamError(error)) throw error
                _statusBanner.value = "Error al cargar perfil: ${error.message}"
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    val matchHistory: StateFlow<List<MatchHistoryRecord>> = if (isGuest) {
        _guestHistory.asStateFlow()
    } else {
        repository.observeMyMatches(uid)
            .catch { error ->
                if (handleStreamError(error)) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val activeEvents: StateFlow<List<GameEvent>> = if (isGuest) {
        MutableStateFlow<List<GameEvent>>(emptyList()).asStateFlow()
    } else {
        repository.observeActiveEvents()
            .catch { error ->
                if (handleStreamError(error)) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val shopItems: StateFlow<List<ShopItem>> = if (isGuest) {
        MutableStateFlow(GameCatalog.defaultShopItems).asStateFlow()
    } else {
        v3Repository.observeShopItems()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameCatalog.defaultShopItems)
    }

    val mails: StateFlow<List<MailMessage>> = if (isGuest) {
        MutableStateFlow<List<MailMessage>>(emptyList()).asStateFlow()
    } else {
        v3Repository.observeMails(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val transactions: StateFlow<List<CurrencyTransaction>> = if (isGuest) {
        MutableStateFlow<List<CurrencyTransaction>>(emptyList()).asStateFlow()
    } else {
        v3Repository.observeTransactions(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val friends: StateFlow<List<FriendEntry>> = if (isGuest) {
        MutableStateFlow<List<FriendEntry>>(emptyList()).asStateFlow()
    } else {
        v3Repository.observeFriends(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val clans: StateFlow<List<ClanInfo>> = if (isGuest) {
        MutableStateFlow<List<ClanInfo>>(emptyList()).asStateFlow()
    } else {
        v3Repository.observeClans()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val invites: StateFlow<List<MatchInvite>> = if (isGuest) {
        MutableStateFlow<List<MatchInvite>>(emptyList()).asStateFlow()
    } else {
        v3Repository.observeInvites(uid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val chatMessages: StateFlow<List<ChatMessage>> = if (isGuest) {
        MutableStateFlow<List<ChatMessage>>(emptyList()).asStateFlow()
    } else {
        _chatChannel
            .flatMapLatest { ch -> v3Repository.observeChat(ch) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val heroBalances: StateFlow<Map<String, HeroBalanceOverride>> = if (isGuest) {
        MutableStateFlow<Map<String, HeroBalanceOverride>>(emptyMap()).asStateFlow()
    } else {
        v3Repository.observeHeroBalances()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())
    }

    val appConfig: StateFlow<AppServerConfig> = if (isGuest) {
        MutableStateFlow(AppServerConfig()).asStateFlow()
    } else {
        v3Repository.observeAppConfig()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppServerConfig())
    }

    val graphicsQuality: StateFlow<GraphicsQuality> = prefsRepository.graphicsQualityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GraphicsQuality.LOW)

    val controlConfig: StateFlow<ControlConfig> = prefsRepository.controlConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ControlConfig())

    val localReplays: StateFlow<List<MatchReplayRecord>> = prefsRepository.localReplaysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _combatEngine = MutableStateFlow<CombatEngine?>(null)
    val combatEngine: StateFlow<CombatEngine?> = _combatEngine.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _lastResult = MutableStateFlow<MatchResult?>(null)
    val lastResult: StateFlow<MatchResult?> = _lastResult.asStateFlow()

    @Volatile var currentInput: PlayerInputState = PlayerInputState()

    private val _adminState = MutableStateFlow(AdminUiState())
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AdminAuditLog>>(emptyList())
    val auditLogs: StateFlow<List<AdminAuditLog>> = _auditLogs.asStateFlow()

    /** Real permanent OWNER access — NEVER affected by displayRole visual switches. */
    fun hasOwnerPanelAccess(p: UserProfile? = profile.value): Boolean =
        !isGuest && (
            p?.hasOwnerPanelAccess(authEmail, authEmailVerified)
                ?: (authEmailVerified && authEmail.equals(com.example.data.model.OwnerSecurity.PERMANENT_OWNER_EMAIL, ignoreCase = true))
            )

    /** Real staff panel access (OWNER or ADMIN). */
    fun hasAdminPanelAccess(p: UserProfile? = profile.value): Boolean =
        !isGuest && (hasOwnerPanelAccess(p) || p?.hasAdminPanelAccess(authEmail, authEmailVerified) == true)

    init {
        if (!isGuest && firebaseUser != null) {
            viewModelScope.launch { repository.ensureUserProfile(firebaseUser) }
        }
        viewModelScope.launch {
            controlConfig.collect { cfg ->
                audioEngine.applyConfig(
                    enabled = cfg.soundEnabled,
                    master = cfg.masterVolume,
                    music = cfg.musicVolume,
                    sfx = cfg.sfxVolume,
                    track = cfg.lobbyMusicTrack
                )
            }
        }
        var migratedSkinOnce = false
        viewModelScope.launch {
            profile.collect { p ->
                if (p != null) {
                    _localCharacter.value = p.characterEnum
                    _localWeaponId.value = p.selectedWeaponId
                    val normalizedSkin = GameCatalog.normalizeSkinId(p.selectedSkinId)
                    _localSkinId.value = normalizedSkin
                    if (!isGuest && !migratedSkinOnce && p.selectedSkinId != normalizedSkin) {
                        migratedSkinOnce = true
                        viewModelScope.launch {
                            v3Repository.updateCosmeticSelection(normalizedSkin, p.selectedEmoteId.ifBlank { "wave_neon" })
                        }
                    }
                    _localEmoteId.value = p.selectedEmoteId.ifBlank { "wave_neon" }
                    _localGliderId.value = p.selectedGliderId.ifBlank { "glider_cyber" }
                    _localBackpackId.value = p.selectedBackpackId.ifBlank { "pack_basic" }
                    _localAttachments.value = p.equippedAttachments
                    _localPetId.value = p.selectedPetId.ifBlank { "pet_kitsune" }
                    _localTitleId.value = p.selectedTitleId.ifBlank { "title_rookie" }
                    _localFrameId.value = p.selectedFrameId.ifBlank { "frame_neon_cyan" }
                    _localShowcaseSkins.value = p.showcaseSkins.filter { it in GameCatalog.VALID_SKIN_IDS }
                    updateMissionProgress(p)
                }
            }
        }
    }

    private fun updateMissionProgress(p: UserProfile) {
        _missions.value = GameCatalog.defaultMissions.map { m ->
            when (m.id) {
                "m_d1" -> m.copy(progress = p.matchesPlayed.toInt().coerceAtMost(m.goal))
                "m_d2" -> m.copy(progress = p.kills.toInt().coerceAtMost(m.goal))
                "m_w1" -> m.copy(progress = (p.matchesPlayed.toInt() * 2).coerceAtMost(m.goal))
                "m_w2" -> m.copy(progress = p.matchesPlayed.toInt().coerceAtMost(m.goal))
                "m_p1" -> m.copy(progress = p.wins.toInt().coerceAtMost(m.goal))
                else -> m
            }
        }
    }

    fun navigateTo(target: AppScreen) {
        audioEngine.playUiClick()
        _statusBanner.value = null
        if (target == AppScreen.ADMIN_PANEL) {
            if (!hasAdminPanelAccess()) {
                _statusBanner.value = "Acceso denegado: solo OWNER/ADMIN."
                return
            }
            refreshAdminPanel()
        }
        if (isGuest && target in setOf(AppScreen.FRIENDS, AppScreen.RANKING, AppScreen.SOCIAL_CLANS, AppScreen.MAIL)) {
            _statusBanner.value = "Modo Invitado local: inicia sesión con Google para funciones online y guardado en la nube."
        }
        if (!isGuest && target == AppScreen.FRIENDS) searchPlayers("")
        if (!isGuest && target == AppScreen.RANKING) loadLeaderboard()
        _screen.value = target
    }

    fun backToLobby() {
        audioEngine.playUiClick()
        _combatEngine.value = null
        activeTournamentRound = null
        lastLaunchedConfig = null
        currentInput = PlayerInputState()
        _screen.value = AppScreen.LOBBY
    }

    fun selectMode(mode: GameMode) {
        audioEngine.playUiClick()
        _selectedMode.value = mode
    }

    fun selectMap(mapId: MapId) {
        audioEngine.playUiClick()
        _selectedMap.value = mapId
    }

    fun selectBrTeamSize(size: BrTeamSize) {
        audioEngine.playUiClick()
        updateControlConfig(controlConfig.value.copy(brTeamSize = size))
    }

    fun selectBotDifficulty(difficulty: BotDifficulty) {
        audioEngine.playUiClick()
        updateControlConfig(controlConfig.value.copy(botDifficulty = difficulty))
    }

    fun equipCharacter(characterId: CharacterId) {
        audioEngine.playUiClick()
        _localCharacter.value = characterId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedCharacterId = characterId.id) }
        } else {
            viewModelScope.launch { repository.updateLoadoutSelection(characterId.id, _localWeaponId.value) }
        }
    }

    fun equipWeapon(weaponId: String) {
        audioEngine.playUiClick()
        _localWeaponId.value = weaponId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedWeaponId = weaponId) }
        } else {
            viewModelScope.launch { repository.updateLoadoutSelection(_localCharacter.value.id, weaponId) }
        }
    }

    fun equipSkin(skinId: String) {
        audioEngine.playUiClick()
        val safeSkin = GameCatalog.normalizeSkinId(skinId)
        _localSkinId.value = safeSkin
        if (isGuest) {
            _guestProfile.update { it.copy(selectedSkinId = safeSkin) }
        } else {
            viewModelScope.launch { v3Repository.updateCosmeticSelection(safeSkin, _localEmoteId.value) }
        }
    }

    fun equipEmote(emoteId: String) {
        audioEngine.playUiClick()
        _localEmoteId.value = emoteId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedEmoteId = emoteId) }
        } else {
            viewModelScope.launch { v3Repository.updateCosmeticSelection(_localSkinId.value, emoteId) }
        }
    }

    fun equipGlider(gliderId: String) {
        audioEngine.playUiClick()
        _localGliderId.value = gliderId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedGliderId = gliderId) }
        } else {
            viewModelScope.launch { v3Repository.updateBrLoadout(gliderId, _localBackpackId.value, _localAttachments.value) }
        }
    }

    fun equipBackpack(backpackId: String) {
        audioEngine.playUiClick()
        _localBackpackId.value = backpackId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedBackpackId = backpackId) }
        } else {
            viewModelScope.launch { v3Repository.updateBrLoadout(_localGliderId.value, backpackId, _localAttachments.value) }
        }
    }

    fun toggleAttachment(attachmentId: String) {
        audioEngine.playUiClick()
        val att = GameCatalog.attachment(attachmentId) ?: return
        val next = _localAttachments.value.toMutableList()
        if (attachmentId in next) {
            next.remove(attachmentId)
        } else {
            next.removeAll { GameCatalog.attachment(it)?.slot == att.slot }
            next.add(attachmentId)
        }
        _localAttachments.value = next
        if (isGuest) {
            _guestProfile.update { it.copy(equippedAttachments = next) }
        } else {
            viewModelScope.launch { v3Repository.updateBrLoadout(_localGliderId.value, _localBackpackId.value, next) }
        }
    }

    fun equipPet(petId: String) {
        audioEngine.playUiClick()
        _localPetId.value = petId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedPetId = petId) }
        } else {
            viewModelScope.launch {
                v3Repository.updateEvolutionProfile(petId, _localTitleId.value, _localFrameId.value, _localShowcaseSkins.value)
            }
        }
    }

    fun equipTitle(titleId: String) {
        audioEngine.playUiClick()
        _localTitleId.value = titleId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedTitleId = titleId) }
        } else {
            viewModelScope.launch {
                v3Repository.updateEvolutionProfile(_localPetId.value, titleId, _localFrameId.value, _localShowcaseSkins.value)
            }
        }
    }

    fun equipFrame(frameId: String) {
        audioEngine.playUiClick()
        _localFrameId.value = frameId
        if (isGuest) {
            _guestProfile.update { it.copy(selectedFrameId = frameId) }
        } else {
            viewModelScope.launch {
                v3Repository.updateEvolutionProfile(_localPetId.value, _localTitleId.value, frameId, _localShowcaseSkins.value)
            }
        }
    }

    fun toggleShowcaseSkin(skinId: String) {
        if (skinId !in GameCatalog.VALID_SKIN_IDS) return
        audioEngine.playUiClick()
        val next = _localShowcaseSkins.value.filter { it in GameCatalog.VALID_SKIN_IDS }.toMutableList()
        if (skinId in next) {
            next.remove(skinId)
        } else {
            if (next.size >= 3) next.removeAt(0)
            next.add(skinId)
        }
        _localShowcaseSkins.value = next
        if (isGuest) {
            _guestProfile.update { it.copy(showcaseSkins = next) }
        } else {
            viewModelScope.launch {
                v3Repository.updateEvolutionProfile(_localPetId.value, _localTitleId.value, _localFrameId.value, next)
            }
        }
    }

    fun updateCustomRoomConfig(cfg: CustomRoomConfig) {
        _customRoomConfig.value = cfg
    }

    fun resetTournament() {
        audioEngine.playUiClick()
        _tournamentRoundIndex.value = 0
        _tournamentChampion.value = false
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        audioEngine.playUiClick()
        viewModelScope.launch { prefsRepository.setGraphicsQuality(quality) }
    }

    fun updateControlConfig(config: ControlConfig) {
        audioEngine.applyConfig(
            enabled = config.soundEnabled,
            master = config.masterVolume,
            music = config.musicVolume,
            sfx = config.sfxVolume,
            track = config.lobbyMusicTrack
        )
        _combatEngine.value?.let { eng ->
            eng.aimAssistEnabled = config.aimAssistEnabled
            eng.aimAssistLevel = config.aimAssistLevel
            eng.baseCameraDistance = config.cameraDistance
            eng.brAutoLoot = config.brAutoLoot
        }
        viewModelScope.launch { prefsRepository.updateControlConfig(config) }
    }

    fun updateFps(value: Int) { _fps.value = value }

    fun startMatch() {
        activeTournamentRound = null
        launchMatchInternal(
            mode = _selectedMode.value,
            mapId = _selectedMap.value,
            teamSize = controlConfig.value.brTeamSize,
            botDifficulty = controlConfig.value.botDifficulty,
            customConfig = null
        )
    }

    fun startPrivateMatch(config: CustomRoomConfig) {
        _customRoomConfig.value = config
        activeTournamentRound = null
        _selectedMode.value = config.mode
        _selectedMap.value = config.mapId
        launchMatchInternal(
            mode = config.mode,
            mapId = config.mapId,
            teamSize = config.teamSize,
            botDifficulty = config.botDifficulty,
            customConfig = config
        )
    }

    fun startTournamentMatch(roundIdx: Int) {
        val round = EvolutionCatalog.tournamentRounds.getOrNull(roundIdx.coerceIn(0, 2)) ?: return
        activeTournamentRound = round
        val room = CustomRoomConfig(
            roomName = round.title,
            mapId = round.mapId,
            mode = GameMode.CLASSIC,
            teamSize = BrTeamSize.SOLO,
            botCount = round.botCount,
            botDifficulty = round.botDifficulty
        )
        _selectedMode.value = GameMode.CLASSIC
        _selectedMap.value = round.mapId
        launchMatchInternal(
            mode = GameMode.CLASSIC,
            mapId = round.mapId,
            teamSize = BrTeamSize.SOLO,
            botDifficulty = round.botDifficulty,
            customConfig = room
        )
    }

    fun replayLastMatch() {
        val tourRound = activeTournamentRound
        val custom = lastLaunchedConfig
        when {
            tourRound != null -> startTournamentMatch(_tournamentRoundIndex.value)
            custom != null -> startPrivateMatch(custom)
            else -> startMatch()
        }
    }

    private fun launchMatchInternal(
        mode: GameMode,
        mapId: MapId,
        teamSize: BrTeamSize,
        botDifficulty: BotDifficulty,
        customConfig: CustomRoomConfig?
    ) {
        val prof = profile.value
        if (prof?.suspended == true) {
            _statusBanner.value = "Cuenta suspendida por administración."
            return
        }
        val srvCfg = appConfig.value
        if (srvCfg.maintenanceMode && !hasAdminPanelAccess(prof)) {
            _statusBanner.value = "Servidor en mantenimiento temporal."
            return
        }
        lastLaunchedConfig = customConfig
        audioEngine.stopLobbyMusic()
        audioEngine.playUiClick()
        val cfg = controlConfig.value
        val engine = CombatEngine(
            mode = mode,
            mapId = mapId,
            playerCharacterId = _localCharacter.value,
            primaryWeaponId = _localWeaponId.value,
            botDifficulty = botDifficulty,
            aimAssistLevel = cfg.aimAssistLevel,
            baseCameraDistance = cfg.cameraDistance,
            heroBalanceOverrides = heroBalances.value,
            botAccuracyScale = srvCfg.botAccuracyScale.toFloat(),
            botReactionScale = srvCfg.botReactionScale.toFloat(),
            brTeamSize = teamSize,
            selectedGliderId = _localGliderId.value,
            equippedAttachments = _localAttachments.value,
            aimAssistEnabled = cfg.aimAssistEnabled,
            brAutoLoot = cfg.brAutoLoot,
            customConfig = customConfig,
            lowQualityMatch = graphicsQuality.value == GraphicsQuality.LOW || graphicsQuality.value == GraphicsQuality.MEDIUM
        ).apply {
            onShotEvent = { audioEngine.playShot(it.category) }
            onHitEvent = { audioEngine.playHit() }
            onCritHitEvent = { audioEngine.playHeadshotCrit() }
            onGlooEvent = { audioEngine.playGlooDeploy() }
            onAbilitySlotEvent = { slot, kind -> audioEngine.playAbility(slot, kind) }
            onReloadEvent = { audioEngine.playReload() }
            onFootstepEvent = { audioEngine.playFootstep() }
            onExplosionEvent = { audioEngine.playExplosion() }
            onMatchEndEvent = { result ->
                if (result.victory) audioEngine.playVictory() else audioEngine.playDefeat()
                _lastResult.value = result
                val completedRound = activeTournamentRound
                viewModelScope.launch {
                    recordMatchOutcomeLocallyOrCloud(result, completedRound)
                    _screen.value = AppScreen.RESULTS
                }
            }
        }
        currentInput = PlayerInputState()
        _hudSnapshot.value = engine.snapshot()
        _combatEngine.value = engine
        _screen.value = AppScreen.COMBAT
    }

    private suspend fun recordMatchOutcomeLocallyOrCloud(result: MatchResult, completedRound: TournamentRoundDef?) {
        if (isGuest) {
            _guestProfile.update { cur ->
                val isDuel = result.mode == GameMode.DUEL_1V1 || result.mode == GameMode.DUEL_2V2
                val nextWeapons = cur.weaponKillsMap.toMutableMap()
                result.weaponKills.forEach { (wId, cnt) ->
                    nextWeapons[wId] = (nextWeapons[wId] ?: 0L) + cnt.toLong()
                }
                val nextChars = cur.characterWinsMap.toMutableMap()
                if (result.victory) {
                    nextChars[result.characterIdUsed.id] = (nextChars[result.characterIdUsed.id] ?: 0L) + 1L
                }
                val nextMaps = (cur.mapsPlayed + result.mapId.name).distinct()
                val tourWinInc = if (completedRound != null && result.victory && completedRound.roundIndex == 2) 1L else 0L
                val extraCoins = if (completedRound != null && result.victory) completedRound.rewardCoins else 0L
                val extraDia = if (completedRound != null && result.victory) completedRound.rewardDiamonds else 0L
                val extraXp = if (completedRound != null && result.victory) completedRound.rewardXp else 0L
                cur.copy(
                    kills = cur.kills + result.kills.toLong(),
                    wins = cur.wins + if (result.victory) 1L else 0L,
                    matchesPlayed = cur.matchesPlayed + 1L,
                    xp = cur.xp + result.xpEarned.coerceAtLeast(0L) + extraXp,
                    battlePassXp = cur.battlePassXp + (result.xpEarned * 0.85).toLong().coerceAtLeast(0L),
                    rankPoints = (cur.rankPoints + result.rpDelta).coerceAtLeast(0L),
                    duelRankPoints = if (isDuel) (cur.duelRankPoints + result.rpDelta).coerceAtLeast(0L) else cur.duelRankPoints,
                    coins = cur.coins + result.coinsEarned.coerceAtLeast(0L) + extraCoins,
                    diamonds = cur.diamonds + extraDia,
                    tournamentsWon = cur.tournamentsWon + tourWinInc,
                    weaponKillsMap = nextWeapons,
                    characterWinsMap = nextChars,
                    mapsPlayed = nextMaps
                )
            }
            _guestHistory.update { list ->
                val record = MatchHistoryRecord(
                    id = "local_${System.currentTimeMillis()}",
                    mode = result.mode.name,
                    mapId = result.mapId.name,
                    victory = result.victory,
                    kills = result.kills.toLong(),
                    deaths = result.deaths.toLong(),
                    damage = result.damage.toLong(),
                    accuracyPct = result.accuracyPct.toLong(),
                    roundsWon = result.roundsWon.toLong(),
                    roundsLost = result.roundsLost.toLong(),
                    durationSec = result.durationSec.toLong(),
                    placement = result.placement.toLong(),
                    rpDelta = result.rpDelta,
                    createdAt = Timestamp.now()
                )
                (listOf(record) + list).take(20)
            }
        } else {
            repository.recordMatchResult(result)
            if (completedRound != null && result.victory) {
                v3Repository.recordTournamentRoundWin(
                    coins = completedRound.rewardCoins,
                    diamonds = completedRound.rewardDiamonds,
                    xp = completedRound.rewardXp,
                    isFinalChampion = completedRound.roundIndex == 2
                )
            }
        }
        if (completedRound != null) {
            if (result.victory) {
                if (completedRound.roundIndex < 2) {
                    _tournamentRoundIndex.value = completedRound.roundIndex + 1
                } else {
                    _tournamentChampion.value = true
                }
            }
            activeTournamentRound = null
        }
        val chDef = GameCatalog.character(result.characterIdUsed)
        val replay = MatchReplayRecord(
            id = "rep_${System.currentTimeMillis()}",
            modeLabel = result.mode.shortLabel,
            mapLabel = result.mapId.label,
            characterName = chDef.name,
            victory = result.victory,
            kills = result.kills,
            damage = result.damage,
            durationSec = result.durationSec,
            events = result.replayEvents
        )
        runCatching { prefsRepository.saveMatchReplay(replay) }
    }

    fun finishTrainingOrExitMatch(toResults: Boolean) {
        val eng = _combatEngine.value
        if (toResults && eng != null) {
            val res = eng.exitTrainingToResults()
            _lastResult.value = res
            viewModelScope.launch { recordMatchOutcomeLocallyOrCloud(res, null) }
            _combatEngine.value = null
            _screen.value = AppScreen.RESULTS
        } else {
            backToLobby()
        }
    }

    fun updateHudSnapshot(snap: HudSnapshot) { _hudSnapshot.value = snap }
    fun clearStatusBanner() { _statusBanner.value = null }

    // --- V4.0 DAILY REWARDS, BATTLE PASS, ACHIEVEMENTS, RANKING ---

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun claimDailyReward(onDone: (String) -> Unit) {
        val p = profile.value ?: return
        if (isGuest) {
            val today = todayKey()
            if (p.lastDailyClaimDay == today) {
                onDone("Ya reclamaste la recompensa diaria hoy.")
                return
            }
            val nextStreak = if (p.lastDailyClaimDay.isBlank()) 1L else p.loginStreak + 1L
            val coins = 120L + (nextStreak.coerceIn(1, 7) * 35L)
            val diamonds = if (nextStreak % 7L == 0L) 30L else 5L
            _guestProfile.update {
                it.copy(coins = it.coins + coins, diamonds = it.diamonds + diamonds, loginStreak = nextStreak, lastDailyClaimDay = today)
            }
            audioEngine.playRewardClaim()
            onDone("¡Recompensa diaria (Invitado): +$coins monedas · +$diamonds diamantes!")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.claimDailyReward(todayKey(), p.loginStreak + 1L)
            if (res.isSuccess) {
                audioEngine.playRewardClaim()
                onDone("¡Recompensa diaria reclamada! ${res.getOrNull()}")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "Ya reclamada hoy.")
            }
        }
    }

    fun unlockBattlePassPremium(onDone: (String) -> Unit) {
        val cost = 499L
        if (isGuest) {
            val cur = _guestProfile.value
            if (cur.battlePassPremium) { onDone("Ya tienes el Pase Premium."); return }
            if (cur.diamonds < cost) { onDone("Necesitas $cost diamantes."); return }
            _guestProfile.update { it.copy(diamonds = it.diamonds - cost, battlePassPremium = true) }
            audioEngine.playShopBuy()
            onDone("¡Pase Premium desbloqueado (-$cost ◆, modo local)!")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.unlockBattlePassPremium(cost)
            if (res.isSuccess) {
                audioEngine.playShopBuy()
                onDone("¡Pase de Batalla Premium desbloqueado (-$cost ◆)!")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No se pudo desbloquear.")
            }
        }
    }

    fun claimBattlePassTier(tier: BattlePassTier, isPremium: Boolean, onDone: (String) -> Unit) {
        if (isGuest) {
            val p = _guestProfile.value
            val effectivePassLevel = (1L + (p.battlePassXp / 1500L)).toInt().coerceIn(1, 50)
            if (effectivePassLevel < tier.level) { onDone("Alcanza nivel ${tier.level} del Pase."); return }
            if (isPremium && !p.battlePassPremium) { onDone("Desbloquea el Pase Premium primero."); return }
            val claimed = if (isPremium) p.claimedPremiumTiers else p.claimedFreeTiers
            if (tier.level.toLong() in claimed) { onDone("Nivel ya reclamado."); return }
            val addCoins = if (isPremium) tier.premiumCoins else tier.freeCoins
            val addDia = if (isPremium) tier.premiumDiamonds else tier.freeDiamonds
            _guestProfile.update { cur ->
                cur.copy(
                    coins = cur.coins + addCoins,
                    diamonds = cur.diamonds + addDia,
                    claimedPremiumTiers = if (isPremium) cur.claimedPremiumTiers + tier.level.toLong() else cur.claimedPremiumTiers,
                    claimedFreeTiers = if (!isPremium) cur.claimedFreeTiers + tier.level.toLong() else cur.claimedFreeTiers,
                    ownedSkins = GameCatalog.normalizeOwnedSkins(cur.ownedSkins + listOfNotNull(if (isPremium) tier.premiumSkinId else tier.freeSkinId)),
                    ownedGliders = (cur.ownedGliders + listOfNotNull(if (isPremium) tier.premiumGliderId else null)).distinct(),
                    ownedEmotes = (cur.ownedEmotes + listOfNotNull(if (isPremium) tier.premiumEmoteId else null)).distinct()
                )
            }
            audioEngine.playRewardClaim()
            onDone("Nivel ${tier.level} reclamado (local).")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.claimBattlePassTier(tier, isPremium)
            if (res.isSuccess) {
                audioEngine.playRewardClaim()
                onDone(res.getOrNull() ?: "Recompensa reclamada.")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No disponible.")
            }
        }
    }

    fun claimAchievement(ach: AchievementDef, onDone: (String) -> Unit) {
        if (isGuest) {
            val p = _guestProfile.value
            if (ach.id in p.claimedAchievements) { onDone("Logro ya reclamado."); return }
            _guestProfile.update { cur ->
                cur.copy(
                    claimedAchievements = cur.claimedAchievements + ach.id,
                    coins = cur.coins + ach.rewardCoins,
                    diamonds = cur.diamonds + ach.rewardDiamonds,
                    unlockedTitles = (cur.unlockedTitles + listOfNotNull(ach.rewardTitleId)).distinct(),
                    unlockedFrames = (cur.unlockedFrames + listOfNotNull(ach.rewardFrameId)).distinct()
                )
            }
            audioEngine.playRewardClaim()
            onDone("Logro reclamado: +${ach.rewardCoins}M / +${ach.rewardDiamonds}D")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.claimAchievement(
                achId = ach.id,
                coins = ach.rewardCoins,
                diamonds = ach.rewardDiamonds,
                rewardTitleId = ach.rewardTitleId,
                rewardFrameId = ach.rewardFrameId
            )
            if (res.isSuccess) {
                audioEngine.playRewardClaim()
                onDone("Logro reclamado: +${ach.rewardCoins}M / +${ach.rewardDiamonds}D")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "Ya reclamado.")
            }
        }
    }

    fun loadLeaderboard() {
        if (isGuest) return
        viewModelScope.launch {
            _leaderboard.value = v3Repository.loadLeaderboard().getOrDefault(emptyList())
        }
    }

    // --- V4.0 CLANS, CHAT & MATCH INVITES ---

    fun switchChatChannel(channel: String) {
        audioEngine.playUiClick()
        _chatChannel.value = channel
    }

    fun sendChat(text: String, onDone: (String?) -> Unit = {}) {
        if (isGuest) { onDone("Inicia sesión con Google para chatear online."); return }
        val me = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.sendChat(me, _chatChannel.value, text)
            onDone(if (res.isFailure) res.exceptionOrNull()?.message else null)
        }
    }

    fun createClan(name: String, tag: String, desc: String, onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para crear un clan."); return }
        val me = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.createClan(me, name, tag, desc)
            if (res.isSuccess) audioEngine.playRewardClaim()
            onDone(if (res.isSuccess) "Clan '$name' creado." else (res.exceptionOrNull()?.message ?: "Error al crear clan."))
        }
    }

    fun joinClan(clan: ClanInfo, onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para unirte a un clan."); return }
        viewModelScope.launch {
            val res = v3Repository.joinClan(clan)
            if (res.isSuccess) audioEngine.playUiClick()
            onDone(if (res.isSuccess) "Te uniste a ${clan.name}." else (res.exceptionOrNull()?.message ?: "Error."))
        }
    }

    fun leaveClan(onDone: (String) -> Unit) {
        if (isGuest) { onDone("Función online: inicia sesión con Google."); return }
        val cid = profile.value?.clanId ?: ""
        viewModelScope.launch {
            val res = v3Repository.leaveClan(cid)
            onDone(if (res.isSuccess) "Saliste del clan." else (res.exceptionOrNull()?.message ?: "Error."))
        }
    }

    fun sendMatchInvite(targetUid: String, onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para invitar amigos."); return }
        val me = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.sendMatchInvite(me, targetUid, _selectedMode.value.label, controlConfig.value.brTeamSize.label)
            onDone(if (res.isSuccess) "Invitación enviada." else (res.exceptionOrNull()?.message ?: "Error."))
        }
    }

    // --- V3.0 SHOP, MAIL, CODES, PROFILE, FRIENDS ---

    fun buyShopItem(item: ShopItem, payWithDiamonds: Boolean, onDone: (String) -> Unit) {
        if (isGuest) {
            val cur = _guestProfile.value
            val coinCost = if (payWithDiamonds) 0L else item.finalCoinPrice
            val diaCost = if (payWithDiamonds) item.finalDiamondPrice else 0L
            if (cur.coins < coinCost || cur.diamonds < diaCost) {
                onDone("No tienes suficientes ${if (payWithDiamonds) "diamantes" else "monedas"}.")
                return
            }
            val already = when (item.itemType) {
                "weapon" -> item.itemRefId in cur.ownedWeapons
                "emote" -> item.itemRefId in cur.ownedEmotes
                "accessory" -> item.itemRefId in cur.ownedAccessories
                "character" -> item.itemRefId in cur.unlockedCharacters
                "glider" -> item.itemRefId in cur.ownedGliders
                "backpack" -> item.itemRefId in cur.ownedBackpacks
                "pet" -> item.itemRefId in cur.ownedPets
                "title" -> item.itemRefId in cur.unlockedTitles
                "frame" -> item.itemRefId in cur.unlockedFrames
                else -> item.itemRefId == GameCatalog.DEFAULT_SKIN_ID || item.itemRefId in cur.ownedSkins
            }
            if (already) {
                onDone("Ya posees ${item.name} en tu inventario local.")
                return
            }
            _guestProfile.update {
                it.copy(
                    coins = it.coins - coinCost,
                    diamonds = it.diamonds - diaCost,
                    ownedWeapons = if (item.itemType == "weapon") it.ownedWeapons + item.itemRefId else it.ownedWeapons,
                    ownedEmotes = if (item.itemType == "emote") it.ownedEmotes + item.itemRefId else it.ownedEmotes,
                    ownedAccessories = if (item.itemType == "accessory") it.ownedAccessories + item.itemRefId else it.ownedAccessories,
                    unlockedCharacters = if (item.itemType == "character") it.unlockedCharacters + item.itemRefId else it.unlockedCharacters,
                    ownedGliders = if (item.itemType == "glider") it.ownedGliders + item.itemRefId else it.ownedGliders,
                    ownedBackpacks = if (item.itemType == "backpack") it.ownedBackpacks + item.itemRefId else it.ownedBackpacks,
                    ownedPets = if (item.itemType == "pet") it.ownedPets + item.itemRefId else it.ownedPets,
                    unlockedTitles = if (item.itemType == "title") it.unlockedTitles + item.itemRefId else it.unlockedTitles,
                    unlockedFrames = if (item.itemType == "frame") it.unlockedFrames + item.itemRefId else it.unlockedFrames,
                    ownedSkins = if (item.itemType !in setOf("weapon", "emote", "accessory", "character", "glider", "backpack", "pet", "title", "frame")) it.ownedSkins + item.itemRefId else it.ownedSkins
                )
            }
            audioEngine.playShopBuy()
            onDone("¡Comprado en modo local! ${item.name} (no sincronizado en la nube).")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.purchaseItem(item, payWithDiamonds)
            if (res.isSuccess) {
                audioEngine.playShopBuy()
                onDone("¡Comprado! ${item.name} ya está en tu inventario.")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No se pudo completar la compra.")
            }
        }
    }

    fun giftShopItem(req: com.example.ui.screens.GiftItemRequest, onDone: (String) -> Unit) {
        val payWithDiamonds = req.currency.equals("DIAMONDS", ignoreCase = true)
        val cleanRecipient = req.recipientUid.trim()
        if (cleanRecipient.isEmpty()) {
            onDone("Ingresa un UID destino válido.")
            return
        }
        if (req.cost <= 0L) {
            onDone("Costo de regalo inválido.")
            return
        }
        val itemName = shopItems.value.firstOrNull { it.id == req.itemId }?.name
            ?: GameCatalog.defaultShopItems.firstOrNull { it.id == req.itemId }?.name
            ?: req.itemId
        if (isGuest) {
            val cur = _guestProfile.value
            val balance = if (payWithDiamonds) cur.diamonds else cur.coins
            if (balance < req.cost) {
                onDone("No tienes suficientes ${if (payWithDiamonds) "diamantes" else "monedas"}.")
                return
            }
            _guestProfile.update {
                if (payWithDiamonds) it.copy(diamonds = it.diamonds - req.cost)
                else it.copy(coins = it.coins - req.cost)
            }
            audioEngine.playShopBuy()
            val sym = if (payWithDiamonds) "◆" else "M"
            onDone("¡Regalo enviado a $cleanRecipient: $itemName (-${req.cost} $sym)!")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.giftShopItem(
                itemName = itemName,
                recipientUid = cleanRecipient,
                cost = req.cost,
                payWithDiamonds = payWithDiamonds
            )
            if (res.isSuccess) {
                audioEngine.playShopBuy()
                val sym = if (payWithDiamonds) "◆" else "M"
                onDone("¡Regalo enviado a $cleanRecipient: $itemName (-${req.cost} $sym)!")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No se pudo enviar el regalo.")
            }
        }
    }

    fun spinLuckRoyale(
        bannerId: String,
        count: Int,
        excludedIds: List<String>,
        onDone: (com.example.ui.screens.RoyaleSpinResult?) -> Unit
    ) {
        val banner = com.example.ui.screens.DEFAULT_ROYALE_BANNERS.firstOrNull { it.id == bannerId }
        if (banner == null) {
            onDone(null)
            return
        }
        val cost = if (count >= 5) banner.fiveSpinCostDiamonds else banner.spinCostDiamonds
        val currentDiamonds = profile.value?.diamonds ?: 0L
        if (currentDiamonds < cost) {
            _statusBanner.value = "Necesitas $cost diamantes para girar."
            onDone(null)
            return
        }
        val excludedSet = excludedIds.toSet()
        val candidatePool = banner.prizes.filter { it.id !in excludedSet }.toMutableList()
        if (candidatePool.isEmpty()) {
            onDone(null)
            return
        }

        val drawCount = count.coerceAtMost(candidatePool.size)
        val drawn = mutableListOf<com.example.ui.screens.RoyalePrize>()
        val rng = kotlin.random.Random(System.nanoTime())
        repeat(drawCount) {
            if (candidatePool.isEmpty()) return@repeat
            val weights = candidatePool.map { prize ->
                when {
                    prize.isGrandPrize || prize.rarityLabel.equals("MÍTICO", ignoreCase = true) -> 2
                    prize.rarityLabel.equals("LEGENDARIO", ignoreCase = true) -> 4
                    prize.rarityLabel.equals("ÉPICO", ignoreCase = true) -> 10
                    prize.rarityLabel.equals("RARO", ignoreCase = true) -> 22
                    else -> 55
                }
            }
            val totalWeight = weights.sum()
            var roll = rng.nextInt(totalWeight)
            var pickedIdx = 0
            for (i in candidatePool.indices) {
                roll -= weights[i]
                if (roll < 0) {
                    pickedIdx = i
                    break
                }
            }
            drawn.add(candidatePool.removeAt(pickedIdx))
        }

        var bonusCoins = 0L
        var bonusDiamonds = 0L
        val coinRegex = Regex("""(\d+)\s*Monedas""", RegexOption.IGNORE_CASE)
        val gemRegex = Regex("""(\d+)\s*Gemas""", RegexOption.IGNORE_CASE)
        drawn.forEach { p ->
            coinRegex.find(p.label)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { bonusCoins += it }
            gemRegex.find(p.label)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { bonusDiamonds += it }
        }

        val summary = if (drawn.size == 1) {
            "¡Ganaste: ${drawn.first().label}! (-$cost ◆)"
        } else {
            "¡Ganaste (${drawn.size}): ${drawn.joinToString(", ") { it.label }}! (-$cost ◆)"
        }
        val result = com.example.ui.screens.RoyaleSpinResult(
            bannerId = bannerId,
            prizeIds = drawn.map { it.id },
            summary = summary
        )

        if (isGuest) {
            _guestProfile.update { cur ->
                cur.copy(
                    diamonds = (cur.diamonds - cost + bonusDiamonds).coerceAtLeast(0L),
                    coins = (cur.coins + bonusCoins).coerceAtLeast(0L)
                )
            }
            audioEngine.playShopBuy()
            onDone(result)
            return
        }

        viewModelScope.launch {
            val res = v3Repository.spendDiamondsForRoyale(
                diamondCost = cost,
                prizeSummary = "Luck Royale (${banner.title}): ${drawn.joinToString(", ") { it.label }}",
                bonusCoins = bonusCoins,
                bonusDiamonds = bonusDiamonds
            )
            if (res.isSuccess) {
                audioEngine.playShopBuy()
                onDone(result)
            } else {
                _statusBanner.value = res.exceptionOrNull()?.message ?: "No se pudo completar el giro."
                onDone(null)
            }
        }
    }

    fun claimMail(mailId: String, onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para recibir correos."); return }
        viewModelScope.launch {
            val res = v3Repository.claimMail(mailId)
            if (res.isSuccess) {
                audioEngine.playRewardClaim()
                onDone("Reclamado: ${res.getOrNull()}")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No se pudo reclamar.")
            }
        }
    }

    fun claimAllMails(onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para recibir correos."); return }
        viewModelScope.launch {
            val res = v3Repository.claimAllMails(mails.value)
            val count = res.getOrDefault(0)
            if (count > 0) {
                audioEngine.playRewardClaim()
                onDone("Se reclamaron $count correos.")
            } else {
                onDone("No hay recompensas pendientes.")
            }
        }
    }

    fun redeemCode(code: String, onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para canjear códigos."); return }
        viewModelScope.launch {
            val res = v3Repository.redeemCode(code)
            if (res.isSuccess) {
                audioEngine.playRewardClaim()
                onDone(res.getOrNull() ?: "Código canjeado.")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "Código inválido.")
            }
        }
    }

    fun changeDisplayName(newName: String, onDone: (String) -> Unit) {
        if (isGuest) {
            val clean = newName.trim()
            if (clean.length !in 3..20) { onDone("El nombre debe tener entre 3 y 20 caracteres."); return }
            _guestProfile.update { it.copy(displayName = clean) }
            onDone("Nombre local actualizado a $clean.")
            return
        }
        val prof = profile.value ?: return onDone("Perfil no cargado.")
        val cfg = appConfig.value
        val freeForOwner = hasOwnerPanelAccess(prof)
        val coinCost = if (freeForOwner) 0L else cfg.renameCostCoins
        val diaCost = if (freeForOwner) 0L else cfg.renameCostDiamonds
        viewModelScope.launch {
            val res = v3Repository.changeDisplayName(newName, prof.gamerTag, coinCost, diaCost)
            if (res.isSuccess) {
                audioEngine.playRewardClaim()
                onDone("Nombre actualizado a ${newName.trim()}.")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No se pudo cambiar el nombre.")
            }
        }
    }

    fun updateAvatar(base64: String?, onDone: (String) -> Unit) {
        if (isGuest) {
            _guestProfile.update { it.copy(avatarBase64 = base64) }
            onDone(if (base64 == null) "Avatar restaurado." else "Avatar actualizado localmente.")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.updateAvatar(base64)
            if (res.isSuccess) {
                audioEngine.playUiClick()
                onDone(if (base64 == null) "Avatar restaurado." else "Foto de perfil actualizada.")
            } else {
                onDone(res.exceptionOrNull()?.message ?: "No se pudo actualizar la foto.")
            }
        }
    }

    fun searchPlayers(query: String) {
        if (isGuest) return
        viewModelScope.launch {
            _searchResults.value = v3Repository.searchPlayers(query).getOrDefault(emptyList())
        }
    }

    fun sendFriendRequest(target: PlayerDirectoryEntry, onDone: (String) -> Unit) {
        if (isGuest) { onDone("Inicia sesión con Google para agregar amigos."); return }
        val me = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.sendFriendRequest(me, target)
            onDone(if (res.isSuccess) "Solicitud enviada a ${target.displayName}." else (res.exceptionOrNull()?.message ?: "Error"))
        }
    }

    fun acceptFriend(friendUid: String) { if (!isGuest) viewModelScope.launch { v3Repository.acceptFriendRequest(friendUid) } }
    fun removeFriend(friendUid: String) { if (!isGuest) viewModelScope.launch { v3Repository.removeFriend(friendUid) } }

    // --- OWNER / ADMIN STAFF ACTIONS ---

    fun switchOwnDisplayRole(displayRole: PlayerRole) {
        val actor = profile.value ?: return
        if (!hasOwnerPanelAccess(actor)) {
            _adminState.value = _adminState.value.copy(statusMessage = "Solo el OWNER permanente puede cambiar su rol visual.")
            return
        }
        viewModelScope.launch {
            val res = v3Repository.setOwnDisplayRole(actor, displayRole)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) {
                    "Rol visual cambiado a ${displayRole.label}. Tus permisos OWNER siguen bloqueados y activos permanentemente."
                } else "Error: ${res.exceptionOrNull()?.message}"
            )
        }
    }

    fun refreshAdminPanel() {
        viewModelScope.launch {
            _adminState.value = _adminState.value.copy(isBusy = true, statusMessage = null)
            val dir = repository.loadDirectoryForStaff().getOrDefault(emptyList())
            val codes = repository.loadRewardCodesForStaff().getOrDefault(emptyList())
            val evs = repository.observeAllEventsForStaff().getOrDefault(emptyList())
            _adminState.value = _adminState.value.copy(
                directory = dir, rewardCodes = codes, allEvents = evs, isBusy = false
            )
        }
        viewModelScope.launch {
            repository.observeAuditLogs()
                .catch { error -> if (handleStreamError(error)) throw error }
                .collect { logs -> _auditLogs.value = logs }
        }
    }

    fun inspectPlayer(targetUid: String) {
        viewModelScope.launch {
            val prof = repository.fetchFullProfileForStaff(targetUid).getOrNull()
            _adminState.value = _adminState.value.copy(selectedProfile = prof)
        }
    }

    fun toggleBadgeForSelected(badge: BadgeType, enabled: Boolean) {
        val actor = profile.value ?: return
        val target = _adminState.value.selectedProfile ?: return
        val current = target.badgeEnums.toMutableSet()
        if (enabled) current.add(badge) else current.remove(badge)
        if (badge == BadgeType.CREATOR && enabled) current.add(BadgeType.VERIFIED)
        viewModelScope.launch {
            val res = repository.updatePlayerBadges(actor, target.userId, target.displayName, current.toList())
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Insignias actualizadas y auditadas." else "Error: ${res.exceptionOrNull()?.message}"
            )
            inspectPlayer(target.userId)
            refreshAdminPanel()
        }
    }

    fun setRoleForSelected(role: PlayerRole) {
        val actor = profile.value ?: return
        val target = _adminState.value.selectedProfile ?: return
        viewModelScope.launch {
            val res = v3Repository.setPlayerRole(actor, target.userId, target.displayName, role)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) {
                    if (target.permanentOwner) "Rol VISUAL del OWNER actualizado a ${role.label} (permisos OWNER intactos)."
                    else "Rol cambiado a ${role.label}."
                } else "Error: ${res.exceptionOrNull()?.message}"
            )
            inspectPlayer(target.userId)
            refreshAdminPanel()
        }
    }

    fun grantCurrencyToSelected(coins: Long, diamonds: Long) {
        val actor = profile.value ?: return
        val target = _adminState.value.selectedProfile ?: return
        viewModelScope.launch {
            val res = repository.grantCurrency(actor, target.userId, target.displayName, coins, diamonds)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Recompensa entregada (+${coins}M / +${diamonds}D)." else "Error: ${res.exceptionOrNull()?.message}"
            )
            inspectPlayer(target.userId)
        }
    }

    fun grantCosmeticToSelected(skinId: String?, emoteId: String?) {
        val actor = profile.value ?: return
        val target = _adminState.value.selectedProfile ?: return
        viewModelScope.launch {
            val res = repository.grantCosmetic(actor, target.userId, target.displayName, skinId, emoteId)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Cosmético entregado correctamente." else "Error: ${res.exceptionOrNull()?.message}"
            )
            inspectPlayer(target.userId)
        }
    }

    fun setSuspendedForSelected(suspended: Boolean) {
        val actor = profile.value ?: return
        val target = _adminState.value.selectedProfile ?: return
        if (target.permanentOwner && suspended) {
            _adminState.value = _adminState.value.copy(statusMessage = "No se puede suspender al OWNER permanente.")
            return
        }
        viewModelScope.launch {
            val res = repository.setPlayerSuspended(actor, target.userId, target.displayName, suspended)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) (if (suspended) "Cuenta suspendida." else "Cuenta reactivada.") else "Error: ${res.exceptionOrNull()?.message}"
            )
            inspectPlayer(target.userId)
            refreshAdminPanel()
        }
    }

    fun createRewardCode(code: String, coins: Long, diamonds: Long, skinId: String?, emoteId: String?, maxUses: Long) {
        val actor = profile.value ?: return
        viewModelScope.launch {
            val res = repository.createRewardCode(actor, code, coins, diamonds, skinId, emoteId, maxUses)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Código $code creado." else "Error: ${res.exceptionOrNull()?.message}"
            )
            refreshAdminPanel()
        }
    }

    fun publishEvent(title: String, subtitle: String, colorHex: String) {
        val actor = profile.value ?: return
        viewModelScope.launch {
            val res = repository.createEvent(actor, title, subtitle, colorHex)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Evento publicado." else "Error: ${res.exceptionOrNull()?.message}"
            )
            refreshAdminPanel()
        }
    }

    fun sendMailFromOwner(targetUid: String?, title: String, body: String, coins: Long, diamonds: Long, skinId: String?) {
        val actor = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.sendMail(actor, targetUid, title, body, coins, diamonds, skinId)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Correo enviado a ${res.getOrDefault(0)} jugador(es)." else "Error: ${res.exceptionOrNull()?.message}"
            )
        }
    }

    fun upsertShopItemFromOwner(item: ShopItem) {
        val actor = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.upsertShopItem(actor, item)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Artículo '${item.name}' guardado." else "Error: ${res.exceptionOrNull()?.message}"
            )
        }
    }

    fun saveHeroBalanceFromOwner(charId: String, primaryCd: Double, secCd: Double, ultCd: Double, dmgScale: Double) {
        val actor = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.updateHeroBalance(actor, charId, primaryCd, secCd, ultCd, dmgScale)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Balance de $charId guardado." else "Error: ${res.exceptionOrNull()?.message}"
            )
        }
    }

    fun saveAppConfigFromOwner(cfg: AppServerConfig) {
        val actor = profile.value ?: return
        viewModelScope.launch {
            val res = v3Repository.updateAppConfig(actor, cfg)
            _adminState.value = _adminState.value.copy(
                statusMessage = if (res.isSuccess) "Configuración global guardada." else "Error: ${res.exceptionOrNull()?.message}"
            )
        }
    }

    override fun onCleared() {
        audioEngine.release()
        super.onCleared()
    }
}
