package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val email: String, // "" for Guest
    val totalWeeks: Int,
    val baseMondayIso: String,
    val spentPoints: Int,
    val focusSessionsDone: Int,
    val securityEnabled: Boolean,
    val securitySalt: String,
    val securityHash: String,
    val lockOnLoad: Boolean,
    val seenWrappedJson: String,
    val themeJson: String,
    val updatedAt: Long
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val profileEmail: String,
    val week: Int,
    val day: Int,
    val startTime: String,
    val endTime: String,
    val title: String,
    val category: String,
    val priority: String,
    val points: Int,
    val sortOrder: Int,
    val done: Boolean,
    val madeUp: Boolean
)

@Entity(tableName = "task_steps")
data class TaskStepEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val profileEmail: String,
    val title: String,
    val done: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "milestones")
data class MilestoneEntity(
    @PrimaryKey val id: String,
    val profileEmail: String,
    val percent: Int,
    val emoji: String,
    val customImagePath: String,
    val title: String,
    val desc: String,
    val bonusTip: String
)

@Entity(tableName = "unlocked_milestones", primaryKeys = ["profileEmail", "week", "milestoneId"])
data class UnlockedMilestoneEntity(
    val profileEmail: String,
    val week: Int,
    val milestoneId: String
)

@Entity(tableName = "custom_rewards")
data class CustomRewardEntity(
    @PrimaryKey val id: String,
    val profileEmail: String,
    val emoji: String,
    val customImagePath: String,
    val title: String,
    val desc: String,
    val cost: Int,
    val redeemedCount: Int
)

@Entity(tableName = "saved_playlists")
data class SavedPlaylistEntity(
    @PrimaryKey val id: String,
    val profileEmail: String,
    val name: String,
    val url: String
)
