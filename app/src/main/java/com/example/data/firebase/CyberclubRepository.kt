package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdminAuditLog
import com.example.data.model.BadgeType
import com.example.data.model.GameCatalog
import com.example.data.model.GameEvent
import com.example.data.model.GameMode
import com.example.data.model.MatchHistoryRecord
import com.example.data.model.MatchResult
import com.example.data.model.MatchRewardPolicy
import com.example.data.model.MatchSaveOutcome
import com.example.data.model.PlayerDirectoryEntry
import com.example.data.model.PlayerRole
import com.example.data.model.RewardCode
import com.example.data.model.TournamentRoundDef
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CyberclubRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para acceder a CYBERCLUB.")
    }

    private fun isBootstrappedOwner(user: FirebaseUser): Boolean {
        return user.isEmailVerified && user.email.equals("itachigdx@gmail.com", ignoreCase = true)
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val dirRef = db.collection("player_directory").document(uid)
        return try {
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName ?: "CyberPilot").trim().ifBlank { "CyberPilot" }.take(32)
                val shortTag = safeName.replace(Regex("[^A-Za-z0-9_]"), "").uppercase().ifBlank { "PILOT" }.take(14)
                val playerCode = "CC-" + uid.take(6).uppercase()
                val ownerInit = isBootstrappedOwner(user)
                val initialRole = if (ownerInit) PlayerRole.OWNER.id else PlayerRole.PLAYER.id
                val initialBadges = if (ownerInit) {
                    listOf(BadgeType.VERIFIED.id, BadgeType.CREATOR.id)
                } else {
                    emptyList()
                }
                val profileMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gamerTag" to if (shortTag.length < 2) "PILOT" else shortTag,
                    "playerCode" to playerCode,
                    "role" to initialRole,
                    "displayRole" to initialRole,
                    "permanentOwner" to ownerInit,
                    "badges" to initialBadges,
                    "coins" to 500L,
                    "diamonds" to 50L,
                    "selectedCharacterId" to "KAIRO",
                    "selectedWeaponId" to "cyber_ar",
                    "selectedSkinId" to GameCatalog.DEFAULT_SKIN_ID,
                    "ownedSkins" to listOf(GameCatalog.DEFAULT_SKIN_ID),
                    "ownedEmotes" to listOf("wave_neon"),
                    "suspended" to false,
                    "kills" to 0L,
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profileMap).await()

                val dirMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gamerTag" to if (shortTag.length < 2) "PILOT" else shortTag,
                    "playerCode" to playerCode,
                    "role" to initialRole,
                    "displayRole" to initialRole,
                    "permanentOwner" to ownerInit,
                    "badges" to initialBadges,
                    "suspended" to false,
                    "kills" to 0L,
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                dirRef.set(dirMap).await()
                if (ownerInit) {
                    ensurePermanentOwnerRegistry(uid)
                }
            } else if (isBootstrappedOwner(user)) {
                // Self-heal permanent owner privileges without overwriting visual displayRole!
                ensurePermanentOwnerRegistry(uid)
                val curRole = snap.getString("role")
                val curPerm = snap.getBoolean("permanentOwner") == true
                val preservedDisplay = snap.getString("displayRole")?.takeIf { it.isNotBlank() } ?: (curRole ?: PlayerRole.OWNER.id)
                if (curRole != PlayerRole.OWNER.id || !curPerm) {
                    userRef.update(
                        mapOf(
                            "role" to PlayerRole.OWNER.id,
                            "permanentOwner" to true,
                            "displayRole" to preservedDisplay,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val dirSnap = runCatching { dirRef.get().await() }.getOrNull()
                if (dirSnap != null && dirSnap.exists() &&
                    (dirSnap.getString("role") != PlayerRole.OWNER.id || dirSnap.getBoolean("permanentOwner") != true)
                ) {
                    dirRef.update(
                        mapOf(
                            "role" to PlayerRole.OWNER.id,
                            "permanentOwner" to true,
                            "displayRole" to preservedDisplay,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMyOwnerRegistry(uid: String): Flow<Boolean> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("owner_registry").document(uid)
                .snapshots()
                .map { snap -> snap.exists() && snap.getBoolean("permanentOwner") == true }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(false)
                }
        )
    }

    fun observeMyStaffRole(uid: String): Flow<String?> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("staff_roles").document(uid)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.getString("role") else null }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    fun observeMyMatches(uid: String): Flow<List<MatchHistoryRecord>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/matches"
        emitAll(
            db.collection("users").document(uid).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeActiveEvents(): Flow<List<GameEvent>> = flow {
        val uid = requireUserId()
        val path = "events"
        emitAll(
            db.collection("events")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun updateLoadoutSelection(characterId: String, weaponId: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedCharacterId" to characterId,
                    "selectedWeaponId" to weaponId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(result: MatchResult): Result<Unit> {
        val fallbackId = "m_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        return recordMatchResultIdempotent(fallbackId, result, null).map { }
    }

    suspend fun recordMatchResultIdempotent(
        submissionId: String,
        result: MatchResult,
        completedRound: TournamentRoundDef?
    ): Result<MatchSaveOutcome> {
        val totals = MatchRewardPolicy.computeTotals(result, completedRound)
        if (!totals.shouldPersist) {
            return Result.success(
                MatchSaveOutcome(
                    xpAdded = 0L,
                    battlePassXpAdded = 0L,
                    coinsAdded = 0L,
                    diamondsAdded = 0L,
                    appliedRpDelta = 0L,
                    newRankPoints = 0L
                )
            )
        }
        var path = "users/unauthenticated/matches"
        return try {
            val uid = requireUserId()
            val safeId = submissionId.replace(Regex("[^A-Za-z0-9_-]"), "").take(80)
                .ifBlank { "m_${System.currentTimeMillis()}" }
            val userRef = db.collection("users").document(uid)
            val matchRef = userRef.collection("matches").document(safeId)
            val dirRef = db.collection("player_directory").document(uid)
            val rewardTxRef = userRef.collection("transactions").document("mr_$safeId")

            path = matchRef.path
            val (appliedRp, newRankPoints) = db.runTransaction { tx ->
                val matchSnap = tx.get(matchRef)
                val userSnap = tx.get(userRef)
                val dirSnap = tx.get(dirRef)

                if (matchSnap.exists()) {
                    val curRp = (userSnap.getLong("rankPoints") ?: 0L).coerceAtLeast(0L)
                    val prevDelta = matchSnap.getLong("rpDelta") ?: totals.rawRpDelta
                    return@runTransaction prevDelta to curRp
                }

                if (!userSnap.exists()) {
                    throw IllegalStateException("Tu perfil aún no está listo en Firebase. Reintenta.")
                }

                val curKills = (userSnap.getLong("kills") ?: 0L).coerceAtLeast(0L)
                val curWins = (userSnap.getLong("wins") ?: 0L).coerceAtLeast(0L)
                val curMatches = (userSnap.getLong("matchesPlayed") ?: 0L).coerceAtLeast(0L)
                val curXp = (userSnap.getLong("xp") ?: 0L).coerceAtLeast(0L)
                val curBpXp = (userSnap.getLong("battlePassXp") ?: 0L).coerceAtLeast(0L)
                val curRp = (userSnap.getLong("rankPoints") ?: 0L).coerceAtLeast(0L)
                val (nextRp, rpDeltaApplied) = MatchRewardPolicy.clampRankPoints(curRp, totals.rawRpDelta)
                val curDuelRp = (userSnap.getLong("duelRankPoints") ?: 100L).coerceAtLeast(0L)
                val (nextDuelRp, _) = MatchRewardPolicy.clampRankPoints(curDuelRp, totals.rawRpDelta)

                val nextWeapons = mutableMapOf<String, Long>()
                (userSnap.get("weaponKillsMap") as? Map<*, *>)?.forEach { (k, v) ->
                    val key = k as? String
                    val num = (v as? Number)?.toLong()
                    if (!key.isNullOrBlank() && num != null && num >= 0L) nextWeapons[key] = num
                }
                result.weaponKills.forEach { (weaponId, count) ->
                    if (weaponId.isNotBlank() && count > 0) {
                        nextWeapons[weaponId] = (nextWeapons[weaponId] ?: 0L) + count.toLong()
                    }
                }

                val nextChars = mutableMapOf<String, Long>()
                (userSnap.get("characterWinsMap") as? Map<*, *>)?.forEach { (k, v) ->
                    val key = k as? String
                    val num = (v as? Number)?.toLong()
                    if (!key.isNullOrBlank() && num != null && num >= 0L) nextChars[key] = num
                }
                if (result.victory) {
                    val chId = result.characterIdUsed.id
                    nextChars[chId] = (nextChars[chId] ?: 0L) + 1L
                }

                val nextMaps = ((userSnap.get("mapsPlayed") as? List<*>)
                    ?.filterIsInstance<String>().orEmpty() + result.mapId.name).distinct()

                tx.set(
                    matchRef,
                    mapOf(
                        "mode" to result.mode.name,
                        "mapId" to result.mapId.name,
                        "victory" to result.victory,
                        "kills" to result.kills.coerceIn(0, 100),
                        "deaths" to result.deaths.coerceIn(0, 100),
                        "damage" to result.damage.coerceIn(0, 50000),
                        "accuracyPct" to result.accuracyPct.coerceIn(0, 100),
                        "roundsWon" to result.roundsWon.coerceIn(0, 10),
                        "roundsLost" to result.roundsLost.coerceIn(0, 10),
                        "durationSec" to result.durationSec.coerceIn(0, 3600),
                        "placement" to result.placement.coerceIn(1, 100),
                        "rpDelta" to rpDeltaApplied,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val statUpdates = mutableMapOf<String, Any>(
                    "kills" to (curKills + totals.killsInc),
                    "wins" to (curWins + totals.winInc),
                    "matchesPlayed" to (curMatches + 1L),
                    "xp" to (curXp + totals.xpAdded),
                    "battlePassXp" to (curBpXp + totals.battlePassXpAdded),
                    "rankPoints" to nextRp,
                    "weaponKillsMap" to nextWeapons,
                    "characterWinsMap" to nextChars,
                    "mapsPlayed" to nextMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (totals.isDuel) {
                    statUpdates["duelRankPoints"] = nextDuelRp
                }
                if (totals.isFinalChampion) {
                    val curTourWins = (userSnap.getLong("tournamentsWon") ?: 0L).coerceAtLeast(0L)
                    statUpdates["tournamentsWon"] = curTourWins + 1L
                }
                tx.update(userRef, statUpdates)

                if (dirSnap.exists()) {
                    val dirKills = (dirSnap.getLong("kills") ?: 0L).coerceAtLeast(0L)
                    val dirWins = (dirSnap.getLong("wins") ?: 0L).coerceAtLeast(0L)
                    val dirMatches = (dirSnap.getLong("matchesPlayed") ?: 0L).coerceAtLeast(0L)
                    val dirRp = (dirSnap.getLong("rankPoints") ?: 0L).coerceAtLeast(0L)
                    val (nextDirRp, _) = MatchRewardPolicy.clampRankPoints(dirRp, totals.rawRpDelta)
                    tx.update(
                        dirRef,
                        mapOf(
                            "kills" to (dirKills + totals.killsInc),
                            "wins" to (dirWins + totals.winInc),
                            "matchesPlayed" to (dirMatches + 1L),
                            "rankPoints" to nextDirRp,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                rpDeltaApplied to nextRp
            }.await()

            if (totals.coinsAdded > 0L || totals.diamondsAdded > 0L || totals.isFinalChampion) {
                path = rewardTxRef.path
                db.runTransaction { tx ->
                    val rewardTxSnap = tx.get(rewardTxRef)
                    val userSnap = tx.get(userRef)
                    if (rewardTxSnap.exists()) {
                        return@runTransaction
                    }
                    val curCoins = (userSnap.getLong("coins") ?: 0L).coerceAtLeast(0L)
                    val curDiamonds = (userSnap.getLong("diamonds") ?: 0L).coerceAtLeast(0L)
                    val rewardUpdates = mutableMapOf<String, Any>(
                        "coins" to (curCoins + totals.coinsAdded),
                        "diamonds" to (curDiamonds + totals.diamondsAdded),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (totals.isFinalChampion) {
                        val titles = ((userSnap.get("unlockedTitles") as? List<*>)
                            ?.filterIsInstance<String>() ?: listOf("title_rookie")).toMutableList()
                        if ("title_champion" !in titles) titles.add("title_champion")
                        val frames = ((userSnap.get("unlockedFrames") as? List<*>)
                            ?.filterIsInstance<String>() ?: listOf("frame_neon_cyan")).toMutableList()
                        if ("frame_starlight" !in frames) frames.add("frame_starlight")
                        rewardUpdates["unlockedTitles"] = titles
                        rewardUpdates["unlockedFrames"] = frames
                    }
                    tx.update(userRef, rewardUpdates)
                    tx.set(
                        rewardTxRef,
                        mapOf(
                            "userId" to uid,
                            "type" to if (totals.isTournamentWin) "TOURNAMENT_REWARD" else "MATCH_REWARD",
                            "coinsDelta" to totals.coinsAdded,
                            "diamondsDelta" to totals.diamondsAdded,
                            "description" to "Recompensa ${result.mode.shortLabel}",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }

            Result.success(
                MatchSaveOutcome(
                    xpAdded = totals.xpAdded,
                    battlePassXpAdded = totals.battlePassXpAdded,
                    coinsAdded = totals.coinsAdded,
                    diamondsAdded = totals.diamondsAdded,
                    appliedRpDelta = appliedRp,
                    newRankPoints = newRankPoints
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(IllegalStateException(formatMatchSaveError(e), e))
        }
    }

    private fun formatMatchSaveError(error: Throwable): String {
        val fs = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fs?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Sin permisos para guardar la partida en Firebase."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Sin conexión con Firebase. Verifica internet y pulsa Reintentar."
            FirebaseFirestoreException.Code.ABORTED ->
                "Conflicto temporal al guardar. Pulsa Reintentar."
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: "Error al guardar la recompensa en Firebase."
        }
    }

    // --- OWNER / ADMIN STAFF OPERATIONS (strictly validated by firestore.rules) ---

    suspend fun loadDirectoryForStaff(): Result<List<PlayerDirectoryEntry>> {
        val path = "player_directory"
        return try {
            requireUserId()
            val snap = db.collection(path).limit(100).get().await()
            val list = snap.toObjects(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchFullProfileForStaff(targetUid: String): Result<UserProfile?> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val snap = db.collection("users").document(targetUid).get().await()
            Result.success(snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        val uid = requireUserId()
        val path = "admin_audit_logs"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun observeAllEventsForStaff(): Result<List<GameEvent>> {
        val path = "events"
        return try {
            requireUserId()
            val snap = db.collection(path).limit(30).get().await()
            Result.success(snap.toObjects(GameEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun loadRewardCodesForStaff(): Result<List<RewardCode>> {
        val path = "reward_codes"
        return try {
            requireUserId()
            val snap = db.collection(path).limit(30).get().await()
            Result.success(snap.toObjects(RewardCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerBadges(
        actor: UserProfile,
        targetUid: String,
        targetName: String,
        badges: List<BadgeType>
    ): Result<Unit> {
        val normalized = BadgeType.normalize(badges.map { it.id }).map { it.id }
        return try {
            val actorUid = requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf("badges" to normalized, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            db.collection("player_directory").document(targetUid).update(
                mapOf("badges" to normalized, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actor = actor,
                action = "UPDATE_BADGES",
                targetUid = targetUid,
                targetName = targetName,
                details = "Insignias asignadas: ${normalized.joinToString(", ").ifEmpty { "Ninguna" }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun grantCurrency(
        actor: UserProfile,
        targetUid: String,
        targetName: String,
        coinsDelta: Long,
        diamondsDelta: Long
    ): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            require(coinsDelta >= 0L && diamondsDelta >= 0L)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coinsDelta > 0L) updates["coins"] = FieldValue.increment(coinsDelta)
            if (diamondsDelta > 0L) updates["diamonds"] = FieldValue.increment(diamondsDelta)
            db.collection("users").document(targetUid).update(updates).await()
            writeAuditLog(
                actorUid = actorUid,
                actor = actor,
                action = "GRANT_CURRENCY",
                targetUid = targetUid,
                targetName = targetName,
                details = "+$coinsDelta monedas, +$diamondsDelta diamantes"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun grantCosmetic(
        actor: UserProfile,
        targetUid: String,
        targetName: String,
        skinId: String?,
        emoteId: String?
    ): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            val parts = mutableListOf<String>()
            val validSkin = skinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS }
            if (validSkin != null) {
                updates["ownedSkins"] = FieldValue.arrayUnion(validSkin)
                parts.add("Skin: $validSkin")
            }
            if (!emoteId.isNullOrBlank()) {
                updates["ownedEmotes"] = FieldValue.arrayUnion(emoteId)
                parts.add("Emote: $emoteId")
            }
            require(parts.isNotEmpty())
            db.collection("users").document(targetUid).update(updates).await()
            writeAuditLog(
                actorUid = actorUid,
                actor = actor,
                action = "GRANT_COSMETIC",
                targetUid = targetUid,
                targetName = targetName,
                details = parts.joinToString(" | ")
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun setPlayerSuspended(
        actor: UserProfile,
        targetUid: String,
        targetName: String,
        suspended: Boolean
    ): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            db.collection("player_directory").document(targetUid).update(
                mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAuditLog(
                actorUid = actorUid,
                actor = actor,
                action = if (suspended) "SUSPEND_ACCOUNT" else "REACTIVATE_ACCOUNT",
                targetUid = targetUid,
                targetName = targetName,
                details = if (suspended) "Cuenta suspendida" else "Cuenta reactivada"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun createRewardCode(
        actor: UserProfile,
        code: String,
        coins: Long,
        diamonds: Long,
        skinId: String?,
        emoteId: String?,
        maxUses: Long
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        return try {
            val actorUid = requireUserId()
            require(cleanCode.length in 4..24) { "El código debe tener entre 4 y 24 caracteres." }
            val payload = mapOf(
                "code" to cleanCode,
                "coins" to coins.coerceIn(0, 1_000_000),
                "diamonds" to diamonds.coerceIn(0, 100_000),
                "skinId" to skinId?.takeIf { it.isNotBlank() },
                "emoteId" to emoteId?.takeIf { it.isNotBlank() },
                "maxUses" to maxUses.coerceIn(1, 100_000),
                "usedCount" to 0L,
                "active" to true,
                "createdBy" to actorUid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("reward_codes").document(cleanCode).set(payload).await()
            writeAuditLog(
                actorUid = actorUid,
                actor = actor,
                action = "CREATE_REWARD_CODE",
                targetUid = cleanCode,
                targetName = cleanCode,
                details = "$coins monedas, $diamonds diamantes, usos máx $maxUses"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reward_codes/$cleanCode")
            Result.failure(e)
        }
    }

    suspend fun createEvent(
        actor: UserProfile,
        title: String,
        subtitle: String,
        colorHex: String
    ): Result<Unit> {
        val id = "ev_" + UUID.randomUUID().toString().replace("-", "").take(10)
        return try {
            val actorUid = requireUserId()
            val payload = mapOf(
                "title" to title.trim().take(60),
                "subtitle" to subtitle.trim().take(120),
                "bannerColorHex" to colorHex,
                "active" to true,
                "createdBy" to actorUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("events").document(id).set(payload).await()
            writeAuditLog(
                actorUid = actorUid,
                actor = actor,
                action = "CREATE_EVENT",
                targetUid = id,
                targetName = title.trim().take(48),
                details = "Evento publicado"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "events/$id")
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        actorUid: String,
        actor: UserProfile,
        action: String,
        targetUid: String,
        targetName: String,
        details: String
    ) {
        val logId = "log_" + UUID.randomUUID().toString().replace("-", "").take(14)
        val payload = mapOf(
            "actorUid" to actorUid,
            "actorName" to actor.displayName.take(40).ifBlank { "Staff" },
            "actorRole" to if (actor.roleEnum == PlayerRole.OWNER) "OWNER" else "ADMIN",
            "action" to action.take(48),
            "targetUid" to targetUid.take(128),
            "targetName" to targetName.take(48),
            "details" to details.take(300),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("admin_audit_logs").document(logId).set(payload).await()
    }

    private suspend fun ensurePermanentOwnerRegistry(uid: String) {
        try {
            val regRef = db.collection("owner_registry").document(uid)
            if (!regRef.get().await().exists()) {
                regRef.set(
                    mapOf(
                        "userId" to uid,
                        "permanentOwner" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val staffRef = db.collection("staff_roles").document(uid)
            val staffSnap = staffRef.get().await()
            if (!staffSnap.exists() || staffSnap.getString("role") != PlayerRole.OWNER.id) {
                staffRef.set(
                    mapOf(
                        "role" to PlayerRole.OWNER.id,
                        "assignedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: Exception) {
            // Non-fatal during first-time rule propagation
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        val exceptionToLog = fsError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
