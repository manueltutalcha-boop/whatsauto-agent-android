package com.whatsauto.agent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
    onEvaluate: (senderName: String, message: String) -> SimulationEvaluation
) {
    var senderName by remember { mutableStateOf("Carlos Perez") }
    var incomingMessage by remember { mutableStateOf("Buenas, cuanto cuesta?") }

    val evaluation = onEvaluate(senderName, incomingMessage)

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
        "Buenas, cuanto cuesta?",
        "Cuanto vale el servicio?",
        "Cual es su horario y ubicacion?",
        "Es urgente, llamame por favor",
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
                    text = "Simula un mensaje entrante de WhatsApp y verifica al instante que responderia el agente.",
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
                    onValueChange = { incomingMessage = it },
                    label = { Text("Mensaje recibido simulado") },
                    placeholder = { Text("Escribe un mensaje de prueba...") },
                    minLines = 2,
                    maxLines = 4,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Pruebas rapidas:",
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
                            onClick = { incomingMessage = sample },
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
                                text = "Coincidencia encontrada",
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
                            textColor = AccentEmerald,
                            backgroundColor = AccentEmeraldMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val detailText = buildString {
                        append("Texto normalizado: \"${match.normalizedIncoming}\"")
                        match.matchedKeyword?.let {
                            append("  •  Palabra detectada: \"$it\"")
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
                                text = incomingMessage,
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
                                text = "WhatsAutoAgent (Respuesta automatica)",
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
                    borderColor = if (incomingMessage.isBlank()) BorderSubtle else AccentRed.copy(alpha = 0.4f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = if (incomingMessage.isBlank()) TextSecondary else AccentRed
                        )
                        Text(
                            text = if (incomingMessage.isBlank()) {
                                "Escribe un mensaje para simular"
                            } else {
                                "Sin coincidencia (no se responderia)"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (incomingMessage.isBlank()) {
                            "Ingresa texto arriba o elige un ejemplo rapido para ver la regla ganadora."
                        } else {
                            "Ninguna regla activa coincide con \"${evaluation.normalizedMessage}\". Puedes activar la regla \"Respuesta General (Respaldo)\" en la pestana Reglas si deseas responder a cualquier mensaje."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (incomingMessage.isNotBlank()) {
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
    }
}
