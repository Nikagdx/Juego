package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessage
import com.example.data.model.ClanInfo
import com.example.data.model.EvolutionCatalog
import com.example.data.model.FriendEntry
import com.example.data.model.MatchInvite
import com.example.data.model.PlayerRole
import com.example.data.model.UserProfile
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold

@Composable
fun ClansChatScreen(
    profile: UserProfile?,
    clans: List<ClanInfo>,
    chatChannel: String,
    chatMessages: List<ChatMessage>,
    friends: List<FriendEntry>,
    invites: List<MatchInvite>,
    onSwitchChannel: (String) -> Unit,
    onSendChat: (String, (String?) -> Unit) -> Unit,
    onCreateClan: (String, String, String, (String) -> Unit) -> Unit,
    onJoinClan: (ClanInfo, (String) -> Unit) -> Unit,
    onLeaveClan: ((String) -> Unit) -> Unit,
    onSendInvite: (String, (String) -> Unit) -> Unit,
    onBack: () -> Unit,
    onAcceptInvite: (MatchInvite, (String) -> Unit) -> Unit = { _, _ -> },
    onDeclineInvite: (MatchInvite, (String) -> Unit) -> Unit = { _, _ -> }
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    var msgInput by remember { mutableStateOf("") }
    var clanName by remember { mutableStateOf("") }
    var clanTag by remember { mutableStateOf("") }
    var clanDesc by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = TextPrimary) }
                Icon(Icons.Default.Groups, null, tint = ElectricViolet, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("SOCIAL · CLANES, CHAT E INVITACIONES", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = TextPrimary)
            }
            if (!profile?.clanName.isNullOrBlank()) {
                Text("Clan: ${profile?.clanName}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            SocialChip("CHAT EN VIVO", Icons.Default.Chat, tab == 0) { tab = 0 }
            SocialChip("CLANES", Icons.Default.Groups, tab == 1) { tab = 1 }
            SocialChip("INVITACIONES (${invites.size})", Icons.Default.Mail, tab == 2) { tab = 2 }
            SocialChip("GUERRA DE CLANES", Icons.Default.EmojiEvents, tab == 3) { tab = 3 }
        }

        if (feedback != null) {
            Text(feedback!!, color = HoloGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
        }

        when (tab) {
            0 -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                    SocialChip("GLOBAL", Icons.Default.Chat, chatChannel == "global") { onSwitchChannel("global") }
                    if (!profile?.clanId.isNullOrBlank()) {
                        SocialChip("CLAN", Icons.Default.Groups, chatChannel == "clan_${profile?.clanId}") {
                            onSwitchChannel("clan_${profile?.clanId}")
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PanelGlass)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (chatMessages.isEmpty()) {
                        item { Text("Sé el primero en escribir en este canal.", color = TextSecondary, fontSize = 12.sp) }
                    }
                    items(chatMessages) { m ->
                        val r = PlayerRole.fromRaw(m.senderDisplayRole)
                        val rc = when (r) {
                            PlayerRole.OWNER -> WarmGold
                            PlayerRole.ADMIN -> NeonMagenta
                            PlayerRole.CREATOR -> ElectricViolet
                            else -> NeonCyan
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("[${r.label}]", color = rc, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${m.senderName}:", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(m.text, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = msgInput,
                        onValueChange = { msgInput = it },
                        placeholder = { Text("Escribe un mensaje...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (msgInput.isNotBlank()) {
                                val txt = msgInput
                                msgInput = ""
                                onSendChat(txt) { err -> if (err != null) feedback = err }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Enviar", modifier = Modifier.size(18.dp))
                    }
                }
            }
            1 -> {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier
                            .width(260.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelGlass)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (profile?.clanId.isNullOrBlank()) {
                            Text("CREAR CLAN", color = WarmGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            OutlinedTextField(clanName, { clanName = it }, label = { Text("Nombre", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(clanTag, { clanTag = it.take(5) }, label = { Text("Tag (2-5)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(clanDesc, { clanDesc = it }, label = { Text("Descripción", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = { onCreateClan(clanName, clanTag, clanDesc) { feedback = it } },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("CREAR CLAN", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        } else {
                            Text("TU CLAN: ${profile?.clanName}", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Button(
                                onClick = { onLeaveClan { feedback = it } },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("SALIR DEL CLAN", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(clans) { clan ->
                            val isMine = profile?.clanId == clan.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PanelGlass)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("[${clan.tag}] ${clan.name}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${clan.description} · Líder: ${clan.leaderName} · ${clan.memberUids.size} miembros", color = TextSecondary, fontSize = 10.sp)
                                }
                                if (!isMine && profile?.clanId.isNullOrBlank()) {
                                    Button(onClick = { onJoinClan(clan) { feedback = it } }) { Text("UNIRSE", fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("INVITACIONES RECIBIDAS", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Spacer(Modifier.height(4.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (invites.isEmpty()) item { Text("Sin invitaciones pendientes.", color = TextSecondary, fontSize = 11.sp) }
                            items(invites) { inv ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(PanelGlass).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${inv.fromName} te invita a ${inv.mode} (${inv.teamSize})",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Button(onClick = { onAcceptInvite(inv) { feedback = it } }) { Text("ACEPTAR", fontSize = 9.sp) }
                                        Button(onClick = { onDeclineInvite(inv) { feedback = it } }) { Text("NO", fontSize = 9.sp) }
                                    }
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("INVITAR AMIGOS", color = WarmGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Spacer(Modifier.height(4.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(friends) { fr ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(PanelGlass).padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(fr.displayName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Button(onClick = { onSendInvite(fr.friendUid) { feedback = it } }) { Text("INVITAR", fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                val rankedClans = remember(clans) {
                    clans.sortedByDescending { EvolutionCatalog.clanWarScore(it) }
                }
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(PanelGlass)
                            .border(1.dp, WarmGold.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("GUERRA DE CLANES · TEMPORADA 7", color = WarmGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text("Puntuación = (Victorias × 120) + (Miembros × 45)", color = TextSecondary, fontSize = 10.sp)
                        }
                        val myClan = rankedClans.firstOrNull { it.id == profile?.clanId }
                        Text(
                            text = if (myClan != null) "Tu clan: ${EvolutionCatalog.clanWarScore(myClan)} pts" else "Sin clan asignado",
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (rankedClans.isEmpty()) {
                            item { Text("No hay clanes en guerra todavía. ¡Crea el primero en la pestaña CLANES!", color = TextSecondary, fontSize = 12.sp) }
                        }
                        rankedClans.forEachIndexed { idx, clan ->
                            item(key = clan.id) {
                                val score = EvolutionCatalog.clanWarScore(clan)
                                val isMine = profile?.clanId == clan.id
                                val rankColor = when (idx) {
                                    0 -> WarmGold
                                    1 -> NeonCyan
                                    2 -> NeonMagenta
                                    else -> ElectricViolet
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isMine) rankColor.copy(alpha = 0.16f) else PanelGlass)
                                        .border(1.dp, rankColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${idx + 1} [${clan.tag}] ${clan.name}", color = rankColor, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                        Text("Líder: ${clan.leaderName} · ${clan.memberUids.size} miembros · ${clan.totalWins} victorias", color = TextSecondary, fontSize = 10.sp)
                                    }
                                    Text("$score PTS", color = WarmGold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) NeonCyan.copy(alpha = 0.22f) else PanelGlass)
            .border(1.dp, if (selected) NeonCyan else TextSecondary.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, null, tint = if (selected) NeonCyan else TextSecondary, modifier = Modifier.size(15.dp))
        Text(label, color = if (selected) NeonCyan else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
