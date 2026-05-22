package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.*
import com.example.speech.AndroidSpeechToTextManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Primary Color Accents
val Indigo60 = Color(0xFF3F51B5)
val Teal40 = Color(0xFF009688)
val Amber50 = Color(0xFFFF9800)
val DarkGrey90 = Color(0xFF1E1E24)
val SlateBackground = Color(0xFFF4F6FA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LingoAppMainScreen(viewModel: LingoViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val userStats by viewModel.userStats.collectAsState()

    // Initialize TTS when screen starts
    LaunchedEffect(Unit) {
        viewModel.initTTS(context.applicationContext)
    }

    // Checking recording audio permission launcher
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Permissão de microfone negada. Use a digitação para conversar com o assistente.", Toast.LENGTH_LONG).show()
        }
    }

    // Set up Speech Recognition manager
    val speechManager = remember(hasMicPermission) {
        if (hasMicPermission) {
            AndroidSpeechToTextManager(
                context = context,
                onResult = { word ->
                    viewModel.partialSpeechText = ""
                    viewModel.sendUserMessage(word)
                },
                onPartial = { partial ->
                    viewModel.partialSpeechText = partial
                },
                onError = { error ->
                    viewModel.speechErrorMessage = error
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                },
                onStateChange = { state ->
                    viewModel.speechRecognitionState = state.name
                }
            )
        } else {
            null
        }
    }

    DisposableEffect(speechManager) {
        onDispose {
            speechManager?.destroy()
        }
    }

    // Level-Up alert trigger dialog
    if (viewModel.levelUpAlert != null) {
        AlertDialog(
            onDismissRequest = { viewModel.levelUpAlert = null },
            icon = { Icon(Icons.Default.Celebration, contentDescription = "Level Up!", tint = Amber50, modifier = Modifier.size(40.dp)) },
            title = {
                Text(
                    "Subiu de Nível!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    color = Indigo60
                )
            },
            text = {
                Text(
                    "Parabéns! Suas horas de estudo e conversação valeram a pena. Você alcançou o nível ${viewModel.levelUpAlert}! 🎉 Continue completando tarefas e lições diárias no seu cronograma.",
                    textAlign = TextAlign.Center,
                    fontSize = 16.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.levelUpAlert = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo60)
                ) {
                    Text("Incrível, continuar!")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Award Certificate dialog
    if (viewModel.certificateRewardAlert != null) {
        AlertDialog(
            onDismissRequest = { viewModel.certificateRewardAlert = null },
            icon = { Icon(Icons.Default.MilitaryTech, contentDescription = "Certificado!", tint = Amber50, modifier = Modifier.size(48.dp)) },
            title = {
                Text(
                    "Certificado Desbloqueado!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center,
                    color = Teal40
                )
            },
            text = {
                Text(
                    "Fantástico! Você concluiu com louvor o exame final do módulo e conquistou o diploma oficial para: '${viewModel.certificateRewardAlert}'.\n\nAbra a aba 'Progresso' para conferir e compartilhar seu certificado!",
                    textAlign = TextAlign.Center,
                    fontSize = 15.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.certificateRewardAlert = null
                        viewModel.currentTab = "stats"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal40)
                ) {
                    Text("Ver Meu Certificado 📜")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_screen_scaffold"),
        containerColor = SlateBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            color = Indigo60,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("L", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "LingoAI",
                            fontWeight = FontWeight.ExtraBold,
                            color = Indigo60,
                            fontSize = 22.sp
                        )
                    }
                },
                actions = {
                    // Gamification status indicators
                    IconButton(
                        onClick = { viewModel.currentTab = "store" },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Amber50.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = "Moedas", tint = Amber50, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${userStats.coins}",
                                color = Amber50,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Teal40.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.ElectricBolt, contentDescription = "Streak", tint = Teal40, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "${userStats.dailyStreak} Dias",
                            color = Teal40,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            if (viewModel.activeLesson == null) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    NavigationBarItem(
                        selected = viewModel.currentTab == "timeline",
                        onClick = { viewModel.currentTab = "timeline" },
                        icon = { Icon(Icons.Default.Route, contentDescription = "Timeline") },
                        label = { Text("Cronograma", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Indigo60,
                            selectedTextColor = Indigo60,
                            indicatorColor = Indigo60.copy(alpha = 0.15f)
                        )
                    )
                    NavigationBarItem(
                        selected = viewModel.currentTab == "conversation",
                        onClick = { viewModel.currentTab = "conversation" },
                        icon = { Icon(Icons.Default.Mic, contentDescription = "Conversa AI") },
                        label = { Text("Conversa AI", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Indigo60,
                            selectedTextColor = Indigo60,
                            indicatorColor = Indigo60.copy(alpha = 0.15f)
                        )
                    )
                    NavigationBarItem(
                        selected = viewModel.currentTab == "stats",
                        onClick = { viewModel.currentTab = "stats" },
                        icon = { Icon(Icons.Default.BarChart, contentDescription = "Progresso") },
                        label = { Text("Progresso", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Indigo60,
                            selectedTextColor = Indigo60,
                            indicatorColor = Indigo60.copy(alpha = 0.15f)
                        )
                    )
                    NavigationBarItem(
                        selected = viewModel.currentTab == "store",
                        onClick = { viewModel.currentTab = "store" },
                        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = "Premios") },
                        label = { Text("Missões", fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Indigo60,
                            selectedTextColor = Indigo60,
                            indicatorColor = Indigo60.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val activeLesson = viewModel.activeLesson
            if (activeLesson != null) {
                // If there is an active lesson flow running, we open the corresponding exercise view!
                when (activeLesson.type) {
                    "GRAMMAR", "EXAM" -> GrammarExerciseScreen(viewModel = viewModel)
                    "VIDEO" -> VideoScenarioScreen(viewModel = viewModel)
                    "CONVERSATION" -> ConversationScreen(
                        viewModel = viewModel,
                        hasMicPermission = hasMicPermission,
                        onRequestMicPermission = {
                            requestPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                        },
                        speechManager = speechManager
                    )
                }
            } else {
                // Standard Tab views
                when (viewModel.currentTab) {
                    "timeline" -> TimelineTab(viewModel)
                    "conversation" -> AIConversationDashboard(viewModel)
                    "stats" -> StatsProgressTab(viewModel)
                    "store" -> GamificationAndStoreTab(viewModel)
                }
            }
        }
    }
}

// --- TAB 1: DAILY TIMELINE & ROADMAP ---
@Composable
fun TimelineTab(viewModel: LingoViewModel) {
    val lessons by viewModel.lessons.collectAsState()
    val userStats by viewModel.userStats.collectAsState()
    var showShadowingDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // -- SHADOWING PRACTICE POP-UP DIALOG --
    if (showShadowingDialog) {
        val currentPhrase = viewModel.shadowingPhrases[viewModel.currentShadowingIndex]
        var isListeningLocally by remember { mutableStateOf(false) }

        // Check local microphone permissions inside dialog
        var localHasMicPermission by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            )
        }

        val localRequestPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            localHasMicPermission = isGranted
            if (!isGranted) {
                Toast.makeText(context, "Permissão necessária para reconhecer sua fala.", Toast.LENGTH_SHORT).show()
            }
        }

        val shadowingSpeechManager = remember(localHasMicPermission) {
            if (localHasMicPermission) {
                AndroidSpeechToTextManager(
                    context = context,
                    onResult = { word ->
                        isListeningLocally = false
                        viewModel.submitShadowingAudioResult(word)
                    },
                    onPartial = { _ -> },
                    onError = { error ->
                        isListeningLocally = false
                        Toast.makeText(context, "Erro de áudio: $error", Toast.LENGTH_SHORT).show()
                    },
                    onStateChange = { state ->
                        isListeningLocally = state.name == "LISTENING"
                    }
                )
            } else {
                null
            }
        }

        DisposableEffect(shadowingSpeechManager) {
            onDispose {
                shadowingSpeechManager?.destroy()
            }
        }

        AlertDialog(
            onDismissRequest = { 
                showShadowingDialog = false 
                shadowingSpeechManager?.cancel()
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Hearing,
                        contentDescription = "Sombra",
                        tint = Teal40,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Sombra de Pronúncia 🗣️",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = DarkGrey90
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Escute a frase nativa e repita em voz alta para receber feedback instantâneo da inteligência artificial!",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )

                    // Target Native Phrase Container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF9F9FA), RoundedCornerShape(16.dp))
                            .border(BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f)), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "FRASE NATIVA:",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Teal40,
                                    letterSpacing = 1.sp
                                )
                                // Speaks the audio with custom speed rate!
                                IconButton(
                                    onClick = { viewModel.playShadowingSpeechSource() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.VolumeUp,
                                        contentDescription = "Ouvir",
                                        tint = Teal40,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "\"${currentPhrase.phrase}\"",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = DarkGrey90
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Tradução: ${currentPhrase.translation}",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Pronunciation Pro Tip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Indigo60.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                "DICA DE CONECTIVOS (LINKING SOUNDS):",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Indigo60
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                currentPhrase.pronunciationTip,
                                fontSize = 12.sp,
                                color = DarkGrey90,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    // Mic Status / Action Section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isListeningLocally) {
                            Text(
                                "Gravando... Fale agora!",
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Red,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // Animating sound waves mock
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(24.dp)
                            ) {
                                val anim = rememberInfiniteTransition(label = "Waves")
                                val h1 by anim.animateFloat(
                                    initialValue = 10f, targetValue = 30f,
                                    animationSpec = infiniteRepeatable(tween(250, easing = LinearEasing), RepeatMode.Reverse), label = "h1"
                                )
                                val h2 by anim.animateFloat(
                                    initialValue = 25f, targetValue = 8f,
                                    animationSpec = infiniteRepeatable(tween(300, easing = LinearEasing), RepeatMode.Reverse), label = "h2"
                                )
                                val h3 by anim.animateFloat(
                                    initialValue = 5f, targetValue = 35f,
                                    animationSpec = infiniteRepeatable(tween(200, easing = LinearEasing), RepeatMode.Reverse), label = "h3"
                                )
                                Box(modifier = Modifier.width(4.dp).height(h1.dp).background(Color.Red, RoundedCornerShape(2.dp)))
                                Box(modifier = Modifier.width(4.dp).height(h2.dp).background(Color.Red, RoundedCornerShape(2.dp)))
                                Box(modifier = Modifier.width(4.dp).height(h3.dp).background(Color.Red, RoundedCornerShape(2.dp)))
                                Box(modifier = Modifier.width(4.dp).height(h2.dp).background(Color.Red, RoundedCornerShape(2.dp)))
                                Box(modifier = Modifier.width(4.dp).height(h1.dp).background(Color.Red, RoundedCornerShape(2.dp)))
                            }
                        } else {
                            Text(
                                if (viewModel.shadowingSpeechResultText.isEmpty()) "Clique no botão e repita a frase:" else "Frase capturada:",
                                fontSize = 13.sp,
                                color = Color.Gray
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Mic record button
                        Button(
                            onClick = {
                                if (!localHasMicPermission) {
                                    localRequestPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                } else {
                                    if (isListeningLocally) {
                                        shadowingSpeechManager?.stopListening()
                                    } else {
                                        shadowingSpeechManager?.startListening()
                                    }
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isListeningLocally) Color.Red else Teal40
                            ),
                            modifier = Modifier.size(64.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                imageVector = if (isListeningLocally) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Gravar",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Answer captured matching score card
                    if (viewModel.shadowingSpeechResultText.isNotEmpty()) {
                        Divider(color = Color.LightGray.copy(alpha = 0.5f))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "SUA PALAVRA:",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                letterSpacing = 1.sp
                            )
                            Text(
                                "\"${viewModel.shadowingSpeechResultText}\"",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = DarkGrey90
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Match score bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Aproveitamento: ${viewModel.shadowingMatchScore}%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (viewModel.shadowingMatchScore >= 70) Teal40 else if (viewModel.shadowingMatchScore >= 40) Amber50 else Color.Red
                                )
                                Text(
                                    if (viewModel.shadowingMatchScore >= 70) "Excelente! 🌟" else if (viewModel.shadowingMatchScore >= 40) "Bom progresso! 👍" else "Tente de novo! 💪",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (viewModel.shadowingMatchScore >= 70) Teal40 else if (viewModel.shadowingMatchScore >= 40) Amber50 else Color.Red
                                )
                            }

                            LinearProgressIndicator(
                                progress = { viewModel.shadowingMatchScore.toFloat() / 100f },
                                color = if (viewModel.shadowingMatchScore >= 70) Teal40 else if (viewModel.shadowingMatchScore >= 40) Amber50 else Color.Red,
                                trackColor = Color.LightGray.copy(alpha = 0.3f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // AI evaluation feedback response
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF0F4FC), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Text(
                                        "COACH DE PRONÚNCIA IA 🤖:",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Indigo60
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (viewModel.isSendingToAi) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Indigo60)
                                            Text("IA analisando sua fala...", fontSize = 12.sp, color = Color.Gray)
                                        }
                                    } else {
                                        Text(
                                            viewModel.shadowingEvaluationMessage,
                                            fontSize = 12.sp,
                                            color = DarkGrey90,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.nextShadowingPhrase() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Indigo60),
                        border = BorderStroke(1.dp, Indigo60)
                    ) {
                        Text("Próxima Frase", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { 
                            showShadowingDialog = false 
                            shadowingSpeechManager?.cancel()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo60)
                    ) {
                        Text("Fechar", fontSize = 12.sp)
                    }
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("lessons_timeline_list"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Dashboard Header greeting
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Indigo60),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Olá, Estudante!",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Nível ${userStats.level} • ${userStats.xp} XP",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        // Progress bar to next level
                        val targetXp = userStats.level * 100
                        val progress = (userStats.xp.toFloat() / targetXp.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Amber50,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .background(Color.White.copy(alpha = 0.15f), circleShapeSchema)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.School,
                            contentDescription = "Graduation",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        // --- FLUENCY ACCELERATOR CONTROLS CARD ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fluency_accelerator_card"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F5FB)), // Beautiful Ice Blue
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFFD4E2FC))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFFE3EDFE), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflineBolt,
                                contentDescription = "Accelerators",
                                tint = Indigo60,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Aceleradores de Fluência ⚡",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Indigo60
                            )
                            Text(
                                "Modifique a velocidade da voz nativa ou treine conexão verbal.",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 1. Voice Speed Settings selector
                    Text(
                        "Velocidade da Voz do Assistente (Escopo de Audição):",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = DarkGrey90
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val rates = listOf(
                            Triple(0.70f, "De Vagar", "🐢 Slow (0.7x)"),
                            Triple(0.85f, "Learner", "🎓 Medium (0.85x)"),
                            Triple(1.15f, "Nativa Rápida", "⚡ Fast (1.15x)")
                        )
                        rates.forEach { (r, label, iconLabel) ->
                            val isSelected = viewModel.ttsSpeechRate == r
                            Button(
                                onClick = { 
                                    viewModel.updateSpeechRate(r)
                                    viewModel.speakWithTts("Speed updated to $label mode")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) Indigo60 else Color.White,
                                    contentColor = if (isSelected) Color.White else Color.DarkGray
                                ),
                                border = BorderStroke(1.dp, if (isSelected) Indigo60 else Color.LightGray),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    iconLabel,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Sprint Intensification Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Sprint Turbo de Fluência",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = DarkGrey90
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .background(Amber50.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("1.5x XP & Coins", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Amber50)
                                }
                            }
                            Text(
                                "Multiplica os ganhos de todas as suas lições e conversações.",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                        Switch(
                            checked = viewModel.studyIntensityMode == "FLUENCIA_RAPIDA",
                            onCheckedChange = { isChecked ->
                                viewModel.studyIntensityMode = if (isChecked) "FLUENCIA_RAPIDA" else "REGULAR"
                                Toast.makeText(
                                    context,
                                    if (isChecked) "Sprint de Fluência Ativado! Ganhos turbinados de 1.5x ativos." else "Ritmo de Estudos Regular de 1.0x ativo.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Indigo60
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Shadowing Launch practice button
                    Button(
                        onClick = { showShadowingDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Teal40)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Speaking",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Treinar Linking Sounds (Shadowing) 🗣️",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Sua Jornada de Estudos",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = DarkGrey90,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )
        }

        // Display Timeline Node items
        items(lessons) { lesson ->
            TimelineNode(
                lesson = lesson,
                onSelectLesson = { viewModel.navigateToLesson(lesson) }
            )
        }
    }
}

val circleShapeSchema = CircleShape

@Composable
fun TimelineNode(
    lesson: LessonProgress,
    onSelectLesson: () -> Unit
) {
    val completed = lesson.completed
    val typeColor = when (lesson.type) {
        "GRAMMAR" -> Color(0xFF9C27B0) // Purple
        "VIDEO" -> Color(0xFF00BCD4) // Cyan
        "CONVERSATION" -> Color(0xFF4CAF50) // Green
        "EXAM" -> Color(0xFFFF5722) // Intense Orange
        else -> Indigo60
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_node_${lesson.lessonId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Timeline node indicator on left side
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        if (completed) typeColor else Color.White,
                        circleShapeSchema
                    )
                    .border(3.dp, typeColor, circleShapeSchema),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Concluido",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        "${lesson.dayNumber}",
                        fontWeight = FontWeight.Bold,
                        color = typeColor,
                        fontSize = 14.sp
                    )
                }
            }
            // Vertical connecting line to represents linking lessons
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .background(
                        if (completed) typeColor.copy(alpha = 0.5f) else Color.LightGray.copy(alpha = 0.5f)
                    )
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Lesson Card body
        Card(
            onClick = onSelectLesson,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(typeColor.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                lesson.type,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = typeColor
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Dia ${lesson.dayNumber}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        lesson.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = DarkGrey90
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        lesson.description,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                // Trailing score or play action button indicator
                if (completed) {
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            "${lesson.score}%",
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = Teal40
                        )
                        Text(
                            "Nota",
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Indigo60.copy(alpha = 0.1f), circleShapeSchema),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Começar",
                            tint = Indigo60
                        )
                    }
                }
            }
        }
    }
}

// --- TAB 2: AI CONVERSATION SCENARIO DASHBOARD ---
@Composable
fun AIConversationDashboard(viewModel: LingoViewModel) {
    val lessons by viewModel.lessons.collectAsState()
    val conversations = lessons.filter { it.type == "CONVERSATION" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("ai_conversation_dashboard"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    "Fale com nossa IA Inteligente",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = DarkGrey90
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Selecione um cenário e pratique sua pronúncia e conversação de áudio em tempo real com sugestões de vocabulário automáticas do Gemini.",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }

        item {
            // Main custom conversation card
            Card(
                onClick = {
                    val defaultChat = lessons.firstOrNull { it.lessonId == "d3_conversation" }
                    if (defaultChat != null) {
                        viewModel.navigateToLesson(defaultChat)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
                colors = CardDefaults.cardColors(containerColor = Indigo60),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Meu Dia: Conversa Livre",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Fale sobre suas hobbys, rotina diária ou faça perguntas livremente para receber retorno gramatical preciso.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "Iniciar Agora 🎤",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color.White.copy(alpha = 0.15f), circleShapeSchema),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Forum,
                            contentDescription = "Chat",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Roleplays de Situações Reais",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = DarkGrey90,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Show scenario list card
        items(conversations) { item ->
            Card(
                onClick = { viewModel.navigateToLesson(item) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Teal40.copy(alpha = 0.15f), circleShapeSchema),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MicExternalOn,
                            contentDescription = "Cenário",
                            tint = Teal40
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            item.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = DarkGrey90
                        )
                        Text(
                            item.description,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Default.NavigateNext,
                        contentDescription = "Próximo",
                        tint = Color.Gray
                    )
                }
            }
        }
    }
}

// --- TAB 3: STATS & PROGRESS & UNLOCKED CERTIFICATES ---
@Composable
fun StatsProgressTab(viewModel: LingoViewModel) {
    val userStats by viewModel.userStats.collectAsState()
    val weeklyStudies by viewModel.weeklyStudy.collectAsState()
    val certificatesList by viewModel.certificates.collectAsState()
    var selectedCertificate by remember { mutableStateOf<StudentCertificate?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("stats_progress_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Estatísticas de Estudo",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = DarkGrey90
            )
        }

        // Stats boxes grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.HourglassEmpty, contentDescription = "Tempo", tint = Indigo60)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            String.format("%.1f h", userStats.totalMinutesStudied / 60.0),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = DarkGrey90
                        )
                        Text("Horas Estudadas", fontSize = 12.sp, color = Color.Gray)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = "Foco", tint = Amber50)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "${userStats.dailyStreak} Dias",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = DarkGrey90
                        )
                        Text("Ofensiva Atual", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }

        // Canvas Line Chart detailing evolution progress
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Gráfico de Uso Semanal (Minutos)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = DarkGrey90
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    WeeklyCanvasBarChart(weeklyStudies = weeklyStudies)
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Seu melhor desempenho de estudos foi às Segundas com foco em gramática.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Text(
                "Diplomas e Certificados",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = DarkGrey90,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Display List of Certificates unlocked
        if (certificatesList.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = "Lock", tint = Color.LightGray, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Nenhum Certificado Ainda",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                        Text(
                            "Conclua a lição do Dia 7 (Exame Final de Módulo) com aproveitamento acima de 70% para desbloquear seu diploma.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(certificatesList) { cert ->
                Card(
                    onClick = { selectedCertificate = cert },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.MilitaryTech,
                            contentDescription = "Badge",
                            tint = Amber50,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                cert.moduleName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = DarkGrey90
                            )
                            Text(
                                "Nota do Aluno: ${cert.gradeScore}% • Emissão: ${cert.issueDate}",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Teal40.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "VER",
                                color = Teal40,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Certificate Dialog
    selectedCertificate?.let { cert ->
        AlertDialog(
            onDismissRequest = { selectedCertificate = null },
            icon = { Icon(Icons.Default.WorkspacePremium, contentDescription = "Medalha", tint = Amber50, modifier = Modifier.size(54.dp)) },
            title = {
                Text(
                    "Certificado de Conclusão",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = Indigo60,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "LINGOAI ENGLISH STUDIES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Gray,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Certificamos solenemente que",
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = Color.DarkGray
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        cert.studentName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = DarkGrey90,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "concluiu com êxito todas as lições diárias, testes de conversação de áudio em tempo real e exames de proficiência voltados ao:",
                        fontSize = 11.sp,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        cert.moduleName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Indigo60,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = Color.LightGray, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("CÓDIGO VERIFICADOR", fontSize = 8.sp, color = Color.Gray)
                            Text("LAI-${cert.id + 10459}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("DATA DE ADQUIRA", fontSize = 8.sp, color = Color.Gray)
                            Text(cert.issueDate, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedCertificate = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo60)
                ) {
                    Text("Fechar")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

// Draw custom high-fidelity weekly bar-chart
@Composable
fun WeeklyCanvasBarChart(weeklyStudies: List<WeeklyStudy>) {
    val maxMinutes = 60.0 // Normalizing scale limit
    val brush = Brush.verticalGradient(
        colors = listOf(Indigo60, Teal40)
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val width = size.width
        val height = size.height
        val barCount = weeklyStudies.size
        val barSpacing = 16.dp.toPx()
        val totalSpacing = barSpacing * (barCount - 1)
        val barWidth = (width - totalSpacing) / barCount

        // Draw horizontal grid benchmark lines
        val lineCount = 3
        for (i in 0..lineCount) {
            val yPos = height - (height / lineCount) * i
            drawLine(
                color = Color.LightGray.copy(alpha = 0.35f),
                start = Offset(0f, yPos),
                end = Offset(width, yPos),
                strokeWidth = 1.dp.toPx()
            )
        }

        // Draw bars
        weeklyStudies.forEachIndexed { index, item ->
            val fraction = (item.studyMinutes / maxMinutes).coerceAtMost(1.0).toFloat()
            val barHeightVal = fraction * height
            val xStart = index * (barWidth + barSpacing)
            val yStart = height - barHeightVal

            if (barHeightVal > 0f) {
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(xStart, yStart),
                    size = Size(barWidth, barHeightVal),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            } else {
                // Empty dot representation
                drawCircle(
                    color = Color.LightGray.copy(alpha = 0.5f),
                    radius = 3.dp.toPx(),
                    center = Offset(xStart + barWidth / 2f, height - 6.dp.toPx())
                )
            }
        }
    }

    // Days labels
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        weeklyStudies.forEach { item ->
            Text(
                item.dayName,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                modifier = Modifier.width(32.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

// --- TAB 4: GAMIFICATION MISSÕES & COINS STORE ---
@Composable
fun GamificationAndStoreTab(viewModel: LingoViewModel) {
    val userStats by viewModel.userStats.collectAsState()
    val dailyTaskList by viewModel.dailyQuests.collectAsState()
    val context = LocalContext.current

    val shopItems = listOf(
        StoreItem(30, "Moldura Áurea de Elite", "Adicione um anel dourado reluzente ao seu retrato de perfil."),
        StoreItem(50, "Badge de Fluência Pró", "Selo estético exibido no topo do seu timeline de aprovações."),
        StoreItem(80, "Símbolo de Proficiência", "Desbloqueie cores extras exclusivas de customização de tela.")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("gamification_shop_tab"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    "Missões de Estudo Diárias",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = DarkGrey90
                )
                Text(
                    "Gamifique sua rotina. Complete desafios para conquistar moedas virtuais e XP.",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }

        // Daily quests loops
        items(dailyTaskList) { quest ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (quest.completed) Icons.Default.CheckCircle else Icons.Default.Pending,
                            contentDescription = "Status",
                            tint = if (quest.completed) Teal40 else Color.Gray,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                quest.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = DarkGrey90
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // Progress bar
                            val frac = (quest.currentVal.toFloat() / quest.target.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { frac },
                                color = Teal40,
                                trackColor = Color.LightGray.copy(alpha = 0.3f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${quest.currentVal}/${quest.target}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.DarkGray
                            )
                            Text(
                                "+${quest.rewardCoins} Moedas",
                                fontSize = 10.sp,
                                color = Amber50,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Loja LingoAI Store",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = DarkGrey90,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Shop items loops
        items(shopItems) { storeItem ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Amber50.copy(alpha = 0.15f), circleShapeSchema),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = "Presente", tint = Amber50)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            storeItem.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = DarkGrey90
                        )
                        Text(
                            storeItem.description,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            viewModel.purchaseStoreItem(storeItem.coinsCost, storeItem.name) { response ->
                                Toast.makeText(context, response, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Amber50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = "Coins", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${storeItem.coinsCost}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

data class StoreItem(
    val coinsCost: Int,
    val name: String,
    val description: String
)

// --- SUB-SCREEN 1: GRAMMAR EXERCISES & EXAMS ---
@Composable
fun GrammarExerciseScreen(viewModel: LingoViewModel) {
    val activeLesson = viewModel.activeLesson ?: return
    val examMode = activeLesson.type == "EXAM"
    val questions = if (examMode) viewModel.examQuestions else viewModel.grammarQuestions
    
    val currentQuestion = questions.getOrNull(viewModel.currentGrammarIndex)

    if (currentQuestion == null || viewModel.isGrammarFinished) {
        // Simple success display summary card
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = "Sucesso",
                tint = Amber50,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Exercício Concluído!",
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                color = Indigo60
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Sua pontuação final nas lições do dia:",
                fontSize = 15.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, Indigo60.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val percent = (viewModel.activeGrammarScore.toDouble() / (questions.size * 10).toDouble() * 100).toInt()
                    Text(
                        "$percent%",
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp,
                        color = if (percent >= 70) Teal40 else Color.Red
                    )
                    Text(
                        if (percent >= 70) "Aprovado!" else "Pratique mais e sinta-se à vontade para refazer!",
                        fontWeight = FontWeight.Bold,
                        color = if (percent >= 70) Teal40 else Color.Red,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Ganhos: +${if (examMode) 150 else 40} XP • +${if (examMode) 50 else 15} Moedas",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { viewModel.closeActiveLesson() },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo60),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Text("Voltar para Linha do Tempo")
            }
        }
    } else {
        // Active Question Screen card rendering
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Close header button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.closeActiveLesson() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar")
                }
                Text(
                    "Pregunta ${viewModel.currentGrammarIndex + 1} de ${questions.size}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    "${viewModel.activeGrammarScore} Pts",
                    fontWeight = FontWeight.Bold,
                    color = Amber50,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Progress bar
            val progressFrac = ((viewModel.currentGrammarIndex + 1).toFloat() / questions.size.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progressFrac },
                color = Indigo60,
                trackColor = Color.LightGray.copy(alpha = 0.3f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Card question prompt design
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        currentQuestion.prompt,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = DarkGrey90
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Loop options choice selection cards
            currentQuestion.options.forEachIndexed { optIdx, title ->
                val isSelected = viewModel.selectedOptionIndex == optIdx
                val border = if (viewModel.isQuestionSubmitted) {
                    if (optIdx == currentQuestion.correctIndex) {
                        BorderStroke(2.dp, Teal40)
                    } else if (isSelected) {
                        BorderStroke(2.dp, Color.Red)
                    } else {
                        BorderStroke(1.dp, Color.LightGray)
                    }
                } else {
                    if (isSelected) BorderStroke(2.dp, Indigo60) else BorderStroke(1.dp, Color.LightGray)
                }

                val cardBg = if (viewModel.isQuestionSubmitted) {
                    if (optIdx == currentQuestion.correctIndex) {
                        Teal40.copy(alpha = 0.08f)
                    } else if (isSelected) {
                        Color.Red.copy(alpha = 0.08f)
                    } else {
                        Color.White
                    }
                } else {
                    if (isSelected) Indigo60.copy(alpha = 0.05f) else Color.White
                }

                Card(
                    onClick = { viewModel.selectGrammarOption(optIdx) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .minimumInteractiveComponentSize(),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    border = border
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${'A' + optIdx})",
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Indigo60 else Color.Gray,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = DarkGrey90
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action explanation cards
            if (viewModel.isQuestionSubmitted) {
                val isCorrect = viewModel.selectedOptionIndex == currentQuestion.correctIndex
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCorrect) Teal40.copy(alpha = 0.12f) else Color.Red.copy(alpha = 0.08f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            if (isCorrect) "Resposta Correta! +10 XP" else "A resposta ideal seria a opção alternativa ${'A' + currentQuestion.correctIndex}.",
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect) Teal40 else Color.Red,
                            fontSize = 14.sp
                        )
                        if (currentQuestion.explanation.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                currentQuestion.explanation,
                                fontSize = 12.sp,
                                color = Color.DarkGray
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Central submitting CTA buttons
            Button(
                onClick = {
                    if (!viewModel.isQuestionSubmitted) {
                        viewModel.submitGrammarAnswer { }
                    } else {
                        viewModel.nextGrammarQuestion()
                    }
                },
                enabled = viewModel.selectedOptionIndex != null,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo60),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Text(if (!viewModel.isQuestionSubmitted) "Verificar Resposta" else "Próxima Pergunta")
            }
        }
    }
}

// --- SUB-SCREEN 2: COMPREHENSIBLE INPUT VIDEO PLAYER ---
@Composable
fun VideoScenarioScreen(viewModel: LingoViewModel) {
    val activeLesson = viewModel.activeLesson ?: return
    val scenario = viewModel.clips[activeLesson.contentData] ?: viewModel.clips["cafeteria"]!!
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.closeActiveLesson() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
            Text(
                "Aulas de Comprehensible Input",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.width(48.dp)) // symmetry Balance
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Simulated High Quality Video Player area Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            colors = CardDefaults.cardColors(containerColor = DarkGrey90),
            shape = RoundedCornerShape(20.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Interactive animation elements
                if (viewModel.isVideoPlaying) {
                    val compositionPulse = rememberInfiniteTransition()
                    val backgroundScale by compositionPulse.animateFloat(
                        initialValue = 0.85f,
                        targetValue = 1.05f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1500, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        )
                    )
                    // Visual wave active bar indicator
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (i in 1..4) {
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(30.dp * backgroundScale * (i * 0.4f))
                                    .background(Teal40, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                } else {
                    Icon(
                        Icons.Default.PlayCircle,
                        contentDescription = "Jogar",
                        tint = Color.White,
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.Center)
                            .clickable { viewModel.triggerPlayTrigger() }
                    )
                }

                // Subtitles bar aligned perfectly at bottom center
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        viewModel.activeVideoSubtitles,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    if (viewModel.videoTranslationVisible) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            viewModel.activeVideoTranslation,
                            color = Amber50,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Player navigation controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.triggerPlayTrigger() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (viewModel.isVideoPlaying) Color.Red else Indigo60
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(36.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (viewModel.isVideoPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (viewModel.isVideoPlaying) "Pausar Diálogo" else "Ouvir Diálogo", fontSize = 12.sp)
                }
            }

            Button(
                onClick = { viewModel.videoTranslationVisible = !viewModel.videoTranslationVisible },
                colors = ButtonDefaults.buttonColors(containerColor = Teal40),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(36.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Text(if (viewModel.videoTranslationVisible) "Ocultar Tradução" else "Mostrar Tradução 🌎", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Quiz comprehension assessment
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Teste seu Listening Compreendimento:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    scenario.comprehensionQuestion,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = DarkGrey90
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Options
                scenario.options.forEachIndexed { index, option ->
                    val border = if (viewModel.currentChallengeAnswer == "CORRECT" && index == scenario.correctOptionIdx) {
                        BorderStroke(2.dp, Teal40)
                    } else {
                        BorderStroke(1.dp, Color.LightGray)
                    }

                    Card(
                        onClick = { viewModel.selectVideoChallenge(index) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .minimumInteractiveComponentSize(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        border = border
                    ) {
                        Row(modifier = Modifier.padding(14.dp)) {
                            Text(option, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Feedbacks
        if (viewModel.currentChallengeAnswer == "CORRECT") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Teal40.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Sim!", tint = Teal40)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Resposta Perfeita! +30 XP", fontWeight = FontWeight.Bold, color = Teal40, fontSize = 14.sp)
                        Text("Você está treinando seu ouvido com sotaque americano contextualizado do Starbucks. Aperte em Concluir lição abaixo.", fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        } else if (viewModel.currentChallengeAnswer == "WRONG") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Default.Error, contentDescription = "Não", tint = Color.Red)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Opção incorreta! Ouça novamente o dialogue audível para capturar a resposta ideal.", fontWeight = FontWeight.Bold, color = Color.Red, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = { viewModel.closeActiveLesson() },
            enabled = viewModel.videoChallengeCompleted,
            colors = ButtonDefaults.buttonColors(containerColor = Indigo60),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .minimumInteractiveComponentSize()
        ) {
            Text("Concluir Lição")
        }
    }
}

// --- SUB-SCREEN 3: AI AUDIO CONVERSATION FORUM ---
@Composable
fun ConversationScreen(
    viewModel: LingoViewModel,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    speechManager: AndroidSpeechToTextManager?
) {
    val activeLesson by remember { derivedStateOf { viewModel.activeLesson } }
    val typingText = remember { mutableStateOf("") }
    val isSending = viewModel.isSendingToAi
    val chatScroll = rememberScrollState()

    // Keep chat history scrolled of final layouts
    LaunchedEffect(viewModel.aiMessages.size) {
        chatScroll.animateScrollTo(chatScroll.maxValue)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Conversational Top Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    viewModel.stopTts()
                    viewModel.closeActiveLesson()
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close Action")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    activeLesson?.title ?: "Conversa com IA",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DarkGrey90
                )
                Text(
                    "English AI Coach",
                    fontSize = 11.sp,
                    color = Teal40,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = { viewModel.resetAiChat() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reiniciar")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chat messages lists scroll region
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(chatScroll)
        ) {
            viewModel.aiMessages.toList().forEach { msg ->
                val isUser = msg.sender == "user"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 280.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) Indigo60 else Color.White
                        ),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                msg.text,
                                color = if (isUser) Color.White else DarkGrey90,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            if (msg.translation != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        Icons.Default.TipsAndUpdates,
                                        contentDescription = "Tips",
                                        tint = Amber50,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        msg.translation,
                                        fontSize = 11.sp,
                                        color = if (isUser) Color.White.copy(alpha = 0.85f) else Color.DarkGray,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isSending) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Indigo60,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("LingoAI está analisando e respondendo...", fontSize = 11.sp, color = Color.Gray)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Realtime speech indicators waveform visualization
        AnimatedVisibility(
            visible = viewModel.speechRecognitionState == "LISTENING",
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Amber50.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = "Microfone", tint = Amber50)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Ouvindo sua voz em inglês...", fontWeight = FontWeight.Bold, color = Amber50, fontSize = 12.sp)
                        Text(
                            viewModel.partialSpeechText.ifEmpty { "Pode falar, aguardando..." },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.DarkGray
                        )
                    }
                }
            }
        }

        // Action Text Input bar and Recording microphone buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Typing Text Box
            OutlinedTextField(
                value = typingText.value,
                onValueChange = { typingText.value = it },
                placeholder = { Text("Responda em inglês...") },
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                trailingIcon = {
                    if (typingText.value.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                viewModel.sendUserMessage(typingText.value)
                                typingText.value = ""
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Enviar", tint = Indigo60)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Indigo60,
                    unfocusedBorderColor = Color.LightGray
                )
            )

            // Dynamic microphone voice launcher trigger button
            val listening = viewModel.speechRecognitionState == "LISTENING"
            Box {
                Button(
                    onClick = {
                        if (!hasMicPermission) {
                            onRequestMicPermission()
                        } else if (speechManager != null) {
                            if (listening) {
                                speechManager.stopListening()
                            } else {
                                // Request active vocal output stop if playing before recording
                                viewModel.stopTts()
                                speechManager.startListening()
                            }
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .minimumInteractiveComponentSize(),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (listening) Color.Red else Teal40
                    ),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (listening) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Falar",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
