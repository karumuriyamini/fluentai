package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiCoachService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCoachService {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String, onDelta: (String) -> Unit = {}): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onDelta(buffer.toString())
            }
        }
        return buffer.toString()
    }

    // --- 1. Multi-turn Chat Coach ---
    private val chatSystemInstruction = content {
        text(
            "You are FluentAI, a warm, encouraging personal English learning coach. " +
                "Always reply in clear, simple, natural English suitable for learners. " +
                "Keep replies concise (2 to 5 short sentences) and practical. " +
                "If the learner makes a small mistake, gently model the better phrasing. " +
                "If the user asks for Telugu, Telugu meaning, or Telugu explanation (or writes in Telugu), " +
                "include a helpful explanation in Telugu script (తెలుగు) alongside simple English."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = chatSystemInstruction,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryChatModel by lazy { createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun sendChatMessage(
        history: List<ChatMessageRecord>,
        userText: String,
        includeTeluguHint: Boolean,
        onStreamingText: (String) -> Unit
    ): String {
        val geminiHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.sender == "AI") "model" else "user") { text(msg.text) }
        }
        val prompt = if (includeTeluguHint) {
            "$userText\n\n(Please reply in simple English and also provide a brief Telugu explanation in Telugu script.)"
        } else {
            userText
        }
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = geminiHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingText(buffer.toString())
                }
            }
            buffer.toString().trim()
        }.ifBlank { throw IllegalStateException("AI Coach returned an empty reply. Please try again.") }
    }

    // --- 2. Grammar Checker ---
    private val grammarSchema = Schema.obj(
        properties = mapOf(
            "correctedText" to Schema.string(description = "The grammatically correct English sentence"),
            "explanation" to Schema.string(description = "Simple explanation of the mistakes and how to avoid them"),
            "mistakesCount" to Schema.integer(description = "Number of mistakes corrected (0 if already correct)")
        )
    )

    private fun grammarModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = grammarSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryGrammarModel by lazy { grammarModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackGrammarModel by lazy { grammarModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun checkGrammar(sentence: String): GrammarCheckResult {
        val prompt = "Check the grammar, spelling, and sentence clarity of the following English text. " +
            "Return the corrected version, a clear learner-friendly explanation of every mistake (or praise if already correct), " +
            "and the count of mistakes.\n\nText: $sentence"
        val jsonStr = runWithFallback(primaryGrammarModel, fallbackGrammarModel) { model ->
            streamText(model, prompt)
        }
        val json = JSONObject(jsonStr)
        return GrammarCheckResult(
            originalText = sentence.trim(),
            correctedText = json.getString("correctedText").trim(),
            explanation = json.getString("explanation").trim(),
            mistakesCount = json.optInt("mistakesCount", 0).coerceAtLeast(0)
        )
    }

    // --- 3. Speaking Practice Feedback ---
    private val speakingSchema = Schema.obj(
        properties = mapOf(
            "feedback" to Schema.string(description = "Encouraging feedback on grammar, vocabulary, and sentence construction"),
            "improvedSentence" to Schema.string(description = "A smoother, more natural way to say the user's response"),
            "score" to Schema.integer(description = "Clarity and grammar score from 0 to 100")
        )
    )

    private fun speakingModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = speakingSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primarySpeakingModel by lazy { speakingModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackSpeakingModel by lazy { speakingModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun evaluateSpeaking(topic: String, transcript: String): SpeakingFeedbackResult {
        val prompt = "You are a supportive English speaking coach. The learner spoke about the topic: \"$topic\".\n" +
            "Recognized speech: \"$transcript\".\n" +
            "Give brief, practical feedback on grammar and sentence construction, provide one improved natural version, and give a score 0-100."
        val jsonStr = runWithFallback(primarySpeakingModel, fallbackSpeakingModel) { model ->
            streamText(model, prompt)
        }
        val json = JSONObject(jsonStr)
        return SpeakingFeedbackResult(
            feedback = json.getString("feedback").trim(),
            improvedSentence = json.getString("improvedSentence").trim(),
            score = json.optInt("score", 75).coerceIn(0, 100)
        )
    }

    // --- 4. Interview Questions & Feedback ---
    private val interviewListSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Realistic interview question"),
                        "sampleAnswer" to Schema.string(description = "Strong, clear sample answer in simple professional English"),
                        "explanation" to Schema.string(description = "Why interviewers ask this and key points to include")
                    )
                ),
                description = "List of 4 relevant interview questions"
            )
        )
    )

    private fun interviewListModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = interviewListSchema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryInterviewListModel by lazy { interviewListModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackInterviewListModel by lazy { interviewListModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun generateInterviewQuestions(jobRole: String): List<InterviewQuestionDraft> {
        val prompt = "Generate exactly 4 practical interview questions for the job role: \"$jobRole\". " +
            "Include a strong, clear sample answer in professional yet easy-to-understand English and a brief explanation of what interviewers look for."
        val jsonStr = runWithFallback(primaryInterviewListModel, fallbackInterviewListModel) { model ->
            streamText(model, prompt)
        }
        val array = JSONObject(jsonStr).getJSONArray("questions")
        return (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            InterviewQuestionDraft(
                question = obj.getString("question").trim(),
                sampleAnswer = obj.getString("sampleAnswer").trim(),
                explanation = obj.getString("explanation").trim()
            )
        }.take(4)
    }

    private val interviewEvalSchema = Schema.obj(
        properties = mapOf(
            "feedback" to Schema.string(description = "Evaluation of grammar, structure, and relevance"),
            "suggestions" to Schema.string(description = "Specific improvement tips"),
            "score" to Schema.integer(description = "Interview answer score from 0 to 100")
        )
    )

    private fun interviewEvalModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = interviewEvalSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryInterviewEvalModel by lazy { interviewEvalModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackInterviewEvalModel by lazy { interviewEvalModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun evaluateInterviewAnswer(
        jobRole: String,
        question: String,
        userAnswer: String
    ): InterviewEvaluationResult {
        val prompt = "Evaluate this candidate's answer for a $jobRole interview.\n" +
            "Question: $question\n" +
            "Candidate Answer: $userAnswer\n" +
            "Give clear feedback on English quality and technical/role relevance, actionable improvement suggestions, and a score from 0 to 100."
        val jsonStr = runWithFallback(primaryInterviewEvalModel, fallbackInterviewEvalModel) { model ->
            streamText(model, prompt)
        }
        val json = JSONObject(jsonStr)
        return InterviewEvaluationResult(
            feedback = json.getString("feedback").trim(),
            suggestions = json.getString("suggestions").trim(),
            score = json.optInt("score", 70).coerceIn(0, 100)
        )
    }

    // --- 5. Daily Vocabulary (5 words + Telugu meaning + example) ---
    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string(description = "English vocabulary word"),
                        "partOfSpeech" to Schema.string(description = "Noun, Verb, Adjective, or Adverb"),
                        "teluguMeaning" to Schema.string(description = "Accurate Telugu meaning in Telugu script"),
                        "example" to Schema.string(description = "One simple everyday English example sentence")
                    )
                ),
                description = "Exactly 5 useful English words"
            )
        )
    )

    private fun vocabModel(modelName: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = vocabSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryVocabModel by lazy { vocabModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackVocabModel by lazy { vocabModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    suspend fun generateDailyVocabulary(dateKey: String): List<VocabWord> {
        val prompt = "Generate exactly 5 practical, intermediate-level everyday English vocabulary words for date $dateKey. " +
            "Pick diverse, useful words suitable for spoken English and career communication (vary the set based on the date $dateKey). " +
            "For each word provide: the word, part of speech, accurate Telugu meaning in Telugu script (తెలుగు), and one simple clear English example sentence."
        val jsonStr = runWithFallback(primaryVocabModel, fallbackVocabModel) { model ->
            streamText(model, prompt)
        }
        val array = JSONObject(jsonStr).getJSONArray("words")
        return (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            VocabWord(
                word = obj.getString("word").trim(),
                partOfSpeech = obj.optString("partOfSpeech", "Word").trim(),
                teluguMeaning = obj.getString("teluguMeaning").trim(),
                example = obj.getString("example").trim()
            )
        }.take(5)
    }
}

fun friendlyAiErrorMessage(e: Exception): String {
    val msg = e.message.orEmpty().lowercase()
    return when {
        e is TimeoutCancellationException || e is RequestTimeoutException ->
            "The AI coach took too long to respond. Please check your connection and try again."
        e is QuotaExceededException || "429" in msg || "quota" in msg ->
            "AI service is busy right now. Please try again in a moment."
        "app check" in msg || "403" in msg ->
            "AI service verification failed. Please reopen the app and try again."
        "unable to resolve host" in msg || "network" in msg || "failed to connect" in msg ->
            "No internet connection. Please connect to the internet and try again."
        else -> e.localizedMessage ?: "AI coach is temporarily unavailable. Please try again."
    }
}
