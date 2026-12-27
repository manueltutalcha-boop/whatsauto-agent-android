package com.whatsauto.agent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.whatsauto.agent.BuildConfig
import com.whatsauto.agent.ui.components.PanelCard
import com.whatsauto.agent.ui.components.StatusPill
import com.whatsauto.agent.ui.state.SimulationEvaluation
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimulatorScreen(
    debugSimulateTamper: Boolean,
    onSetDebugSimulateTamper: (Boolean) -> Unit,
    onEvaluate: (senderName: String, message: String) -> SimulationEvaluation,
    onEvaluateMissedCall: (senderName: String) -> SimulationEvaluation
) {
    var senderName by remember { mutableStateOf("Carlos Perez") }
    var incomingMessage by remember { mutableStateOf("Buenas, cuanto cuesta?") }
    var simulateMissedCallMode by remember { mutableStateOf(false) }

    val evaluation = if (simulateMissedCallMode) {
        onEvaluateMissedCall(senderName)
    } else {
        onEvaluate(senderName, incomingMessage)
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

    val quickExamples = listOf(
        "olaaaaa wenos dias",
        "oye cuamto es q bale ese servicio",
        "cual es el presio y ubicasion",
        "urgnte me puedes yamar",
        "Solo te escribia para saludar"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Probador de Reglas",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Simula un mensaje o una llamada perdida de WhatsApp y verifica al instante que responderia MC AutoAgent.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            PanelCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = senderName,
                    onValueChange = { senderName = it },
                    label = { Text("Nombre del remitente") },
                    placeholder = { Text("Ej. Maria Lopez") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = incomingMessage,
                    onValueChange = {
                        incomingMessage = it
                        simulateMissedCallMode = false
                    },
                    label = { Text("Mensaje recibido simulado") },
                    placeholder = { Text("Escribe un mensaje de prueba...") },
                    minLines = 2,
                    maxLines = 4,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { simulateMissedCallMode = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (simulateMissedCallMode) AccentAmber else SurfaceElevated,
                        contentColor = if (simulateMissedCallMode) BackgroundDark else AccentAmber
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.CallMissed, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simular llamada perdida 📞")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Pruebas rapidas de mensajes:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickExamples.forEach { sample ->
                        AssistChip(
                            onClick = {
                                incomingMessage = sample
                                simulateMissedCallMode = false
                            },
                            label = { Text(sample, style = MaterialTheme.typography.labelSmall) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = SurfaceElevated,
                                labelColor = TextPrimary
                            ),
                            border = BorderStroke(1.dp, BorderSubtle)
                        )
                    }
                }
            }
        }

        if (evaluation.blockedByContactFilter || evaluation.outsideSchedule) {
            item {
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AccentAmber.copy(alpha = 0.6f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AccentAmber
                        )
                        Text(
                            text = "Filtro activo impediria el envio real",
                            style = MaterialTheme.typography.titleSmall,
                            color = AccentAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (evaluation.blockedByContactFilter) {
                        Text(
                            text = "• El contacto \"${senderName.ifBlank { "Sin nombre" }}\" esta bloqueado por tu lista de contactos en Ajustes.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (evaluation.outsideSchedule) {
                        Text(
                            text = "• La hora actual esta fuera del horario activo configurado en Ajustes.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            val match = evaluation.matchResult
            if (match != null) {
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AccentEmerald.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = AccentEmerald
                            )
                            Text(
                                text = if (evaluation.isMissedCallSimulation) {
                                    "Regla de llamada perdida activa"
                                } else {
                                    "Coincidencia encontrada"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = AccentEmerald
                            )
                        }
                        StatusPill(
                            text = "P${match.rule.priority}",
                            textColor = AccentEmerald,
                            backgroundColor = AccentEmeraldMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = match.rule.name,
                            textColor = TextPrimary,
                            backgroundColor = SurfaceElevated
                        )
                        StatusPill(
                            text = match.rule.matchType.label,
                            textColor = if (evaluation.isMissedCallSimulation) AccentAmber else AccentEmerald,
                            backgroundColor = if (evaluation.isMissedCallSimulation) AccentAmberMuted else AccentEmeraldMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val matchDetailLabel = match.matchedDetail
                        ?: match.matchedKeyword?.let { "\"$it\"" }
                    if (!matchDetailLabel.isNullOrBlank()) {
                        StatusPill(
                            text = "Detectado: $matchDetailLabel",
                            textColor = AccentAmber,
                            backgroundColor = AccentAmberMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val detailText = buildString {
                        if (evaluation.isMissedCallSimulation) {
                            append("Evento simulado: Llamada perdida de WhatsApp")
                        } else {
                            append("Texto normalizado: \"${match.normalizedIncoming}\"")
                        }
                    }
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BackgroundDark)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceElevated)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = senderName.ifBlank { "Contacto" },
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentAmber
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = evaluation.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.End)
                                .fillMaxWidth(0.9f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AccentEmeraldMuted)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "MC AutoAgent (Respuesta automatica)",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentEmerald
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = match.renderedReply,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            } else {
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (!evaluation.isMissedCallSimulation && incomingMessage.isBlank()) {
                        BorderSubtle
                    } else {
                        AccentRed.copy(alpha = 0.4f)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (!evaluation.isMissedCallSimulation && incomingMessage.isBlank()) {
                                TextSecondary
                            } else {
                                AccentRed
                            }
                        )
                        Text(
                            text = when {
                                evaluation.isMissedCallSimulation -> "Sin regla de llamada perdida activa"
                                incomingMessage.isBlank() -> "Escribe un mensaje para simular"
                                else -> "Sin coincidencia (no se responderia)"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            evaluation.isMissedCallSimulation ->
                                "Activa o crea una regla con modo \"Llamada perdida de WhatsApp\" en la pestana Reglas."
                            incomingMessage.isBlank() ->
                                "Ingresa texto arriba o elige un ejemplo rapido para ver la regla ganadora."
                            else ->
                                "Ninguna regla activa coincide con \"${evaluation.normalizedMessage}\". Puedes activar la regla \"Respuesta General (Respaldo)\" en la pestana Reglas si deseas responder a cualquier mensaje."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (evaluation.isMissedCallSimulation || incomingMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        StatusPill(
                            text = "Silencio seguro activado",
                            textColor = AccentRed,
                            backgroundColor = AccentRedMuted
                        )
                    }
                }
            }
        }

        if (BuildConfig.DEBUG) {
            item {
                PanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AccentRed.copy(alpha = 0.45f)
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
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = AccentRed
                            )
                            Column {
                                Text(
                                    text = "Simular alerta de app clonada",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Solo visible en DEBUG para verificar marca de agua roja y aviso bloqueante.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = debugSimulateTamper,
                            onCheckedChange = onSetDebugSimulateTamper,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BackgroundDark,
                                checkedTrackColor = AccentRed,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SurfaceElevated,
                                uncheckedBorderColor = BorderSubtle
                            )
                        )
                    }
                }
            }
        }
    }
}
