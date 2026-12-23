package com.example.data

import android.content.Context
import com.example.R
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FluentRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleFirestoreStreamError(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            val user = auth.currentUser
            val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "FluentAI Learner").take(80)
            val safePhoto = user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500)

            if (!snapshot.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalSessions" to 0L,
                    "grammarCorrections" to 0L,
                    "vocabularyLearned" to 0L,
                    "speakingSessions" to 0L,
                    "interviewSessions" to 0L,
                    "chatMessages" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else if (safePhoto != null && snapshot.getString("photoUrl") != safePhoto) {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "photoUrl" to safePhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleFirestoreStreamError(uid, OperationType.GET, path)
        )
    }

    fun observeChatMessages(): Flow<List<ChatMessageRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chatMessages"
        emitAll(
            userDoc(uid).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(120)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleFirestoreStreamError(uid, OperationType.LIST, path)
        )
    }

    fun observeGrammarChecks(): Flow<List<GrammarCheckRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/grammarChecks"
        emitAll(
            userDoc(uid).collection("grammarChecks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GrammarCheckRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleFirestoreStreamError(uid, OperationType.LIST, path)
        )
    }

    fun observeSpeakingSessions(): Flow<List<SpeakingSessionRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/speakingSessions"
        emitAll(
            userDoc(uid).collection("speakingSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SpeakingSessionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleFirestoreStreamError(uid, OperationType.LIST, path)
        )
    }

    fun observeInterviewSessions(): Flow<List<InterviewSessionRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/interviewSessions"
        emitAll(
            userDoc(uid).collection("interviewSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(InterviewSessionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleFirestoreStreamError(uid, OperationType.LIST, path)
        )
    }

    fun observeDailyVocab(dateKey: String): Flow<DailyVocabRecord?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/dailyVocab/$dateKey"
        emitAll(
            userDoc(uid).collection("dailyVocab").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else {
                        val rawWords = (snapshot.get("words") as? List<*>)?.mapNotNull { entry ->
                            val map = entry as? Map<*, *> ?: return@mapNotNull null
                            VocabWord(
                                word = (map["word"] as? String).orEmpty(),
                                teluguMeaning = (map["teluguMeaning"] as? String).orEmpty(),
                                example = (map["example"] as? String).orEmpty(),
                                partOfSpeech = (map["partOfSpeech"] as? String).orEmpty()
                            )
                        } ?: emptyList()
                        val learned = (snapshot.get("learnedWords") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                        DailyVocabRecord(
                            id = snapshot.id,
                            dateKey = snapshot.getString("dateKey") ?: dateKey,
                            words = rawWords,
                            learnedWords = learned,
                            createdAt = snapshot.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                            updatedAt = snapshot.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        )
                    }
                }
                .handleFirestoreStreamError(uid, OperationType.GET, path)
        )
    }

    fun observeActivityLogs(): Flow<List<ActivityLogRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/activityLogs"
        emitAll(
            userDoc(uid).collection("activityLogs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ActivityLogRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleFirestoreStreamError(uid, OperationType.LIST, path)
        )
    }

    private suspend fun incrementCounters(
        uid: String,
        sessionsDelta: Long = 0L,
        grammarDelta: Long = 0L,
        speakingDelta: Long = 0L,
        vocabDelta: Long = 0L,
        interviewDelta: Long = 0L,
        chatDelta: Long = 0L
    ) {
        val profileUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (sessionsDelta != 0L) profileUpdates["totalSessions"] = FieldValue.increment(sessionsDelta)
        if (grammarDelta != 0L) profileUpdates["grammarCorrections"] = FieldValue.increment(grammarDelta)
        if (speakingDelta != 0L) profileUpdates["speakingSessions"] = FieldValue.increment(speakingDelta)
        if (vocabDelta != 0L) profileUpdates["vocabularyLearned"] = FieldValue.increment(vocabDelta)
        if (interviewDelta != 0L) profileUpdates["interviewSessions"] = FieldValue.increment(interviewDelta)
        if (chatDelta != 0L) profileUpdates["chatMessages"] = FieldValue.increment(chatDelta)
        if (profileUpdates.size > 1) {
            userDoc(uid).update(profileUpdates).await()
        }

        val today = DateUtils.todayKey()
        val logRef = userDoc(uid).collection("activityLogs").document(today)
        val snap = logRef.get().await()
        if (!snap.exists()) {
            logRef.set(
                mapOf(
                    "dateKey" to today,
                    "sessionsCount" to sessionsDelta.coerceAtLeast(0L),
                    "grammarCount" to grammarDelta.coerceAtLeast(0L),
                    "speakingCount" to speakingDelta.coerceAtLeast(0L),
                    "vocabCount" to vocabDelta.coerceAtLeast(0L),
                    "interviewCount" to interviewDelta.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val logUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (sessionsDelta > 0L) logUpdates["sessionsCount"] = FieldValue.increment(sessionsDelta)
            if (grammarDelta > 0L) logUpdates["grammarCount"] = FieldValue.increment(grammarDelta)
            if (speakingDelta > 0L) logUpdates["speakingCount"] = FieldValue.increment(speakingDelta)
            if (vocabDelta > 0L) logUpdates["vocabCount"] = FieldValue.increment(vocabDelta)
            if (interviewDelta > 0L) logUpdates["interviewCount"] = FieldValue.increment(interviewDelta)
            if (logUpdates.size > 1) {
                logRef.update(logUpdates).await()
            }
        }
    }

    suspend fun addChatMessage(sender: String, text: String, teluguNote: String? = null): Result<Unit> {
        var path = "users/unauthenticated/chatMessages"
        return try {
            val uid = requireUserId()
            val safeSender = if (sender == "AI") "AI" else "USER"
            val safeText = text.trim().take(4000)
            require(safeText.isNotEmpty()) { "Message cannot be empty." }
            val docRef = userDoc(uid).collection("chatMessages").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "sender" to safeSender,
                "text" to safeText,
                "teluguNote" to teluguNote?.trim()?.takeIf { it.isNotEmpty() }?.take(2000),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            if (safeSender == "USER") {
                incrementCounters(uid, sessionsDelta = 1L, chatDelta = 1L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveGrammarCheck(result: GrammarCheckResult): Result<Unit> {
        var path = "users/unauthenticated/grammarChecks"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("grammarChecks").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "originalText" to result.originalText.trim().take(1500),
                    "correctedText" to result.correctedText.trim().take(1500),
                    "explanation" to result.explanation.trim().take(2500),
                    "mistakesCount" to result.mistakesCount.coerceIn(0, 100).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            incrementCounters(uid, sessionsDelta = 1L, grammarDelta = 1L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSpeakingSession(topic: String, transcript: String, feedback: String, score: Int): Result<Unit> {
        var path = "users/unauthenticated/speakingSessions"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("speakingSessions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "topic" to topic.trim().take(200),
                    "transcript" to transcript.trim().take(3000),
                    "feedback" to feedback.trim().take(3000),
                    "score" to score.coerceIn(0, 100).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            incrementCounters(uid, sessionsDelta = 1L, speakingDelta = 1L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveInterviewQuestions(jobRole: String, drafts: List<InterviewQuestionDraft>): Result<List<String>> {
        var path = "users/unauthenticated/interviewSessions"
        return try {
            val uid = requireUserId()
            val safeRole = jobRole.trim().take(100)
            val createdIds = mutableListOf<String>()
            drafts.forEach { draft ->
                val docRef = userDoc(uid).collection("interviewSessions").document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "jobRole" to safeRole,
                        "question" to draft.question.trim().take(1000),
                        "sampleAnswer" to draft.sampleAnswer.trim().take(2500),
                        "explanation" to draft.explanation.trim().take(2000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createdIds.add(docRef.id)
            }
            incrementCounters(uid, sessionsDelta = 1L, interviewDelta = 1L)
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInterviewAnswer(
        sessionId: String,
        userAnswer: String,
        evaluation: InterviewEvaluationResult
    ): Result<Unit> {
        var path = "users/unauthenticated/interviewSessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Interview session ID is required." }
            val docRef = userDoc(uid).collection("interviewSessions").document(sessionId)
            path = docRef.path
            val feedbackCombined = buildString {
                append(evaluation.feedback.trim())
                if (evaluation.suggestions.isNotBlank()) {
                    append("\n\nSuggestions: ")
                    append(evaluation.suggestions.trim())
                }
            }.take(2500)
            docRef.update(
                mapOf(
                    "userAnswer" to userAnswer.trim().take(3000),
                    "aiFeedback" to feedbackCombined,
                    "score" to evaluation.score.coerceIn(0, 100).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            incrementCounters(uid, sessionsDelta = 1L, interviewDelta = 1L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDailyVocab(dateKey: String, words: List<VocabWord>): Result<Unit> {
        var path = "users/unauthenticated/dailyVocab/$dateKey"
        return try {
            val uid = requireUserId()
            require(words.size == 5) { "Daily vocabulary must contain exactly 5 words." }
            val docRef = userDoc(uid).collection("dailyVocab").document(dateKey)
            path = docRef.path
            val wordMaps = words.map { w ->
                mapOf(
                    "word" to w.word.trim().take(60),
                    "teluguMeaning" to w.teluguMeaning.trim().take(200),
                    "example" to w.example.trim().take(300),
                    "partOfSpeech" to w.partOfSpeech.trim().take(40)
                )
            }
            docRef.set(
                mapOf(
                    "dateKey" to dateKey,
                    "words" to wordMaps,
                    "learnedWords" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVocabLearned(dateKey: String, word: String, currentLearned: List<String>): Result<Unit> {
        var path = "users/unauthenticated/dailyVocab/$dateKey"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("dailyVocab").document(dateKey)
            path = docRef.path
            val alreadyLearned = currentLearned.contains(word)
            val updated = if (alreadyLearned) currentLearned - word else (currentLearned + word).distinct().take(5)
            docRef.update(
                mapOf(
                    "learnedWords" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!alreadyLearned) {
                incrementCounters(uid, sessionsDelta = 1L, vocabDelta = 1L)
            } else {
                val profileSnap = userDoc(uid).get().await()
                val currentCount = (profileSnap.get("vocabularyLearned") as? Number)?.toLong() ?: 0L
                if (currentCount > 0L) {
                    userDoc(uid).update(
                        mapOf(
                            "vocabularyLearned" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(): Result<Unit> {
        var path = "users/unauthenticated/chatMessages"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("chatMessages")
            path = col.path
            val docs = col.get().await()
            if (!docs.isEmpty) {
                val batch = db.batch()
                docs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
