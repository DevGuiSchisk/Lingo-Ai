package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiClient
import com.example.ai.ConversationTurnResult
import com.example.data.*
import com.example.speech.AndroidTextToSpeechManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar

class LingoViewModel(
    application: Application,
    private val repository: LingoRepository
) : AndroidViewModel(application) {

    // --- Core Navigation States ---
    var currentTab by mutableStateOf("timeline") // "timeline", "conversation", "stats", "store"
    var activeLesson by mutableStateOf<LessonProgress?>(null)

    // --- Database Flows mapped to UI States ---
    val userStats: StateFlow<UserStats> = repository.userStatsFlow
        .map { it ?: UserStats() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserStats())

    val lessons: StateFlow<List<LessonProgress>> = repository.lessonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weeklyStudy: StateFlow<List<WeeklyStudy>> = repository.weeklyStudyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val certificates: StateFlow<List<StudentCertificate>> = repository.certificatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyQuests: StateFlow<List<DailyQuest>> = repository.dailyQuestsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- State Alerts & Achievements ---
    var levelUpAlert by mutableStateOf<Int?>(null) // Holds level number if just leveled up
    var certificateRewardAlert by mutableStateOf<String?>(null) // Hold module name when awarded
    var achievementGranted by mutableStateOf<String?>(null) // For custom items

    // --- Grammar Quiz State ---
    var currentGrammarIndex by mutableStateOf(0)
    var selectedOptionIndex by mutableStateOf<Int?>(null)
    var isQuestionSubmitted by mutableStateOf(false)
    var activeGrammarScore by mutableStateOf(0)
    var isGrammarFinished by mutableStateOf(false)
    val grammarQuestions = listOf(
        GrammarQuestion(
            id = 1,
            prompt = "Choose the correct greeting for a professional email context:",
            options = listOf("Sup buddy,", "Dear Mr. Johnson,", "Yo!", "Hey there Mr. J,"),
            correctIndex = 1,
            explanation = "Greetings containing 'Dear [Name],' are standard and courteous for business formal letters."
        ),
        GrammarQuestion(
            id = 2,
            prompt = "Complete the sentence: 'She ____ English every day to improve her speaking.'",
            options = listOf("study", "studying", "studies", "is study"),
            correctIndex = 2,
            explanation = "For singular subjects (he/she/it), present simple tense main verbs must have '-s' / '-es'."
        ),
        GrammarQuestion(
            id = 3,
            prompt = "Which of the following is correct to order coffee politely?",
            options = listOf("Give me coffee now.", "I want a coffee.", "I'd like a coffee, please.", "Coffee, quick!"),
            correctIndex = 2,
            explanation = "'I would like' (I'd like) paired with 'please' is the gold standard of polite requesting."
        )
    )

    // --- Situational Video (Comprehensible Input) State ---
    var videoPlaybackSeconds by mutableStateOf(0)
    var isVideoPlaying by mutableStateOf(false)
    var activeVideoSubtitles by mutableStateOf("Welcome to Starbucks! What can we make for you today?")
    var activeVideoTranslation by mutableStateOf("Bem-vindo ao Starbucks! O que podemos fazer para você hoje?")
    var currentChallengeAnswer by mutableStateOf<String?>(null)
    var videoChallengeCompleted by mutableStateOf(false)
    var videoTranslationVisible by mutableStateOf(false)

    // Simulating situational content list of comprehensible clips
    val clips = mapOf(
        "cafeteria" to VideoScenario(
            title = "Starbucks Coffee Situational Scene",
            setting = "Balcão do Starbucks, Seattle. Peça de forma clara educada.",
            lines = listOf(
                "Barista: Hello! Welcome to Starbreeze. What can I get started for you today?" to "Barista: Olá! Bem-vindo ao Starbreeze. O que posso começar para você hoje?",
                "You: Hi there. I would like a medium iced caramel Macchiato, please." to "Você: Olá. Eu gostaria de um Macchiato de caramelo gelado médio, por favor.",
                "Barista: Excellent choice! Would you like that with soy milk, oat milk, or regular whole milk?" to "Barista: Excelente escolha! Você gostaria com leite de soja, de aveia ou integral normal?",
                "You: Oat milk, please. And could you make it half-sweet?" to "Você: Leite de aveia, por favor. E poderia fazer com metade do açúcar?",
                "Barista: Of course! Anyone else with you? Would you like a fresh blueberry muffin?" to "Barista: Claro! Mais alguém com você? Gostaria de um muffin de mirtilo fresco?",
                "You: No, thank you. That will be all for now." to "Você: Não, obrigado. Será apenas isso por enquanto."
            ),
            comprehensionQuestion = "What type of milk did the customer request?",
            options = listOf("Soy milk", "Oat milk", "Regular milk", "Almond milk"),
            correctOptionIdx = 1
        ),
        "hotel_meeting" to VideoScenario(
            title = "Airport Check-In Front Desk",
            setting = "Posto de embarque do aeroporto JFK. Despachando bagagens.",
            lines = listOf(
                "Agent: Good morning! Welcome to Horizon Flyways. Can I see your passport and booking code?" to "Agente: Bom dia! Bem-vindo à Horizon Flyways. Posso ver seu passaporte e código de reserva?",
                "You: Hello, yes. Here is my passport and my airline app boarding pass." to "Você: Olá, sim. Aqui está meu passaporte e o cartão de embarque no app.",
                "Agent: Perfect. Are we checking any luggage today, sir?" to "Agente: Perfeito. Estamos despachando alguma mala hoje, senhor?",
                "You: Just one suitcase. And I have this carry-on backpack." to "Você: Apenas uma mala de viagem. E tenho esta mochila de mão.",
                "Agent: Excellent. Please place your suitcase on the flat scale to the right." to "Agente: Excelente. Por favor coloque a mala de viagem sobre a balança à direita."
            ),
            comprehensionQuestion = "How many bags does the traveler check into flight?",
            options = listOf("Two suitcases", "No suitcases", "One suitcase", "Three luggage sets"),
            correctOptionIdx = 2
        )
    )

    // --- AI Conversation Active Chat States ---
    val aiMessages = androidx.compose.runtime.mutableStateListOf<ChatMessage>()
    var conversationScenario by mutableStateOf("conversa_livre") // "conversa_livre", "cafeteria_roleplay", "job_interview"
    var isSendingToAi by mutableStateOf(false)
    var speechRecognitionState by mutableStateOf("IDLE") // "IDLE", "LISTENING", "PROCESSING", "ERROR"
    var speechErrorMessage by mutableStateOf<String?>(null)
    var partialSpeechText by mutableStateOf("")

    // --- Fast Fluency States & Accelerators ---
    var ttsSpeechRate by mutableStateOf(0.85f) // Learner: 0.85f, Native: 1.15f, Slow: 0.70f
    var studyIntensityMode by mutableStateOf("REGULAR") // "REGULAR" or "FLUENCIA_RAPIDA" (1.5x XP/Moedas multiplier)

    // Shadowing Challenge (Sombra de Voz) States
    var currentShadowingIndex by mutableStateOf(0)
    var shadowingSpeechResultText by mutableStateOf("")
    var shadowingMatchScore by mutableStateOf(0)
    var shadowingEvaluationMessage by mutableStateOf("")

    val shadowingPhrases = listOf(
        ShadowingPhrase(
            id = 1,
            phrase = "I will hit the nail on the head today.",
            translation = "Eu vou direto ao ponto / acertar em cheio hoje.",
            pronunciationTip = "A pronúncia de 'hit the nail' soa como 'hitthena-il' conectada devido ao som de ligação nativo."
        ),
        ShadowingPhrase(
            id = 2,
            phrase = "Let's take it with a grain of salt.",
            translation = "Vamos levar isso com um pé atrás (sem acreditar totalmente).",
            pronunciationTip = "O bloco 'it with a' soa fluidamente como 'it-witha' de forma muito rápida."
        ),
        ShadowingPhrase(
            id = 3,
            phrase = "Don't worry, it is a piece of cake!",
            translation = "Não se preocupe, é canja / moleza pura!",
            pronunciationTip = "'piece of cake' soa como 'pis-əv-keik' com um som sutil de schwa rápido."
        ),
        ShadowingPhrase(
            id = 4,
            phrase = "I need to get my act together quickly.",
            translation = "Eu preciso me organizar / me concentrar rapidamente.",
            pronunciationTip = "Pronuncie 'get my' soando como 'gét-mai' omitindo o som forte de 't'."
        ),
        ShadowingPhrase(
            id = 5,
            phrase = "We are going to make it work through thick and thin.",
            translation = "Nós vamos fazer dar certo nos bons e maus momentos.",
            pronunciationTip = "Conecte 'thick and thin' como 'thick-an-thin', o som do 'd' em 'and' desaparece."
        )
    )

    fun getMultipliedXp(baseXp: Int): Int {
        return if (studyIntensityMode == "FLUENCIA_RAPIDA") (baseXp * 1.5).toInt() else baseXp
    }

    fun getMultipliedCoins(baseCoins: Int): Int {
        return if (studyIntensityMode == "FLUENCIA_RAPIDA") (baseCoins * 1.5).toInt() else baseCoins
    }

    fun updateSpeechRate(rate: Float) {
        ttsSpeechRate = rate
        ttsManager?.setRate(rate)
    }

    fun playShadowingSpeechSource() {
        speakWithTts(shadowingPhrases[currentShadowingIndex].phrase)
    }

    fun nextShadowingPhrase() {
        currentShadowingIndex = (currentShadowingIndex + 1) % shadowingPhrases.size
        shadowingSpeechResultText = ""
        shadowingMatchScore = 0
        shadowingEvaluationMessage = ""
    }

    fun submitShadowingAudioResult(wordRecorded: String) {
        shadowingSpeechResultText = wordRecorded
        val original = shadowingPhrases[currentShadowingIndex].phrase.replace("[.,!?;:]".toRegex(), "").trim().lowercase()
        val recorded = wordRecorded.replace("[.,!?;:]".toRegex(), "").trim().lowercase()

        // Simulating robust sentence keyword coverage
        val keywordsOriginal = original.split("\\s+".toRegex()).filter { it.length > 2 }
        var matches = 0
        keywordsOriginal.forEach { kw ->
            if (recorded.contains(kw)) matches++
        }
        val matchPercent = if (keywordsOriginal.isNotEmpty()) {
            ((matches.toFloat() / keywordsOriginal.size.toFloat()) * 100).toInt().coerceIn(0, 100)
        } else {
            if (recorded.isNotEmpty()) 100 else 0
        }
        shadowingMatchScore = matchPercent

        viewModelScope.launch {
            isSendingToAi = true
            val evaluationText = try {
                val prompt = """
                    Classifique a pronúncia do aluno de forma super amigável e motivadora em português.
                    Frase de Referência Nativa: "${shadowingPhrases[currentShadowingIndex].phrase}"
                    Frase Falada pelo Aluno: "$wordRecorded" (Aproveitamento detectado por similaridade: $matchPercent%).
                    Explique brevemente onde o som conectou (linking sounds) e dê uma dica fonológica de 2 linhas sobre como pronunciar de forma mais fluida.
                    Trate o aluno com entusiasmo pela velocidade de aprendizagem acelerada.
                """.trimIndent()
                
                GeminiClient.generateContent(
                    prompt = prompt,
                    systemInstruction = "Você é um simpático Coach de Pronúncia Nativa de Inglês focado em ajudar alunos brasileiros a atingirem a fluência de forma acelerada."
                )
            } catch (e: Exception) {
                if (matchPercent >= 70) {
                    "Excelente! Pronúncia muito clara e no ritmo correto. Você linkou as consoantes perfeitamente como um nativo. Aproveitamento estimado: $matchPercent%!"
                } else if (matchPercent >= 40) {
                    "Bom trabalho! Conseguiu expressar a maior parte da frase de forma compreensível. Escute o áudio nativo e tente focar nos linking sounds. Aproveitamento estimado: $matchPercent%."
                } else {
                    "A frase foi detectada com algumas discrepâncias. Tente ouvir mais uma vez e fale o mais próximo possível das ondas de áudio nativas. Aproveitamento estimado: $matchPercent%."
                }
            }
            shadowingEvaluationMessage = evaluationText
            isSendingToAi = false

            // Reward on shadowing completion with study intensity multiplier
            val baseBonusXp = if (matchPercent >= 70) 30 else 10
            val baseBonusCoins = if (matchPercent >= 70) 10 else 4
            val leveledUp = repository.awardRewards(getMultipliedXp(baseBonusXp), getMultipliedCoins(baseBonusCoins))
            if (leveledUp) {
                val stats = repository.getUserStats()
                levelUpAlert = stats.level
            }
            repository.addMinutesToToday(3.0)
            progressQuestIncrement("q1", 1) // Voice progress
        }
    }

    private var ttsManager: AndroidTextToSpeechManager? = null

    init {
        // Initialize chats with default welcome assistant introduction greeting
        resetAiChat()
    }

    // --- TTS & STT hooks ---
    fun initTTS(context: android.content.Context) {
        if (ttsManager == null) {
            ttsManager = AndroidTextToSpeechManager(context)
        }
    }

    fun speakWithTts(text: String) {
        ttsManager?.setRate(ttsSpeechRate)
        ttsManager?.speak(text)
    }

    fun stopTts() {
        ttsManager?.stop()
    }

    // --- Navigation Methods ---
    fun navigateToLesson(lesson: LessonProgress) {
        activeLesson = lesson
        // Reset sub states depending on type
        when (lesson.type) {
            "GRAMMAR" -> {
                currentGrammarIndex = 0
                selectedOptionIndex = null
                isQuestionSubmitted = false
                activeGrammarScore = 0
                isGrammarFinished = false
            }
            "VIDEO" -> {
                videoPlaybackSeconds = 0
                isVideoPlaying = false
                videoChallengeCompleted = false
                currentChallengeAnswer = null
                videoTranslationVisible = false
                val scenario = clips[lesson.contentData] ?: clips["cafeteria"]
                activeVideoSubtitles = scenario?.lines?.firstOrNull()?.first ?: ""
                activeVideoTranslation = scenario?.lines?.firstOrNull()?.second ?: ""
            }
            "CONVERSATION" -> {
                conversationScenario = lesson.contentData
                resetAiChat()
            }
            "EXAM" -> {
                currentGrammarIndex = 0
                selectedOptionIndex = null
                isQuestionSubmitted = false
                activeGrammarScore = 0
                isGrammarFinished = false
            }
        }
    }

    fun closeActiveLesson() {
        activeLesson = null
        stopTts()
    }

    // --- Grammar Quiz Operations ---
    fun selectGrammarOption(optionIdx: Int) {
        if (!isQuestionSubmitted) {
            selectedOptionIndex = optionIdx
        }
    }

    fun submitGrammarAnswer(onResult: (Boolean) -> Unit) {
        if (selectedOptionIndex == null || isQuestionSubmitted) return
        isQuestionSubmitted = true
        val currentQ = if (activeLesson?.type == "EXAM") examQuestions[currentGrammarIndex] else grammarQuestions[currentGrammarIndex]
        val correct = selectedOptionIndex == currentQ.correctIndex
        if (correct) {
            activeGrammarScore += 10
        }
        onResult(correct)
    }

    fun nextGrammarQuestion() {
        val listSize = if (activeLesson?.type == "EXAM") examQuestions.size else grammarQuestions.size
        if (currentGrammarIndex < listSize - 1) {
            currentGrammarIndex++
            selectedOptionIndex = null
            isQuestionSubmitted = false
        } else {
            // Finished!
            isGrammarFinished = true
            saveGrammarResult()
        }
    }

    private fun saveGrammarResult() {
        viewModelScope.launch {
            val lesson = activeLesson ?: return@launch
            val listSize = if (lesson.type == "EXAM") examQuestions.size else grammarQuestions.size
            val maxPoints = listSize * 10
            val percent = (activeGrammarScore.toDouble() / maxPoints.toDouble() * 100.0).toInt()

            val updatedLesson = lesson.copy(completed = true, score = percent)
            repository.updateLesson(updatedLesson)

            // Grant Gamification points
            val xpEarned = if (lesson.type == "EXAM") 150 else 40
            val coinsEarned = if (lesson.type == "EXAM") 50 else 15
            val leveledUp = repository.awardRewards(getMultipliedXp(xpEarned), getMultipliedCoins(coinsEarned))
            
            if (leveledUp) {
                val stats = repository.getUserStats()
                levelUpAlert = stats.level
            }

            // Progression of Quests
            progressQuestCompleted("q2") // Completa lição gramática de hoje

            // Add minutes of study
            repository.addMinutesToToday(if (lesson.type == "EXAM") 15.0 else 8.0)

            // If exam score pass threshold (e.g. 70%), unlock Certificate
            if (lesson.type == "EXAM" && percent >= 70) {
                val calendar = Calendar.getInstance()
                val dateStr = "${calendar.get(Calendar.DAY_OF_MONTH)}/${calendar.get(Calendar.MONTH) + 1}/${calendar.get(Calendar.YEAR)}"
                val newCertificate = StudentCertificate(
                    studentName = "Estudante Determinado",
                    moduleName = "Módulo Iniciante de Inglês A1",
                    issueDate = dateStr,
                    gradeScore = percent
                )
                repository.addCertificate(newCertificate)
                certificateRewardAlert = "Módulo Iniciante de Inglês A1"
            }
        }
    }

    // --- Comprehensible Input Video Scene Operations ---
    fun triggerPlayTrigger() {
        isVideoPlaying = !isVideoPlaying
        if (isVideoPlaying) {
            // Start mock audio subtitle playback
            viewModelScope.launch {
                val scenario = clips[activeLesson?.contentData] ?: clips["cafeteria"]
                val lines = scenario?.lines ?: emptyList()
                for (i in videoPlaybackSeconds until lines.size) {
                    if (!isVideoPlaying) break
                    activeVideoSubtitles = lines[i].first
                    activeVideoTranslation = lines[i].second
                    videoPlaybackSeconds = i + 1
                    
                    // Actually Speak the English line for amazing listening immersion!
                    speakWithTts(lines[i].first)
                    
                    kotlinx.coroutines.delay(4500)
                }
                if (videoPlaybackSeconds >= lines.size) {
                    isVideoPlaying = false
                }
            }
        } else {
            stopTts()
        }
    }

    fun selectVideoChallenge(optionIdx: Int) {
        val scenario = clips[activeLesson?.contentData] ?: clips["cafeteria"]
        val correct = optionIdx == scenario?.correctOptionIdx
        if (correct) {
            currentChallengeAnswer = "CORRECT"
            if (!videoChallengeCompleted) {
                videoChallengeCompleted = true
                viewModelScope.launch {
                    val lesson = activeLesson ?: return@launch
                    repository.updateLesson(lesson.copy(completed = true, score = 100))
                    val leveledUp = repository.awardRewards(getMultipliedXp(30), getMultipliedCoins(10))
                    if (leveledUp) {
                        val stats = repository.getUserStats()
                        levelUpAlert = stats.level
                    }
                    repository.addMinutesToToday(6.0)
                    progressQuestCompleted("q3") // Respondeu a exercicio situacional
                }
            }
        } else {
            currentChallengeAnswer = "WRONG"
        }
    }

    // --- AI Chat Roleplay Conversaçao Operations ---
    fun resetAiChat() {
        aiMessages.clear()
        val introductoryLine = when (conversationScenario) {
            "cafeteria_roleplay" -> "Hello! I am your barista at Starbreeze today. What would you like to order today? (Click on the microphone below to order your coffee by voice!)"
            "job_interview" -> "Welcome! Thank you for coming today. Tell me about yourself. What are your strengths? (Pro tip: use simple verbs in the present!)"
            else -> "Hey! I'm your native AI speaking buddy today. Feel free to speak about any topic or ask me about your day. (Fale ou digite algo em inglês para começar!)"
        }
        aiMessages.add(ChatMessage("assistant", introductoryLine, "Olá! Eu sou seu barista no Starbreeze hoje. O que você gostaria de pedir hoje?"))
    }

    fun sendUserMessage(text: String) {
        if (text.trim().isEmpty() || isSendingToAi) return
        
        val cleanedText = text.trim()
        aiMessages.add(ChatMessage("user", cleanedText))
        isSendingToAi = true
        
        viewModelScope.launch {
            val scenarioPrompt = when (conversationScenario) {
                "cafeteria_roleplay" -> "A Starbucks ordering scenario, you play the helpful Barista. User orders drinks."
                "job_interview" -> "A job interview for an IT project assistant. Keep questions simple and concise."
                else -> "An open friendly chatting session. Encourage sharing day stories."
            }
            
            // Build recent chat context histories (max 4 turns)
            val history = aiMessages.takeLast(5).dropLast(1).map {
                it.sender to it.text
            }
            
            val result = GeminiClient.processConversationTurn(cleanedText, scenarioPrompt, history)
            
            aiMessages.add(ChatMessage("assistant", result.reply, result.feedback))
            
            // Automatically speak the assistant's English reply using TTS!
            speakWithTts(result.reply)
            
            isSendingToAi = false

            // Gamify Conversation completions
            repository.awardRewards(getMultipliedXp(15), getMultipliedCoins(5)) // Ganhos pequenos por cada frase enviada
            repository.addMinutesToToday(2.0)
            progressQuestIncrement("q1", 2) // Increments voice study task
        }
    }

    // --- Store Virtual Accessories Operations ---
    fun purchaseStoreItem(coinsCost: Int, itemName: String, onResponse: (String) -> Unit) {
        viewModelScope.launch {
            val success = repository.spendCoins(coinsCost)
            if (success) {
                achievementGranted = itemName
                onResponse("Sucesso! Você desbloqueou '$itemName' para personalizar seu perfil.")
            } else {
                onResponse("Moedas insuficientes! Conclua mais lições diárias no seu timeline para ganhar moedas.")
            }
        }
    }

    // --- Internal Helpers for quests tracking ---
    private suspend fun progressQuestCompleted(questId: String) {
        val allQuests = repository.dailyQuestsFlow.first()
        val targetQ = allQuests.firstOrNull { it.questId == questId }
        if (targetQ != null && !targetQ.completed) {
            repository.updateQuest(targetQ.copy(currentVal = targetQ.target, completed = true))
            repository.awardRewards(targetQ.rewardXp, targetQ.rewardCoins)
        }
    }

    private suspend fun progressQuestIncrement(questId: String, value: Int) {
        val allQuests = repository.dailyQuestsFlow.first()
        val targetQ = allQuests.firstOrNull { it.questId == questId }
        if (targetQ != null && !targetQ.completed) {
            val newVal = (targetQ.currentVal + value).coerceAtMost(targetQ.target)
            val complete = newVal >= targetQ.target
            repository.updateQuest(targetQ.copy(currentVal = newVal, completed = complete))
            if (complete) {
                repository.awardRewards(targetQ.rewardXp, targetQ.rewardCoins)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager?.destroy()
    }

    // --- Extra Exams Questions ---
    val examQuestions = listOf(
        GrammarQuestion(
            id = 1,
            prompt = "Exame: Complete: 'I ____ a student of English at LingoAI.'",
            options = listOf("are", "be", "am", "is"),
            correctIndex = 2,
            explanation = ""
        ),
        GrammarQuestion(
            id = 2,
            prompt = "Exame: How do we politely ask about the price of a coffee?",
            options = listOf("How much is it?", "Give me price.", "Price please.", "Cost what?"),
            correctIndex = 0,
            explanation = ""
        ),
        GrammarQuestion(
            id = 3,
            prompt = "Exame: Complete: 'My brother ____ in New York right now.'",
            options = listOf("lives", "is living", "livelihood", "living"),
            correctIndex = 1,
            explanation = ""
        )
    )
}

data class GrammarQuestion(
    val id: Int,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class VideoScenario(
    val title: String,
    val setting: String,
    val lines: List<Pair<String, String>>, // English to Portuguese
    val comprehensionQuestion: String,
    val options: List<String>,
    val correctOptionIdx: Int
)

data class ChatMessage(
    val sender: String, // "assistant" | "user"
    val text: String,
    val translation: String? = null // Optional assistant feedback or translation
)

data class ShadowingPhrase(
    val id: Int,
    val phrase: String,
    val translation: String,
    val pronunciationTip: String
)
