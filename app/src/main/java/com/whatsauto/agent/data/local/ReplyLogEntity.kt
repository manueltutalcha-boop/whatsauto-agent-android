package com.whatsauto.agent.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reply_logs")
data class ReplyLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestamp: Long,
    val packageName: String,
    val sender: String,
    val receivedMessage: String,
    val matchedRuleName: String,
    val sentReply: String
)
