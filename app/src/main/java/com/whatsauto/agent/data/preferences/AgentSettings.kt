package com.whatsauto.agent.data.preferences

data class AgentSettings(
    val masterEnabled: Boolean = false,
    val enableWhatsApp: Boolean = true,
    val enableWhatsAppBusiness: Boolean = true,
    val ignoreGroups: Boolean = true,
    val cooldownMinutes: Int = 3,
    val replyDelaySeconds: Int = 2,
    val excludedContactsCsv: String = "",
    val useWhitelistMode: Boolean = false,
    val scheduleEnabled: Boolean = false,
    val scheduleStartMinutes: Int = 8 * 60,
    val scheduleEndMinutes: Int = 20 * 60,
    val defaultRulesSeeded: Boolean = false,
    val missedCallRuleSeeded: Boolean = false
) {
    fun isPackageAllowed(packageName: String): Boolean = when (packageName) {
        WHATSAPP_PACKAGE -> enableWhatsApp
        WHATSAPP_BUSINESS_PACKAGE -> enableWhatsAppBusiness
        else -> false
    }

    companion object {
        const val WHATSAPP_PACKAGE = "com.whatsapp"
        const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

        fun formatMinutes(totalMinutes: Int): String {
            val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
            val hours = clamped / 60
            val minutes = clamped % 60
            return "%02d:%02d".format(hours, minutes)
        }
    }
}
