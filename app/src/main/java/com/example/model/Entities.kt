package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_history")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val role: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "DAILY_TASK", "WATCH_AD", "REFERRAL", "WITHDRAWAL"
    val coins: Int,
    val status: String, // "COMPLETED", "PENDING", "FAILED"
    val description: String,
    val details: String = "", // UPI ID / Email details
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "media_items")
data class MediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "IMAGE", "VIDEO", "VOICE", "FILE"
    val prompt: String,
    val uri: String, // Link or simulated/actual storage path
    val fileName: String,
    val fileSize: String,
    val isDownloaded: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_tasks")
data class AutomationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val type: String, // "CLICK", "SCROLL", "GESTURE", "COMBO"
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val intervalMs: Long = 1000L,
    val repeatCount: Int = 1,
    val isEnabled: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)
