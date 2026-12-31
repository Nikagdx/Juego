package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.CyberclubRepository
import com.example.data.local.PreferencesRepository
import com.example.data.model.GameCatalog
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.ArmoryScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.CombatScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.FriendsRoadmapScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.OwnerAdminPanelScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AppScreen
import com.example.viewmodel.CyberclubViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private const val DIAG_PREFS = "cyberclub_diag"
private const val KEY_LAST_CRASH = "last_crash"

private class CrashRecorder(
    private val appContext: Context,
    private val previous: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            val summary = "${throwable.javaClass.name}: ${throwable.message}\n" +
                throwable.stackTraceToString().take(1800)
            appContext.getSharedPreferences(DIAG_PREFS, Context.MODE_PRIVATE).edit(commit = true) {
                putString(KEY_LAST_CRASH, summary)
            }
        } catch (_: Exception) {
            // Best-effort diagnostic persistence only.
        }
        previous?.uncaughtException(thread, throwable)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val currentHandler = Thread.getDefaultUncaughtExceptionHandler()
        if (currentHandler !is CrashRecorder) {
            Thread.setDefaultUncaughtExceptionHandler(
                CrashRecorder(applicationContext, currentHandler)
            )
        }
        try {
            enableEdgeToEdge()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        } catch (_: Exception) {
            // Continue safely if system bars controller is unavailable during early init.
        }
        setContent {
            com.example.ui.theme.CyberClubTheme {
                CyberClubRoot()
            }
        }
    }
}

@Composable
private fun CyberClubRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(DIAG_PREFS, Context.MODE_PRIVATE) }
    var lastCrash by remember { mutableStateOf(prefs.getString(KEY_LAST_CRASH, null)) }

    if (!lastCrash.isNullOrBlank()) {
        DiagnosticErrorScreen(
            title = "CYBERCLUB detectó un cierre previo",
            details = lastCrash!!,
            actionLabel = "Continuar",
            onAction = {
                prefs.edit { remove(KEY_LAST_CRASH) }
                lastCrash = null
            }
        )
        return
    }

    val firebaseReady = remember {
        try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    if (!firebaseReady) {
        DiagnosticErrorScreen(
            title = "Falta configuración de Firebase",
            details = "Este APK no contiene app/google-services.json. Descarga el APK de una compilación hecha después de subir app/google-services.json al repositorio.",
            actionLabel = null,
            onAction = {}
        )
        return
    }

    var bootComplete by remember { mutableStateOf(false) }
    var currentUser by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
        )
    }
    var isGuestMode by remember { mutableStateOf(false) }
    var hasEnteredLobby by remember { mutableStateOf(false) }
    var forceAccountSelector by remember { mutableStateOf(false) }
    val enterLobbyGuard = remember { com.example.ui.common.ActionGuard() }

    DisposableEffect(Unit) {
        val auth = try {
            Firebase.auth
        } catch (_: Exception) {
            return@DisposableEffect onDispose {}
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (currentUser?.uid != user?.uid) {
                currentUser = user
            }
            if (user != null) {
                isGuestMode = false
            } else if (!isGuestMode) {
                enterLobbyGuard.release("enter_lobby")
                hasEnteredLobby = false
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (!bootComplete) {
        com.example.ui.auth.BootLoadingScreen(
            onBootComplete = { bootComplete = true }
        )
        return
    }

    val activeAccount = remember(currentUser, isGuestMode) {
        when {
            currentUser != null -> com.example.ui.auth.ActiveStartAccount(
                displayLabel = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: (currentUser?.email ?: "Cuenta Google"),
                subtitle = "Google · Sincronizado",
                providerTag = "GOOGLE"
            )
            isGuestMode -> com.example.ui.auth.ActiveStartAccount(
                displayLabel = "Invitado",
                subtitle = "Modo local offline",
                providerTag = "INVITADO"
            )
            else -> null
        }
    }

    val resetToStartSelector: () -> Unit = {
        enterLobbyGuard.release("enter_lobby")
        hasEnteredLobby = false
        isGuestMode = false
        forceAccountSelector = true
    }

    if (!hasEnteredLobby || activeAccount == null) {
        val scope = rememberCoroutineScope()
        val credentialManager = remember { CredentialManager.create(context) }
        com.example.ui.auth.StartScreen(
            activeAccount = activeAccount,
            forceShowSelector = forceAccountSelector,
            onGoogleSignInSuccess = {
                isGuestMode = false
                forceAccountSelector = false
                currentUser = try {
                    Firebase.auth.currentUser
                } catch (_: Exception) {
                    null
                }
            },
            onSelectGuest = {
                isGuestMode = true
                forceAccountSelector = false
            },
            onSignOutAccount = {
                if (currentUser != null) {
                    signOut(credentialManager, scope) {
                        currentUser = null
                        resetToStartSelector()
                    }
                } else {
                    resetToStartSelector()
                }
            },
            onTapToStart = {
                enterLobbyGuard.runGuarded("enter_lobby") {
                    hasEnteredLobby = true
                }
            }
        )
    } else if (currentUser != null) {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedGameHost(
                user = user,
                isGuest = false,
                onExitGuestToLogin = resetToStartSelector
            )
        }
    } else {
        key("guest_local") {
            AuthenticatedGameHost(
                user = null,
                isGuest = true,
                onExitGuestToLogin = resetToStartSelector
            )
        }
    }
}

@Composable
private fun DiagnosticErrorScreen(
    title: String,
    details: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (actionLabel != null) {
                Spacer(Modifier.height(18.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    user: FirebaseUser?,
    isGuest: Boolean,
    onExitGuestToLogin: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val hostKey = user?.uid ?: "guest_local"

    val vm: CyberclubViewModel = viewModel(
        key = hostKey,
        factory = viewModelFactory {
            initializer {
                CyberclubViewModel(
                    uid = hostKey,
                    firebaseUser = user,
                    isGuest = isGuest,
                    repository = com.example.data.firebase.CyberclubRepository(context.applicationContext),
                    v3Repository = com.example.data.firebase.CyberclubV3Repository(context.applicationContext),
                    prefsRepository = PreferencesRepository(context.applicationContext),
                    context = context.applicationContext
                )
            }
        }
    )

    val screen by vm.screen.collectAsStateWithLifecycle()
    val profile by vm.effectiveProfileState.collectAsStateWithLifecycle()
    val isProfileLoading by vm.isProfileLoading.collectAsStateWithLifecycle()
    val canAccessAdminPanel by vm.canAccessAdminPanelState.collectAsStateWithLifecycle()
    val canAccessOwnerPanel by vm.canAccessOwnerPanelState.collectAsStateWithLifecycle()
    val history by vm.matchHistory.collectAsStateWithLifecycle()
    val localReplays by vm.localReplays.collectAsStateWithLifecycle()
    val events by vm.activeEvents.collectAsStateWithLifecycle()
    val shopItems by vm.shopItems.collectAsStateWithLifecycle()
    val mails by vm.mails.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val discoverHasMore by vm.discoverHasMore.collectAsStateWithLifecycle()
    val discoverLoading by vm.discoverLoading.collectAsStateWithLifecycle()
    val inspectedPlayer by vm.inspectedPlayer.collectAsStateWithLifecycle()
    val inspectedPlayerLoading by vm.inspectedPlayerLoading.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    val heroBalances by vm.heroBalances.collectAsStateWithLifecycle()
    val appConfig by vm.appConfig.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val selectedMap by vm.selectedMap.collectAsStateWithLifecycle()
    val localCharacter by vm.localCharacter.collectAsStateWithLifecycle()
    val localWeaponId by vm.localWeaponId.collectAsStateWithLifecycle()
    val localSkinId by vm.localSkinId.collectAsStateWithLifecycle()
    val quality by vm.graphicsQuality.collectAsStateWithLifecycle()
    val controlConfig by vm.controlConfig.collectAsStateWithLifecycle()
    val fps by vm.fps.collectAsStateWithLifecycle()
    val combatEngine by vm.combatEngine.collectAsStateWithLifecycle()
    val hud by vm.hudSnapshot.collectAsStateWithLifecycle()
    val lastResult by vm.lastResult.collectAsStateWithLifecycle()
    val adminState by vm.adminState.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val clans by vm.clans.collectAsStateWithLifecycle()
    val chatChannel by vm.chatChannel.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val invites by vm.invites.collectAsStateWithLifecycle()
    val pendingInvites by vm.pendingInvites.collectAsStateWithLifecycle()
    val duoPartner by vm.duoPartner.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val localGliderId by vm.localGliderId.collectAsStateWithLifecycle()
    val localBackpackId by vm.localBackpackId.collectAsStateWithLifecycle()
    val localAttachments by vm.localAttachments.collectAsStateWithLifecycle()
    val localPetId by vm.localPetId.collectAsStateWithLifecycle()
    val localTitleId by vm.localTitleId.collectAsStateWithLifecycle()
    val localFrameId by vm.localFrameId.collectAsStateWithLifecycle()
    val localShowcaseSkins by vm.localShowcaseSkins.collectAsStateWithLifecycle()
    val customRoomConfig by vm.customRoomConfig.collectAsStateWithLifecycle()
    val tournamentRoundIndex by vm.tournamentRoundIndex.collectAsStateWithLifecycle()
    val tournamentChampion by vm.tournamentChampion.collectAsStateWithLifecycle()
    val matchRewardSaveState by vm.matchRewardSaveState.collectAsStateWithLifecycle()
    val isTournamentMatch by vm.isTournamentMatch.collectAsStateWithLifecycle()

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, screen) {
        if (screen != AppScreen.COMBAT) {
            vm.audioEngine.startLobbyMusic()
        } else {
            vm.audioEngine.stopLobbyMusic()
        }
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> if (screen != AppScreen.COMBAT) vm.audioEngine.startLobbyMusic()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> vm.audioEngine.stopLobbyMusic()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
        }
    }

    val unreadMails = remember(mails) { mails.count { !it.claimed } }

    Box(modifier = Modifier.fillMaxSize()) {
        when (screen) {
            AppScreen.LOBBY -> LobbyScreen(
                profile = profile,
                selectedCharacterId = localCharacter,
                selectedWeaponId = localWeaponId,
                selectedSkinId = localSkinId,
                selectedPetId = localPetId,
                selectedMode = selectedMode,
                selectedMap = selectedMap,
                selectedTeamSize = controlConfig.brTeamSize,
                selectedBotDifficulty = controlConfig.botDifficulty,
                quality = quality,
                shadowsEnabled = controlConfig.shadowsEnabled,
                events = events,
                chatMessages = chatMessages,
                unreadMails = unreadMails,
                canAccessAdminPanel = canAccessAdminPanel,
                canAccessOwnerPanel = canAccessOwnerPanel,
                dailyReady = profile?.lastDailyClaimDay != vm.todayKey(),
                isGuest = isGuest,
                appConfig = appConfig,
                statusBanner = statusBanner,
                onNavigate = vm::navigateTo,
                onSelectMode = vm::selectMode,
                onSelectMap = vm::selectMap,
                onSelectTeamSize = vm::selectBrTeamSize,
                onSelectBotDifficulty = vm::selectBotDifficulty,
                onClaimDaily = { vm.claimDailyReward { msg -> android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show() } },
                onSendQuickChat = { msg -> vm.sendChat(msg) { err -> if (err != null) android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_SHORT).show() } },
                onLinkGoogle = onExitGuestToLogin,
                onPlay = vm::startMatch,
                onSignOut = {
                    vm.audioEngine.stopLobbyMusic()
                    if (isGuest) onExitGuestToLogin() else signOut(credentialManager, scope)
                },
                onUnlockPassPremium = vm::unlockBattlePassPremium,
                onClaimPassReward = { level, track, onDone ->
                    val tier = com.example.ui.screens.buildBattlePassTierForLevel(level)
                    vm.claimBattlePassTier(tier, track == com.example.ui.screens.PassTrack.PREMIUM, onDone)
                },
                onSpinRoyale = vm::spinLuckRoyale,
                onSaveRoyaleExclusions = vm::saveLuckRoyaleExclusions,
                onResetRoyaleBanner = vm::resetLuckRoyaleBanner,
                friends = friends,
                pendingInvites = pendingInvites,
                duoPartner = duoPartner,
                onInviteFriendToDuo = vm::inviteFriendToDuo,
                onAcceptFriend = vm::acceptFriend,
                onAcceptInvite = vm::acceptMatchInvite,
                onDeclineInvite = vm::declineMatchInvite,
                onLeaveDuo = vm::leaveDuoTeam,
                equippedGliderId = localGliderId,
                onEquipCharacter = vm::equipCharacter,
                onEquipSkin = vm::equipSkin,
                onInspectFriend = { fr ->
                    vm.inspectPlayerProfile(
                        targetUid = fr.friendUid,
                        fallbackEntry = com.example.data.model.PlayerDirectoryEntry(
                            userId = fr.friendUid,
                            displayName = fr.displayName,
                            playerCode = fr.playerCode,
                            avatarBase64 = fr.avatarBase64
                        )
                    )
                }
            )
            AppScreen.CHARACTERS -> CharacterSelectScreen(
                equippedCharacterId = localCharacter,
                equippedWeaponId = localWeaponId,
                equippedSkinId = localSkinId,
                ownedSkins = GameCatalog.normalizeOwnedSkins(profile?.ownedSkins.orEmpty()),
                equippedGliderId = localGliderId,
                ownedGliders = profile?.ownedGliders ?: listOf("glider_cyber"),
                equippedBackpackId = localBackpackId,
                ownedBackpacks = profile?.ownedBackpacks ?: listOf("pack_basic"),
                equippedPetId = localPetId,
                ownedPets = profile?.ownedPets ?: listOf("pet_kitsune"),
                characterWinsMap = profile?.characterWinsMap.orEmpty(),
                onEquip = vm::equipCharacter,
                onEquipSkin = vm::equipSkin,
                onEquipGlider = vm::equipGlider,
                onEquipBackpack = vm::equipBackpack,
                onEquipPet = vm::equipPet,
                onBack = vm::backToLobby
            )
            AppScreen.ARMORY -> ArmoryScreen(
                equippedWeaponId = localWeaponId,
                ownedWeapons = profile?.ownedWeapons.orEmpty(),
                equippedAttachments = localAttachments,
                ownedAttachments = profile?.ownedAttachments.orEmpty(),
                weaponKillsMap = profile?.weaponKillsMap.orEmpty(),
                onEquipWeapon = vm::equipWeapon,
                onToggleAttachment = vm::toggleAttachment,
                onBack = vm::backToLobby
            )
            AppScreen.INVENTORY -> InventoryScreen(
                profile = profile,
                history = history,
                onEquipSkin = vm::equipSkin,
                onEquipEmote = vm::equipEmote,
                onEquipPet = vm::equipPet,
                onEquipWeapon = vm::equipWeapon,
                onEquipBanner = vm::equipFrame,
                onEquipGlider = vm::equipGlider,
                onEquipBackpack = vm::equipBackpack,
                onBack = vm::backToLobby
            )
            AppScreen.SHOP -> com.example.ui.screens.ShopScreen(
                profile = profile,
                items = shopItems,
                transactions = transactions,
                selectedCharacterId = localCharacter,
                selectedWeaponId = localWeaponId,
                selectedSkinId = localSkinId,
                isGuest = isGuest,
                friends = friends,
                onBuy = vm::buyShopItem,
                onBuyItem = vm::buyShopItem,
                onGiftItem = vm::giftShopItem,
                onSpinRoyale = vm::spinLuckRoyale,
                onSaveRoyaleExclusions = vm::saveLuckRoyaleExclusions,
                onResetRoyaleBanner = vm::resetLuckRoyaleBanner,
                onBack = vm::backToLobby
            )
            AppScreen.MAIL -> com.example.ui.screens.MailCodesScreen(
                mails = mails,
                onClaimMail = vm::claimMail,
                onClaimAll = vm::claimAllMails,
                onRedeemCode = vm::redeemCode,
                onBack = vm::backToLobby
            )
            AppScreen.PROFILE -> com.example.ui.screens.ProfileScreen(
                profile = profile,
                history = history,
                localReplays = localReplays,
                appConfig = appConfig,
                selectedCharacterId = localCharacter,
                selectedWeaponId = localWeaponId,
                selectedSkinId = localSkinId,
                selectedPetId = localPetId,
                selectedTitleId = localTitleId,
                selectedFrameId = localFrameId,
                showcaseSkins = localShowcaseSkins,
                isGuest = isGuest,
                onEquipPet = vm::equipPet,
                onEquipTitle = vm::equipTitle,
                onEquipFrame = vm::equipFrame,
                onToggleShowcase = vm::toggleShowcaseSkin,
                onClaimAchievement = vm::claimAchievement,
                onRename = vm::changeDisplayName,
                onUpdateAvatar = vm::updateAvatar,
                onLinkGoogle = onExitGuestToLogin,
                onBack = vm::backToLobby
            )
            AppScreen.EVENTS -> EventsScreen(
                events = events,
                missions = missions,
                onBack = vm::backToLobby
            )
            AppScreen.FRIENDS -> FriendsRoadmapScreen(
                friends = friends,
                searchResults = searchResults,
                onSearch = vm::searchPlayers,
                onAddFriend = vm::sendFriendRequest,
                onAcceptFriend = vm::acceptFriend,
                onRemoveFriend = vm::removeFriend,
                onBack = vm::backToLobby,
                pendingInvites = pendingInvites,
                duoPartner = duoPartner,
                onInviteFriendToDuo = vm::inviteFriendToDuo,
                onAcceptInvite = vm::acceptMatchInvite,
                onDeclineInvite = vm::declineMatchInvite,
                discoverHasMore = discoverHasMore,
                discoverLoading = discoverLoading,
                onLoadMoreDiscover = { vm.discoverPlayers("", reset = false) },
                onDeclineOrCancelFriend = vm::declineOrCancelFriend,
                onInspectPlayer = { entry -> vm.inspectPlayerProfile(entry.userId, entry) },
                onInspectFriend = { fr ->
                    vm.inspectPlayerProfile(
                        targetUid = fr.friendUid,
                        fallbackEntry = com.example.data.model.PlayerDirectoryEntry(
                            userId = fr.friendUid,
                            displayName = fr.displayName,
                            playerCode = fr.playerCode,
                            avatarBase64 = fr.avatarBase64
                        )
                    )
                }
            )
            AppScreen.BATTLE_PASS -> com.example.ui.screens.BattlePassScreen(
                profile = profile,
                onUnlockPremium = vm::unlockBattlePassPremium,
                onClaimTier = vm::claimBattlePassTier,
                onClaimAchievement = vm::claimAchievement,
                onBack = vm::backToLobby
            )
            AppScreen.RANKING -> com.example.ui.screens.RankingScreen(
                profile = profile,
                leaderboard = leaderboard,
                isGuest = isGuest,
                onBack = vm::backToLobby
            )
            AppScreen.SOCIAL_CLANS -> com.example.ui.screens.ClansChatScreen(
                profile = profile,
                clans = clans,
                chatChannel = chatChannel,
                chatMessages = chatMessages,
                friends = friends,
                invites = pendingInvites,
                onSwitchChannel = vm::switchChatChannel,
                onSendChat = vm::sendChat,
                onCreateClan = vm::createClan,
                onJoinClan = vm::joinClan,
                onLeaveClan = vm::leaveClan,
                onSendInvite = vm::sendMatchInvite,
                onBack = vm::backToLobby,
                onAcceptInvite = vm::acceptMatchInvite,
                onDeclineInvite = vm::declineMatchInvite
            )
            AppScreen.PRIVATE_ROOM -> com.example.ui.screens.PrivateRoomScreen(
                config = customRoomConfig,
                onConfigChange = vm::updateCustomRoomConfig,
                onLaunchRoom = vm::startPrivateMatch,
                onBack = vm::backToLobby
            )
            AppScreen.TOURNAMENT -> com.example.ui.screens.TournamentScreen(
                profile = profile,
                currentRoundIndex = tournamentRoundIndex,
                isChampion = tournamentChampion,
                onPlayRound = vm::startTournamentMatch,
                onResetTournament = vm::resetTournament,
                onBack = vm::backToLobby
            )
            AppScreen.SETTINGS -> SettingsScreen(
                quality = quality,
                controlConfig = controlConfig,
                isGuest = isGuest,
                onSelectQuality = vm::setGraphicsQuality,
                onUpdateControlConfig = vm::updateControlConfig,
                onOpenProfile = { vm.navigateTo(AppScreen.PROFILE) },
                onSignOut = {
                    vm.audioEngine.stopLobbyMusic()
                    if (isGuest) onExitGuestToLogin() else signOut(credentialManager, scope)
                },
                onBack = vm::backToLobby
            )
            AppScreen.ADMIN_PANEL -> OwnerAdminPanelScreen(
                actorProfile = profile,
                canAccessAdminPanel = canAccessAdminPanel,
                canAccessOwnerPanel = canAccessOwnerPanel,
                isProfileLoading = isProfileLoading,
                adminState = adminState,
                auditLogs = auditLogs,
                heroBalances = heroBalances,
                appConfig = appConfig,
                onSwitchOwnDisplayRole = vm::switchOwnDisplayRole,
                onInspectPlayer = vm::inspectPlayer,
                onToggleBadge = vm::toggleBadgeForSelected,
                onSetRole = vm::setRoleForSelected,
                onGrantCurrency = vm::grantCurrencyToSelected,
                onGrantCosmetic = vm::grantCosmeticToSelected,
                onSetSuspended = vm::setSuspendedForSelected,
                onSendMail = vm::sendMailFromOwner,
                onUpsertShopItem = vm::upsertShopItemFromOwner,
                onSaveHeroBalance = vm::saveHeroBalanceFromOwner,
                onSaveAppConfig = vm::saveAppConfigFromOwner,
                onCreateCode = vm::createRewardCode,
                onPublishEvent = vm::publishEvent,
                onBack = vm::backToLobby
            )
            AppScreen.COMBAT -> {
                val engine = combatEngine
                if (engine != null) {
                    CombatScreen(
                        engine = engine,
                        profile = profile,
                        hud = hud,
                        quality = quality,
                        controlConfig = controlConfig,
                        fps = fps,
                        inputProvider = { vm.currentInput },
                        onInputChanged = { vm.currentInput = it },
                        onHudSnapshot = vm::updateHudSnapshot,
                        onFpsSample = vm::updateFps,
                        onExitToLobby = { vm.finishTrainingOrExitMatch(false) },
                        onFinishTraining = { vm.finishTrainingOrExitMatch(true) }
                    )
                }
            }
            AppScreen.RESULTS -> {
                val res = lastResult
                if (res != null) {
                    ResultsScreen(
                        result = res,
                        profile = profile,
                        saveState = matchRewardSaveState,
                        isTournamentMatch = isTournamentMatch,
                        onRetrySave = vm::retrySaveLastMatchRewards,
                        onBackToLobby = vm::backToLobby,
                        onPlayAgain = vm::replayLastMatch
                    )
                } else {
                    vm.backToLobby()
                }
            }
        }
        val activeInspectedPlayer = inspectedPlayer
        if (activeInspectedPlayer != null) {
            val relFriend = friends.firstOrNull { it.friendUid == activeInspectedPlayer.userId }
            com.example.ui.components.PublicPlayerProfileDialog(
                player = activeInspectedPlayer,
                isLoading = inspectedPlayerLoading,
                isFriend = relFriend?.isAccepted == true,
                isPending = relFriend != null && !relFriend.isAccepted,
                quality = quality,
                onAddFriend = {
                    vm.sendFriendRequest(activeInspectedPlayer) { msg ->
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                onInviteDuo = {
                    val fr = relFriend ?: com.example.data.model.FriendEntry(
                        friendUid = activeInspectedPlayer.userId,
                        displayName = activeInspectedPlayer.displayName,
                        playerCode = activeInspectedPlayer.playerCode,
                        status = "ACCEPTED"
                    )
                    vm.inviteFriendToDuo(fr) { msg ->
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = vm::clearInspectedPlayer
            )
        }
    }
}
