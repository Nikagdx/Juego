package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuoPartner
import com.example.data.model.FriendEntry
import com.example.data.model.MatchInvite
import com.example.ui.theme.AlertRed
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.InterFamily
import com.example.ui.theme.LobbyAccentIce
import com.example.ui.theme.LobbyAmberCta
import com.example.ui.theme.LobbyBorderThin
import com.example.ui.theme.LobbyDarkBase
import com.example.ui.theme.LobbyPanelDark
import com.example.ui.theme.LobbyPanelSteel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold

/**
 * Compact Free Fire style Duo team card placed on the right side of the Lobby.
 * Lets the player see their current teammate or open the quick friends drawer to invite.
 */
@Composable
fun DuoSquadCard(
    myName: String,
    partner: DuoPartner?,
    pendingInviteCount: Int,
    onOpenFriendsDrawer: () -> Unit,
    onLeaveDuo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(172.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(LobbyPanelDark)
            .border(
                width = 0.8.dp,
                color = if (partner != null) HoloGreen.copy(alpha = 0.8f) else if (pendingInviteCount > 0) LobbyAmberCta else LobbyBorderThin,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onOpenFriendsDrawer)
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .testTag("lobby_duo_squad_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = "Equipo Dúo",
                    tint = if (partner != null) HoloGreen else LobbyAccentIce,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = if (partner != null) "EQUIPO (2/2)" else "EQUIPO (1/2)",
                    fontFamily = RajdhaniFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = if (partner != null) HoloGreen else TextPrimary
                )
            }
            if (pendingInviteCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(LobbyAmberCta)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$pendingInviteCount",
                        fontFamily = RajdhaniFamily,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = LobbyDarkBase
                    )
                }
            }
        }

        // My slot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(LobbyDarkBase.copy(alpha = 0.72f))
                .border(0.5.dp, LobbyBorderThin, RoundedCornerShape(2.dp))
                .padding(horizontal = 5.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(HoloGreen))
            Text(
                text = myName.ifBlank { "TÚ" },
                fontFamily = InterFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text("LÍDER", fontFamily = RajdhaniFamily, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = LobbyAmberCta)
        }

        // Partner slot (either empty "+ INVITAR AMIGO" or active teammate with leave button)
        if (partner == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(2.dp))
                    .background(LobbyPanelSteel)
                    .border(0.8.dp, LobbyBorderThin, RoundedCornerShape(2.dp))
                    .clickable(onClick = onOpenFriendsDrawer)
                    .padding(horizontal = 5.dp, vertical = 3.dp)
                    .testTag("lobby_invite_duo_slot"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Invitar a Dúo", tint = LobbyAccentIce, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "INVITAR AMIGOS",
                    fontFamily = RajdhaniFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = TextPrimary
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(HoloGreen.copy(alpha = 0.14f))
                    .border(1.dp, HoloGreen.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = HoloGreen, modifier = Modifier.size(13.dp))
                Text(
                    text = partner.displayName,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onLeaveDuo,
                    modifier = Modifier.size(28.dp).minimumInteractiveComponentSize().testTag("lobby_leave_duo_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Salir del Dúo", tint = AlertRed, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

/**
 * Floating top-center banner when a friend invites you to play Duo.
 */
@Composable
fun IncomingDuoInviteBanner(
    invite: MatchInvite,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
            .background(VoidBlack.copy(alpha = 0.90f))
            .border(1.5.dp, WarmGold, CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag("incoming_duo_invite_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = WarmGold, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.width(170.dp)) {
            Text(
                text = "INVITACIÓN A DÚO",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = WarmGold
            )
            Text(
                text = "${invite.fromName} te invita a jugar (${invite.teamSize})",
                fontSize = 10.5.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Button(
            onClick = onAccept,
            colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("accept_duo_invite_btn")
        ) {
            Text("ACEPTAR", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
        }
        IconButton(
            onClick = onDecline,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(AlertRed.copy(alpha = 0.25f))
                .testTag("decline_duo_invite_btn")
        ) {
            Icon(Icons.Default.Close, contentDescription = "Rechazar", tint = AlertRed, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Collapsible quick Friends & Duo Invite drawer directly inside the Lobby.
 */
@Composable
fun LobbyFriendsDrawer(
    friends: List<FriendEntry>,
    invites: List<MatchInvite>,
    partner: DuoPartner?,
    isGuest: Boolean,
    feedback: String?,
    onInviteDuo: (FriendEntry) -> Unit,
    onAcceptFriend: (String) -> Unit,
    onAcceptInvite: (MatchInvite) -> Unit,
    onDeclineInvite: (MatchInvite) -> Unit,
    onLeaveDuo: () -> Unit,
    onInspectFriend: (FriendEntry) -> Unit = {},
    onOpenFullFriends: () -> Unit,
    onLinkGoogle: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PanelGlass,
        shape = CutCornerShape(topStart = 12.dp, bottomStart = 12.dp),
        modifier = modifier
            .width(292.dp)
            .fillMaxHeight()
            .border(1.5.dp, NeonCyan.copy(alpha = 0.75f), CutCornerShape(topStart = 12.dp, bottomStart = 12.dp))
            .testTag("lobby_friends_drawer")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Text("AMIGOS Y DÚO", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_friends_drawer_btn")) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextPrimary)
                }
            }

            if (!feedback.isNullOrBlank()) {
                Text(
                    text = feedback,
                    fontSize = 10.sp,
                    color = WarmGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (isGuest) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoidBlack.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Inicia sesión con Google para agregar amigos reales, formar equipo e invitar a Dúo.",
                        fontSize = 10.5.sp,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onLinkGoogle,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("INICIAR SESIÓN", fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            // Current Duo Team block
            if (partner != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(HoloGreen.copy(alpha = 0.16f))
                        .border(1.dp, HoloGreen, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TU COMPAÑERO DE DÚO", fontSize = 8.sp, fontWeight = FontWeight.Black, color = HoloGreen)
                        Text(partner.displayName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                    }
                    Button(
                        onClick = onLeaveDuo,
                        colors = ButtonDefaults.buttonColors(containerColor = AlertRed, contentColor = Color.White),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("SALIR", fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (invites.isNotEmpty()) {
                    item {
                        Text("INVITACIONES (${invites.size})", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = WarmGold)
                    }
                    items(invites, key = { it.id.ifBlank { it.fromUid } }) { inv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack.copy(alpha = 0.72f))
                                .border(1.dp, WarmGold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.fromName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                                Text("${inv.mode} · ${inv.teamSize}", fontSize = 9.sp, color = WarmGold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { onAcceptInvite(inv) },
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(HoloGreen.copy(alpha = 0.25f))
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Aceptar", tint = HoloGreen, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDeclineInvite(inv) },
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(AlertRed.copy(alpha = 0.22f))
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Rechazar", tint = AlertRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(2.dp))
                    Text("MIS AMIGOS (${friends.size})", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = HoloGreen)
                }

                if (friends.isEmpty()) {
                    item {
                        Text(
                            if (isGuest) "Sin amigos en modo invitado." else "Aún no tienes amigos. Pulsa «Agregar amigos» para buscarlos.",
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    items(friends, key = { it.friendUid.ifBlank { it.id } }) { f ->
                        val isIncoming = f.isIncomingPending
                        val isOutgoing = f.isOutgoingPending
                        val isPartner = partner?.uid == f.friendUid
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(VoidBlack.copy(alpha = 0.65f))
                                .clickable { onInspectFriend(f) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isIncoming || isOutgoing) WarmGold else HoloGreen)
                                )
                                Column {
                                    Text(f.displayName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        when {
                                            isIncoming -> "Te envió solicitud"
                                            isOutgoing -> "Solicitud enviada"
                                            else -> f.playerCode.ifBlank { "Toca para ver perfil" }
                                        },
                                        fontSize = 8.5.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                            when {
                                isIncoming -> Button(
                                    onClick = { onAcceptFriend(f.friendUid) },
                                    colors = ButtonDefaults.buttonColors(containerColor = HoloGreen, contentColor = VoidBlack),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Text("ACEPTAR", fontSize = 8.5.sp, fontWeight = FontWeight.Black) }
                                isOutgoing -> Text("ENVIADA", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = WarmGold, modifier = Modifier.padding(end = 6.dp))
                                isPartner -> Text("EN DÚO", fontSize = 9.sp, fontWeight = FontWeight.Black, color = HoloGreen, modifier = Modifier.padding(end = 6.dp))
                                else -> Button(
                                    onClick = { onInviteDuo(f) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("drawer_invite_duo_${f.friendUid}")
                                ) { Text("INVITAR", fontSize = 8.5.sp, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                }
            }

            // Open full search screen
            Button(
                onClick = onOpenFullFriends,
                colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("drawer_open_full_friends_btn")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("BUSCAR / AGREGAR AMIGOS", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
