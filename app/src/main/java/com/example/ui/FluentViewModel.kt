package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLogRecord
import com.example.data.AiCoachService
import com.example.data.ChatMessageRecord
import com.example.data.DailyVocabRecord
import com.example.data.DateUtils
import com.example.data.FluentRepository
import com.example.data.GrammarCheckRecord
import com.example.data.GrammarCheckResult
import com.example.data.InterviewEvaluationResult
import com.example.data.InterviewSessionRecord
import com.example.data.LoadState
import com.example.data.SpeakingFeedbackResult
import com.example.data.SpeakingSessionRecord
import com.example.data.SpeakingTopics
import com.example.data.UserProfile
import com.example.data.friendlyAiErrorMessage
import com.example.util.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "FluentViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class FluentViewModel(
    private val repository: FluentRepository,
    private val aiCoach: AiCoachService = AiCoachService()
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { e ->
                Log.w(VM_TAG, "ensureUserProfile failed: ${e.message}")
            }
        }
    }

    private fun <T> Flow<T>.toLoadStateFlow(errorFallback: String): StateFlow<LoadState<T>> =
        this.map<T, LoadState<T>> { LoadState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(LoadState.Error(friendlyFirestoreMessage(rootError, errorFallback)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = LoadState.Loading
            )

    // --- Real-time Per-User Firestore State ---
    val profileState: StateFlow<LoadState<UserProfile?>> =
        repository.observeProfile().toLoadStateFlow("Could not load your profile.")

    val chatMessagesState: StateFlow<LoadState<List<ChatMessageRecord>>> =
        repository.observeChatMessages().toLoadStateFlow("Could not load chat history.")

    val grammarHistoryState: StateFlow<LoadState<List<GrammarCheckRecord>>> =
        repository.observeGrammarChecks().toLoadStateFlow("Could not load grammar history.")

    val speakingHistoryState: StateFlow<LoadState<List<SpeakingSessionRecord>>> =
        repository.observeSpeakingSessions().toLoadStateFlow("Could not load speaking history.")

    val interviewHistoryState: StateFlow<LoadState<List<InterviewSessionRecord>>> =
        repository.observeInterviewSessions().toLoadStateFlow("Could not load interview history.")

    val activityLogsState: StateFlow<LoadState<List<ActivityLogRecord>>> =
        repository.observeActivityLogs().toLoadStateFlow("Could not load progress chart.")

    // --- Chat State ---
    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _streamingAiReply = MutableStateFlow("")
    val streamingAiReply: StateFlow<String> = _streamingAiReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun clearChatError() { _chatError.value = null }

    fun sendChatMessage(text: String, includeTeluguExplanation: Boolean) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isChatSending.value) return
        viewModelScope.launch {
            _chatError.value = null
            _isChatSending.value = true
            _streamingAiReply.value = ""
            try {
                val history = (chatMessagesState.value as? LoadState.Success)?.data ?: emptyList()
                repository.addChatMessage(sender = "USER", text = trimmed)
                    .onFailure { e ->
                        _chatError.value = friendlyFirestoreMessage(e, "Failed to save message.")
                    }
                val aiReply = aiCoach.sendChatMessage(
                    history = history,
                    userText = trimmed,
                    includeTeluguHint = includeTeluguExplanation,
                    onStreamingText = { partial -> _streamingAiReply.value = partial }
                )
                repository.addChatMessage(sender = "AI", text = aiReply)
                    .onFailure { e ->
                        _chatError.value = friendlyFirestoreMessage(e, "Failed to save AI reply.")
                    }
                _streamingAiReply.value = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Chat generation failed", e)
                _chatError.value = friendlyAiErrorMessage(e)
            } finally {
                _streamingAiReply.value = ""
                _isChatSending.value = false
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            _chatError.value = null
            repository.clearChatHistory().onFailure { e ->
                _chatError.value = friendlyFirestoreMessage(e, "Could not clear chat history.")
            }
        }
    }

    // --- Grammar Checker State ---
    private val _grammarState = MutableStateFlow<LoadState<GrammarCheckResult>>(LoadState.Idle)
    val grammarState: StateFlow<LoadState<GrammarCheckResult>> = _grammarState.asStateFlow()

    fun checkGrammar(sentence: String) {
        val trimmed = sentence.trim()
        if (trimmed.isEmpty()) {
            _grammarState.value = LoadState.Error("Please enter an English sentence to check.")
            return
        }
        viewModelScope.launch {
            _grammarState.value = LoadState.Loading
            try {
                val result = aiCoach.checkGrammar(trimmed)
                _grammarState.value = LoadState.Success(result)
                repository.saveGrammarCheck(result).onFailure { e ->
                    Log.w(VM_TAG, "Failed saving grammar check: ${e.message}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Grammar check failed", e)
                _grammarState.value = LoadState.Error(friendlyAiErrorMessage(e))
            }
        }
    }

    fun clearGrammarResult() {
        _grammarState.value = LoadState.Idle
    }

    // --- Speaking Practice State ---
    private val _selectedTopicIndex = MutableStateFlow(0)
    val selectedTopicIndex: StateFlow<Int> = _selectedTopicIndex.asStateFlow()

    private val _speakingState = MutableStateFlow<LoadState<SpeakingFeedbackResult>>(LoadState.Idle)
    val speakingState: StateFlow<LoadState<SpeakingFeedbackResult>> = _speakingState.asStateFlow()

    fun selectSpeakingTopic(index: Int) {
        _selectedTopicIndex.value = index.coerceIn(0, SpeakingTopics.dailyTopics.lastIndex)
        _speakingState.value = LoadState.Idle
    }

    fun nextSpeakingTopic() {
        _selectedTopicIndex.value = (_selectedTopicIndex.value + 1) % SpeakingTopics.dailyTopics.size
        _speakingState.value = LoadState.Idle
    }

    fun evaluateSpeaking(transcript: String) {
        val trimmed = transcript.trim()
        if (trimmed.isEmpty()) {
            _speakingState.value = LoadState.Error("Speak or enter a sentence first to receive feedback.")
            return
        }
        val topic = SpeakingTopics.dailyTopics[_selectedTopicIndex.value]
        viewModelScope.launch {
            _speakingState.value = LoadState.Loading
            try {
                val result = aiCoach.evaluateSpeaking(topic, trimmed)
                _speakingState.value = LoadState.Success(result)
                val fullFeedback = "${result.feedback}\n\nBetter way: ${result.improvedSentence}"
                repository.saveSpeakingSession(topic, trimmed, fullFeedback, result.score)
                    .onFailure { e ->
                        Log.w(VM_TAG, "Failed saving speaking session: ${e.message}")
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Speaking evaluation failed", e)
                _speakingState.value = LoadState.Error(friendlyAiErrorMessage(e))
            }
        }
    }

    fun clearSpeakingFeedback() {
        _speakingState.value = LoadState.Idle
    }

    // --- Interview Preparation State ---
    private val _isGeneratingQuestions = MutableStateFlow(false)
    val isGeneratingQuestions: StateFlow<Boolean> = _isGeneratingQuestions.asStateFlow()

    private val _interviewError = MutableStateFlow<String?>(null)
    val interviewError: StateFlow<String?> = _interviewError.asStateFlow()

    private val _evaluatingSessionId = MutableStateFlow<String?>(null)
    val evaluatingSessionId: StateFlow<String?> = _evaluatingSessionId.asStateFlow()

    private val _latestEvalMessage = MutableStateFlow<String?>(null)
    val latestEvalMessage: StateFlow<String?> = _latestEvalMessage.asStateFlow()

    fun clearInterviewMessages() {
        _interviewError.value = null
        _latestEvalMessage.value = null
    }

    fun generateInterviewQuestions(jobRole: String) {
        val role = jobRole.trim()
        if (role.isEmpty()) {
            _interviewError.value = "Please enter a job role (e.g., Java Developer, HR)."
            return
        }
        viewModelScope.launch {
            _interviewError.value = null
            _latestEvalMessage.value = null
            _isGeneratingQuestions.value = true
            try {
                val drafts = aiCoach.generateInterviewQuestions(role)
                if (drafts.isEmpty()) {
                    _interviewError.value = "Could not generate questions. Please try again."
                } else {
                    repository.saveInterviewQuestions(role, drafts)
                        .onSuccess {
                            _latestEvalMessage.value = "Generated ${drafts.size} questions for $role."
                        }
                        .onFailure { e ->
                            _interviewError.value = friendlyFirestoreMessage(e, "Failed to save questions.")
                        }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Interview question generation failed", e)
                _interviewError.value = friendlyAiErrorMessage(e)
            } finally {
                _isGeneratingQuestions.value = false
            }
        }
    }

    fun submitInterviewAnswer(session: InterviewSessionRecord, userAnswer: String) {
        val answer = userAnswer.trim()
        if (answer.isEmpty()) {
            _interviewError.value = "Please type your practice answer before requesting feedback."
            return
        }
        viewModelScope.launch {
            _interviewError.value = null
            _evaluatingSessionId.value = session.id
            try {
                val eval: InterviewEvaluationResult = aiCoach.evaluateInterviewAnswer(
                    jobRole = session.jobRole,
                    question = session.question,
                    userAnswer = answer
                )
                repository.updateInterviewAnswer(session.id, answer, eval)
                    .onSuccess {
                        _latestEvalMessage.value = "Feedback saved! Score: ${eval.score}/100"
                    }
                    .onFailure { e ->
                        _interviewError.value = friendlyFirestoreMessage(e, "Failed to save your feedback.")
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Interview evaluation failed", e)
                _interviewError.value = friendlyAiErrorMessage(e)
            } finally {
                _evaluatingSessionId.value = null
            }
        }
    }

    // --- Daily Vocabulary State ---
    private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _isGeneratingVocab = MutableStateFlow(false)
    val isGeneratingVocab: StateFlow<Boolean> = _isGeneratingVocab.asStateFlow()

    private val _vocabError = MutableStateFlow<String?>(null)
    val vocabError: StateFlow<String?> = _vocabError.asStateFlow()

    val dailyVocabState: StateFlow<LoadState<DailyVocabRecord?>> =
        _selectedDateKey.flatMapLatest { key ->
            repository.observeDailyVocab(key)
        }.toLoadStateFlow("Could not load daily vocabulary.")

    fun previousVocabDay() {
        _vocabError.value = null
        _selectedDateKey.value = DateUtils.offsetDateKey(_selectedDateKey.value, -1)
    }

    fun nextVocabDay() {
        _vocabError.value = null
        _selectedDateKey.value = DateUtils.offsetDateKey(_selectedDateKey.value, 1)
    }

    fun generateVocabForCurrentDay() {
        val dateKey = _selectedDateKey.value
        if (_isGeneratingVocab.value) return
        viewModelScope.launch {
            _vocabError.value = null
            _isGeneratingVocab.value = true
            try {
                val words = aiCoach.generateDailyVocabulary(dateKey)
                if (words.size == 5) {
                    repository.saveDailyVocab(dateKey, words).onFailure { e ->
                        _vocabError.value = friendlyFirestoreMessage(e, "Failed to save vocabulary words.")
                    }
                } else {
                    _vocabError.value = "Could not load all 5 words. Please retry."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Vocab generation failed", e)
                _vocabError.value = friendlyAiErrorMessage(e)
            } finally {
                _isGeneratingVocab.value = false
            }
        }
    }

    fun toggleWordLearned(record: DailyVocabRecord, word: String) {
        viewModelScope.launch {
            _vocabError.value = null
            repository.toggleVocabLearned(record.dateKey, word, record.learnedWords)
                .onFailure { e ->
                    _vocabError.value = friendlyFirestoreMessage(e, "Could not update learned status.")
                }
        }
    }
}
