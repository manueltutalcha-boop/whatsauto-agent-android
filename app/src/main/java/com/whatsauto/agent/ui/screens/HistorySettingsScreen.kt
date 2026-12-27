package com.whatsauto.agent.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.whatsauto.agent.BuildConfig
import com.whatsauto.agent.data.local.ReplyLogEntity
import com.whatsauto.agent.data.preferences.AgentSettings
import com.whatsauto.agent.security.SecurityVault
import com.whatsauto.agent.ui.components.PanelCard
import com.whatsauto.agent.ui.components.StatusPill
import com.whatsauto.agent.ui.theme.AccentAmber
import com.whatsauto.agent.ui.theme.AccentAmberMuted
import com.whatsauto.agent.ui.theme.AccentEmerald
import com.whatsauto.agent.ui.theme.AccentEmeraldMuted
import com.whatsauto.agent.ui.theme.AccentRed
import com.whatsauto.agent.ui.theme.BackgroundDark
import com.whatsauto.agent.ui.theme.BorderSubtle
import com.whatsauto.agent.ui.theme.SurfaceDark
import com.whatsauto.agent.ui.theme.SurfaceElevated
import com.whatsauto.agent.ui.theme.TextPrimary
import com.whatsauto.agent.ui.theme.TextSecondary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistorySettingsScreen(
    logs: List<ReplyLogEntity>,
    settings: AgentSettings,
    onClearHistory: () -> Unit,
    onSetEnableWhatsApp: (Boolean) -> Unit,
    onSetEnableWhatsAppBusiness: (Boolean) -> Unit,
    onSetIgnoreGroups: (Boolean) -> Unit,
    onSetCooldownMinutes: (Int) -> Unit,
    onSetReplyDelaySeconds: (Int) -> Unit,
    onSetExcludedContactsCsv: (String) -> Unit,
    onSetUseWhitelistMode: (Boolean) -> Unit,
    onSetScheduleEnabled: (Boolean) -> Unit,
    onSetScheduleRange: (Int, Int) -> Unit,
    onOpenAbout: () -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Historial, 1 = Ajustes
    var showClearDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Historial y Ajustes",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onOpenAbout) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Acerca de y Soporte Oficial",
                        tint = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SectionTabButton(
                    title = "Historial (${logs.size})",
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    modifier = Modifier.weight(1f)
                )
                SectionTabButton(
                    title = "Ajustes",
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectedSection == 0) {
            HistorySection(
                logs = logs,
                onRequestClear = { showClearDialog = true }
            )
        } else {
            SettingsSection(
                settings = settings,
                onSetEnableWhatsApp = onSetEnableWhatsApp,
                onSetEnableWhatsAppBusiness = onSetEnableWhatsAppBusiness,
                onSetIgnoreGroups = onSetIgnoreGroups,
                onSetCooldownMinutes = onSetCooldownMinutes,
                onSetReplyDelaySeconds = onSetReplyDelaySeconds,
                onSetExcludedContactsCsv = onSetExcludedContactsCsv,
                onSetUseWhitelistMode = onSetUseWhitelistMode,
                onSetScheduleEnabled = onSetScheduleEnabled,
                onSetScheduleRange = onSetScheduleRange,
                onOpenAbout = onOpenAbout
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Limpiar historial", color = TextPrimary) },
            text = {
                Text(
                    "Se eliminaran todos los registros de respuestas enviadas.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentRed,
                        contentColor = TextPrimary
                    )
                ) {
                    Text("Limpiar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SectionTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AccentEmeraldMuted else SurfaceDark)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) AccentEmerald else TextSecondary
        )
    }
}

@Composable
private fun HistorySection(
    logs: List<ReplyLogEntity>,
    onRequestClear: () -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.getDefault())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (logs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onRequestClear) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = AccentRed
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Limpiar historial", color = AccentRed)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Aun no se han enviado respuestas",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Cuando el agente responda automaticamente a un mensaje de WhatsApp o WhatsApp Business, aparecera aqui con fecha, remitente y regla activada.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val formattedTime = Instant.ofEpochMilli(log.timestamp)
                    .atZone(ZoneId.systemDefault())
                    .format(formatter)
                val appBadge = if (log.packageName == AgentSettings.WHATSAPP_BUSINESS_PACKAGE) {
                    "WA Business"
                } else {
                    "WhatsApp"
                }

                PanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = log.sender,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = log.matchedRuleName,
                            textColor = AccentEmerald,
                            backgroundColor = AccentEmeraldMuted
                        )
                        StatusPill(
                            text = appBadge,
                            textColor = TextSecondary,
                            backgroundColor = SurfaceElevated
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Recibido: \"${log.receivedMessage}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enviado: \"${log.sentReply}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSection(
    settings: AgentSettings,
    onSetEnableWhatsApp: (Boolean) -> Unit,
    onSetEnableWhatsAppBusiness: (Boolean) -> Unit,
    onSetIgnoreGroups: (Boolean) -> Unit,
    onSetCooldownMinutes: (Int) -> Unit,
    onSetReplyDelaySeconds: (Int) -> Unit,
    onSetExcludedContactsCsv: (String) -> Unit,
    onSetUseWhitelistMode: (Boolean) -> Unit,
    onSetScheduleEnabled: (Boolean) -> Unit,
    onSetScheduleRange: (Int, Int) -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    var contactsDraft by remember { mutableStateOf(settings.excludedContactsCsv) }
    var savedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(settings.excludedContactsCsv) {
        if (contactsDraft != settings.excludedContactsCsv) {
            contactsDraft = settings.excludedContactsCsv
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AccentEmerald,
        unfocusedBorderColor = BorderSubtle,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = AccentEmerald,
        unfocusedLabelColor = TextSecondary,
        cursorColor = AccentEmerald
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Aplicaciones Monitoreadas",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleSettingRow(
                    title = "WhatsApp",
                    subtitle = "Paquete com.whatsapp",
                    checked = settings.enableWhatsApp,
                    onCheckedChange = onSetEnableWhatsApp
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleSettingRow(
                    title = "WhatsApp Business",
                    subtitle = "Paquete com.whatsapp.w4b",
                    checked = settings.enableWhatsAppBusiness,
                    onCheckedChange = onSetEnableWhatsAppBusiness
                )
                Spacer(modifier = Modifier.height(10.dp))
                ToggleSettingRow(
                    title = "Ignorar chats grupales",
                    subtitle = "Evita responder automaticamente en grupos",
                    checked = settings.ignoreGroups,
                    onCheckedChange = onSetIgnoreGroups
                )
            }
        }

        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Anti-Spam y Retardo Humano",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cooldown por contacto", style = MaterialTheme.typography.titleSmall)
                    StatusPill(
                        text = "${settings.cooldownMinutes} min",
                        textColor = AccentEmerald,
                        backgroundColor = AccentEmeraldMuted
                    )
                }
                Text(
                    text = "Tiempo minimo antes de volver a responder al mismo contacto.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 1, 3, 5, 10, 30, 60).forEach { mins ->
                        FilterChip(
                            selected = settings.cooldownMinutes == mins,
                            onClick = { onSetCooldownMinutes(mins) },
                            label = { Text(if (mins == 0) "Sin pausa" else "${mins}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentEmeraldMuted,
                                selectedLabelColor = AccentEmerald,
                                containerColor = SurfaceElevated,
                                labelColor = TextSecondary
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (settings.cooldownMinutes == mins) AccentEmerald else BorderSubtle
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Retardo antes de enviar", style = MaterialTheme.typography.titleSmall)
                    StatusPill(
                        text = "${settings.replyDelaySeconds} seg",
                        textColor = AccentAmber,
                        backgroundColor = AccentAmberMuted
                    )
                }
                Slider(
                    value = settings.replyDelaySeconds.toFloat(),
                    onValueChange = { onSetReplyDelaySeconds(it.roundToInt()) },
                    valueRange = 0f..15f,
                    steps = 14,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentEmerald,
                        activeTrackColor = AccentEmerald,
                        inactiveTrackColor = SurfaceElevated
                    )
                )
            }
        }

        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Filtro de Contactos",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Coincidencia exacta o parcial sin distinguir mayusculas ni tildes.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !settings.useWhitelistMode,
                        onClick = { onSetUseWhitelistMode(false) },
                        label = { Text("Lista negra (Excluir)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentEmeraldMuted,
                            selectedLabelColor = AccentEmerald,
                            containerColor = SurfaceElevated,
                            labelColor = TextSecondary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (!settings.useWhitelistMode) AccentEmerald else BorderSubtle
                        )
                    )
                    FilterChip(
                        selected = settings.useWhitelistMode,
                        onClick = { onSetUseWhitelistMode(true) },
                        label = { Text("Lista blanca (Solo estos)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentAmberMuted,
                            selectedLabelColor = AccentAmber,
                            containerColor = SurfaceElevated,
                            labelColor = TextSecondary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (settings.useWhitelistMode) AccentAmber else BorderSubtle
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = contactsDraft,
                    onValueChange = {
                        contactsDraft = it
                        savedFeedback = false
                    },
                    label = {
                        Text(
                            if (settings.useWhitelistMode) {
                                "Contactos permitidos (separados por coma)"
                            } else {
                                "Contactos excluidos (separados por coma)"
                            }
                        )
                    },
                    placeholder = { Text("Mama, Papa, Jefe, VIP") },
                    minLines = 2,
                    maxLines = 4,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (savedFeedback) "Lista guardada" else "Deja vacio para aplicar a todos",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (savedFeedback) AccentEmerald else TextSecondary
                    )
                    Button(
                        onClick = {
                            onSetExcludedContactsCsv(contactsDraft.trim())
                            savedFeedback = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentEmerald,
                            contentColor = BackgroundDark
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar")
                    }
                }
            }
        }

        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                ToggleSettingRow(
                    title = "Horario activo opcional",
                    subtitle = if (settings.scheduleEnabled) {
                        "Solo responde dentro del rango horario"
                    } else {
                        "Desactivado: responde 24/7"
                    },
                    checked = settings.scheduleEnabled,
                    onCheckedChange = onSetScheduleEnabled
                )

                if (settings.scheduleEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val h = settings.scheduleStartMinutes / 60
                                val m = settings.scheduleStartMinutes % 60
                                TimePickerDialog(
                                    context,
                                    { _, selectedHour, selectedMinute ->
                                        onSetScheduleRange(
                                            selectedHour * 60 + selectedMinute,
                                            settings.scheduleEndMinutes
                                        )
                                    },
                                    h,
                                    m,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                tint = AccentEmerald
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Inicio: ${AgentSettings.formatMinutes(settings.scheduleStartMinutes)}",
                                color = TextPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val h = settings.scheduleEndMinutes / 60
                                val m = settings.scheduleEndMinutes % 60
                                TimePickerDialog(
                                    context,
                                    { _, selectedHour, selectedMinute ->
                                        onSetScheduleRange(
                                            settings.scheduleStartMinutes,
                                            selectedHour * 60 + selectedMinute
                                        )
                                    },
                                    h,
                                    m,
                                    true
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccessTime,
                                contentDescription = null,
                                tint = AccentAmber
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Fin: ${AgentSettings.formatMinutes(settings.scheduleEndMinutes)}",
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        item {
            PanelCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAbout),
                borderColor = AccentEmerald.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = AccentEmerald
                        )
                        Column {
                            Text(
                                text = "Acerca de y Soporte Oficial",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${SecurityVault.creatorFull()} • v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    StatusPill(
                        text = "Abrir",
                        textColor = AccentEmerald,
                        backgroundColor = AccentEmeraldMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BackgroundDark,
                checkedTrackColor = AccentEmerald,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = BorderSubtle
            )
        )
    }
}
