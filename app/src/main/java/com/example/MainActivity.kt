package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.FluentRepository
import com.example.data.signOutUser
import com.example.ui.FluentViewModel
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GrammarCheckerScreen
import com.example.ui.screens.InterviewPrepScreen
import com.example.ui.screens.PracticeHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SpeakingPracticeScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.FluentAITheme
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private object FluentRoutes {
    const val HOME = "home"
    const val PRACTICE = "practice"
    const val VOCABULARY = "vocabulary"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val CHAT = "chat"
    const val GRAMMAR = "grammar"
    const val SPEAKING = "speaking"
    const val INTERVIEW = "interview"
    const val VOCAB_DETAIL = "vocabulary_detail"
    const val PROGRESS_DETAIL = "progress_detail"
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab(FluentRoutes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    BottomTab(FluentRoutes.PRACTICE, R.string.nav_practice, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_practice"),
    BottomTab(FluentRoutes.VOCABULARY, R.string.nav_vocabulary, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "tab_vocabulary"),
    BottomTab(FluentRoutes.PROGRESS, R.string.nav_progress, Icons.AutoMirrored.Rounded.TrendingUp, Icons.AutoMirrored.Rounded.TrendingUp, "tab_progress"),
    BottomTab(FluentRoutes.PROFILE, R.string.nav_profile, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "tab_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI or any Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            FluentAITheme {
                FluentAppRoot()
            }
        }
    }
}

@Composable
private fun FluentAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        WelcomeScreen(
            isAuthenticated = false,
            onContinueToDashboard = { currentUser = Firebase.auth.currentUser },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedFluentApp(
                uid = user.uid,
                displayName = user.displayName ?: "Learner",
                email = user.email,
                photoUrl = user.photoUrl?.toString(),
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedFluentApp(
    uid: String,
    displayName: String,
    email: String?,
    photoUrl: String?,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: FluentViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer { FluentViewModel(FluentRepository(context)) }
        }
    )

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val chatMessagesState by vm.chatMessagesState.collectAsStateWithLifecycle()
    val isChatSending by vm.isChatSending.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingAiReply.collectAsStateWithLifecycle()
    val chatError by vm.chatError.collectAsStateWithLifecycle()

    val grammarState by vm.grammarState.collectAsStateWithLifecycle()
    val grammarHistoryState by vm.grammarHistoryState.collectAsStateWithLifecycle()

    val selectedTopicIndex by vm.selectedTopicIndex.collectAsStateWithLifecycle()
    val speakingState by vm.speakingState.collectAsStateWithLifecycle()
    val speakingHistoryState by vm.speakingHistoryState.collectAsStateWithLifecycle()

    val interviewHistoryState by vm.interviewHistoryState.collectAsStateWithLifecycle()
    val isGeneratingQuestions by vm.isGeneratingQuestions.collectAsStateWithLifecycle()
    val evaluatingSessionId by vm.evaluatingSessionId.collectAsStateWithLifecycle()
    val interviewError by vm.interviewError.collectAsStateWithLifecycle()
    val interviewSuccess by vm.latestEvalMessage.collectAsStateWithLifecycle()

    val selectedDateKey by vm.selectedDateKey.collectAsStateWithLifecycle()
    val dailyVocabState by vm.dailyVocabState.collectAsStateWithLifecycle()
    val isGeneratingVocab by vm.isGeneratingVocab.collectAsStateWithLifecycle()
    val vocabError by vm.vocabError.collectAsStateWithLifecycle()

    val activityLogsState by vm.activityLogsState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyBackground),
        containerColor = NavyBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = NavySurface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PurpleAccent,
                                selectedTextColor = TextWhite,
                                indicatorColor = PurpleTintSurface,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(NavyBackground)
        ) {
            NavHost(
                navController = navController,
                startDestination = FluentRoutes.HOME
            ) {
                composable(FluentRoutes.HOME) {
                    DashboardScreen(
                        displayName = displayName,
                        profileState = profileState,
                        onOpenChat = { navController.navigate(FluentRoutes.CHAT) },
                        onOpenGrammar = { navController.navigate(FluentRoutes.GRAMMAR) },
                        onOpenSpeaking = { navController.navigate(FluentRoutes.SPEAKING) },
                        onOpenInterview = { navController.navigate(FluentRoutes.INTERVIEW) },
                        onOpenVocabulary = { navController.navigate(FluentRoutes.VOCAB_DETAIL) },
                        onOpenProgress = { navController.navigate(FluentRoutes.PROGRESS_DETAIL) }
                    )
                }

                composable(FluentRoutes.PRACTICE) {
                    PracticeHubScreen(
                        onOpenChat = { navController.navigate(FluentRoutes.CHAT) },
                        onOpenGrammar = { navController.navigate(FluentRoutes.GRAMMAR) },
                        onOpenSpeaking = { navController.navigate(FluentRoutes.SPEAKING) },
                        onOpenInterview = { navController.navigate(FluentRoutes.INTERVIEW) }
                    )
                }

                composable(FluentRoutes.VOCABULARY) {
                    VocabularyScreen(
                        dateKey = selectedDateKey,
                        vocabState = dailyVocabState,
                        isGenerating = isGeneratingVocab,
                        errorMessage = vocabError,
                        onPreviousDay = vm::previousVocabDay,
                        onNextDay = vm::nextVocabDay,
                        onGenerateDay = vm::generateVocabForCurrentDay,
                        onToggleLearned = vm::toggleWordLearned,
                        onBack = null
                    )
                }

                composable(FluentRoutes.VOCAB_DETAIL) {
                    VocabularyScreen(
                        dateKey = selectedDateKey,
                        vocabState = dailyVocabState,
                        isGenerating = isGeneratingVocab,
                        errorMessage = vocabError,
                        onPreviousDay = vm::previousVocabDay,
                        onNextDay = vm::nextVocabDay,
                        onGenerateDay = vm::generateVocabForCurrentDay,
                        onToggleLearned = vm::toggleWordLearned,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FluentRoutes.PROGRESS) {
                    ProgressScreen(
                        profileState = profileState,
                        activityLogsState = activityLogsState,
                        speakingHistoryState = speakingHistoryState,
                        onBack = null
                    )
                }

                composable(FluentRoutes.PROGRESS_DETAIL) {
                    ProgressScreen(
                        profileState = profileState,
                        activityLogsState = activityLogsState,
                        speakingHistoryState = speakingHistoryState,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FluentRoutes.PROFILE) {
                    ProfileScreen(
                        displayName = displayName,
                        email = email,
                        photoUrl = photoUrl,
                        profileState = profileState,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                    )
                }

                composable(FluentRoutes.CHAT) {
                    AiChatScreen(
                        messagesState = chatMessagesState,
                        isSending = isChatSending,
                        streamingReply = streamingReply,
                        errorMessage = chatError,
                        onSendMessage = vm::sendChatMessage,
                        onClearError = vm::clearChatError,
                        onClearChat = vm::clearChatHistory,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FluentRoutes.GRAMMAR) {
                    GrammarCheckerScreen(
                        grammarState = grammarState,
                        historyState = grammarHistoryState,
                        onCheckGrammar = vm::checkGrammar,
                        onClearResult = vm::clearGrammarResult,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FluentRoutes.SPEAKING) {
                    SpeakingPracticeScreen(
                        selectedTopicIndex = selectedTopicIndex,
                        speakingState = speakingState,
                        onSelectTopic = vm::selectSpeakingTopic,
                        onNextTopic = vm::nextSpeakingTopic,
                        onEvaluateSpeaking = vm::evaluateSpeaking,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FluentRoutes.INTERVIEW) {
                    InterviewPrepScreen(
                        sessionsState = interviewHistoryState,
                        isGenerating = isGeneratingQuestions,
                        evaluatingSessionId = evaluatingSessionId,
                        errorMessage = interviewError,
                        successMessage = interviewSuccess,
                        onGenerateQuestions = vm::generateInterviewQuestions,
                        onSubmitAnswer = vm::submitInterviewAnswer,
                        onDismissMessages = vm::clearInterviewMessages,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
