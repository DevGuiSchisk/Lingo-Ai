package com.example.data

import androidx.room.*

@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val id: Int = 1,
    val xp: Int = 0,
    val level: Int = 1,
    val coins: Int = 50,
    val dailyStreak: Int = 0,
    val lastActiveDate: String = "",
    val totalMinutesStudied: Double = 0.0
)

@Entity(tableName = "lesson_progress")
data class LessonProgress(
    @PrimaryKey val lessonId: String,
    val dayNumber: Int,
    val type: String, // "GRAMMAR" | "VIDEO" | "CONVERSATION" | "EXAM"
    val title: String,
    val description: String,
    val completed: Boolean = false,
    val score: Int = 0,
    val contentData: String = "" // Contains custom configuration or prompts for exercises to keep the model flexible
)

@Entity(tableName = "weekly_study")
data class WeeklyStudy(
    @PrimaryKey val dayOfWeek: Int, // 1 to 7 (Mon=1, etc.)
    val dayName: String, // "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"
    val studyMinutes: Double = 0.0
)

@Entity(tableName = "student_certificate")
data class StudentCertificate(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentName: String,
    val moduleName: String,
    val issueDate: String,
    val gradeScore: Int
)

@Entity(tableName = "daily_quest")
data class DailyQuest(
    @PrimaryKey val questId: String,
    val title: String,
    val target: Int,
    val currentVal: Int,
    val rewardXp: Int,
    val rewardCoins: Int,
    val completed: Boolean = false
)
