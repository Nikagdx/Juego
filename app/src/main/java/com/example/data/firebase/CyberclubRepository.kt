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
import com.example.data.model.PlayerDirectoryEntry
import com.example.data.model.PlayerRole
import com.example.data.model.RewardCode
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
                if (curRole != PlayerRole.OWNER.id || !curPerm) {
                    val preservedDisplay = snap.getString("displayRole")?.takeIf { it.isNotBlank() } ?: (curRole ?: PlayerRole.OWNER.id)
                    userRef.update(
                        mapOf(
                            "role" to PlayerRole.OWNER.id,
                            "permanentOwner" to true,
                            "displayRole" to preservedDisplay,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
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
        var path = "users/unauthenticated/matches"
        return try {
            val uid = requireUserId()
            val matchRef = db.collection("users").document(uid).collection("matches").document()
            path = matchRef.path
            val payload = mapOf(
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
                "rpDelta" to result.rpDelta,
                "createdAt" to FieldValue.serverTimestamp()
            )
            matchRef.set(payload).await()

            val winInc = if (result.victory) 1L else 0L
            val userDocRef = db.collection("users").document(uid)
            val isDuel = result.mode == GameMode.DUEL_1V1 || result.mode == GameMode.DUEL_2V2
            val currentSnap = if (isDuel) runCatching { userDocRef.get().await() }.getOrNull() else null
            val currentDuelRp = currentSnap?.getLong("duelRankPoints") ?: 100L
            val nextDuelRp = (currentDuelRp + result.rpDelta).coerceAtLeast(0L)

            val statUpdates = mutableMapOf<String, Any>(
                "kills" to FieldValue.increment(result.kills.toLong()),
                "wins" to FieldValue.increment(winInc),
                "matchesPlayed" to FieldValue.increment(1L),
                "xp" to FieldValue.increment(result.xpEarned.coerceAtLeast(0L)),
                "battlePassXp" to FieldValue.increment((result.xpEarned * 0.85).toLong().coerceAtLeast(0L)),
                "rankPoints" to FieldValue.increment(result.rpDelta),
                "mapsPlayed" to FieldValue.arrayUnion(result.mapId.name),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isDuel) {
                statUpdates["duelRankPoints"] = nextDuelRp
            }
            if (result.victory) {
                statUpdates["characterWinsMap.${result.characterIdUsed.id}"] = FieldValue.increment(1L)
            }
            result.weaponKills.forEach { (weaponId, count) ->
                if (weaponId.isNotBlank() && count > 0) {
                    statUpdates["weaponKillsMap.$weaponId"] = FieldValue.increment(count.toLong())
                }
            }
            userDocRef.update(statUpdates).await()
            if (result.coinsEarned > 0L) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "coins" to FieldValue.increment(result.coinsEarned.coerceIn(0L, 2000L)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("player_directory").document(uid).update(
                mapOf(
                    "kills" to FieldValue.increment(result.kills.toLong()),
                    "wins" to FieldValue.increment(winInc),
                    "matchesPlayed" to FieldValue.increment(1L),
                    "rankPoints" to FieldValue.increment(result.rpDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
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
