package com.whatsauto.agent.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reply_rules")
data class ReplyRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val keywords: String,
    val replyTemplate: String,
    val matchType: MatchType = MatchType.KEYWORDS_ANY,
    val priority: Int = 10,
    val isEnabled: Boolean = true
)
