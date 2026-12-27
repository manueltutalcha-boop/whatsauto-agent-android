package com.whatsauto.agent.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.whatsauto.agent.BuildConfig
import com.whatsauto.agent.security.SecurityVault
import com.whatsauto.agent.ui.theme.AccentAmber
import com.whatsauto.agent.ui.theme.AccentEmerald
import com.whatsauto.agent.ui.theme.AccentEmeraldMuted
import com.whatsauto.agent.ui.theme.BackgroundDark
import com.whatsauto.agent.ui.theme.BorderSubtle
import com.whatsauto.agent.ui.theme.SurfaceDark
import com.whatsauto.agent.ui.theme.SurfaceElevated
import com.whatsauto.agent.ui.theme.TextPrimary
import com.whatsauto.agent.ui.theme.TextSecondary

@Composable
fun AboutSupportDialog(
    isCheckingUpdate: Boolean,
    updateFeedbackMessage: String?,
    onCheckUpdatesNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val creatorFull = remember { SecurityVault.creatorFull() }
    val email = remember { SecurityVault.contactEmail() }
    val instagramHandle = remember { SecurityVault.instagramHandle() }
    val instagramUrl = remember { SecurityVault.instagramUrl() }
    val whatsappDisplay = remember { SecurityVault.whatsappDisplay() }
    val whatsappUrl = remember { SecurityVault.whatsappUrl() }
    val websiteUrl = remember { SecurityVault.websiteUrl() }
    val copyrightNotice = remember { SecurityVault.copyrightNotice() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AccentEmeraldMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = AccentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Acerca de y Soporte Oficial",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${SecurityVault.appDisplayName()} v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentEmerald
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Creador / Marca",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = creatorFull,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                }

                ClickableContactRow(
                    icon = Icons.Rounded.AlternateEmail,
                    iconTint = AccentAmber,
                    label = "Correo electronico",
                    value = email,
                    onClick = { openEmail(context, email) }
                )

                ClickableContactRow(
                    icon = Icons.Rounded.PhotoCamera,
                    iconTint = Color(0xFFE1306C),
                    label = "Instagram oficial",
                    value = instagramHandle,
                    onClick = { openUrl(context, instagramUrl) }
                )

                ClickableContactRow(
                    icon = Icons.Rounded.Language,
                    iconTint = AccentEmerald,
                    label = "Sitio Web Oficial",
                    value = websiteUrl,
                    onClick = { openUrl(context, websiteUrl) }
                )

                Button(
                    onClick = { openUrl(context, whatsappUrl) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentEmerald,
                        contentColor = BackgroundDark
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.Chat, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "WhatsApp Directo ($whatsappDisplay)",
                        style = MaterialTheme.typography.labelMedium,
                        color = BackgroundDark
                    )
                }

                HorizontalDivider(color = BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Version instalada",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    StatusPill(
                        text = "v${BuildConfig.VERSION_NAME}",
                        textColor = AccentEmerald,
                        backgroundColor = AccentEmeraldMuted
                    )
                }

                OutlinedButton(
                    onClick = onCheckUpdatesNow,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.5f))
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = AccentEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscando actualizaciones...", color = TextPrimary)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = AccentEmerald
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscar actualizaciones ahora", color = TextPrimary)
                    }
                }

                updateFeedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentEmerald
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = copyrightNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = AccentEmerald)
            }
        }
    )
}

@Composable
private fun ClickableContactRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = "Abrir",
            tint = TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun openEmail(context: Context, email: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$email")
        putExtra(Intent.EXTRA_SUBJECT, "Soporte MC AutoAgent")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
