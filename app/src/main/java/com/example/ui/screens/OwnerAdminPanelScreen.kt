package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminAuditLog
import com.example.data.model.AppServerConfig
import com.example.data.model.BadgeType
import com.example.data.model.BotDifficulty
import com.example.data.model.GameCatalog
import com.example.data.model.HeroBalanceOverride
import com.example.data.model.LobbyMusicTrack
import com.example.data.model.MapId
import com.example.data.model.PlayerRole
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.SkinRarity
import com.example.data.model.UserProfile
import com.example.ui.components.BadgeRow
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold
import com.example.viewmodel.AdminUiState

private enum class AdminTab(val label: String) {
    PLAYERS("JUGADORES"),
    SHOP("TIENDA"),
    MAIL("CORREOS"),
    CODES_EVENTS("CÓDIGOS"),
    HEROES("HÉROES"),
    CONFIG("CONFIG"),
    AUDIT("HISTORIAL")
}

@Composable
fun OwnerAdminPanelScreen(
    actorProfile: UserProfile?,
    canAccessAdminPanel: Boolean,
    canAccessOwnerPanel: Boolean,
    isProfileLoading: Boolean = false,
    adminState: AdminUiState,
    auditLogs: List<AdminAuditLog>,
    heroBalances: Map<String, HeroBalanceOverride>,
    appConfig: AppServerConfig,
    onSwitchOwnDisplayRole: (PlayerRole) -> Unit,
    onInspectPlayer: (String) -> Unit,
    onToggleBadge: (BadgeType, Boolean) -> Unit,
    onSetRole: (PlayerRole) -> Unit,
    onGrantCurrency: (Long, Long) -> Unit,
    onGrantCosmetic: (String?, String?) -> Unit,
    onSetSuspended: (Boolean) -> Unit,
    onSendMail: (String?, String, String, Long, Long, String?) -> Unit,
    onUpsertShopItem: (ShopItem) -> Unit,
    onSaveHeroBalance: (String, Double, Double, Double, Double) -> Unit,
    onSaveAppConfig: (AppServerConfig) -> Unit,
    onCreateCode: (String, Long, Long, String?, String?, Long) -> Unit,
    onPublishEvent: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    if (!canAccessAdminPanel) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(VoidBlack).windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (isProfileLoading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = WarmGold)
                    Text("CARGANDO PERFIL Y PERMISOS...", style = MaterialTheme.typography.titleMedium, color = WarmGold)
                    Text("Verificando acceso del panel en el servidor.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = PanelGlass, contentColor = TextPrimary)) {
                        Text("VOLVER", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Block, contentDescription = "Acceso denegado", tint = AlertRed)
                    Text("ACCESO DENEGADO", style = MaterialTheme.typography.headlineMedium, color = AlertRed)
                    Text("Solo cuentas OWNER o ADMIN validadas por el servidor pueden abrir este panel.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)) {
                        Text("VOLVER", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    var tab by remember { mutableStateOf(AdminTab.PLAYERS) }
    var search by remember { mutableStateOf("") }
    var codeText by remember { mutableStateOf("") }
    var codeCoins by remember { mutableStateOf("500") }
    var codeDiamonds by remember { mutableStateOf("100") }
    var eventTitle by remember { mutableStateOf("") }
    var eventSubtitle by remember { mutableStateOf("") }

    var mailTargetUid by remember { mutableStateOf("") }
    var mailTitle by remember { mutableStateOf("") }
    var mailBody by remember { mutableStateOf("") }
    var mailCoins by remember { mutableStateOf("300") }
    var mailDiamonds by remember { mutableStateOf("25") }

    var shopName by remember { mutableStateOf("") }
    var shopRefId by remember { mutableStateOf("neon_phantom") }
    var shopCoins by remember { mutableStateOf("650") }
    var shopDiamonds by remember { mutableStateOf("0") }
    var shopDiscount by remember { mutableStateOf("0") }

    var cfgRenameCoins by remember(appConfig.renameCostCoins) { mutableStateOf(appConfig.renameCostCoins.toString()) }
    var cfgAnnouncement by remember(appConfig.announcement) { mutableStateOf(appConfig.announcement) }
    var cfgMaintenance by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
    var cfgBotDiff by remember(appConfig.defaultBotDifficulty) { mutableStateOf(BotDifficulty.fromRaw(appConfig.defaultBotDifficulty)) }
    var cfgMusic by remember(appConfig.lobbyMusicTrack) { mutableStateOf(LobbyMusicTrack.fromRaw(appConfig.lobbyMusicTrack)) }
    var cfgMaps by remember(appConfig.enabledMaps) { mutableStateOf(appConfig.enabledMaps.toSet()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.clip(CutCornerShape(6.dp)).background(PanelGlass).testTag("back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = WarmGold)
                }
                Column {
                    Text(if (canAccessOwnerPanel) "OWNER PANEL V4.0 ★" else "ADMIN PANEL V4.0", style = MaterialTheme.typography.headlineMedium, color = WarmGold)
                    if (canAccessOwnerPanel) {
                        Text(
                            "Permiso OWNER permanente activo · Rol visual actual: ${actorProfile?.displayRoleEnum?.label ?: "OWNER"}",
                            fontSize = 9.sp,
                            color = HoloGreen
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AdminTab.entries.forEach { t ->
                    val sel = t == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp))
                            .background(if (sel) WarmGold.copy(alpha = 0.25f) else PanelGlass)
                            .border(1.dp, if (sel) WarmGold else TextSecondary.copy(alpha = 0.35f), CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp))
                            .clickable { tab = t }
                            .padding(horizontal = 10.dp)
                            .testTag("admin_tab_${t.name.lowercase()}")
                    ) {
                        Text(t.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (sel) WarmGold else TextPrimary)
                    }
                }
            }
        }

        if (adminState.statusMessage != null) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = adminState.statusMessage,
                style = MaterialTheme.typography.labelSmall,
                color = HoloGreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HoloGreen.copy(alpha = 0.14f), CutCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        if (canAccessOwnerPanel) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(WarmGold.copy(alpha = 0.12f))
                    .border(1.dp, WarmGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("MI ROL VISUAL (SIN PERDER OWNER):", fontSize = 10.sp, color = WarmGold)
                PlayerRole.entries.forEach { role ->
                    val active = (actorProfile?.displayRoleEnum ?: PlayerRole.OWNER) == role
                    Button(
                        onClick = { onSwitchOwnDisplayRole(role) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) WarmGold else VoidBlack,
                            contentColor = if (active) VoidBlack else TextPrimary
                        )
                    ) { Text(role.label, fontSize = 9.sp) }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (tab) {
            AdminTab.PLAYERS -> {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = PanelGlass,
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                        modifier = Modifier.weight(0.95f).fillMaxHeight().border(1.dp, WarmGold.copy(alpha = 0.5f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = search, onValueChange = { search = it },
                                placeholder = { Text("Buscar ID o nombre") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val filtered = adminState.directory.filter {
                                search.isBlank() || it.displayName.contains(search, true) || it.playerCode.contains(search, true)
                            }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                items(filtered) { entry ->
                                    val selected = adminState.selectedProfile?.userId == entry.userId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(CutCornerShape(6.dp))
                                            .background(if (selected) WarmGold.copy(alpha = 0.22f) else VoidBlack.copy(alpha = 0.6f))
                                            .border(1.dp, if (entry.suspended) AlertRed else if (entry.permanentOwner) WarmGold else NeonCyan.copy(alpha = 0.3f), CutCornerShape(6.dp))
                                            .clickable { onInspectPlayer(entry.userId) }
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(if (entry.permanentOwner) "★ ${entry.displayName}" else entry.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                                BadgeRow(entry.badgeEnums, compact = true)
                                            }
                                            Text(
                                                "${entry.playerCode} · ${entry.displayRoleEnum.label}${if (entry.permanentOwner) " (OWNER FIJO)" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (entry.suspended) AlertRed else if (entry.permanentOwner) WarmGold else TextSecondary
                                            )
                                        }
                                        Text("${entry.kills}K/${entry.wins}W", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = PanelGlass,
                        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                        modifier = Modifier.weight(1.3f).fillMaxHeight().border(1.dp, NeonCyan.copy(alpha = 0.55f), CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                    ) {
                        val target = adminState.selectedProfile
                        if (target == null) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text("Selecciona un jugador para gestionar rol, insignias, monedas o estado.", color = TextSecondary)
                            }
                        } else {
                            LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val isSelfTarget = !actorProfile?.userId.isNullOrBlank() && target.userId == actorProfile?.userId
                                val isTargetOwner = target.permanentOwner || target.roleEnum == PlayerRole.OWNER
                                val canEditTargetRole = !isSelfTarget && !isTargetOwner && canAccessOwnerPanel
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(target.displayName, style = MaterialTheme.typography.titleLarge, color = WarmGold)
                                        BadgeRow(target.badgeEnums)
                                    }
                                    Text(
                                        "UID: ${target.userId.take(12)}... · ${target.playerCode} · ${target.coins}M / ${target.diamonds}D${if (isTargetOwner) " · OWNER PROTEGIDO" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isTargetOwner) HoloGreen else TextSecondary
                                    )
                                }
                                item {
                                    val roleTitle = when {
                                        isSelfTarget -> "ROL DE CUENTA (TU CUENTA · BLOQUEADO)"
                                        isTargetOwner -> "ROL DE CUENTA (OWNER PROTEGIDO)"
                                        !canAccessOwnerPanel -> "ROL DE CUENTA (SOLO OWNER)"
                                        else -> "ROL DE CUENTA"
                                    }
                                    Text(roleTitle, style = MaterialTheme.typography.labelSmall, color = ElectricViolet)
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        PlayerRole.entries.forEach { role ->
                                            val active = target.roleEnum == role
                                            Button(
                                                onClick = { onSetRole(role) },
                                                enabled = canEditTargetRole,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (active) WarmGold else VoidBlack,
                                                    contentColor = if (active) VoidBlack else TextPrimary
                                                )
                                            ) { Text(role.label, fontSize = 10.sp) }
                                        }
                                    }
                                    if (isSelfTarget || isTargetOwner) {
                                        Text(
                                            if (isSelfTarget) {
                                                "No puedes cambiar tu propio rol desde Jugadores. Usa 'MI ROL VISUAL' arriba para cambiar solo la etiqueta visible."
                                            } else {
                                                "No se puede cambiar el rol de otro OWNER desde Jugadores."
                                            },
                                            fontSize = 9.sp,
                                            color = WarmGold
                                        )
                                    }
                                }
                                item {
                                    Text("INSIGNIAS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BadgeType.entries.forEach { badge ->
                                            val active = badge in target.badgeEnums
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                                Text(badge.label, fontSize = 9.sp, color = TextPrimary)
                                                Switch(checked = active, onCheckedChange = { onToggleBadge(badge, it) })
                                            }
                                        }
                                    }
                                }
                                item {
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(onClick = { onGrantCurrency(1000L, 0L) }, colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack)) {
                                            Text("+1000 M", fontSize = 10.sp)
                                        }
                                        Button(onClick = { onGrantCurrency(0L, 200L) }, colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)) {
                                            Text("+200 D", fontSize = 10.sp)
                                        }
                                        Button(onClick = { onGrantCosmetic("nova_valkyrie", "creator_crown") }, colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)) {
                                            Text("+NOVA", fontSize = 10.sp)
                                        }
                                        Button(onClick = { onGrantCosmetic("lyra_archmage", null) }, colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = TextPrimary)) {
                                            Text("+LYRA", fontSize = 10.sp)
                                        }
                                        Button(onClick = { onGrantCosmetic("shade_demon", null) }, colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextPrimary)) {
                                            Text("+SHADE", fontSize = 10.sp)
                                        }
                                    }
                                }
                                item {
                                    Button(
                                        onClick = { onSetSuspended(!target.suspended) },
                                        enabled = !isSelfTarget && !isTargetOwner,
                                        colors = ButtonDefaults.buttonColors(containerColor = if (target.suspended) HoloGreen else AlertRed, contentColor = VoidBlack),
                                        modifier = Modifier.fillMaxWidth().height(42.dp)
                                    ) {
                                        Text(if (target.suspended) "REACTIVAR CUENTA" else "SUSPENDER CUENTA")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.SHOP -> {
                Surface(color = PanelGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxSize().border(1.dp, WarmGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("CREAR / EDITAR ARTÍCULO EN TIENDA", style = MaterialTheme.typography.titleMedium, color = WarmGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Nombre") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = shopRefId, onValueChange = { shopRefId = it }, label = { Text("ID Skin/Arma (ej. nova_valkyrie)") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = shopCoins, onValueChange = { shopCoins = it }, label = { Text("Precio Monedas") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = shopDiamonds, onValueChange = { shopDiamonds = it }, label = { Text("Precio Diamantes") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = shopDiscount, onValueChange = { shopDiscount = it }, label = { Text("Descuento %") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Button(
                            onClick = {
                                if (shopName.isNotBlank()) {
                                    onUpsertShopItem(
                                        ShopItem(
                                            id = "",
                                            name = shopName,
                                            description = "Artículo publicado por OWNER.",
                                            category = ShopCategory.SKIN.id,
                                            rarity = SkinRarity.LEGENDARY.name,
                                            itemRefId = shopRefId.trim(),
                                            itemType = "skin",
                                            coinPrice = shopCoins.toLongOrNull() ?: 0L,
                                            diamondPrice = shopDiamonds.toLongOrNull() ?: 0L,
                                            discountPct = shopDiscount.toLongOrNull() ?: 0L,
                                            active = true
                                        )
                                    )
                                    shopName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack)
                        ) { Text("PUBLICAR ARTÍCULO") }
                    }
                }
            }

            AdminTab.MAIL -> {
                Surface(color = PanelGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxSize().border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ENVIAR CORREO / REGALO (VACÍO = GLOBAL)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = mailTargetUid, onValueChange = { mailTargetUid = it }, label = { Text("UID destino (vacío = TODOS)") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = mailTitle, onValueChange = { mailTitle = it }, label = { Text("Título") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        OutlinedTextField(value = mailBody, onValueChange = { mailBody = it }, label = { Text("Mensaje") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = mailCoins, onValueChange = { mailCoins = it }, label = { Text("Monedas") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = mailDiamonds, onValueChange = { mailDiamonds = it }, label = { Text("Diamantes") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Button(
                            onClick = {
                                if (mailTitle.isNotBlank()) {
                                    onSendMail(mailTargetUid.ifBlank { null }, mailTitle, mailBody, mailCoins.toLongOrNull() ?: 0L, mailDiamonds.toLongOrNull() ?: 0L, null)
                                    mailTitle = ""; mailBody = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)
                        ) { Text("ENVIAR CORREO") }
                    }
                }
            }

            AdminTab.CODES_EVENTS -> {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(color = PanelGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).fillMaxHeight().border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CREAR CÓDIGO", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            OutlinedTextField(value = codeText, onValueChange = { codeText = it.uppercase() }, label = { Text("Código (ej. CYBERV3)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = codeCoins, onValueChange = { codeCoins = it }, label = { Text("Monedas") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = codeDiamonds, onValueChange = { codeDiamonds = it }, label = { Text("Diamantes") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Button(
                                onClick = {
                                    onCreateCode(codeText, codeCoins.toLongOrNull() ?: 0L, codeDiamonds.toLongOrNull() ?: 0L, "vip_aureum", null, 50L)
                                    codeText = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("GENERAR") }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                items(adminState.rewardCodes) { rc ->
                                    Text("${rc.code} · ${rc.coins}M/${rc.diamonds}D · (${rc.usedCount}/${rc.maxUses})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }

                    Surface(color = PanelGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).fillMaxHeight().border(1.dp, NeonMagenta.copy(alpha = 0.55f), RoundedCornerShape(12.dp))) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("PUBLICAR EVENTO", style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
                            OutlinedTextField(value = eventTitle, onValueChange = { eventTitle = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = eventSubtitle, onValueChange = { eventSubtitle = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (eventTitle.isNotBlank()) {
                                        onPublishEvent(eventTitle, eventSubtitle, "#00E5FF")
                                        eventTitle = ""; eventSubtitle = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("PUBLICAR") }
                        }
                    }
                }
            }

            AdminTab.HEROES -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameCatalog.characters) { ch ->
                        val ov = heroBalances[ch.id.id]
                        var cdScale by remember(ov?.primaryCooldownScale) { mutableFloatStateOf((ov?.primaryCooldownScale ?: 1.0).toFloat()) }
                        var dmgScale by remember(ov?.damageScale) { mutableFloatStateOf((ov?.damageScale ?: 1.0).toFloat()) }
                        Surface(
                            color = PanelGlass,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(0.9f)) {
                                    Text(ch.name, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                    Text(ch.roleLabel, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                                }
                                Column(modifier = Modifier.weight(1.3f)) {
                                    Text("Recarga x${"%.2f".format(cdScale)}", fontSize = 10.sp, color = NeonCyan)
                                    Slider(value = cdScale, onValueChange = { cdScale = it }, valueRange = 0.5f..2.0f)
                                }
                                Column(modifier = Modifier.weight(1.3f)) {
                                    Text("Daño x${"%.2f".format(dmgScale)}", fontSize = 10.sp, color = WarmGold)
                                    Slider(value = dmgScale, onValueChange = { dmgScale = it }, valueRange = 0.5f..1.8f)
                                }
                                Button(
                                    onClick = { onSaveHeroBalance(ch.id.id, cdScale.toDouble(), cdScale.toDouble(), cdScale.toDouble(), dmgScale.toDouble()) },
                                    colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack)
                                ) { Text("OK") }
                            }
                        }
                    }
                }
            }

            AdminTab.CONFIG -> {
                Surface(color = PanelGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxSize().border(1.dp, ElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(12.dp))) {
                    LazyColumn(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Text("CONFIGURACIÓN GLOBAL DEL SERVIDOR", style = MaterialTheme.typography.titleMedium, color = ElectricViolet)
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = cfgRenameCoins, onValueChange = { cfgRenameCoins = it }, label = { Text("Coste cambio nombre (M)") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(value = cfgAnnouncement, onValueChange = { cfgAnnouncement = it }, label = { Text("Anuncio global del lobby") }, modifier = Modifier.weight(1.8f), singleLine = true)
                            }
                        }
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Modo mantenimiento (solo OWNER/ADMIN entran)", color = TextPrimary)
                                Switch(checked = cfgMaintenance, onCheckedChange = { cfgMaintenance = it })
                            }
                        }
                        item {
                            Text("Bots por defecto:", color = WarmGold, style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BotDifficulty.entries.forEach { d ->
                                    Button(
                                        onClick = { cfgBotDiff = d },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (cfgBotDiff == d) WarmGold else VoidBlack,
                                            contentColor = if (cfgBotDiff == d) VoidBlack else TextPrimary
                                        )
                                    ) { Text(d.label, fontSize = 10.sp) }
                                }
                            }
                        }
                        item {
                            Text("Mapas activos:", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MapId.entries.forEach { m ->
                                    val on = cfgMaps.contains(m.name)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(m.label, fontSize = 10.sp, color = TextPrimary)
                                        Switch(checked = on, onCheckedChange = {
                                            cfgMaps = if (it) cfgMaps + m.name else (cfgMaps - m.name)
                                        })
                                    }
                                }
                            }
                        }
                        item {
                            Text("Música del lobby:", color = HoloGreen, style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LobbyMusicTrack.entries.forEach { tr ->
                                    Button(
                                        onClick = { cfgMusic = tr },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (cfgMusic == tr) HoloGreen else VoidBlack,
                                            contentColor = if (cfgMusic == tr) VoidBlack else TextPrimary
                                        )
                                    ) { Text(tr.label, fontSize = 10.sp) }
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    onSaveAppConfig(
                                        appConfig.copy(
                                            renameCostCoins = cfgRenameCoins.toLongOrNull() ?: 200L,
                                            announcement = cfgAnnouncement,
                                            maintenanceMode = cfgMaintenance,
                                            defaultBotDifficulty = cfgBotDiff.id,
                                            enabledMaps = cfgMaps.toList(),
                                            lobbyMusicTrack = cfgMusic.id
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("GUARDAR CONFIGURACIÓN GLOBAL") }
                        }
                    }
                }
            }

            AdminTab.AUDIT -> {
                Surface(color = PanelGlass, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxSize().border(1.dp, WarmGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))) {
                    LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { Text("HISTORIAL INMUTABLE DE AUDITORÍA", style = MaterialTheme.typography.labelLarge, color = WarmGold) }
                        items(auditLogs) { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth().background(VoidBlack.copy(alpha = 0.6f), CutCornerShape(6.dp)).padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${log.action} · ${log.targetName}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                Text("${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = WarmGold)
                            }
                        }
                    }
                }
            }
        }
    }
}
