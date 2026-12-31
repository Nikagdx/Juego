package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AppServerConfig
import com.example.data.model.BattlePassTier
import com.example.data.model.BotDifficulty
import com.example.data.model.ChatMessage
import com.example.data.model.ClanInfo
import com.example.data.model.CurrencyTransaction
import com.example.data.model.FriendEntry
import com.example.data.model.GameCatalog
import com.example.data.model.HeroBalanceOverride
import com.example.data.model.MailMessage
import com.example.data.model.MatchInvite
import com.example.data.model.PlayerDirectoryEntry
import com.example.data.model.PlayerRole
import com.example.data.model.ShopItem
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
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

/**
 * CYBERCLUB V3.0 Firestore operations: shop purchases, mail claims, code redemption,
 * unique player rename, avatar sync, friend requests, transactions, hero balance, and global config.
 */
class CyberclubV3Repository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Inicia sesión con Google.")

    private fun DocumentSnapshot.readCurrency(field: String): Long =
        (get(field) as? Number)?.toLong() ?: 0L

    fun formatFirestoreError(error: Throwable?, fallback: String): String {
        val fs = error?.let { err ->
            generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
        }
        return when (fs?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Firebase rechazó la operación (PERMISSION_DENIED): ${fs.localizedMessage ?: "revisa reglas de seguridad o sesión de Google."}"
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Tu sesión de Google expiró. Vuelve a iniciar sesión."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Sin conexión con Firebase. Verifica tu internet e intenta de nuevo."
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Conflicto al guardar en Firebase (${fs.code.name}). Intenta de nuevo."
            else -> error?.message?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    fun observeShopItems(): Flow<List<ShopItem>> = flow {
        requireUid()
        emitAll(
            db.collection("shop_items")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(ShopItem::class.java)
                        .filter { it.itemType != "skin" || it.itemRefId in GameCatalog.VALID_SKIN_IDS }
                    if (remote.isEmpty()) {
                        GameCatalog.defaultShopItems
                    } else {
                        val existingIds = remote.map { it.id }.toSet()
                        remote + GameCatalog.defaultShopItems.filterNot { it.id in existingIds }
                    }
                }
                .catch { emit(GameCatalog.defaultShopItems) }
        )
    }

    fun observeMails(uid: String): Flow<List<MailMessage>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("mails")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(MailMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    fun observeTransactions(uid: String): Flow<List<CurrencyTransaction>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(CurrencyTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    fun observeFriends(uid: String): Flow<List<FriendEntry>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("friends")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { it.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    fun observeHeroBalances(): Flow<Map<String, HeroBalanceOverride>> = flow {
        requireUid()
        emitAll(
            db.collection("hero_balance")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HeroBalanceOverride::class.java)
                        .associateBy { it.characterId.ifBlank { it.id } }
                }
                .catch { emit(emptyMap()) }
        )
    }

    fun observeAppConfig(): Flow<AppServerConfig> = flow {
        requireUid()
        emitAll(
            db.collection("app_config").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppServerConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppServerConfig()
                }
                .catch { emit(AppServerConfig()) }
        )
    }

    suspend fun updateCosmeticSelection(skinId: String, emoteId: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val safeSkin = GameCatalog.normalizeSkinId(skinId)
        db.collection("users").document(uid).update(
            mapOf(
                "selectedSkinId" to safeSkin,
                "selectedEmoteId" to emoteId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateAvatar(base64: String?): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val safe = base64?.takeIf { it.length <= 115_000 }
        db.collection("users").document(uid).update(
            mapOf("avatarBase64" to safe, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("player_directory").document(uid).update(
            mapOf("avatarBase64" to safe, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun changeDisplayName(
        newName: String,
        oldTag: String,
        coinCost: Long,
        diamondCost: Long
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val cleanName = newName.trim()
        require(cleanName.length in 3..20) { "El nombre debe tener entre 3 y 20 caracteres." }
        val lower = cleanName.lowercase()
        require(GameCatalog.offensiveWords.none { lower.contains(it) }) {
            "Ese nombre contiene palabras no permitidas."
        }
        val tagKey = cleanName.replace(Regex("[^A-Za-z0-9_]"), "").uppercase().take(20)
        require(tagKey.length >= 3) { "Usa al menos 3 letras o números." }

        val userRef = db.collection("users").document(uid)
        val dirRef = db.collection("player_directory").document(uid)
        val newTagRef = db.collection("gamer_tags").document(tagKey)
        val oldTagKey = oldTag.replace(Regex("[^A-Za-z0-9_]"), "").uppercase().take(20)
        val txRef = userRef.collection("transactions").document()

        db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            val tagSnap = tx.get(newTagRef)
            if (tagSnap.exists() && tagSnap.getString("userId") != uid) {
                throw IllegalStateException("Ese nombre ya está en uso por otro jugador.")
            }
            val curCoins = userSnap.getLong("coins") ?: 0L
            val curDiamonds = userSnap.getLong("diamonds") ?: 0L
            if (curCoins < coinCost || curDiamonds < diamondCost) {
                throw IllegalStateException("Saldo insuficiente para cambiar el nombre ($coinCost monedas / $diamondCost diamantes).")
            }
            tx.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "gamerTag" to tagKey,
                    "coins" to curCoins - coinCost,
                    "diamonds" to curDiamonds - diamondCost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                dirRef,
                mapOf(
                    "displayName" to cleanName,
                    "gamerTag" to tagKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(newTagRef, mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
            if (oldTagKey.isNotBlank() && oldTagKey != tagKey) {
                val oldRef = db.collection("gamer_tags").document(oldTagKey)
                val oldSnap = tx.get(oldRef)
                if (oldSnap.exists() && oldSnap.getString("userId") == uid) {
                    tx.delete(oldRef)
                }
            }
            if (coinCost > 0L || diamondCost > 0L) {
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "RENAME",
                        "coinsDelta" to -coinCost,
                        "diamondsDelta" to -diamondCost,
                        "description" to "Cambio de nombre a $cleanName",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun purchaseItem(item: ShopItem, payWithDiamonds: Boolean): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val coinCost = if (payWithDiamonds) 0L else item.finalCoinPrice
        val diamondCost = if (payWithDiamonds) item.finalDiamondPrice else 0L
        require(coinCost > 0L || diamondCost > 0L) { "Artículo no disponible con esa moneda." }

        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("transactions").document()
        val shopRef = db.collection("shop_items").document(item.id)

        db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            val serverShop = tx.get(shopRef)
            val realCoinCost = if (serverShop.exists() && !payWithDiamonds) {
                val base = serverShop.getLong("coinPrice") ?: coinCost
                val disc = (serverShop.getLong("discountPct") ?: 0L).coerceIn(0, 90)
                if (base <= 0) 0L else ((base * (100 - disc)) / 100).coerceAtLeast(1)
            } else coinCost
            val realDiamondCost = if (serverShop.exists() && payWithDiamonds) {
                val base = serverShop.getLong("diamondPrice") ?: diamondCost
                val disc = (serverShop.getLong("discountPct") ?: 0L).coerceIn(0, 90)
                if (base <= 0) 0L else ((base * (100 - disc)) / 100).coerceAtLeast(1)
            } else diamondCost

            val curCoins = userSnap.getLong("coins") ?: 0L
            val curDiamonds = userSnap.getLong("diamonds") ?: 0L
            if (curCoins < realCoinCost || curDiamonds < realDiamondCost) {
                throw IllegalStateException("No tienes suficientes ${if (payWithDiamonds) "diamantes" else "monedas"}.")
            }

            val listField = when (item.itemType) {
                "weapon" -> "ownedWeapons"
                "emote" -> "ownedEmotes"
                "accessory" -> "ownedAccessories"
                "character" -> "unlockedCharacters"
                "glider" -> "ownedGliders"
                "backpack" -> "ownedBackpacks"
                "pet" -> "ownedPets"
                "title" -> "unlockedTitles"
                "frame" -> "unlockedFrames"
                else -> "ownedSkins"
            }
            @Suppress("UNCHECKED_CAST")
            val owned = (userSnap.get(listField) as? List<String>)?.toMutableList() ?: mutableListOf()
            if (owned.contains(item.itemRefId)) {
                throw IllegalStateException("Ya posees ${item.name} en tu inventario.")
            }
            owned.add(item.itemRefId)

            tx.update(
                userRef,
                mapOf(
                    "coins" to curCoins - realCoinCost,
                    "diamonds" to curDiamonds - realDiamondCost,
                    listField to owned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "SHOP_PURCHASE",
                    "coinsDelta" to -realCoinCost,
                    "diamondsDelta" to -realDiamondCost,
                    "description" to "Compra: ${item.name}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    suspend fun claimMail(mailId: String): Result<String> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        val mailRef = userRef.collection("mails").document(mailId)
        val txRef = userRef.collection("transactions").document()
        var summary = ""
        db.runTransaction { tx ->
            val mailSnap = tx.get(mailRef)
            if (!mailSnap.exists() || mailSnap.getBoolean("claimed") == true) {
                throw IllegalStateException("Este correo ya fue reclamado.")
            }
            val userSnap = tx.get(userRef)
            val coins = mailSnap.getLong("coins") ?: 0L
            val diamonds = mailSnap.getLong("diamonds") ?: 0L
            val skinId = mailSnap.getString("skinId")
            val emoteId = mailSnap.getString("emoteId")

            val updates = mutableMapOf<String, Any>(
                "coins" to (userSnap.getLong("coins") ?: 0L) + coins,
                "diamonds" to (userSnap.getLong("diamonds") ?: 0L) + diamonds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val validSkin = skinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS }
            if (validSkin != null) updates["ownedSkins"] = FieldValue.arrayUnion(validSkin)
            if (!emoteId.isNullOrBlank()) updates["ownedEmotes"] = FieldValue.arrayUnion(emoteId)

            tx.update(mailRef, mapOf("claimed" to true))
            tx.update(userRef, updates)
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "MAIL_CLAIM",
                    "coinsDelta" to coins,
                    "diamondsDelta" to diamonds,
                    "description" to "Correo: ${mailSnap.getString("title") ?: "Recompensa"}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            summary = "+$coins monedas, +$diamonds diamantes"
        }.await()
        summary
    }

    suspend fun claimAllMails(mails: List<MailMessage>): Result<Int> = runCatchingV3 {
        var count = 0
        for (mail in mails.filter { !it.claimed }) {
            if (claimMail(mail.id).isSuccess) count++
        }
        count
    }

    suspend fun redeemCode(rawCode: String): Result<String> = runCatchingV3 {
        val uid = requireUid()
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        require(code.length in 4..24) { "Ingresa un código válido (4 a 24 caracteres)." }

        val codeRef = db.collection("reward_codes").document(code)
        val redRef = db.collection("code_redemptions").document("${code}_${uid}")
        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("transactions").document()
        var message = ""

        db.runTransaction { tx ->
            val codeSnap = tx.get(codeRef)
            if (!codeSnap.exists()) throw IllegalStateException("El código $code no existe.")
            if (codeSnap.getBoolean("active") != true) throw IllegalStateException("El código está desactivado.")
            val maxUses = codeSnap.getLong("maxUses") ?: 1L
            val usedCount = codeSnap.getLong("usedCount") ?: 0L
            if (usedCount >= maxUses) throw IllegalStateException("El código alcanzó su límite de canjes.")
            if (tx.get(redRef).exists()) throw IllegalStateException("Ya canjeaste este código anteriormente.")

            val userSnap = tx.get(userRef)
            val coins = codeSnap.getLong("coins") ?: 0L
            val diamonds = codeSnap.getLong("diamonds") ?: 0L
            val skinId = codeSnap.getString("skinId")
            val emoteId = codeSnap.getString("emoteId")
            val weaponId = codeSnap.getString("weaponId")

            val updates = mutableMapOf<String, Any>(
                "coins" to (userSnap.getLong("coins") ?: 0L) + coins,
                "diamonds" to (userSnap.getLong("diamonds") ?: 0L) + diamonds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val validSkin = skinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS }
            if (validSkin != null) updates["ownedSkins"] = FieldValue.arrayUnion(validSkin)
            if (!emoteId.isNullOrBlank()) updates["ownedEmotes"] = FieldValue.arrayUnion(emoteId)
            if (!weaponId.isNullOrBlank()) updates["ownedWeapons"] = FieldValue.arrayUnion(weaponId)

            tx.update(codeRef, mapOf("usedCount" to usedCount + 1L))
            tx.set(redRef, mapOf("userId" to uid, "code" to code, "createdAt" to FieldValue.serverTimestamp()))
            tx.update(userRef, updates)
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "REWARD_CODE",
                    "coinsDelta" to coins,
                    "diamondsDelta" to diamonds,
                    "description" to "Código: $code",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val validSkinLabel = skinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS }
            message = "¡Canjeado! +$coins monedas, +$diamonds diamantes" +
                (if (validSkinLabel != null) " · Skin $validSkinLabel" else "")
        }.await()
        message
    }

    data class DiscoverPage(
        val items: List<PlayerDirectoryEntry>,
        val lastSnapshot: DocumentSnapshot?,
        val hasMore: Boolean
    )

    suspend fun searchPlayers(query: String): Result<List<PlayerDirectoryEntry>> =
        discoverPlayersPage(query = query, afterCursor = null, pageSize = 40).map { it.items }

    suspend fun discoverPlayersPage(
        query: String,
        afterCursor: DocumentSnapshot? = null,
        pageSize: Int = 20
    ): Result<DiscoverPage> = runCatchingV3 {
        val uid = requireUid()
        var ref: Query = db.collection("player_directory")
            .orderBy("rankPoints", Query.Direction.DESCENDING)
            .limit(pageSize.toLong().coerceIn(5L, 60L))
        if (afterCursor != null) {
            ref = ref.startAfter(afterCursor)
        }
        val snap = ref.get().await()
        val docs = snap.documents
        val raw = docs.mapNotNull { doc ->
            runCatching {
                doc.toObject(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrNull()
        }
        val q = query.trim().lowercase()
        val filtered = raw.filter { entry ->
            entry.userId.isNotBlank() &&
                entry.userId != uid &&
                !entry.suspended &&
                entry.discoverable &&
                (q.isEmpty() ||
                    entry.displayName.lowercase().contains(q) ||
                    entry.gamerTag.lowercase().contains(q) ||
                    entry.playerCode.lowercase().contains(q))
        }
        DiscoverPage(
            items = filtered,
            lastSnapshot = docs.lastOrNull(),
            hasMore = docs.size >= pageSize
        )
    }

    suspend fun getPublicProfile(targetUid: String): Result<PlayerDirectoryEntry?> = runCatchingV3 {
        requireUid()
        if (targetUid.isBlank()) return@runCatchingV3 null
        val snap = db.collection("player_directory").document(targetUid).get().await()
        if (!snap.exists()) null
        else snap.toObject(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

    suspend fun syncPublicLoadout(
        characterId: String,
        skinId: String,
        weaponId: String,
        level: Long? = null
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val updates = mutableMapOf<String, Any>(
            "selectedCharacterId" to characterId,
            "selectedSkinId" to GameCatalog.normalizeSkinId(skinId),
            "selectedWeaponId" to weaponId,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (level != null && level > 0L) {
            updates["level"] = level
        }
        db.collection("player_directory").document(uid).update(updates).await()
    }

    suspend fun sendFriendRequest(me: UserProfile, target: PlayerDirectoryEntry): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        require(target.userId != uid) { "No puedes agregarte a ti mismo." }
        db.collection("users").document(target.userId).collection("friends").document(uid)
            .set(
                mapOf(
                    "friendUid" to uid,
                    "displayName" to me.displayName,
                    "playerCode" to me.playerCode,
                    "status" to "PENDING",
                    "direction" to "INCOMING",
                    "avatarBase64" to me.avatarBase64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        db.collection("users").document(uid).collection("friends").document(target.userId)
            .set(
                mapOf(
                    "friendUid" to target.userId,
                    "displayName" to target.displayName,
                    "playerCode" to target.playerCode,
                    "status" to "PENDING",
                    "direction" to "OUTGOING",
                    "avatarBase64" to target.avatarBase64,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun acceptFriendRequest(friendUid: String, me: UserProfile? = null): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        db.collection("users").document(uid).collection("friends").document(friendUid)
            .update(mapOf("status" to "ACCEPTED", "direction" to "")).await()
        // Notify sender via invites collection so both sides sync to ACCEPTED without changing rules
        if (me != null) {
            runCatching {
                sendMatchInvite(
                    me = me,
                    targetUid = friendUid,
                    mode = com.example.data.model.GameMode.BATTLE_ROYALE.name,
                    teamSize = com.example.data.model.BrTeamSize.DUO.id,
                    status = "FRIEND_ACCEPTED"
                )
            }
        }
    }

    suspend fun finalizeFriendAcceptedBySignal(friendUid: String, inviteId: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        runCatching {
            db.collection("users").document(uid).collection("friends").document(friendUid)
                .update(mapOf("status" to "ACCEPTED", "direction" to "")).await()
        }
        if (inviteId.isNotBlank()) {
            runCatching {
                db.collection("users").document(uid).collection("invites").document(inviteId).delete().await()
            }
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        db.collection("users").document(uid).collection("friends").document(friendUid).delete().await()
    }

    // --- OWNER PANEL V3.0 ACTIONS ---

    suspend fun sendMail(
        actor: UserProfile,
        targetUid: String?,
        title: String,
        body: String,
        coins: Long,
        diamonds: Long,
        skinId: String?
    ): Result<Int> = runCatchingV3 {
        val actorUid = requireUid()
        val targets = if (targetUid.isNullOrBlank()) {
            db.collection("player_directory").limit(100).get().await().documents.map { it.id }
        } else listOf(targetUid)
        var sent = 0
        for (uid in targets) {
            val mailId = "mail_" + UUID.randomUUID().toString().replace("-", "").take(10)
            val data = mapOf(
                "title" to title.trim().take(80),
                "body" to body.trim().take(400),
                "senderName" to actor.displayName.take(40).ifBlank { "OWNER" },
                "coins" to coins.coerceIn(0, 1_000_000),
                "diamonds" to diamonds.coerceIn(0, 100_000),
                "skinId" to skinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS },
                "expiresAtLabel" to "30 días",
                "claimed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("mails").document(mailId).set(data).await()
            sent++
        }
        writeAudit(actorUid, actor, "SEND_MAIL", targetUid ?: "GLOBAL", targetUid ?: "TODOS", "$title ($coins C / $diamonds D)")
        sent
    }

    suspend fun upsertShopItem(actor: UserProfile, item: ShopItem): Result<Unit> = runCatchingV3 {
        val actorUid = requireUid()
        val docId = item.id.ifBlank { "shop_" + UUID.randomUUID().toString().replace("-", "").take(8) }
        db.collection("shop_items").document(docId).set(
            mapOf(
                "name" to item.name.trim().take(48),
                "description" to item.description.trim().take(160),
                "category" to item.category,
                "rarity" to item.rarity,
                "itemRefId" to item.itemRefId,
                "itemType" to item.itemType,
                "coinPrice" to item.coinPrice.coerceIn(0, 1_000_000),
                "diamondPrice" to item.diamondPrice.coerceIn(0, 100_000),
                "discountPct" to item.discountPct.coerceIn(0, 90),
                "active" to item.active
            )
        ).await()
        writeAudit(actorUid, actor, "UPSERT_SHOP_ITEM", docId, item.name, "${item.coinPrice}C / ${item.diamondPrice}D")
    }

    suspend fun updateHeroBalance(
        actor: UserProfile,
        characterId: String,
        primaryCdScale: Double,
        secondaryCdScale: Double,
        ultimateCdScale: Double,
        damageScale: Double
    ): Result<Unit> = runCatchingV3 {
        val actorUid = requireUid()
        db.collection("hero_balance").document(characterId).set(
            mapOf(
                "characterId" to characterId,
                "primaryCooldownScale" to primaryCdScale.coerceIn(0.5, 2.0),
                "secondaryCooldownScale" to secondaryCdScale.coerceIn(0.5, 2.0),
                "ultimateCooldownScale" to ultimateCdScale.coerceIn(0.5, 2.0),
                "damageScale" to damageScale.coerceIn(0.5, 1.8),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAudit(actorUid, actor, "BALANCE_HERO", characterId, characterId, "CD x$primaryCdScale · DMG x$damageScale")
    }

    suspend fun updateAppConfig(actor: UserProfile, cfg: AppServerConfig): Result<Unit> = runCatchingV3 {
        val actorUid = requireUid()
        db.collection("app_config").document("global").set(
            mapOf(
                "renameCostCoins" to cfg.renameCostCoins.coerceIn(0, 50_000),
                "renameCostDiamonds" to cfg.renameCostDiamonds.coerceIn(0, 5_000),
                "maintenanceMode" to cfg.maintenanceMode,
                "announcement" to cfg.announcement.trim().take(160),
                "defaultBotDifficulty" to BotDifficulty.fromRaw(cfg.defaultBotDifficulty).id,
                "botAccuracyScale" to cfg.botAccuracyScale.coerceIn(0.3, 1.6),
                "botReactionScale" to cfg.botReactionScale.coerceIn(0.4, 2.0),
                "enabledMaps" to cfg.enabledMaps.ifEmpty { listOf("NEON_CITY", "BLACK_FACTORY", "CYBER_ARENA") },
                "lobbyMusicTrack" to cfg.lobbyMusicTrack,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAudit(actorUid, actor, "UPDATE_CONFIG", "global", "GLOBAL", "Bot ${cfg.defaultBotDifficulty} · Rename ${cfg.renameCostCoins}C")
    }

    suspend fun setPlayerRole(actor: UserProfile, targetUid: String, targetName: String, role: PlayerRole): Result<Unit> = runCatchingV3 {
        val actorUid = requireUid()
        if (targetUid == actorUid) {
            throw IllegalStateException("No puedes cambiar tu propio rol desde Jugadores.")
        }
        val targetSnap = db.collection("users").document(targetUid).get().await()
        val targetIsPermanent = targetSnap.getBoolean("permanentOwner") == true ||
            runCatching { db.collection("owner_registry").document(targetUid).get().await().exists() }.getOrDefault(false)
        val targetCurrentRole = PlayerRole.fromRaw(targetSnap.getString("role"))
        val targetStaffRole = runCatching {
            db.collection("staff_roles").document(targetUid).get().await().getString("role")
        }.getOrNull()

        if (targetIsPermanent || targetCurrentRole == PlayerRole.OWNER || targetStaffRole == PlayerRole.OWNER.id) {
            throw IllegalStateException("El rol de un OWNER está protegido y no se puede cambiar desde Jugadores.")
        }

        db.collection("users").document(targetUid).update(
            mapOf("role" to role.id, "displayRole" to role.id, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("player_directory").document(targetUid).update(
            mapOf("role" to role.id, "displayRole" to role.id, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        if (role == PlayerRole.ADMIN || role == PlayerRole.OWNER) {
            db.collection("staff_roles").document(targetUid).set(
                mapOf("role" to role.id, "assignedBy" to actorUid, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        } else {
            db.collection("staff_roles").document(targetUid).delete().await()
        }
        writeAudit(actorUid, actor, "SET_ROLE", targetUid, targetName, "Rol -> ${role.id}")
    }

    suspend fun setOwnDisplayRole(actor: UserProfile, displayRole: PlayerRole): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val visualUpdates = mapOf(
            "displayRole" to displayRole.id,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(visualUpdates).await()
        db.collection("player_directory").document(uid).update(visualUpdates).await()
        writeAudit(uid, actor, "SWITCH_DISPLAY_ROLE", uid, actor.displayName, "Rol visual: ${displayRole.id} · Rol real y permisos intactos")
    }

    // --- V4.0 LOADOUT / BATTLE PASS / DAILY / ACHIEVEMENTS / CLANS / CHAT / LEADERBOARD ---

    suspend fun updateBrLoadout(gliderId: String, backpackId: String, attachments: List<String>): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "selectedGliderId" to gliderId,
                "selectedBackpackId" to backpackId,
                "equippedAttachments" to attachments.distinct().take(5),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun claimDailyReward(todayKey: String, streak: Long): Result<String> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        val coins = 120L + (streak.coerceIn(1, 7) * 35L)
        val diamonds = if (streak % 7L == 0L) 30L else 5L
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            if (snap.getString("lastDailyClaimDay") == todayKey) {
                throw IllegalStateException("Ya reclamaste la recompensa diaria de hoy.")
            }
            val nextStreak = if (snap.getString("lastDailyClaimDay").isNullOrBlank()) 1L else (snap.getLong("loginStreak") ?: 0L) + 1L
            tx.update(
                userRef,
                mapOf(
                    "coins" to (snap.getLong("coins") ?: 0L) + coins,
                    "diamonds" to (snap.getLong("diamonds") ?: 0L) + diamonds,
                    "loginStreak" to nextStreak,
                    "lastDailyClaimDay" to todayKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        "+$coins monedas · +$diamonds diamantes"
    }

    suspend fun spendDiamondsForRoyale(
        diamondCost: Long,
        prizeSummary: String,
        wonPrizeIds: List<String> = emptyList(),
        grantedTier5Updates: Map<String, List<String>> = emptyMap(),
        grantedTier4Updates: Map<String, List<String>> = emptyMap(),
        bonusCoins: Long = 0L,
        bonusDiamonds: Long = 0L
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        val safeBonusCoins = bonusCoins.coerceIn(0L, 5000L)
        val netCost = (diamondCost - bonusDiamonds).coerceAtLeast(1L)
        require(netCost <= 500L) { "Gasto de diamantes fuera de límite por giro ($netCost)." }

        var deductedNetDiamonds = 0L
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            if (!snap.exists()) {
                throw IllegalStateException("Tu perfil aún no existe en Firebase. Espera unos segundos o reinicia sesión.")
            }
            val diamonds = snap.readCurrency("diamonds")
            val coins = snap.readCurrency("coins")
            if (diamonds < diamondCost) {
                throw IllegalStateException("Diamantes insuficientes en Firebase ($diamonds ◆ < $diamondCost ◆).")
            }
            val newDiamonds = (diamonds - netCost).coerceAtLeast(0L)
            if (newDiamonds >= diamonds) {
                throw IllegalStateException("El saldo resultante de diamantes no es válido para las reglas de seguridad.")
            }
            deductedNetDiamonds = diamonds - newDiamonds

            val existingWon = (snap.get("royaleWonIds") as? List<*>)
                ?.mapNotNull { it as? String }
                .orEmpty()
            val mergedWon = (existingWon + wonPrizeIds).distinct().takeLast(100)

            val updates = mutableMapOf<String, Any>(
                "diamonds" to newDiamonds,
                "coins" to (coins + safeBonusCoins).coerceAtLeast(0L),
                "royaleWonIds" to mergedWon,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            grantedTier5Updates.forEach { (field, newItems) ->
                if (field in ROYALE_TIER5_LIST_FIELDS && newItems.isNotEmpty()) {
                    val rawExisting = (snap.get(field) as? List<*>)?.mapNotNull { it as? String }
                    val baseList = rawExisting ?: royaleDefaultListForField(field)
                    val merged = (baseList + newItems).distinct().takeLast(royaleListLimitForField(field))
                    if (merged != rawExisting) {
                        updates[field] = merged
                    }
                }
            }
            tx.update(userRef, updates)

            val txRef = userRef.collection("transactions").document()
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "ROYALE_SPIN",
                    "description" to prizeSummary.take(80),
                    "coinsDelta" to safeBonusCoins,
                    "diamondsDelta" to -deductedNetDiamonds,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        if (grantedTier4Updates.any { it.key in ROYALE_TIER4_LIST_FIELDS && it.value.isNotEmpty() }) {
            try {
                db.runTransaction { tx ->
                    val snap = tx.get(userRef)
                    if (!snap.exists()) {
                        throw IllegalStateException("No se encontró el perfil para guardar armas/skins del premio.")
                    }
                    val updates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    var hasChanges = false
                    grantedTier4Updates.forEach { (field, newItems) ->
                        if (field in ROYALE_TIER4_LIST_FIELDS && newItems.isNotEmpty()) {
                            val rawExisting = (snap.get(field) as? List<*>)?.mapNotNull { it as? String }
                            val baseList = rawExisting ?: royaleDefaultListForField(field)
                            val merged = (baseList + newItems).distinct().takeLast(royaleListLimitForField(field))
                            if (merged != rawExisting) {
                                updates[field] = merged
                                hasChanges = true
                            }
                        }
                    }
                    if (hasChanges) {
                        tx.update(userRef, updates)
                    }
                }.await()
            } catch (t4Err: Exception) {
                if (t4Err is CancellationException) throw t4Err
                runCatching {
                    if (deductedNetDiamonds > 0L) {
                        db.runTransaction { tx ->
                            val snap = tx.get(userRef)
                            if (snap.exists()) {
                                val curDiamonds = snap.readCurrency("diamonds")
                                tx.update(
                                    userRef,
                                    mapOf(
                                        "diamonds" to (curDiamonds + deductedNetDiamonds).coerceAtMost(9_999_999L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }.await()
                    }
                    if (safeBonusCoins > 0L) {
                        db.runTransaction { tx ->
                            val snap = tx.get(userRef)
                            if (snap.exists()) {
                                val curCoins = snap.readCurrency("coins")
                                if (curCoins > 0L) {
                                    tx.update(
                                        userRef,
                                        mapOf(
                                            "coins" to (curCoins - safeBonusCoins).coerceAtLeast(0L),
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                            }
                        }.await()
                    }
                    if (wonPrizeIds.isNotEmpty()) {
                        saveRoyaleProgress(bannerId = "", excludedIds = null, clearBannerPrizeIds = wonPrizeIds)
                    }
                }
                throw t4Err
            }
        }
    }

    private fun royaleDefaultListForField(field: String): List<String> = when (field) {
        "ownedWeapons" -> listOf("pulse_pistol", "volt_smg", "cyber_ar", "plasma_shotgun", "neon_sniper", "neon_katana", "emp_grenade")
        "ownedSkins" -> listOf(GameCatalog.DEFAULT_SKIN_ID)
        "ownedEmotes" -> listOf("wave_neon")
        "ownedGliders" -> listOf("glider_cyber")
        "ownedBackpacks" -> listOf("pack_basic")
        "ownedPets" -> listOf("pet_kitsune")
        "unlockedFrames" -> listOf("frame_neon_cyan")
        else -> emptyList()
    }

    private fun royaleListLimitForField(field: String): Int = when (field) {
        "ownedSkins" -> 150
        "ownedEmotes" -> 100
        "ownedPets" -> 40
        else -> 60
    }

    private companion object {
        val ROYALE_TIER5_LIST_FIELDS = setOf(
            "ownedEmotes", "ownedAccessories", "ownedGliders", "ownedBackpacks", "ownedPets", "unlockedFrames"
        )
        val ROYALE_TIER4_LIST_FIELDS = setOf("ownedWeapons", "ownedSkins")
    }

    suspend fun saveRoyaleProgress(
        bannerId: String,
        excludedIds: List<String>? = null,
        clearBannerPrizeIds: List<String>? = null
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            if (!snap.exists()) {
                throw IllegalStateException("Tu perfil aún no existe en Firebase.")
            }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (excludedIds != null) {
                val rawMap = snap.get("royaleExcludedByBanner") as? Map<*, *>
                val nextExcluded = mutableMapOf<String, List<String>>()
                rawMap?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val list = (v as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                    nextExcluded[key] = list.distinct().take(4)
                }
                if (excludedIds.isEmpty()) {
                    nextExcluded.remove(bannerId)
                } else {
                    nextExcluded[bannerId] = excludedIds.distinct().take(2)
                }
                updates["royaleExcludedByBanner"] = nextExcluded
            }
            if (clearBannerPrizeIds != null) {
                val existingWon = (snap.get("royaleWonIds") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val removeSet = clearBannerPrizeIds.toSet()
                updates["royaleWonIds"] = existingWon.filterNot { it in removeSet }
            }
            tx.update(userRef, updates)
        }.await()
    }

    suspend fun giftShopItem(
        itemName: String,
        recipientUid: String,
        cost: Long,
        payWithDiamonds: Boolean
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            val coins = snap.getLong("coins") ?: 0L
            val diamonds = snap.getLong("diamonds") ?: 0L
            if (payWithDiamonds) {
                if (diamonds < cost) throw IllegalStateException("No tienes suficientes diamantes ($cost).")
                tx.update(
                    userRef,
                    mapOf(
                        "diamonds" to (diamonds - cost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                if (coins < cost) throw IllegalStateException("No tienes suficientes monedas ($cost).")
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins - cost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val txRef = userRef.collection("transactions").document()
            tx.set(
                txRef,
                mapOf(
                    "type" to "GIFT_SENT",
                    "description" to "Regalo enviado a $recipientUid: $itemName".take(80),
                    "coinsDelta" to if (payWithDiamonds) 0L else -cost,
                    "diamondsDelta" to if (payWithDiamonds) -cost else 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    suspend fun unlockBattlePassPremium(diamondCost: Long = 499L): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            if (snap.getBoolean("battlePassPremium") == true) throw IllegalStateException("Ya tienes el Pase Premium.")
            val diamonds = snap.getLong("diamonds") ?: 0L
            if (diamonds < diamondCost) throw IllegalStateException("Necesitas $diamondCost diamantes.")
            tx.update(
                userRef,
                mapOf(
                    "diamonds" to diamonds - diamondCost,
                    "battlePassPremium" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    suspend fun claimBattlePassTier(tier: BattlePassTier, isPremium: Boolean): Result<String> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        val field = if (isPremium) "claimedPremiumTiers" else "claimedFreeTiers"
        var summary = ""
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            val bpXp = snap.getLong("battlePassXp") ?: 0L
            val bpLvl = (1 + (bpXp / 1500L)).toInt()
            if (bpLvl < tier.level) throw IllegalStateException("Alcanza nivel ${tier.level} del Pase.")
            if (isPremium && snap.getBoolean("battlePassPremium") != true) {
                throw IllegalStateException("Desbloquea el Pase Premium primero.")
            }
            @Suppress("UNCHECKED_CAST")
            val claimed = (snap.get(field) as? List<Long>)?.toMutableList() ?: mutableListOf()
            if (tier.level.toLong() in claimed) throw IllegalStateException("Nivel ya reclamado.")
            claimed.add(tier.level.toLong())

            val coins = if (isPremium) tier.premiumCoins else tier.freeCoins
            val diamonds = if (isPremium) tier.premiumDiamonds else tier.freeDiamonds
            val updates = mutableMapOf<String, Any>(
                field to claimed,
                "coins" to (snap.getLong("coins") ?: 0L) + coins,
                "diamonds" to (snap.getLong("diamonds") ?: 0L) + diamonds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isPremium) {
                tier.premiumSkinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS }?.let {
                    updates["ownedSkins"] = FieldValue.arrayUnion(it)
                }
                tier.premiumGliderId?.let { updates["ownedGliders"] = FieldValue.arrayUnion(it) }
                tier.premiumEmoteId?.let { updates["ownedEmotes"] = FieldValue.arrayUnion(it) }
                summary = "Nivel ${tier.level} Premium: ${tier.premiumLabel}"
            } else {
                tier.freeSkinId?.takeIf { it in GameCatalog.VALID_SKIN_IDS }?.let {
                    updates["ownedSkins"] = FieldValue.arrayUnion(it)
                }
                summary = "Nivel ${tier.level} Gratis: ${tier.freeLabel}"
            }
            tx.update(userRef, updates)
        }.await()
        summary
    }

    suspend fun claimAchievement(
        achId: String,
        coins: Long,
        diamonds: Long,
        rewardTitleId: String? = null,
        rewardFrameId: String? = null
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            @Suppress("UNCHECKED_CAST")
            val claimed = (snap.get("claimedAchievements") as? List<String>)?.toMutableList() ?: mutableListOf()
            if (achId in claimed) throw IllegalStateException("Logro ya reclamado.")
            claimed.add(achId)
            val updates = mutableMapOf<String, Any>(
                "claimedAchievements" to claimed,
                "coins" to (snap.getLong("coins") ?: 0L) + coins,
                "diamonds" to (snap.getLong("diamonds") ?: 0L) + diamonds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!rewardTitleId.isNullOrBlank()) {
                updates["unlockedTitles"] = FieldValue.arrayUnion(rewardTitleId)
            }
            if (!rewardFrameId.isNullOrBlank()) {
                updates["unlockedFrames"] = FieldValue.arrayUnion(rewardFrameId)
            }
            tx.update(userRef, updates)
        }.await()
    }

    suspend fun claimMission(
        missionId: String,
        coins: Long,
        diamonds: Long,
        xp: Long
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val snap = tx.get(userRef)
            @Suppress("UNCHECKED_CAST")
            val claimed = (snap.get("claimedMissions") as? List<String>)?.toMutableList() ?: mutableListOf()
            if (missionId in claimed) throw IllegalStateException("Misión ya reclamada.")
            claimed.add(missionId)
            val curCoins = snap.getLong("coins") ?: 0L
            val curDiamonds = snap.getLong("diamonds") ?: 0L
            val curXp = snap.getLong("battlePassXp") ?: 0L
            tx.update(
                userRef,
                mapOf(
                    "claimedMissions" to claimed,
                    "coins" to curCoins + coins,
                    "diamonds" to curDiamonds + diamonds,
                    "battlePassXp" to curXp + xp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    suspend fun updateMissionResetState(claimed: List<String>, dayKey: String, weekKey: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "claimedMissions" to claimed,
                "missionResetDay" to dayKey,
                "missionResetWeek" to weekKey,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateEvolutionProfile(
        petId: String,
        titleId: String,
        frameId: String,
        showcaseSkins: List<String>
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "selectedPetId" to petId,
                "selectedTitleId" to titleId,
                "selectedFrameId" to frameId,
                "showcaseSkins" to showcaseSkins.filter { it in GameCatalog.VALID_SKIN_IDS }.distinct().take(3),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun recordTournamentRoundWin(
        coins: Long,
        diamonds: Long,
        xp: Long,
        isFinalChampion: Boolean
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        // Tier 2 stats/xp
        val statUpdates = mutableMapOf<String, Any>(
            "xp" to FieldValue.increment(xp.coerceAtLeast(0L)),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isFinalChampion) {
            statUpdates["tournamentsWon"] = FieldValue.increment(1L)
        }
        userRef.update(statUpdates).await()

        // Tier 4 reward claim
        val rewardUpdates = mutableMapOf<String, Any>(
            "coins" to FieldValue.increment(coins.coerceIn(0L, 50_000L)),
            "diamonds" to FieldValue.increment(diamonds.coerceIn(0L, 5_000L)),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isFinalChampion) {
            rewardUpdates["unlockedTitles"] = FieldValue.arrayUnion("title_champion")
            rewardUpdates["unlockedFrames"] = FieldValue.arrayUnion("frame_starlight")
        }
        userRef.update(rewardUpdates).await()
    }

    suspend fun loadLeaderboard(): Result<List<PlayerDirectoryEntry>> = runCatchingV3 {
        requireUid()
        val snap = db.collection("player_directory").limit(80).get().await()
        snap.toObjects(PlayerDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.rankPoints }
    }

    fun observeClans(): Flow<List<ClanInfo>> = flow {
        requireUid()
        emitAll(
            db.collection("clans").limit(40).snapshots()
                .map { it.toObjects(ClanInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createClan(me: UserProfile, name: String, tag: String, desc: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val cleanName = name.trim().take(28)
        val cleanTag = tag.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(5)
        require(cleanName.length >= 3 && cleanTag.length >= 2) { "Nombre (3+) y etiqueta (2-5) requeridos." }
        val id = "clan_" + UUID.randomUUID().toString().replace("-", "").take(10)
        db.collection("clans").document(id).set(
            mapOf(
                "name" to cleanName,
                "tag" to cleanTag,
                "description" to desc.trim().take(120),
                "leaderUid" to uid,
                "leaderName" to me.displayName,
                "memberUids" to listOf(uid),
                "totalWins" to me.wins,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("users").document(uid).update(
            mapOf("clanId" to id, "clanName" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("player_directory").document(uid).update(
            mapOf("clanName" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun joinClan(clan: ClanInfo): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        db.collection("clans").document(clan.id).update(
            mapOf("memberUids" to FieldValue.arrayUnion(uid))
        ).await()
        db.collection("users").document(uid).update(
            mapOf("clanId" to clan.id, "clanName" to clan.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("player_directory").document(uid).update(
            mapOf("clanName" to clan.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun leaveClan(clanId: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        if (clanId.isNotBlank()) {
            db.collection("clans").document(clanId).update(
                mapOf("memberUids" to FieldValue.arrayRemove(uid))
            ).await()
        }
        db.collection("users").document(uid).update(
            mapOf("clanId" to "", "clanName" to "", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("player_directory").document(uid).update(
            mapOf("clanName" to "", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    fun observeChat(channel: String): Flow<List<ChatMessage>> = flow {
        requireUid()
        emitAll(
            db.collection("chat_messages")
                .whereEqualTo("channel", channel)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun sendChat(me: UserProfile, channel: String, text: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val clean = text.trim().take(200)
        require(clean.isNotEmpty())
        val id = "msg_" + UUID.randomUUID().toString().replace("-", "").take(12)
        db.collection("chat_messages").document(id).set(
            mapOf(
                "channel" to channel,
                "senderUid" to uid,
                "senderName" to me.displayName,
                "senderDisplayRole" to me.displayRoleEnum.id,
                "senderBadges" to me.badges,
                "text" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeInvites(uid: String): Flow<List<MatchInvite>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("invites")
                .limit(20)
                .snapshots()
                .map { it.toObjects(MatchInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun sendMatchInvite(
        me: UserProfile,
        targetUid: String,
        mode: String,
        teamSize: String,
        status: String = "PENDING"
    ): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        val id = "inv_" + UUID.randomUUID().toString().replace("-", "").take(10)
        db.collection("users").document(targetUid).collection("invites").document(id).set(
            mapOf(
                "fromUid" to uid,
                "fromName" to me.displayName,
                "mode" to mode,
                "teamSize" to teamSize,
                "status" to status,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun acceptMatchInvite(me: UserProfile, invite: MatchInvite): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        if (invite.id.isNotBlank()) {
            db.collection("users").document(uid).collection("invites").document(invite.id).delete().await()
        }
        if (invite.fromUid.isNotBlank() && invite.fromUid != uid) {
            val confirmId = "duo_" + UUID.randomUUID().toString().replace("-", "").take(10)
            db.collection("users").document(invite.fromUid).collection("invites").document(confirmId).set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to me.displayName,
                    "mode" to invite.mode,
                    "teamSize" to "DUO",
                    "status" to "PARTNER_JOINED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun declineMatchInvite(inviteId: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        if (inviteId.isNotBlank()) {
            db.collection("users").document(uid).collection("invites").document(inviteId).delete().await()
        }
    }

    suspend fun leaveDuoPartner(me: UserProfile, partnerUid: String): Result<Unit> = runCatchingV3 {
        val uid = requireUid()
        if (partnerUid.isNotBlank() && partnerUid != uid) {
            val leaveId = "bye_" + UUID.randomUUID().toString().replace("-", "").take(10)
            db.collection("users").document(partnerUid).collection("invites").document(leaveId).set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to me.displayName,
                    "mode" to "BATTLE_ROYALE",
                    "teamSize" to "DUO",
                    "status" to "PARTNER_LEFT",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun writeAudit(
        actorUid: String,
        actor: UserProfile,
        action: String,
        targetUid: String,
        targetName: String,
        details: String
    ) {
        val logId = "log_" + UUID.randomUUID().toString().replace("-", "").take(14)
        db.collection("admin_audit_logs").document(logId).set(
            mapOf(
                "actorUid" to actorUid,
                "actorName" to actor.displayName.take(40).ifBlank { "Staff" },
                "actorRole" to if (actor.permanentOwner || actor.roleEnum == PlayerRole.OWNER) "OWNER" else "ADMIN",
                "action" to action.take(48),
                "targetUid" to targetUid.take(128),
                "targetName" to targetName.take(48),
                "details" to details.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun <T> runCatchingV3(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
