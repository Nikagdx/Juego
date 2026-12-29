package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.CharacterId
import com.example.data.model.CurrencyTransaction
import com.example.data.model.EvolutionCatalog
import com.example.data.model.FriendEntry
import com.example.data.model.GameCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.UserProfile
import com.example.game.Cyber3DLobbyView
import com.example.game.Cyber3DWeaponPreview
import com.example.ui.common.ActionGuard
import com.example.ui.components.CurrencyPill
import com.example.ui.theme.AccentPurple9333
import com.example.ui.theme.AccentPurpleA855
import com.example.ui.theme.CtaYellowClean
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSurfaceDark
import com.example.ui.theme.MatteSurfaceSolid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

data class GiftItemRequest(
    val itemId: String,
    val recipientUid: String,
    val cost: Long,
    val currency: String // "COINS" or "DIAMONDS"
)

private enum class CyberShopSection(val label: String) {
    FEATURED("Destacados"),
    DAILY_OFFER("Oferta del día"),
    ITEMS("Objeto"),
    OUTFITS("Ropa"),
    COLLECTION("Colección"),
    WEAPONS("Armas"),
    PRESET("Preset")
}

private enum class ShopViewMode {
    STORE,
    ROYALE,
    HISTORY
}

data class ShopIconSpec(
    @DrawableRes val iconRes: Int,
    val tint: Color,
    val badgeBg: Color,
    val label: String
)

private val CATEGORY_FALLBACK_ICONS: Map<String, ShopIconSpec> = mapOf(
    "skin" to ShopIconSpec(R.drawable.ic_shop_skin_kami, Color(0xFFA855F7), Color(0xFF1F1630), "SKIN"),
    "character" to ShopIconSpec(R.drawable.ic_shop_skin_ryu, Color(0xFF00E5FF), Color(0xFF11222B), "AGENTE"),
    "weapon" to ShopIconSpec(R.drawable.ic_weapon_rifle, Color(0xFFFACC15), Color(0xFF262010), "ARMA"),
    "glider" to ShopIconSpec(R.drawable.ic_shop_glider, Color(0xFF60A5FA), Color(0xFF131D2C), "ALA"),
    "backpack" to ShopIconSpec(R.drawable.ic_shop_backpack, Color(0xFF38BDF8), Color(0xFF10222E), "MOCHILA"),
    "crate" to ShopIconSpec(R.drawable.ic_shop_crate, Color(0xFFF59E0B), Color(0xFF261C10), "CAJA"),
    "token" to ShopIconSpec(R.drawable.ic_shop_token, Color(0xFFC084FC), Color(0xFF211630), "TOKEN"),
    "emote" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFF34D399), Color(0xFF10251D), "EMOTE"),
    "pet" to ShopIconSpec(R.drawable.ic_shop_pet_kitsune, Color(0xFFF472B6), Color(0xFF291423), "MASCOTA"),
    "bundle" to ShopIconSpec(R.drawable.ic_shop_crate, Color(0xFFFACC15), Color(0xFF282012), "PACK"),
    "offer" to ShopIconSpec(R.drawable.ic_shop_token, Color(0xFFFB923C), Color(0xFF2A1B11), "OFERTA"),
    "effect" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFF22D3EE), Color(0xFF10242A), "EFECTO"),
    "accessory" to ShopIconSpec(R.drawable.ic_shop_item_default, Color(0xFF93C5FD), Color(0xFF151E2E), "OBJETO")
)

private val ITEM_ICONS: Map<String, ShopIconSpec> = mapOf(
    // Skins / Agentes (Ryu, Kami, Vex Titan, Nyx Drone + catálogo real)
    "kael_ronin" to ShopIconSpec(R.drawable.ic_shop_skin_ryu, Color(0xFF00E5FF), Color(0xFF10232B), "RYU"),
    "ryu_cyber" to ShopIconSpec(R.drawable.ic_shop_skin_ryu, Color(0xFF00E5FF), Color(0xFF10232B), "RYU"),
    "nova_valkyrie" to ShopIconSpec(R.drawable.ic_shop_skin_kami, Color(0xFF38BDF8), Color(0xFF112030), "KAMI"),
    "shop_nova_valkyrie" to ShopIconSpec(R.drawable.ic_shop_skin_kami, Color(0xFF38BDF8), Color(0xFF112030), "KAMI"),
    "fb_nova_valkyrie" to ShopIconSpec(R.drawable.ic_shop_skin_kami, Color(0xFF38BDF8), Color(0xFF112030), "KAMI"),
    "kami_neon" to ShopIconSpec(R.drawable.ic_shop_skin_kami, Color(0xFF38BDF8), Color(0xFF112030), "KAMI"),
    "lyra_archmage" to ShopIconSpec(R.drawable.ic_shop_skin_vex, Color(0xFFA855F7), Color(0xFF211632), "VEX"),
    "shop_lyra_archmage" to ShopIconSpec(R.drawable.ic_shop_skin_vex, Color(0xFFA855F7), Color(0xFF211632), "VEX"),
    "vex_titan" to ShopIconSpec(R.drawable.ic_shop_skin_vex, Color(0xFFA855F7), Color(0xFF211632), "VEX"),
    "shade_demon" to ShopIconSpec(R.drawable.ic_shop_skin_nyx, Color(0xFFFB7185), Color(0xFF2A141D), "NYX"),
    "shop_shade_demon" to ShopIconSpec(R.drawable.ic_shop_skin_nyx, Color(0xFFFB7185), Color(0xFF2A141D), "NYX"),
    "nyx_drone" to ShopIconSpec(R.drawable.ic_shop_skin_nyx, Color(0xFFFB7185), Color(0xFF2A141D), "NYX"),
    // Armas (siluetas tácticas detalladas)
    "cyber_ar" to ShopIconSpec(R.drawable.ic_weapon_rifle, Color(0xFFFACC15), Color(0xFF262010), "RIFLE"),
    "fb_cyber_ar" to ShopIconSpec(R.drawable.ic_weapon_rifle, Color(0xFFFACC15), Color(0xFF262010), "RIFLE"),
    "rifle_dragon" to ShopIconSpec(R.drawable.ic_weapon_rifle, Color(0xFFFB923C), Color(0xFF2A1910), "DRAGÓN"),
    "rail_nova" to ShopIconSpec(R.drawable.ic_weapon_railgun, Color(0xFF22D3EE), Color(0xFF10242A), "RAIL"),
    "shop_rail_nova" to ShopIconSpec(R.drawable.ic_weapon_railgun, Color(0xFF22D3EE), Color(0xFF10242A), "RAIL"),
    "sniper_glacial" to ShopIconSpec(R.drawable.ic_weapon_sniper, Color(0xFF7DD3FC), Color(0xFF102230), "SNIPER"),
    "neon_sniper" to ShopIconSpec(R.drawable.ic_weapon_sniper, Color(0xFF7DD3FC), Color(0xFF102230), "SNIPER"),
    "volt_smg" to ShopIconSpec(R.drawable.ic_weapon_smg, Color(0xFFA855F7), Color(0xFF201531), "SMG"),
    "plasma_shotgun" to ShopIconSpec(R.drawable.ic_weapon_shotgun, Color(0xFFFB7185), Color(0xFF2A1419), "ESCOPETA"),
    "pulse_pistol" to ShopIconSpec(R.drawable.ic_weapon_pistol, Color(0xFF38BDF8), Color(0xFF112030), "PISTOLA"),
    "neon_katana" to ShopIconSpec(R.drawable.ic_weapon_katana, Color(0xFF00E5FF), Color(0xFF10232B), "KATANA"),
    "emp_grenade" to ShopIconSpec(R.drawable.ic_weapon_grenade, Color(0xFFFB923C), Color(0xFF2A1910), "EMP"),
    // Planeadores y mochilas
    "glider_gold" to ShopIconSpec(R.drawable.ic_shop_glider, Color(0xFFFACC15), Color(0xFF262010), "ÁUREO"),
    "shop_glider_gold" to ShopIconSpec(R.drawable.ic_shop_glider, Color(0xFFFACC15), Color(0xFF262010), "ÁUREO"),
    "glider_flame" to ShopIconSpec(R.drawable.ic_shop_glider_flame, Color(0xFFFB7185), Color(0xFF2B1419), "FÉNIX"),
    "shop_glider_flame" to ShopIconSpec(R.drawable.ic_shop_glider_flame, Color(0xFFFB7185), Color(0xFF2B1419), "FÉNIX"),
    "pack_holo" to ShopIconSpec(R.drawable.ic_shop_backpack, Color(0xFF60A5FA), Color(0xFF122030), "HOLO"),
    "shop_pack_holo" to ShopIconSpec(R.drawable.ic_shop_backpack, Color(0xFF60A5FA), Color(0xFF122030), "HOLO"),
    // Cajas y tokens
    "crate_tactical" to ShopIconSpec(R.drawable.ic_shop_crate, Color(0xFFF59E0B), Color(0xFF291D0F), "CAJA"),
    "token_scorpion" to ShopIconSpec(R.drawable.ic_shop_token, Color(0xFFC084FC), Color(0xFF221632), "TOKEN"),
    // Emotes
    "victory_blade" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFF34D399), Color(0xFF10251C), "EMOTE"),
    "shop_emote_victory" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFF34D399), Color(0xFF10251C), "EMOTE"),
    "victory_pose" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFF34D399), Color(0xFF10251C), "POSE"),
    "fb_emote_victory" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFF34D399), Color(0xFF10251C), "POSE"),
    "emote_pulse" to ShopIconSpec(R.drawable.ic_shop_emote, Color(0xFFA78BFA), Color(0xFF1D1730), "PULSO"),
    // Mascotas
    "pet_drone" to ShopIconSpec(R.drawable.ic_shop_pet_drone, Color(0xFF00E5FF), Color(0xFF10232A), "DRON"),
    "shop_pet_drone" to ShopIconSpec(R.drawable.ic_shop_pet_drone, Color(0xFF00E5FF), Color(0xFF10232A), "DRON"),
    "pet_orb" to ShopIconSpec(R.drawable.ic_shop_pet_drone, Color(0xFF22D3EE), Color(0xFF10232A), "ORB"),
    "pet_oni" to ShopIconSpec(R.drawable.ic_shop_pet_oni, Color(0xFFFBBF24), Color(0xFF291F0F), "ONI"),
    "shop_pet_oni" to ShopIconSpec(R.drawable.ic_shop_pet_oni, Color(0xFFFBBF24), Color(0xFF291F0F), "ONI"),
    "pet_wolf" to ShopIconSpec(R.drawable.ic_shop_pet_wolf, Color(0xFFA855F7), Color(0xFF201531), "LOBO"),
    "shop_pet_wolf" to ShopIconSpec(R.drawable.ic_shop_pet_wolf, Color(0xFFA855F7), Color(0xFF201531), "LOBO"),
    "pet_kitsune" to ShopIconSpec(R.drawable.ic_shop_pet_kitsune, Color(0xFFF472B6), Color(0xFF291423), "FOX"),
    "fb_pet_kitsune" to ShopIconSpec(R.drawable.ic_shop_pet_kitsune, Color(0xFFF472B6), Color(0xFF291423), "FOX")
)

fun resolveShopItemIcon(item: ShopItem): ShopIconSpec {
    ITEM_ICONS[item.id]?.let { return it }
    ITEM_ICONS[item.itemRefId]?.let { return it }
    val normalizedName = item.name.lowercase()
    when {
        "ryu" in normalizedName || "kael" in normalizedName -> return ITEM_ICONS["ryu_cyber"]!!
        "kami" in normalizedName || "nova" in normalizedName && item.itemType == "skin" -> return ITEM_ICONS["kami_neon"]!!
        "vex" in normalizedName || "lyra" in normalizedName -> return ITEM_ICONS["vex_titan"]!!
        "nyx" in normalizedName || "shade" in normalizedName -> return ITEM_ICONS["nyx_drone"]!!
        "sniper" in normalizedName || "rail" in normalizedName || "pulsar" in normalizedName -> return ITEM_ICONS["rail_nova"]!!
        "caja" in normalizedName || "crate" in normalizedName -> return ITEM_ICONS["crate_tactical"]!!
        "token" in normalizedName -> return ITEM_ICONS["token_scorpion"]!!
        "oni" in normalizedName -> return ITEM_ICONS["pet_oni"]!!
        "lobo" in normalizedName || "wolf" in normalizedName -> return ITEM_ICONS["pet_wolf"]!!
        "dron" in normalizedName || "drone" in normalizedName -> return ITEM_ICONS["pet_drone"]!!
        "kitsune" in normalizedName -> return ITEM_ICONS["pet_kitsune"]!!
        "fénix" in normalizedName || "flame" in normalizedName -> return ITEM_ICONS["glider_flame"]!!
    }
    CATEGORY_FALLBACK_ICONS[item.itemType.lowercase()]?.let { return it }
    CATEGORY_FALLBACK_ICONS[item.category.lowercase()]?.let { return it }
    return ShopIconSpec(R.drawable.ic_shop_item_default, Color(0xFF94A3B8), Color(0xFF1A1826), "ITEM")
}

private fun fallbackShopItems(): List<ShopItem> = listOf(
    ShopItem(
        id = "fb_nova_valkyrie",
        name = "Nova Valkyrie",
        description = "Aspecto táctico para agente.",
        category = ShopCategory.SKIN.id,
        itemType = "skin",
        itemRefId = "nova_valkyrie",
        rarity = "LEGENDARY",
        coinPrice = 0L,
        diamondPrice = 390L
    ),
    ShopItem(
        id = "fb_cyber_ar",
        name = "Rifle Cyber AR",
        description = "Carabina de asalto equilibrada.",
        category = ShopCategory.WEAPON.id,
        itemType = "weapon",
        itemRefId = "cyber_ar",
        rarity = "EPIC",
        coinPrice = 2600L,
        diamondPrice = 180L
    ),
    ShopItem(
        id = "fb_pet_kitsune",
        name = "Kitsune Neón",
        description = "Acompañante táctico 3D.",
        category = ShopCategory.PET.id,
        itemType = "pet",
        itemRefId = "pet_kitsune",
        rarity = "EPIC",
        coinPrice = 2400L,
        diamondPrice = 160L
    ),
    ShopItem(
        id = "fb_emote_victory",
        name = "Pose Victoria",
        description = "Emote de celebración.",
        category = ShopCategory.EMOTE.id,
        itemType = "emote",
        itemRefId = "victory_pose",
        rarity = "RARE",
        coinPrice = 1200L,
        diamondPrice = 80L
    )
)

@Composable
fun ShopScreen(
    profile: UserProfile?,
    items: List<ShopItem>,
    transactions: List<CurrencyTransaction>,
    selectedCharacterId: CharacterId = CharacterId.KAIRO,
    selectedWeaponId: String = "cyber_ar",
    selectedSkinId: String = GameCatalog.DEFAULT_SKIN_ID,
    isGuest: Boolean = false,
    friends: List<FriendEntry> = emptyList(),
    onBuy: (ShopItem, Boolean, (String) -> Unit) -> Unit,
    onBuyItem: ((ShopItem, Boolean, (String) -> Unit) -> Unit)? = null,
    onGiftItem: ((GiftItemRequest, (String) -> Unit) -> Unit)? = null,
    onSpinRoyale: ((bannerId: String, count: Int, excludedIds: List<String>, onDone: (RoyaleSpinResult?) -> Unit) -> Unit)? = null,
    onSaveRoyaleExclusions: ((bannerId: String, excludedIds: List<String>, onDone: (String?) -> Unit) -> Unit)? = null,
    onResetRoyaleBanner: ((bannerId: String, onDone: (String?) -> Unit) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val inPreview = LocalInspectionMode.current

    var viewMode by remember { mutableStateOf(ShopViewMode.STORE) }
    var section by remember { mutableStateOf(CyberShopSection.FEATURED) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var buyInFlight by remember { mutableStateOf(false) }
    var giftModalItem by remember { mutableStateOf<ShopItem?>(null) }
    var previewYaw by remember { mutableFloatStateOf(0f) }

    val safeItems = remember(items) {
        items.ifEmpty { fallbackShopItems() }
    }

    val filtered = remember(safeItems, section) {
        when (section) {
            CyberShopSection.FEATURED -> safeItems
            CyberShopSection.DAILY_OFFER -> safeItems.filter {
                it.category == ShopCategory.OFFER.id || it.category == ShopCategory.BUNDLE.id
            }.ifEmpty { safeItems.take(4) }
            CyberShopSection.ITEMS -> safeItems.filter {
                it.category == ShopCategory.ACCESSORY.id || it.category == ShopCategory.EFFECT.id || it.category == ShopCategory.BACKPACK.id
            }.ifEmpty { safeItems }
            CyberShopSection.OUTFITS -> safeItems.filter {
                it.category == ShopCategory.SKIN.id || it.category == ShopCategory.CHARACTER.id
            }.ifEmpty { safeItems }
            CyberShopSection.COLLECTION -> safeItems.filter {
                it.category == ShopCategory.PET.id || it.category == ShopCategory.EMOTE.id || it.category == ShopCategory.GLIDER.id
            }.ifEmpty { safeItems }
            CyberShopSection.WEAPONS -> safeItems.filter {
                it.category == ShopCategory.WEAPON.id
            }.ifEmpty { safeItems }
            CyberShopSection.PRESET -> safeItems.filter {
                it.category == ShopCategory.BUNDLE.id || it.category == ShopCategory.CHARACTER.id || it.category == ShopCategory.WEAPON.id
            }.ifEmpty { safeItems }
        }
    }

    var previewItem by remember(safeItems) { mutableStateOf<ShopItem?>(safeItems.firstOrNull()) }
    val activePreview = previewItem?.takeIf { it in filtered } ?: filtered.firstOrNull()

    fun isOwned(item: ShopItem): Boolean {
        val p = profile ?: return false
        return when (item.itemType) {
            "weapon" -> p.ownedWeapons.contains(item.itemRefId)
            "emote" -> p.ownedEmotes.contains(item.itemRefId)
            "accessory" -> p.ownedAccessories.contains(item.itemRefId)
            "character" -> p.unlockedCharacters.contains(item.itemRefId)
            "glider" -> p.ownedGliders.contains(item.itemRefId)
            "backpack" -> p.ownedBackpacks.contains(item.itemRefId)
            "pet" -> p.ownedPets.contains(item.itemRefId)
            "title" -> p.unlockedTitles.contains(item.itemRefId)
            "frame" -> p.unlockedFrames.contains(item.itemRefId)
            else -> item.itemRefId == GameCatalog.DEFAULT_SKIN_ID || p.ownedSkins.contains(item.itemRefId)
        }
    }

    fun executeBuy(item: ShopItem, useDiamonds: Boolean) {
        if (buyInFlight) return
        val cost = if (useDiamonds) item.finalDiamondPrice else item.finalCoinPrice
        val balance = if (useDiamonds) (profile?.diamonds ?: 0L) else (profile?.coins ?: 0L)
        if (cost <= 0L) {
            feedback = "Precio no disponible."
            return
        }
        if (balance < cost) {
            feedback = if (useDiamonds) "Gemas insuficientes." else "Oro insuficiente."
            return
        }
        buyInFlight = true
        val callback = onBuyItem ?: onBuy
        callback(item, useDiamonds) { msg ->
            buyInFlight = false
            feedback = msg
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1A1426), Color(0xFF0F0D1A), VoidBlack)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // === Cabecera compacta ===
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .testTag("shop_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(18.dp))
                    Text(
                        text = when (viewMode) {
                            ShopViewMode.STORE -> "TIENDA"
                            ShopViewMode.ROYALE -> "LUCK ROYALE"
                            ShopViewMode.HISTORY -> "HISTORIAL"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        color = TextPrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Toggle rápido a LUCK ROYALE
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (viewMode == ShopViewMode.ROYALE) MatteSurfaceSolid else MatteSurfaceDark)
                            .border(1.dp, if (viewMode == ShopViewMode.ROYALE) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable {
                                viewMode = if (viewMode == ShopViewMode.ROYALE) ShopViewMode.STORE else ShopViewMode.ROYALE
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("shop_toggle_royale_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = "Luck Royale", tint = AccentPurpleA855, modifier = Modifier.size(14.dp))
                        Text("LUCK ROYALE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (viewMode == ShopViewMode.HISTORY) MatteSurfaceSolid else MatteSurfaceDark)
                            .border(1.dp, if (viewMode == ShopViewMode.HISTORY) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable {
                                viewMode = if (viewMode == ShopViewMode.HISTORY) ShopViewMode.STORE else ShopViewMode.HISTORY
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("shop_toggle_history_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = "Historial", tint = TextSecondary, modifier = Modifier.size(14.dp))
                        Text(if (viewMode == ShopViewMode.HISTORY) "TIENDA" else "HISTORIAL", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    }

                    CurrencyPill(isDiamonds = false, amount = profile?.coins ?: 0L)
                    CurrencyPill(isDiamonds = true, amount = profile?.diamonds ?: 0L)
                }
            }

            if (!feedback.isNullOrBlank() && viewMode != ShopViewMode.ROYALE) {
                Text(
                    text = feedback!!,
                    color = HoloGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(MatteSurfaceDark)
                        .border(1.dp, HoloGreen.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            when (viewMode) {
                ShopViewMode.ROYALE -> {
                    LuckRoyaleView(
                        diamondsBalance = profile?.diamonds ?: 0L,
                        ownedIds = RoyaleRewardCatalog.ownedPrizeIds(profile),
                        savedWonIds = profile?.royaleWonIds?.toSet().orEmpty(),
                        savedExcludedByBanner = profile?.royaleExcludedByBanner.orEmpty(),
                        onSpinRoyale = onSpinRoyale,
                        onSaveExclusions = onSaveRoyaleExclusions,
                        onResetBanner = onResetRoyaleBanner,
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }

                ShopViewMode.HISTORY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("HISTORIAL DE TRANSACCIONES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                        if (transactions.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Sin compras registradas todavía.", fontSize = 11.sp, color = TextSecondary)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                                items(transactions, key = { it.id.ifBlank { it.description + it.createdAt } }) { tx ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MatteSurfaceSolid)
                                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(tx.description.ifBlank { tx.type }, color = TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(tx.type, color = TextSecondary, fontSize = 8.5.sp)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            if (tx.coinsDelta != 0L) {
                                                Text(
                                                    "${if (tx.coinsDelta > 0) "+" else ""}${tx.coinsDelta} M",
                                                    color = if (tx.coinsDelta > 0) HoloGreen else CtaYellowClean,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (tx.diamondsDelta != 0L) {
                                                Text(
                                                    "${if (tx.diamondsDelta > 0) "+" else ""}${tx.diamondsDelta} ◆",
                                                    color = if (tx.diamondsDelta > 0) HoloGreen else NeonCyan,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ShopViewMode.STORE -> {
                    // === 3 ZONAS: Izquierda (categorías) | Centro (grilla) | Derecha (vista previa + OBTENER + REGALAR) ===
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Columna izquierda compacta con las 7 categorías exactas
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MatteSurfaceDark)
                                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                                .padding(6.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val visibleShopSections = remember {
                                CyberShopSection.entries.filter {
                                    it != CyberShopSection.DAILY_OFFER &&
                                    it != CyberShopSection.ITEMS &&
                                    it != CyberShopSection.PRESET
                                }
                            }
                            visibleShopSections.forEach { sec ->
                                val active = sec == section
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (active) MatteSurfaceSolid else Color.Transparent)
                                        .border(1.dp, if (active) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(5.dp))
                                        .clickable { section = sec }
                                        .testTag("shop_section_${sec.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .background(if (active) AccentPurpleA855 else Color.Transparent)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = sec.label,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Grilla central de ítems
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 136.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MatteSurfaceDark)
                                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(filtered, key = { it.id }) { item ->
                                val selected = activePreview?.id == item.id
                                val owned = isOwned(item)
                                val rarityColor = Color(item.rarityEnum.colorHex)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MatteSurfaceSolid)
                                        .border(
                                            1.dp,
                                            if (selected) AccentPurpleA855 else MatteBorderSubtle,
                                            RoundedCornerShape(7.dp)
                                        )
                                        .clickable { previewItem = item }
                                        .padding(8.dp)
                                        .testTag("shop_item_card_${item.id}"),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val iconSpec = remember(item.id, item.itemRefId, item.itemType, item.category) {
                                        resolveShopItemIcon(item)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.rarityEnum.label,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = rarityColor
                                        )
                                        if (owned) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = "En propiedad", tint = HoloGreen, modifier = Modifier.size(13.dp))
                                        }
                                    }

                                    // Miniatura única por ítem / categoría
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(iconSpec.badgeBg)
                                            .border(1.dp, iconSpec.tint.copy(alpha = 0.38f), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = iconSpec.iconRes),
                                            contentDescription = item.name,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(iconSpec.tint),
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = iconSpec.label,
                                            fontSize = 6.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = iconSpec.tint.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }

                                    Text(
                                        text = item.name,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.description.ifBlank { item.category },
                                        fontSize = 8.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (item.finalCoinPrice > 0L) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Icon(Icons.Default.MonetizationOn, contentDescription = "Oro", tint = CtaYellowClean, modifier = Modifier.size(12.dp))
                                                Text("${item.finalCoinPrice}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                            }
                                        }
                                        if (item.finalDiamondPrice > 0L) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Icon(Icons.Default.Diamond, contentDescription = "Gemas", tint = NeonCyan, modifier = Modifier.size(12.dp))
                                                Text("${item.finalDiamondPrice}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Panel derecho: vista previa + OBTENER (#facc15) + REGALAR
                        Column(
                            modifier = Modifier
                                .width(236.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MatteSurfaceDark)
                                .border(1.dp, MatteBorderSubtle, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val item = activePreview
                            if (item == null) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Selecciona un ítem", color = TextSecondary, fontSize = 11.sp)
                                }
                            } else {
                                // Vista previa 3D / imagen segura
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(VoidBlack)
                                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(7.dp))
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_lobby_hangar_bg_1798533159597),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (!inPreview) {
                                        when (item.itemType) {
                                            "weapon" -> Cyber3DWeaponPreview(
                                                weapon = GameCatalog.weapon(item.itemRefId),
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            else -> {
                                                val previewChar = if (item.itemType == "character") {
                                                    GameCatalog.character(CharacterId.fromRaw(item.itemRefId))
                                                } else {
                                                    GameCatalog.character(selectedCharacterId)
                                                }
                                                val previewSkin = if (item.itemType == "skin" || item.itemType.isBlank()) {
                                                    GameCatalog.skin(item.itemRefId)
                                                } else {
                                                    GameCatalog.skin(selectedSkinId)
                                                }
                                                val previewPet = if (item.itemType == "pet") EvolutionCatalog.pet(item.itemRefId) else null
                                                Cyber3DLobbyView(
                                                    character = previewChar,
                                                    skin = previewSkin,
                                                    weapon = GameCatalog.weapon(selectedWeaponId),
                                                    pet = previewPet,
                                                    lobbyBgResId = R.drawable.img_lobby_hangar_bg_1798533159597,
                                                    yawOffset = previewYaw,
                                                    rainEnabled = false,
                                                    showCircularPlatform = true,
                                                    zoom = 1.1f,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .pointerInput(Unit) {
                                                            detectHorizontalDragGestures { _, dx -> previewYaw += dx * 0.012f }
                                                        }
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.rarityEnum.label,
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(item.rarityEnum.colorHex),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(VoidBlack.copy(alpha = 0.8f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                val detailIconSpec = remember(item.id, item.itemRefId, item.itemType, item.category) {
                                    resolveShopItemIcon(item)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(detailIconSpec.badgeBg)
                                            .border(1.dp, detailIconSpec.tint.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = detailIconSpec.iconRes),
                                            contentDescription = item.name,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(detailIconSpec.tint),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.description.ifBlank { item.category }, fontSize = 9.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                val owned = isOwned(item)
                                val hasBothCurrencies = item.finalCoinPrice > 0L && item.finalDiamondPrice > 0L
                                var selectedUseDiamonds by remember(item.id) {
                                    mutableStateOf(item.finalDiamondPrice > 0L && item.finalCoinPrice <= 0L)
                                }
                                val useDiamondsNow = when {
                                    hasBothCurrencies -> selectedUseDiamonds
                                    item.finalDiamondPrice > 0L -> true
                                    else -> false
                                }
                                val primaryPriceText = if (useDiamondsNow) "${item.finalDiamondPrice} ◆" else "${item.finalCoinPrice} M"

                                if (!owned && hasBothCurrencies) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (!selectedUseDiamonds) MatteSurfaceSolid else VoidBlack.copy(alpha = 0.55f))
                                                .border(1.dp, if (!selectedUseDiamonds) CtaYellowClean else MatteBorderSubtle, RoundedCornerShape(5.dp))
                                                .clickable { selectedUseDiamonds = false }
                                                .testTag("shop_currency_coins_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "ORO ${item.finalCoinPrice}",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!selectedUseDiamonds) CtaYellowClean else TextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (selectedUseDiamonds) MatteSurfaceSolid else VoidBlack.copy(alpha = 0.55f))
                                                .border(1.dp, if (selectedUseDiamonds) NeonCyan else MatteBorderSubtle, RoundedCornerShape(5.dp))
                                                .clickable { selectedUseDiamonds = true }
                                                .testTag("shop_currency_diamonds_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${item.finalDiamondPrice} ◆",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selectedUseDiamonds) NeonCyan else TextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Botón principal OBTENER (#facc15)
                                Button(
                                    onClick = { executeBuy(item, useDiamondsNow) },
                                    enabled = !owned && !buyInFlight,
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CtaYellowClean,
                                        contentColor = VoidBlack,
                                        disabledContainerColor = MatteSurfaceSolid,
                                        disabledContentColor = HoloGreen
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("shop_buy_btn")
                                ) {
                                    Text(
                                        text = if (owned) "EN PROPIEDAD" else "OBTENER ($primaryPriceText)",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }

                                // Botón secundario REGALAR (oculto en UI)
                                val showGiftButton = false
                                if (showGiftButton) {
                                    OutlinedButton(
                                        onClick = { giftModalItem = item },
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .testTag("shop_gift_btn")
                                    ) {
                                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("REGALAR", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // === MODAL REGALAR ===
        val gItem = giftModalItem
        if (gItem != null) {
            GiftItemModal(
                item = gItem,
                profile = profile,
                friends = friends,
                onConfirmGift = { req, onResult ->
                    if (onGiftItem != null) {
                        onGiftItem(req) { msg ->
                            feedback = msg
                            onResult(msg)
                        }
                    } else {
                        val msg = "Regalo preparado para ${req.recipientUid} (${req.cost} ${req.currency})."
                        feedback = msg
                        onResult(msg)
                    }
                },
                onDismiss = { giftModalItem = null }
            )
        }
    }
}

@Composable
private fun GiftItemModal(
    item: ShopItem,
    profile: UserProfile?,
    friends: List<FriendEntry>,
    onConfirmGift: (GiftItemRequest, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val canUseCoins = item.finalCoinPrice > 0L
    val canUseDiamonds = item.finalDiamondPrice > 0L
    var useDiamonds by remember(item.id) { mutableStateOf(canUseDiamonds || !canUseCoins) }
    var searchQuery by remember { mutableStateOf("") }
    var recipientUid by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var giftInFlight by remember { mutableStateOf(false) }
    val giftGuard = remember(item.id) { ActionGuard() }

    val cost = if (useDiamonds) item.finalDiamondPrice else item.finalCoinPrice
    val currency = if (useDiamonds) "DIAMONDS" else "COINS"
    val balance = if (useDiamonds) (profile?.diamonds ?: 0L) else (profile?.coins ?: 0L)

    val matchingFriends = remember(friends, searchQuery) {
        val q = searchQuery.trim()
        val accepted = friends.filter { it.friendUid.isNotBlank() || it.playerCode.isNotBlank() }
        if (q.isEmpty()) accepted
        else accepted.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.playerCode.contains(q, ignoreCase = true) ||
                it.friendUid.contains(q, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(60f)
            .background(VoidBlack.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp)
            .testTag("shop_gift_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MatteSurfaceSolid,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .border(1.dp, AccentPurpleA855, RoundedCornerShape(10.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AccentPurpleA855, modifier = Modifier.size(18.dp))
                        Text("REGALAR · ${item.name}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextPrimary)
                    }
                }

                // Selector moneda (solo si admite ambas)
                if (canUseCoins && canUseDiamonds) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterPillSimple("ORO (${item.finalCoinPrice} M)", !useDiamonds) { useDiamonds = false }
                        FilterPillSimple("GEMAS (${item.finalDiamondPrice} ◆)", useDiamonds) { useDiamonds = true }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(24) },
                        label = { Text("Buscar amigo") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recipientUid,
                        onValueChange = { recipientUid = it.take(36); errorMsg = null },
                        label = { Text("UID destino") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("gift_uid_input")
                    )
                }

                if (matchingFriends.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MatteSurfaceDark)
                            .border(1.dp, MatteBorderSubtle, RoundedCornerShape(6.dp))
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(matchingFriends, key = { it.id.ifBlank { it.friendUid + it.playerCode } }) { f ->
                            val uidValue = f.playerCode.ifBlank { f.friendUid }
                            val selected = recipientUid == uidValue
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (selected) MatteSurfaceSolid else Color.Transparent)
                                    .border(1.dp, if (selected) AccentPurpleA855 else Color.Transparent, RoundedCornerShape(5.dp))
                                    .clickable { recipientUid = uidValue; errorMsg = null }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(f.displayName.ifBlank { "Amigo" }, fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(uidValue, fontSize = 9.sp, color = TextSecondary)
                            }
                        }
                    }
                } else {
                    Text("Sin amigos en la lista o ingresa el UID manualmente.", fontSize = 9.sp, color = TextSecondary)
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, fontSize = 9.5.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saldo: $balance ${if (useDiamonds) "◆" else "M"} · Costo: $cost ${if (useDiamonds) "◆" else "M"}",
                        fontSize = 9.5.sp,
                        color = if (balance >= cost) TextSecondary else Color(0xFFEF4444)
                    )
                    Button(
                        onClick = {
                            if (giftInFlight) return@Button
                            val cleanUid = recipientUid.trim()
                            if (cleanUid.isBlank()) {
                                errorMsg = "Ingresa o selecciona un UID destino."
                                return@Button
                            }
                            if (profile?.playerCode?.isNotBlank() == true && cleanUid.equals(profile.playerCode, ignoreCase = true)) {
                                errorMsg = "No puedes regalarte el ítem a ti mismo."
                                return@Button
                            }
                            if (cost <= 0L) {
                                errorMsg = "Costo inválido."
                                return@Button
                            }
                            if (balance < cost) {
                                errorMsg = if (useDiamonds) "Gemas insuficientes." else "Oro insuficiente."
                                return@Button
                            }
                            val guardKey = "gift_${item.id}_${cleanUid.lowercase()}"
                            if (!giftGuard.tryAcquire(guardKey)) return@Button
                            giftInFlight = true
                            onConfirmGift(
                                GiftItemRequest(
                                    itemId = item.id,
                                    recipientUid = cleanUid,
                                    cost = cost,
                                    currency = currency
                                )
                            ) {
                                giftGuard.release(guardKey)
                                giftInFlight = false
                                onDismiss()
                            }
                        },
                        enabled = !giftInFlight,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CtaYellowClean, contentColor = VoidBlack),
                        modifier = Modifier.height(44.dp).testTag("gift_confirm_btn")
                    ) {
                        Text(if (giftInFlight) "ENVIANDO..." else "CONFIRMAR REGALO", fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPillSimple(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) MatteSurfaceDark else Color.Transparent)
            .border(1.dp, if (active) AccentPurpleA855 else MatteBorderSubtle, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (active) TextPrimary else TextSecondary)
    }
}
