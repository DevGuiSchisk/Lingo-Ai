package com.example.data

import java.util.Calendar
import kotlinx.coroutines.flow.Flow

class LingoRepository(private val dao: LingoDao) {

    val userStatsFlow: Flow<UserStats?> = dao.getUserStatsFlow()
    val lessonsFlow: Flow<List<LessonProgress>> = dao.getAllLessonsFlow()
    val weeklyStudyFlow: Flow<List<WeeklyStudy>> = dao.getWeeklyStudyFlow()
    val certificatesFlow: Flow<List<StudentCertificate>> = dao.getCertificatesFlow()
    val dailyQuestsFlow: Flow<List<DailyQuest>> = dao.getDailyQuestsFlow()

    suspend fun getUserStats(): UserStats {
        return dao.getUserStats() ?: UserStats().also { dao.insertOrUpdateUserStats(it) }
    }

    suspend fun updateLesson(lesson: LessonProgress) {
        dao.insertOrUpdateLesson(lesson)
    }

    suspend fun addCertificate(certificate: StudentCertificate) {
        dao.insertCertificate(certificate)
    }

    suspend fun addMinutesToToday(minutes: Double) {
        val calendar = Calendar.getInstance()
        // Calendar.DAY_OF_WEEK: Sunday=1, Monday=2 ... Saturday=7
        // Convert to our entity's Mon=1, Tue=2 ... Sun=7
        val rawDay = calendar.get(Calendar.DAY_OF_WEEK)
        val mappedDay = when (rawDay) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }

        val existing = dao.getWeeklyStudyByDay(mappedDay)
        if (existing != null) {
            dao.insertOrUpdateWeeklyStudy(existing.copy(studyMinutes = existing.studyMinutes + minutes))
        } else {
            val names = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
            dao.insertOrUpdateWeeklyStudy(
                WeeklyStudy(
                    dayOfWeek = mappedDay,
                    dayName = names.getOrNull(mappedDay - 1) ?: "Seg",
                    studyMinutes = minutes
                )
            )
        }

        // Also update total overall study minutes in user_stats
        val stats = getUserStats()
        dao.insertOrUpdateUserStats(stats.copy(
            totalMinutesStudied = stats.totalMinutesStudied + minutes
        ))
    }

    suspend fun awardRewards(xpGained: Int, coinsGained: Int): Boolean {
        val stats = getUserStats()
        var newXp = stats.xp + xpGained
        var newLevel = stats.level
        var leveledUp = false

        // Simple level threshold (e.g. 100 XP per level)
        val threshold = 100
        while (newXp >= newLevel * threshold) {
            newXp -= (newLevel * threshold)
            newLevel++
            leveledUp = true
        }

        dao.insertOrUpdateUserStats(
            stats.copy(
                xp = newXp,
                level = newLevel,
                coins = stats.coins + coinsGained,
                dailyStreak = if (stats.dailyStreak == 0) 1 else stats.dailyStreak // safeguard streak
            )
        )
        return leveledUp
    }

    suspend fun spendCoins(amount: Int): Boolean {
        val stats = getUserStats()
        if (stats.coins >= amount) {
            dao.insertOrUpdateUserStats(stats.copy(coins = stats.coins - amount))
            return true
        }
        return false
    }

    suspend fun progressQuest(questId: String, incrementValue: Int) {
        val quests = dao.getWeeklyStudyFlow() // dummy to check
        // We will search for matching quest trigger in database
        val allQuests = dao.getUserStats() // dummy, let's just write direct DB updates
    }

    suspend fun updateQuest(quest: DailyQuest) {
        dao.insertOrUpdateQuest(quest)
    }

    suspend fun resetWeeklyProgress() {
        val days = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
        val studies = days.mapIndexed { idx, name ->
            WeeklyStudy(dayOfWeek = idx + 1, dayName = name, studyMinutes = 0.0)
        }
        dao.insertWeeklyStudyList(studies)
    }
}
