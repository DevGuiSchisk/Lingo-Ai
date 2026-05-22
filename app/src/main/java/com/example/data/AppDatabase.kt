package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserStats::class,
        LessonProgress::class,
        WeeklyStudy::class,
        StudentCertificate::class,
        DailyQuest::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lingoDao(): LingoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lingoai_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDb(database.lingoDao())
                }
            }
        }

        suspend fun populateDb(dao: LingoDao) {
            // Seed User statistics
            dao.insertOrUpdateUserStats(UserStats(id = 1, xp = 150, level = 1, coins = 100, dailyStreak = 3, totalMinutesStudied = 4.5))

            // Seed 7 Days Timeline (Lessons)
            val lessons = listOf(
                LessonProgress(
                    lessonId = "d1_grammar",
                    dayNumber = 1,
                    type = "GRAMMAR",
                    title = "Present Simple & Greetings",
                    description = "Aprenda a se apresentar e usar verbos básicos no presente no dia a dia.",
                    completed = true,
                    score = 95,
                    contentData = """{"question1": "How ____ you?", "options1": ["is", "am", "are", "be"], "correct1": "are"}"""
                ),
                LessonProgress(
                    lessonId = "d2_video",
                    dayNumber = 2,
                    type = "VIDEO",
                    title = "Cafeteria: Pedindo um Café",
                    description = "Assista a um diálogo situacional no Starbucks e pratique seu listening comprehensivo.",
                    completed = true,
                    score = 100,
                    contentData = "cafeteria"
                ),
                LessonProgress(
                    lessonId = "d3_conversation",
                    dayNumber = 3,
                    type = "CONVERSATION",
                    title = "Conversa Livre: Meu Dia",
                    description = "Fale sobre sua rotina diária em inglês com nossa Inteligência Artificial.",
                    completed = false,
                    score = 0,
                    contentData = "free_chat_daily_routine"
                ),
                LessonProgress(
                    lessonId = "d4_grammar",
                    dayNumber = 4,
                    type = "GRAMMAR",
                    title = "Present Continuous",
                    description = "Descreva ações que estão acontecendo exatamente agora com 'ing'.",
                    completed = false,
                    score = 0,
                    contentData = ""
                ),
                LessonProgress(
                    lessonId = "d5_video",
                    dayNumber = 5,
                    type = "VIDEO",
                    title = "No Aeroporto: Check-In",
                    description = "Vocabulário de viagem compreensível com diálogos reais de balcão de embarque.",
                    completed = false,
                    score = 0,
                    contentData = "hotel_meeting"
                ),
                LessonProgress(
                    lessonId = "d6_conversation",
                    dayNumber = 6,
                    type = "CONVERSATION",
                    title = "Roleplay: Entrevista de Emprego",
                    description = "Simule uma entrevista com conselhos e correção em tempo real.",
                    completed = false,
                    score = 0,
                    contentData = "job_interview"
                ),
                LessonProgress(
                    lessonId = "d7_exam",
                    dayNumber = 7,
                    type = "EXAM",
                    title = "Exame Final de Módulo",
                    description = "Valide seu conhecimento para desbloquear o seu Certificado de Conclusão do Módulo Iniciante A1.",
                    completed = false,
                    score = 0,
                    contentData = "comprehensive_exam_a1"
                )
            )
            dao.insertLessons(lessons)

            // Seed default weekly studies (Monday -> Sunday)
            val days = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
            val defaultWeeklyStudy = days.mapIndexed { idx, name ->
                // some predefined values to make the chart lively right out of the box
                val minutes = when (idx) {
                    0 -> 45.0
                    1 -> 30.0
                    2 -> 20.0
                    4 -> 15.0
                    else -> 0.0
                }
                WeeklyStudy(dayOfWeek = idx + 1, dayName = name, studyMinutes = minutes)
            }
            dao.insertWeeklyStudyList(defaultWeeklyStudy)

            // Seed Daily Quests
            val quests = listOf(
                DailyQuest("q1", "Praticar 10 min de conversa por áudio", 10, 0, 50, 15),
                DailyQuest("q2", "Completar a lição de gramática de hoje", 1, 0, 30, 10),
                DailyQuest("q3", "Responder a um exercicio situacional", 1, 0, 20, 5)
            )
            dao.insertQuests(quests)
        }
    }
}
