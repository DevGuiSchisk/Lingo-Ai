package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LingoDao {

    // --- User Stats ---
    @Query("SELECT * FROM user_stats WHERE id = 1")
    fun getUserStatsFlow(): Flow<UserStats?>

    @Query("SELECT * FROM user_stats WHERE id = 1")
    suspend fun getUserStats(): UserStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUserStats(stats: UserStats)

    // --- Lesson Progress ---
    @Query("SELECT * FROM lesson_progress ORDER BY dayNumber ASC")
    fun getAllLessonsFlow(): Flow<List<LessonProgress>>

    @Query("SELECT * FROM lesson_progress WHERE lessonId = :lessonId")
    suspend fun getLessonById(lessonId: String): LessonProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateLesson(lesson: LessonProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LessonProgress>)

    // --- Weekly Study Stats ---
    @Query("SELECT * FROM weekly_study ORDER BY dayOfWeek ASC")
    fun getWeeklyStudyFlow(): Flow<List<WeeklyStudy>>

    @Query("SELECT * FROM weekly_study WHERE dayOfWeek = :dayOfWeek")
    suspend fun getWeeklyStudyByDay(dayOfWeek: Int): WeeklyStudy?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateWeeklyStudy(study: WeeklyStudy)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeeklyStudyList(studies: List<WeeklyStudy>)

    // --- Certificates ---
    @Query("SELECT * FROM student_certificate ORDER BY id DESC")
    fun getCertificatesFlow(): Flow<List<StudentCertificate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificate(certificate: StudentCertificate)

    // --- Daily Quests ---
    @Query("SELECT * FROM daily_quest")
    fun getDailyQuestsFlow(): Flow<List<DailyQuest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateQuest(quest: DailyQuest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuests(quests: List<DailyQuest>)
}
