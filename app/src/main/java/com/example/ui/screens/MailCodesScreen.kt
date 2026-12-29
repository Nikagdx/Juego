package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MailMessage
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.HoloGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarmGold

@Composable
fun MailCodesScreen(
    mails: List<MailMessage>,
    onClaimMail: (String, (String) -> Unit) -> Unit,
    onClaimAll: ((String) -> Unit) -> Unit,
    onRedeemCode: (String, (String) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var codeInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    val pendingCount = remember(mails) { mails.count { !it.claimed } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("mail_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
                }
                Icon(Icons.Default.Mail, contentDescription = null, tint = NeonCyan)
                Text("CORREOS Y CÓDIGOS ($pendingCount pendientes)", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
            }
            if (pendingCount > 0) {
                Button(
                    onClick = { onClaimAll { feedback = it } },
                    colors = ButtonDefaults.buttonColors(containerColor = WarmGold, contentColor = VoidBlack),
                    modifier = Modifier.testTag("claim_all_mails_button")
                ) {
                    Text("RECLAMAR TODO", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (!feedback.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                feedback!!,
                color = HoloGreen,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HoloGreen.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Left: Inbox
            Column(modifier = Modifier.weight(1.35f)) {
                Text("BUZÓN DE MENSAJES Y REGALOS", style = MaterialTheme.typography.titleSmall, color = WarmGold)
                Spacer(Modifier.height(6.dp))
                if (mails.isEmpty()) {
                    Surface(
                        color = PanelGlass,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            "No tienes correos aún. Las recompensas, regalos del OWNER y compensaciones aparecerán aquí.",
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mails, key = { it.id }) { mail ->
                            Surface(
                                color = PanelGlass,
                                shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (mail.claimed) TextSecondary.copy(alpha = 0.3f) else NeonCyan.copy(alpha = 0.65f),
                                        CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mail.title, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                        Text(mail.body, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "De: ${mail.senderName} · Expira: ${mail.expiresAtLabel}",
                                            color = TextSecondary.copy(alpha = 0.8f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        if (mail.coins > 0 || mail.diamonds > 0 || !mail.skinId.isNullOrBlank()) {
                                            Text(
                                                "Adjunto: +${mail.coins}M · +${mail.diamonds}D" +
                                                    (if (!mail.skinId.isNullOrBlank()) " · Skin ${mail.skinId}" else ""),
                                                color = WarmGold,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    if (mail.claimed) {
                                        Text("RECLAMADO", color = HoloGreen, style = MaterialTheme.typography.labelSmall)
                                    } else {
                                        Button(
                                            onClick = { onClaimMail(mail.id) { feedback = it } },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)
                                        ) {
                                            Text("RECLAMAR", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Redeem Reward Codes
            Surface(
                color = PanelGlass,
                shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .border(1.2.dp, ElectricViolet.copy(alpha = 0.7f), CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = ElectricViolet)
                        Text("CANJEAR CÓDIGO", style = MaterialTheme.typography.titleMedium, color = ElectricViolet)
                    }
                    Text(
                        "Introduce un código promocional creado por el propietario. Validado directamente en Firestore (un uso por cuenta).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().take(24) },
                        label = { Text("Código promocional") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_code_input")
                    )
                    Button(
                        onClick = {
                            if (codeInput.isNotBlank()) {
                                onRedeemCode(codeInput) {
                                    feedback = it
                                    if (it.startsWith("¡")) codeInput = ""
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_code_button")
                    ) {
                        Text("CANJEAR AHORA", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
