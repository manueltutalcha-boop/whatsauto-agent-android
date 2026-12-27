package com.whatsauto.agent.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Panel", Icons.Rounded.Dashboard),
    RULES("rules", "Reglas", Icons.AutoMirrored.Rounded.Rule),
    SIMULATOR("simulator", "Probador", Icons.Rounded.AutoAwesome),
    HISTORY_SETTINGS("history_settings", "Historial", Icons.Rounded.History)
}
