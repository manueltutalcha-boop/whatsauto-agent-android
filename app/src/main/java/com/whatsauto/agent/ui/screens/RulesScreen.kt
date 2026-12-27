package com.whatsauto.agent.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.whatsauto.agent.data.backup.RulesJsonBackup
import com.whatsauto.agent.data.local.MatchType
import com.whatsauto.agent.data.local.ReplyRuleEntity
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    rules: List<ReplyRuleEntity>,
    onToggleRule: (Long, Boolean) -> Unit,
    onSaveRule: (ReplyRuleEntity) -> Unit,
    onDeleteRule: (ReplyRuleEntity) -> Unit,
    onImportRules: (List<ReplyRuleEntity>, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingRule by remember { mutableStateOf<ReplyRuleEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingRule by remember { mutableStateOf<ReplyRuleEntity?>(null) }
    var pendingImportRules by remember { mutableStateOf<List<ReplyRuleEntity>?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val snapshot = rules.toList()
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = RulesJsonBackup.toJson(snapshot)
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("No se pudo abrir el archivo destino.")
                    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(json)
                    }
                    snapshot.size
                }
            }
            result.onSuccess { count ->
                Toast.makeText(
                    context,
                    "Se exportaron $count reglas en JSON.",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "Error al exportar: ${err.message ?: "desconocido"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val parseResult = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: error("No se pudo leer el archivo seleccionado.")
                    val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    RulesJsonBackup.fromJson(text).getOrThrow()
                }
            }
            parseResult.onSuccess { parsed ->
                pendingImportRules = parsed
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    "Archivo JSON invalido: ${err.message ?: "no se pudo leer"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = AccentEmerald,
                contentColor = BackgroundDark,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Nueva regla"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 88.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Reglas de Respuesta",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "Se evaluan en orden de prioridad (menor numero primero). Toca una regla para editarla.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("mc_autoagent_reglas.json") },
                            enabled = rules.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = "Exportar reglas",
                                tint = AccentEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Exportar",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf("application/json", "text/plain", "*/*")
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "Importar reglas",
                                tint = AccentAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Importar",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    PanelCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No hay reglas creadas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pulsa el boton + para agregar tu primera regla automatica o importa un respaldo JSON.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    RuleItemCard(
                        rule = rule,
                        onToggle = { enabled -> onToggleRule(rule.id, enabled) },
                        onEdit = { editingRule = rule },
                        onDelete = { deletingRule = rule }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        RuleEditorDialog(
            initialRule = null,
            onDismiss = { showCreateDialog = false },
            onSave = { newRule ->
                onSaveRule(newRule)
                showCreateDialog = false
            }
        )
    }

    editingRule?.let { current ->
        RuleEditorDialog(
            initialRule = current,
            onDismiss = { editingRule = null },
            onSave = { updated ->
                onSaveRule(updated)
                editingRule = null
            }
        )
    }

    deletingRule?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingRule = null },
            containerColor = SurfaceDark,
            title = { Text("Eliminar regla", color = TextPrimary) },
            text = {
                Text(
                    "Seguro que deseas eliminar \"${target.name}\"?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRule(target)
                        deletingRule = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentRed,
                        contentColor = TextPrimary
                    )
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRule = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    pendingImportRules?.let { imported ->
        AlertDialog(
            onDismissRequest = { pendingImportRules = null },
            containerColor = SurfaceDark,
            title = {
                Text(
                    text = "Importar ${imported.size} reglas",
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Se encontraron ${imported.size} reglas validas en el archivo JSON. Elige como aplicarlas:",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            onImportRules(imported, false)
                            pendingImportRules = null
                            Toast.makeText(
                                context,
                                "Se agregaron ${imported.size} reglas a las actuales.",
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentEmerald,
                            contentColor = BackgroundDark
                        )
                    ) {
                        Text("Agregar a las actuales")
                    }
                    OutlinedButton(
                        onClick = {
                            onImportRules(imported, true)
                            pendingImportRules = null
                            Toast.makeText(
                                context,
                                "Se importaron ${imported.size} reglas (reemplazo total).",
                                Toast.LENGTH_LONG
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AccentRed.copy(alpha = 0.7f))
                    ) {
                        Text("Reemplazar todas", color = AccentRed)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingImportRules = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleItemCard(
    rule: ReplyRuleEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    PanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        borderColor = if (rule.isEnabled) AccentEmerald.copy(alpha = 0.35f) else BorderSubtle
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                StatusPill(
                    text = "P${rule.priority}",
                    textColor = if (rule.isEnabled) AccentEmerald else TextSecondary,
                    backgroundColor = if (rule.isEnabled) AccentEmeraldMuted else SurfaceElevated
                )
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = rule.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = BackgroundDark,
                    checkedTrackColor = AccentEmerald,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SurfaceElevated,
                    uncheckedBorderColor = BorderSubtle
                )
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isSpecialMode = rule.matchType == MatchType.FALLBACK || rule.matchType == MatchType.MISSED_CALL
            StatusPill(
                text = rule.matchType.label,
                textColor = if (isSpecialMode) AccentAmber else TextPrimary,
                backgroundColor = if (isSpecialMode) AccentAmberMuted else SurfaceElevated
            )
        }

        val usesKeywords = rule.matchType != MatchType.FALLBACK && rule.matchType != MatchType.MISSED_CALL
        if (usesKeywords && rule.keywords.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            val chips = rule.keywords
                .split(",", "\n", ";")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.take(8).forEach { keyword ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceElevated)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = keyword,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
                if (chips.size > 8) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceElevated)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "+${chips.size - 8}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentEmerald
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BackgroundDark)
                .padding(10.dp)
        ) {
            Text(
                text = rule.replyTemplate,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar regla",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Eliminar regla",
                    tint = AccentRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleEditorDialog(
    initialRule: ReplyRuleEntity?,
    onDismiss: () -> Unit,
    onSave: (ReplyRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialRule?.name ?: "") }
    var priorityText by remember { mutableStateOf((initialRule?.priority ?: 10).toString()) }
    var matchType by remember { mutableStateOf(initialRule?.matchType ?: MatchType.KEYWORDS_ANY) }
    var keywords by remember { mutableStateOf(initialRule?.keywords ?: "") }
    var replyTemplate by remember { mutableStateOf(initialRule?.replyTemplate ?: "") }
    var isEnabled by remember { mutableStateOf(initialRule?.isEnabled ?: true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AccentEmerald,
        unfocusedBorderColor = BorderSubtle,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = AccentEmerald,
        unfocusedLabelColor = TextSecondary,
        cursorColor = AccentEmerald
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text(
                text = if (initialRule == null) "Nueva Regla" else "Editar Regla",
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("Nombre de la regla") },
                    placeholder = { Text("Ej. Precios, Saludo, Envios") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { input ->
                        priorityText = input.filter { it.isDigit() }.take(3)
                    },
                    label = { Text("Prioridad (1 = mas alta)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Modo de coincidencia",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MatchType.entries.forEach { option ->
                            FilterChip(
                                selected = matchType == option,
                                onClick = { matchType = option },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentEmeraldMuted,
                                    selectedLabelColor = AccentEmerald,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextSecondary
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (matchType == option) AccentEmerald else BorderSubtle
                                )
                            )
                        }
                    }
                    Text(
                        text = matchType.description,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                val requiresKeywords = matchType != MatchType.FALLBACK && matchType != MatchType.MISSED_CALL
                if (requiresKeywords) {
                    OutlinedTextField(
                        value = keywords,
                        onValueChange = {
                            keywords = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                if (matchType == MatchType.KEYWORDS_ANY) {
                                    "Palabras clave (separadas por coma)"
                                } else {
                                    "Texto o frase a detectar"
                                }
                            )
                        },
                        placeholder = { Text("hola, precio, cuanto cuesta") },
                        minLines = 2,
                        maxLines = 4,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = replyTemplate,
                    onValueChange = {
                        replyTemplate = it
                        errorMessage = null
                    },
                    label = { Text("Mensaje de respuesta") },
                    placeholder = { Text("Hola {nombre}, gracias por escribir...") },
                    minLines = 3,
                    maxLines = 6,
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Insertar variable dinamica:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("{nombre}", "{hora}", "{fecha}").forEach { token ->
                            AssistChip(
                                onClick = {
                                    replyTemplate = if (replyTemplate.isEmpty() || replyTemplate.endsWith(" ")) {
                                        "$replyTemplate$token"
                                    } else {
                                        "$replyTemplate $token"
                                    }
                                },
                                label = { Text(token, color = AccentEmerald) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = AccentEmeraldMuted
                                ),
                                border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.4f))
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Regla activa",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BackgroundDark,
                            checkedTrackColor = AccentEmerald
                        )
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedKeywords = keywords.trim()
                    val trimmedReply = replyTemplate.trim()
                    val needsKeywords = matchType != MatchType.FALLBACK && matchType != MatchType.MISSED_CALL
                    when {
                        trimmedName.isEmpty() -> errorMessage = "Ingresa un nombre para la regla."
                        needsKeywords && trimmedKeywords.isEmpty() ->
                            errorMessage = "Ingresa al menos una palabra clave o frase."
                        trimmedReply.isEmpty() -> errorMessage = "Escribe la respuesta automatica."
                        else -> {
                            val parsedPriority = priorityText.toIntOrNull()?.coerceIn(1, 999)
                                ?: when (matchType) {
                                    MatchType.FALLBACK -> 99
                                    MatchType.MISSED_CALL -> 1
                                    else -> 10
                                }
                            onSave(
                                ReplyRuleEntity(
                                    id = initialRule?.id ?: 0L,
                                    name = trimmedName,
                                    keywords = if (needsKeywords) trimmedKeywords else "",
                                    replyTemplate = trimmedReply,
                                    matchType = matchType,
                                    priority = parsedPriority,
                                    isEnabled = isEnabled
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentEmerald,
                    contentColor = BackgroundDark
                )
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
