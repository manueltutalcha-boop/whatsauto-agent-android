package com.whatsauto.agent.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.whatsauto.agent.data.preferences.AgentSettings
import com.whatsauto.agent.security.SecurityVault
import com.whatsauto.agent.ui.components.PanelCard
import com.whatsauto.agent.ui.components.StatusPill
import com.whatsauto.agent.ui.theme.AccentAmber
import com.whatsauto.agent.ui.theme.AccentAmberMuted
import com.whatsauto.agent.ui.theme.AccentEmerald
import com.whatsauto.agent.ui.theme.AccentEmeraldMuted
import com.whatsauto.agent.ui.theme.AccentRed
import com.whatsauto.agent.ui.theme.AccentRedMuted
import com.whatsauto.agent.ui.theme.BackgroundDark
import com.whatsauto.agent.ui.theme.BorderSubtle
import com.whatsauto.agent.ui.theme.SurfaceElevated
import com.whatsauto.agent.ui.theme.TextPrimary
import com.whatsauto.agent.ui.theme.TextSecondary
import com.whatsauto.agent.util.PermissionHelper
import com.whatsauto.agent.util.PermissionStatus

@Composable
fun DashboardScreen(
    settings: AgentSettings,
    permissionStatus: PermissionStatus,
    listenerConnected: Boolean,
    lastDiagnostic: String,
    todayRepliesCount: Int,
    totalRepliesCount: Int,
    activeRulesCount: Int,
    onToggleMaster: (Boolean) -> Unit,
    onRefreshPermissions: () -> Unit,
    onReconnectListener: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val appTitle = remember { SecurityVault.appDisplayName() }
    val appSubtitle = remember { SecurityVault.appSubtitle() }

    val postNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    val needsReconnect = permissionStatus.notificationListenerGranted && !listenerConnected
    val isFullyOperational = settings.masterEnabled &&
        permissionStatus.notificationListenerGranted &&
        listenerConnected

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = appSubtitle,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                IconButton(onClick = onOpenAbout) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Acerca de y Soporte Oficial",
                        tint = TextSecondary
                    )
                }
            }
        }

        item {
            PanelCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = when {
                    isFullyOperational -> AccentEmerald.copy(alpha = 0.6f)
                    settings.masterEnabled -> AccentAmber.copy(alpha = 0.6f)
                    else -> BorderSubtle
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isFullyOperational -> AccentEmeraldMuted
                                        settings.masterEnabled -> AccentAmberMuted
                                        else -> AccentRedMuted
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "Estado maestro",
                                tint = when {
                                    isFullyOperational -> AccentEmerald
                                    settings.masterEnabled -> AccentAmber
                                    else -> AccentRed
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (settings.masterEnabled) "Agente Activado" else "Agente Pausado",
                                style = MaterialTheme.typography.titleLarge
                            )
                            StatusPill(
                                text = when {
                                    isFullyOperational -> "Conectado y escuchando"
                                    settings.masterEnabled && !permissionStatus.notificationListenerGranted ->
                                        "Falta permiso de notificaciones"
                                    settings.masterEnabled && needsReconnect ->
                                        "Servicio desconectado (toca Reconectar)"
                                    else -> "Sin responder automaticamente"
                                },
                                textColor = when {
                                    isFullyOperational -> AccentEmerald
                                    settings.masterEnabled -> AccentAmber
                                    else -> AccentRed
                                },
                                backgroundColor = when {
                                    isFullyOperational -> AccentEmeraldMuted
                                    settings.masterEnabled -> AccentAmberMuted
                                    else -> AccentRedMuted
                                }
                            )
                        }
                    }

                    Switch(
                        checked = settings.masterEnabled,
                        onCheckedChange = onToggleMaster,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BackgroundDark,
                            checkedTrackColor = AccentEmerald,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = SurfaceElevated,
                            uncheckedBorderColor = BorderSubtle
                        )
                    )
                }

                if (needsReconnect) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onReconnectListener,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = BackgroundDark
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reconectar servicio de notificaciones",
                            style = MaterialTheme.typography.labelMedium,
                            color = BackgroundDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBox(
                        title = "Hoy",
                        value = todayRepliesCount.toString(),
                        accent = AccentEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        title = "Total",
                        value = totalRepliesCount.toString(),
                        accent = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        title = "Reglas ON",
                        value = activeRulesCount.toString(),
                        accent = AccentAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val activeAppsLabel = buildList {
                    if (settings.enableWhatsApp) add("WhatsApp")
                    if (settings.enableWhatsAppBusiness) add("WhatsApp Business")
                }.joinToString(" + ").ifEmpty { "Ninguna app seleccionada" }

                val scheduleLabel = if (settings.scheduleEnabled) {
                    "Horario: ${AgentSettings.formatMinutes(settings.scheduleStartMinutes)} - ${AgentSettings.formatMinutes(settings.scheduleEndMinutes)}"
                } else {
                    "Horario: 24/7"
                }

                Text(
                    text = "$activeAppsLabel  •  Cooldown ${settings.cooldownMinutes} min  •  $scheduleLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (lastDiagnostic.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Estado motor: $lastDiagnostic",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFullyOperational) AccentEmerald else TextSecondary
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Centro de Permisos Inteligente",
                    style = MaterialTheme.typography.titleMedium
                )
                StatusPill(
                    text = if (permissionStatus.allRecommendedGranted) "Listo 24/7" else "Revisar",
                    textColor = if (permissionStatus.allRecommendedGranted) AccentEmerald else AccentAmber,
                    backgroundColor = if (permissionStatus.allRecommendedGranted) AccentEmeraldMuted else AccentAmberMuted
                )
            }
        }

        item {
            PermissionCard(
                icon = Icons.Rounded.Security,
                title = "Acceso a Notificaciones",
                badgeText = "Obligatorio",
                description = "Permite leer mensajes entrantes de WhatsApp y responder de forma nativa sin root.",
                isGranted = permissionStatus.notificationListenerGranted,
                buttonLabel = "Abrir Ajustes",
                onActionClick = { PermissionHelper.openNotificationListenerSettings(context) }
            )
        }

        item {
            PermissionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notificaciones de la App",
                badgeText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) "Obligatorio (Android 13+)" else "Concedido",
                description = "Muestra la notificacion discreta del servicio activo con boton rapido para pausar.",
                isGranted = permissionStatus.postNotificationsGranted,
                buttonLabel = "Permitir",
                onActionClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionHelper.openAppNotificationSettings(context)
                    }
                }
            )
        }

        item {
            PermissionCard(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Ignorar Optimizacion de Bateria",
                badgeText = "Recomendado 24/7",
                description = "Evita que Android cierre el agente en segundo plano cuando la pantalla esta apagada.",
                isGranted = permissionStatus.batteryOptimizationIgnored,
                buttonLabel = "Desactivar Ahorro",
                onActionClick = { PermissionHelper.openIgnoreBatteryOptimizationSettings(context) }
            )
        }
    }
}

@Composable
private fun MetricBox(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    badgeText: String,
    description: String,
    isGranted: Boolean,
    buttonLabel: String,
    onActionClick: () -> Unit
) {
    PanelCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isGranted) AccentEmerald.copy(alpha = 0.35f) else AccentAmber.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isGranted) AccentEmeraldMuted else AccentAmberMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isGranted) AccentEmerald else AccentAmber,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = if (isGranted) AccentEmerald else AccentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                StatusPill(
                    text = if (isGranted) "Activo" else badgeText,
                    textColor = if (isGranted) AccentEmerald else AccentAmber,
                    backgroundColor = if (isGranted) AccentEmeraldMuted else AccentAmberMuted
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall
                )

                if (!isGranted) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onActionClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = BackgroundDark
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = BackgroundDark
                        )
                    }
                }
            }
        }
    }
}
