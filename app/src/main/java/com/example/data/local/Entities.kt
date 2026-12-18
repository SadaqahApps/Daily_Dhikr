package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val dhikrId: String,
    val bookmarkedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_folders")
data class CustomFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val iconKey: String = "star",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_dhikrs")
data class CustomDhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val title: String,
    val arabic: String,
    val transliteration: String = "",
    val translation: String = "",
    val benefits: String = "",
    val reference: String = "",
    val targetCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_progress", primaryKeys = ["dateKey", "dhikrId"])
data class ProgressEntity(
    val dateKey: String,
    val dhikrId: String,
    val categoryId: String,
    val currentCount: Int,
    val targetCount: Int,
    val completed: Boolean,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "streak_records")
data class StreakRecordEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val morningDone: Boolean = false,
    val eveningDone: Boolean = false,
    val bedtimeDone: Boolean = false,
)
