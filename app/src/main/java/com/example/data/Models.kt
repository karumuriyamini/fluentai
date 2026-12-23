package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface LoadState<out T> {
    data object Idle : LoadState<Nothing>
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val photoUrl: String? = null,
    val totalSessions: Long = 0L,
    val grammarCorrections: Long = 0L,
    val vocabularyLearned: Long = 0L,
    val speakingSessions: Long = 0L,
    val interviewSessions: Long = 0L,
    val chatMessages: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageRecord(
    @DocumentId val id: String = "",
    val sender: String = "USER",
    val text: String = "",
    val teluguNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GrammarCheckRecord(
    @DocumentId val id: String = "",
    val originalText: String = "",
    val correctedText: String = "",
    val explanation: String = "",
    val mistakesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpeakingSessionRecord(
    @DocumentId val id: String = "",
    val topic: String = "",
    val transcript: String = "",
    val feedback: String = "",
    val score: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InterviewSessionRecord(
    @DocumentId val id: String = "",
    val jobRole: String = "",
    val question: String = "",
    val sampleAnswer: String = "",
    val explanation: String = "",
    val userAnswer: String? = null,
    val aiFeedback: String? = null,
    val score: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabWord(
    val word: String = "",
    val teluguMeaning: String = "",
    val example: String = "",
    val partOfSpeech: String = ""
)

@Keep
@IgnoreExtraProperties
data class DailyVocabRecord(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val words: List<VocabWord> = emptyList(),
    val learnedWords: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLogRecord(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val sessionsCount: Long = 0L,
    val grammarCount: Long = 0L,
    val speakingCount: Long = 0L,
    val vocabCount: Long = 0L,
    val interviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- AI structured outputs ---
data class GrammarCheckResult(
    val originalText: String,
    val correctedText: String,
    val explanation: String,
    val mistakesCount: Int
)

data class SpeakingFeedbackResult(
    val feedback: String,
    val improvedSentence: String,
    val score: Int
)

data class InterviewQuestionDraft(
    val question: String,
    val sampleAnswer: String,
    val explanation: String
)

data class InterviewEvaluationResult(
    val feedback: String,
    val suggestions: String,
    val score: Int
)

object DateUtils {
    private val keyFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val dayLabelFormat get() = SimpleDateFormat("EEE", Locale.getDefault())

    fun todayKey(): String = keyFormat.format(Date())

    fun offsetDateKey(baseKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.time = keyFormat.parse(baseKey) ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return keyFormat.format(cal.time)
    }

    fun formatDisplayDate(dateKey: String): String {
        return try {
            val today = todayKey()
            when (dateKey) {
                today -> "Today · ${displayFormat.format(keyFormat.parse(dateKey) ?: Date())}"
                offsetDateKey(today, -1) -> "Yesterday · ${displayFormat.format(keyFormat.parse(dateKey) ?: Date())}"
                offsetDateKey(today, 1) -> "Tomorrow · ${displayFormat.format(keyFormat.parse(dateKey) ?: Date())}"
                else -> displayFormat.format(keyFormat.parse(dateKey) ?: Date())
            }
        } catch (_: Exception) {
            dateKey
        }
    }

    fun lastSevenDayKeys(): List<Pair<String, String>> {
        val cal = Calendar.getInstance()
        return (6 downTo 0).map { daysAgo ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -daysAgo)
            keyFormat.format(c.time) to dayLabelFormat.format(c.time).take(3)
        }
    }

    fun formatShortTime(timestamp: Timestamp?): String {
        if (timestamp == null) return ""
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(timestamp.toDate())
    }

    fun formatShortDateTime(timestamp: Timestamp?): String {
        if (timestamp == null) return ""
        return SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(timestamp.toDate())
    }
}

object SpeakingTopics {
    val dailyTopics = listOf(
        "Introduce yourself in 3 sentences",
        "Describe your favorite morning routine",
        "Talk about a goal you want to achieve this year",
        "Explain your favorite hobby and why you enjoy it",
        "Describe a memorable trip or festival",
        "How do you handle a busy day at work or college?",
        "Recommend a movie or book to a friend"
    )
}
