package com.whatsauto.agent.security

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.whatsauto.agent.BuildConfig
import com.whatsauto.agent.ui.theme.AccentEmerald
import com.whatsauto.agent.ui.theme.AccentRed
import com.whatsauto.agent.ui.theme.BackgroundDark
import com.whatsauto.agent.ui.theme.SurfaceDark
import com.whatsauto.agent.ui.theme.TextPrimary
import com.whatsauto.agent.ui.theme.TextSecondary

@Composable
fun SecurityWatermarkContainer(
    isTampered: Boolean,
    isDebugSimulated: Boolean = false,
    onDisableDebugSimulation: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val originalMark = remember { SecurityVault.originalWatermark() }
    val clonedMark = remember { SecurityVault.clonedWatermark() }
    val bannerText = remember { SecurityVault.tamperBanner() }
    val dialogTitle = remember { SecurityVault.tamperDialogTitle() }
    val dialogBody = remember { SecurityVault.tamperDialogBody() }

    var showTamperModal by remember(isTampered) { mutableStateOf(isTampered) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isTampered) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AccentRed)
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    TextButton(onClick = { showTamperModal = true }) {
                        Text("Ver aviso", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }

        // Permanent root-level Canvas watermark (non-touch-blocking)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f)
        ) {
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                if (!isTampered) {
                    val paint = Paint().apply {
                        isAntiAlias = true
                        color = Color(0xFFF8FAFC).copy(alpha = 0.16f).toArgb()
                        textSize = 11f * density
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    }
                    val yPosition = size.height - (86f * density)
                    nativeCanvas.drawText(originalMark, size.width / 2f, yPosition, paint)
                } else {
                    val paint = Paint().apply {
                        isAntiAlias = true
                        color = Color(0xFFEF4444).copy(alpha = 0.24f).toArgb()
                        textSize = 15f * density
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val stepY = 125f * density
                    val stepX = 310f * density
                    nativeCanvas.save()
                    nativeCanvas.rotate(-30f, size.width / 2f, size.height / 2f)
                    var y = -size.height * 0.5f
                    var row = 0
                    while (y < size.height * 1.6f) {
                        var x = -size.width * 0.5f + if (row % 2 == 0) 0f else stepX / 2f
                        while (x < size.width * 1.6f) {
                            nativeCanvas.drawText(clonedMark, x, y, paint)
                            x += stepX
                        }
                        y += stepY
                        row++
                    }
                    nativeCanvas.restore()
                }
            }
        }

        if (isTampered && showTamperModal) {
            AlertDialog(
                onDismissRequest = { /* Blocking warning on tampered copies */ },
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false
                ),
                containerColor = SurfaceDark,
                title = {
                    Text(
                        text = dialogTitle,
                        color = AccentRed,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = dialogBody,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { openExternalUrl(context, SecurityVault.whatsappUrl()) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentEmerald,
                                contentColor = BackgroundDark
                            )
                        ) {
                            Icon(imageVector = Icons.Rounded.Chat, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Contactar por WhatsApp Oficial")
                        }
                        OutlinedButton(
                            onClick = { openExternalUrl(context, SecurityVault.instagramUrl()) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Instagram ${SecurityVault.instagramHandle()}",
                                color = TextPrimary
                            )
                        }
                    }
                },
                confirmButton = {
                    if (BuildConfig.DEBUG && isDebugSimulated && onDisableDebugSimulation != null) {
                        TextButton(onClick = {
                            showTamperModal = false
                            onDisableDebugSimulation()
                        }) {
                            Text("Salir de simulacion (DEBUG)", color = AccentEmerald)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTamperModal = false }) {
                        Text("Entendido", color = TextSecondary)
                    }
                }
            )
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
