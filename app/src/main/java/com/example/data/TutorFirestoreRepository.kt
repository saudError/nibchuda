package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CourseRecommendationPlan
import com.example.model.LanguageCatalog
import com.example.model.LearningGoal
import com.example.model.SessionFeedbackResult
import com.example.model.SpeakingAssessmentResult
import com.example.model.TutorMood
import com.example.model.TutorSessionMode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TutorFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        return uid
    }

    private inline fun <T> observeSubcollection(
        userId: String,
        subcollection: String,
        crossinline mapper: (List<DocumentSnapshot>) -> T
    ): Flow<T> = flow {
        requireUserId(userId)
        val path = "users/$userId/$subcollection"
        emitAll(
            db.collection("users").document(userId).collection(subcollection)
                .snapshots()
                .map { snapshot -> mapper(snapshot.documents) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        requireUserId(userId)
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeLanguageProfiles(userId: String): Flow<List<LanguageProfileDoc>> =
        observeSubcollection(userId, "languageProfiles") { docs ->
            docs.mapNotNull { it.toObject(LanguageProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        }

    fun observeAssessments(userId: String): Flow<List<SpeakingAssessmentDoc>> =
        observeSubcollection(userId, "assessments") { docs ->
            docs.mapNotNull { it.toObject(SpeakingAssessmentDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeCourses(userId: String): Flow<List<CourseDoc>> =
        observeSubcollection(userId, "courses") { docs ->
            docs.mapNotNull { it.toObject(CourseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeLessons(userId: String): Flow<List<CourseLessonDoc>> =
        observeSubcollection(userId, "lessons") { docs ->
            docs.mapNotNull { it.toObject(CourseLessonDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedBy { it.orderIndex }
        }

    fun observeTutorSessions(userId: String): Flow<List<TutorSessionDoc>> =
        observeSubcollection(userId, "tutorSessions") { docs ->
            docs.mapNotNull { it.toObject(TutorSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeVocabulary(userId: String): Flow<List<VocabularyItemDoc>> =
        observeSubcollection(userId, "vocabulary") { docs ->
            docs.mapNotNull { it.toObject(VocabularyItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeGrammarWeaknesses(userId: String): Flow<List<GrammarWeaknessDoc>> =
        observeSubcollection(userId, "grammarWeaknesses") { docs ->
            docs.mapNotNull { it.toObject(GrammarWeaknessDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<UserProfileDoc> {
        val docPath = "users/$userId"
        return try {
            requireUserId(userId)
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val parsed = existing.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (parsed != null) {
                    return Result.success(parsed)
                }
            }

            val safeName = displayName?.trim()?.take(100).takeIf { !it.isNullOrBlank() } ?: "Learner"
            val payload = mutableMapOf<String, Any?>(
                "userId" to userId,
                "displayName" to safeName,
                "email" to email?.trim()?.take(200)?.takeIf { it.isNotBlank() },
                "photoUrl" to photoUrl?.trim()?.take(600)?.takeIf { it.isNotBlank() },
                "knownLanguageCode" to "hi",
                "targetLanguageCode" to "en",
                "preferredAccentId" to "en-US",
                "learningGoal" to LearningGoal.DAILY_CONVERSATION.id,
                "dailyMinutes" to 15L,
                "tutorMood" to TutorMood.FRIENDLY_COACH.name,
                "onboardingCompleted" to false,
                "xp" to 0L,
                "streakDays" to 0L,
                "lastPracticeDate" to "",
                "sessionsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(
                UserProfileDoc(
                    id = userId,
                    userId = userId,
                    displayName = safeName,
                    email = email,
                    photoUrl = photoUrl,
                    knownLanguageCode = "hi",
                    targetLanguageCode = "en",
                    preferredAccentId = "en-US",
                    learningGoal = LearningGoal.DAILY_CONVERSATION.id,
                    dailyMinutes = 15L,
                    tutorMood = TutorMood.FRIENDLY_COACH.name,
                    onboardingCompleted = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(
        userId: String,
        knownLanguageCode: String,
        targetLanguageCode: String,
        preferredAccentId: String,
        learningGoal: LearningGoal,
        dailyMinutes: Int,
        tutorMood: TutorMood,
        markOnboardingComplete: Boolean
    ): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            requireUserId(userId)
            val safeMinutes = dailyMinutes.coerceIn(5, 180).toLong()
            val userRef = db.collection("users").document(userId)
            val langProfileRef = userRef.collection("languageProfiles").document(targetLanguageCode)

            userRef.update(
                mapOf(
                    "knownLanguageCode" to knownLanguageCode,
                    "targetLanguageCode" to targetLanguageCode,
                    "preferredAccentId" to preferredAccentId,
                    "learningGoal" to learningGoal.id,
                    "dailyMinutes" to safeMinutes,
                    "tutorMood" to tutorMood.name,
                    "onboardingCompleted" to markOnboardingComplete,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val existingLang = langProfileRef.get().await()
            if (existingLang.exists()) {
                langProfileRef.update(
                    mapOf(
                        "preferredAccentId" to preferredAccentId,
                        "learningGoal" to learningGoal.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                langProfileRef.set(
                    mapOf(
                        "userId" to userId,
                        "languageCode" to targetLanguageCode,
                        "preferredAccentId" to preferredAccentId,
                        "learningGoal" to learningGoal.id,
                        "estimatedLevel" to "",
                        "lastAssessmentScore" to 0L,
                        "hasCompletedAssessment" to false,
                        "activeCourseId" to "",
                        "completedLessonsCount" to 0L,
                        "totalLessonsCount" to 0L,
                        "xpInLanguage" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun saveAssessmentResult(
        userId: String,
        targetLanguageCode: String,
        knownLanguageCode: String,
        accentId: String,
        result: SpeakingAssessmentResult,
        currentProfile: UserProfileDoc?
    ): Result<String> {
        val assessmentId = "assess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/assessments/$assessmentId"
        return try {
            requireUserId(userId)
            val userRef = db.collection("users").document(userId)
            val assessmentRef = userRef.collection("assessments").document(assessmentId)
            val langProfileRef = userRef.collection("languageProfiles").document(targetLanguageCode)

            val payload = mutableMapOf<String, Any?>(
                "userId" to userId,
                "targetLanguageCode" to targetLanguageCode,
                "knownLanguageCode" to knownLanguageCode,
                "accentId" to accentId,
                "overallScore" to result.overallScore.coerceIn(0, 100).toLong(),
                "estimatedLevel" to result.estimatedLevel.code,
                "grammarScore" to result.grammarScore.coerceIn(0, 100).toLong(),
                "vocabularyScore" to result.vocabularyScore.coerceIn(0, 100).toLong(),
                "fluencyScore" to result.fluencyScore.coerceIn(0, 100).toLong(),
                "pronunciationScore" to result.pronunciationScore?.coerceIn(0, 100)?.toLong(),
                "audioUsed" to result.audioUsed,
                "strengths" to result.strengths.take(10).map { it.take(190) },
                "weaknesses" to result.weaknesses.take(10).map { it.take(190) },
                "recommendedDailyMinutes" to result.recommendedDailyMinutes.coerceIn(5, 180).toLong(),
                "recommendedLearningGoal" to result.recommendedLearningGoal.id,
                "recommendedCourseDuration" to result.recommendedCourseDuration.coerceIn(1, 365).toLong(),
                "learningTopics" to result.learningTopics.take(15).map { it.take(190) },
                "assessmentSummary" to result.assessmentSummary.take(1900),
                "rawJson" to result.rawJson.take(7500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            assessmentRef.set(payload).await()

            val existingLang = langProfileRef.get().await()
            if (existingLang.exists()) {
                langProfileRef.update(
                    mapOf(
                        "estimatedLevel" to result.estimatedLevel.code,
                        "lastAssessmentScore" to result.overallScore.coerceIn(0, 100).toLong(),
                        "hasCompletedAssessment" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                langProfileRef.set(
                    mapOf(
                        "userId" to userId,
                        "languageCode" to targetLanguageCode,
                        "preferredAccentId" to accentId,
                        "learningGoal" to result.recommendedLearningGoal.id,
                        "estimatedLevel" to result.estimatedLevel.code,
                        "lastAssessmentScore" to result.overallScore.coerceIn(0, 100).toLong(),
                        "hasCompletedAssessment" to true,
                        "activeCourseId" to "",
                        "completedLessonsCount" to 0L,
                        "totalLessonsCount" to 0L,
                        "xpInLanguage" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Award completion XP & streak update
            val (nextStreak, today) = computeUpdatedStreak(currentProfile?.streakDays ?: 0L, currentProfile?.lastPracticeDate.orEmpty())
            userRef.update(
                mapOf(
                    "xp" to FieldValue.increment(50L),
                    "streakDays" to nextStreak,
                    "lastPracticeDate" to today,
                    "sessionsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Save weaknesses to grammarWeaknesses if meaningful
            result.weaknesses.take(3).forEach { weakness ->
                val cleanTopic = weakness.trim().take(150)
                if (cleanTopic.isNotBlank()) {
                    val weakId = "weak_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                    userRef.collection("grammarWeaknesses").document(weakId).set(
                        mapOf(
                            "userId" to userId,
                            "targetLanguageCode" to targetLanguageCode,
                            "topic" to cleanTopic,
                            "explanation" to "Identified during your speaking assessment.",
                            "exampleMistake" to "",
                            "exampleCorrection" to "",
                            "resolved" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(assessmentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun activateRecommendedCourse(
        userId: String,
        plan: CourseRecommendationPlan
    ): Result<String> {
        val courseId = "course_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/courses/$courseId"
        return try {
            requireUserId(userId)
            val userRef = db.collection("users").document(userId)

            // Archive any existing active course for the same target language
            val activeCourses = userRef.collection("courses")
                .whereEqualTo("targetLanguageCode", plan.targetLanguageCode)
                .get()
                .await()

            val batch = db.batch()
            activeCourses.documents.forEach { doc ->
                if (doc.getString("status") == "active") {
                    batch.update(
                        doc.reference,
                        mapOf(
                            "status" to "archived",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val courseRef = userRef.collection("courses").document(courseId)
            batch.set(
                courseRef,
                mapOf(
                    "userId" to userId,
                    "targetLanguageCode" to plan.targetLanguageCode,
                    "accentId" to plan.accentId,
                    "goalId" to plan.goal.id,
                    "title" to plan.title.take(155),
                    "subtitle" to plan.subtitle.take(290),
                    "cefrLevel" to plan.cefrLevel.code,
                    "estimatedDurationDays" to plan.estimatedDurationDays.coerceIn(1, 365).toLong(),
                    "dailyMinutes" to plan.dailyMinutes.coerceIn(5, 180).toLong(),
                    "totalLessons" to plan.lessons.size.coerceIn(1, 200).toLong(),
                    "completedLessons" to 0L,
                    "focusSkills" to plan.focusSkills.take(10).map { it.take(150) },
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            plan.lessons.forEach { lesson ->
                val lessonId = "lesson_${courseId.takeLast(8)}_${lesson.orderIndex}"
                val lessonRef = userRef.collection("lessons").document(lessonId)
                batch.set(
                    lessonRef,
                    mapOf(
                        "userId" to userId,
                        "courseId" to courseId,
                        "targetLanguageCode" to plan.targetLanguageCode,
                        "dayNumber" to lesson.dayNumber.coerceIn(1, 365).toLong(),
                        "orderIndex" to lesson.orderIndex.toLong(),
                        "title" to lesson.title.take(155),
                        "topic" to lesson.topic.take(195),
                        "objective" to lesson.objective.take(390),
                        "keyPhrases" to lesson.keyPhrases.take(10).map { it.take(230) },
                        "grammarFocus" to lesson.grammarFocus.take(195),
                        "estimatedMinutes" to lesson.estimatedMinutes.coerceIn(1, 120).toLong(),
                        "completed" to false,
                        "xpReward" to lesson.xpReward.coerceIn(0, 1000).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()

            // Update user root goal & dailyMinutes
            userRef.update(
                mapOf(
                    "learningGoal" to plan.goal.id,
                    "dailyMinutes" to plan.dailyMinutes.coerceIn(5, 180).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Update language profile
            val langRef = userRef.collection("languageProfiles").document(plan.targetLanguageCode)
            val langSnap = langRef.get().await()
            if (langSnap.exists()) {
                langRef.update(
                    mapOf(
                        "learningGoal" to plan.goal.id,
                        "preferredAccentId" to plan.accentId,
                        "activeCourseId" to courseId,
                        "completedLessonsCount" to 0L,
                        "totalLessonsCount" to plan.lessons.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                langRef.set(
                    mapOf(
                        "userId" to userId,
                        "languageCode" to plan.targetLanguageCode,
                        "preferredAccentId" to plan.accentId,
                        "learningGoal" to plan.goal.id,
                        "estimatedLevel" to plan.cefrLevel.code,
                        "lastAssessmentScore" to 0L,
                        "hasCompletedAssessment" to false,
                        "activeCourseId" to courseId,
                        "completedLessonsCount" to 0L,
                        "totalLessonsCount" to plan.lessons.size.toLong(),
                        "xpInLanguage" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Seed starter vocabulary for target language if none exists yet
            val existingVocab = userRef.collection("vocabulary")
                .whereEqualTo("targetLanguageCode", plan.targetLanguageCode)
                .limit(1)
                .get()
                .await()
            if (existingVocab.isEmpty) {
                val config = LanguageCatalog.getConfig(plan.targetLanguageCode)
                val seedBatch = db.batch()
                config.vocabSeeds.forEachIndexed { idx, seed ->
                    val wordId = "seed_${plan.targetLanguageCode}_$idx"
                    seedBatch.set(
                        userRef.collection("vocabulary").document(wordId),
                        mapOf(
                            "userId" to userId,
                            "targetLanguageCode" to plan.targetLanguageCode,
                            "word" to seed.word.take(150),
                            "phonetic" to seed.phonetic.take(150),
                            "meaning" to seed.meaning.take(230),
                            "exampleSentence" to seed.exampleSentence.take(380),
                            "mastered" to false,
                            "reviewCount" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                seedBatch.commit().await()
            }

            Result.success(courseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeLesson(
        userId: String,
        lesson: CourseLessonDoc,
        activeCourse: CourseDoc?,
        currentProfile: UserProfileDoc?
    ): Result<Unit> {
        val path = "users/$userId/lessons/${lesson.id}"
        return try {
            requireUserId(userId)
            if (lesson.completed) return Result.success(Unit)
            val userRef = db.collection("users").document(userId)

            userRef.collection("lessons").document(lesson.id).update(
                mapOf(
                    "completed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val nextCompleted = ((activeCourse?.completedLessons ?: 0L) + 1L)
                .coerceAtMost(activeCourse?.totalLessons ?: 200L)
            if (activeCourse != null && activeCourse.id.isNotBlank()) {
                userRef.collection("courses").document(activeCourse.id).update(
                    mapOf(
                        "completedLessons" to nextCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val langRef = userRef.collection("languageProfiles").document(lesson.targetLanguageCode)
            if (langRef.get().await().exists()) {
                langRef.update(
                    mapOf(
                        "completedLessonsCount" to nextCompleted,
                        "xpInLanguage" to FieldValue.increment(lesson.xpReward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val (nextStreak, today) = computeUpdatedStreak(currentProfile?.streakDays ?: 0L, currentProfile?.lastPracticeDate.orEmpty())
            userRef.update(
                mapOf(
                    "xp" to FieldValue.increment(lesson.xpReward),
                    "streakDays" to nextStreak,
                    "lastPracticeDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTutorSessionFeedback(
        userId: String,
        targetLanguageCode: String,
        knownLanguageCode: String,
        accentId: String,
        mode: TutorSessionMode,
        topic: String,
        feedback: SessionFeedbackResult,
        currentProfile: UserProfileDoc?
    ): Result<String> {
        val sessionId = "sess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$userId/tutorSessions/$sessionId"
        return try {
            requireUserId(userId)
            val userRef = db.collection("users").document(userId)

            val payload = mutableMapOf<String, Any?>(
                "userId" to userId,
                "targetLanguageCode" to targetLanguageCode,
                "knownLanguageCode" to knownLanguageCode,
                "accentId" to accentId,
                "sessionMode" to mode.name,
                "topic" to topic.take(195),
                "audioUsed" to feedback.audioUsed,
                "overallPerformance" to feedback.overallPerformance.take(950),
                "mistakes" to feedback.mistakes.take(12).map { it.take(280) },
                "correctedSentences" to feedback.correctedSentences.take(12).map { it.take(280) },
                "newVocabulary" to feedback.newVocabulary.take(12).map { it.take(190) },
                "pronunciationFeedback" to feedback.pronunciationFeedback?.take(580),
                "nextSuggestion" to feedback.nextSuggestion.take(380),
                "xpEarned" to feedback.xpEarned.coerceIn(0, 1000).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            userRef.collection("tutorSessions").document(sessionId).set(payload).await()

            // Persist newly learned vocabulary items
            feedback.newVocabulary.take(5).forEach { rawEntry ->
                val parts = rawEntry.split("|", "-", "—").map { it.trim() }.filter { it.isNotBlank() }
                val word = parts.getOrNull(0)?.take(150).orEmpty()
                val meaning = parts.getOrNull(1)?.take(220) ?: "Practiced in AI Tutor session"
                if (word.isNotBlank()) {
                    val wordId = "voc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                    userRef.collection("vocabulary").document(wordId).set(
                        mapOf(
                            "userId" to userId,
                            "targetLanguageCode" to targetLanguageCode,
                            "word" to word,
                            "phonetic" to "",
                            "meaning" to meaning,
                            "exampleSentence" to (feedback.correctedSentences.firstOrNull()?.take(360) ?: ""),
                            "mastered" to false,
                            "reviewCount" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Persist detected grammar mistake sample if present
            if (feedback.mistakes.isNotEmpty()) {
                val weakId = "weak_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                userRef.collection("grammarWeaknesses").document(weakId).set(
                    mapOf(
                        "userId" to userId,
                        "targetLanguageCode" to targetLanguageCode,
                        "topic" to (topic.ifBlank { "Conversation accuracy" }).take(150),
                        "explanation" to feedback.nextSuggestion.take(550),
                        "exampleMistake" to feedback.mistakes.first().take(280),
                        "exampleCorrection" to (feedback.correctedSentences.firstOrNull()?.take(280) ?: ""),
                        "resolved" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val xpDelta = feedback.xpEarned.coerceIn(5, 500).toLong()
            val (nextStreak, today) = computeUpdatedStreak(currentProfile?.streakDays ?: 0L, currentProfile?.lastPracticeDate.orEmpty())
            userRef.update(
                mapOf(
                    "xp" to FieldValue.increment(xpDelta),
                    "streakDays" to nextStreak,
                    "lastPracticeDate" to today,
                    "sessionsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val langRef = userRef.collection("languageProfiles").document(targetLanguageCode)
            if (langRef.get().await().exists()) {
                langRef.update(
                    mapOf(
                        "xpInLanguage" to FieldValue.increment(xpDelta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVocabularyReview(
        userId: String,
        item: VocabularyItemDoc,
        mastered: Boolean,
        awardXp: Long = 10L
    ): Result<Unit> {
        val path = "users/$userId/vocabulary/${item.id}"
        return try {
            requireUserId(userId)
            val userRef = db.collection("users").document(userId)
            userRef.collection("vocabulary").document(item.id).update(
                mapOf(
                    "mastered" to mastered,
                    "reviewCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (awardXp > 0L) {
                userRef.update(
                    mapOf(
                        "xp" to FieldValue.increment(awardXp),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addVocabularyItem(
        userId: String,
        targetLanguageCode: String,
        word: String,
        phonetic: String,
        meaning: String,
        exampleSentence: String
    ): Result<Unit> {
        val wordId = "voc_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "users/$userId/vocabulary/$wordId"
        return try {
            requireUserId(userId)
            val cleanWord = word.trim().take(150)
            val cleanMeaning = meaning.trim().take(230)
            require(cleanWord.isNotBlank() && cleanMeaning.isNotBlank()) { "Word and meaning required" }

            db.collection("users").document(userId).collection("vocabulary").document(wordId).set(
                mapOf(
                    "userId" to userId,
                    "targetLanguageCode" to targetLanguageCode,
                    "word" to cleanWord,
                    "phonetic" to phonetic.trim().take(150),
                    "meaning" to cleanMeaning,
                    "exampleSentence" to exampleSentence.trim().take(380),
                    "mastered" to false,
                    "reviewCount" to 0L,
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

    suspend fun toggleGrammarWeaknessResolved(
        userId: String,
        weakness: GrammarWeaknessDoc,
        resolved: Boolean,
        awardXp: Long = 15L
    ): Result<Unit> {
        val path = "users/$userId/grammarWeaknesses/${weakness.id}"
        return try {
            requireUserId(userId)
            val userRef = db.collection("users").document(userId)
            userRef.collection("grammarWeaknesses").document(weakness.id).update(
                mapOf(
                    "resolved" to resolved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (resolved && awardXp > 0L) {
                userRef.update(
                    mapOf(
                        "xp" to FieldValue.increment(awardXp),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardPracticeXp(
        userId: String,
        targetLanguageCode: String,
        xpAmount: Long,
        currentProfile: UserProfileDoc?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId(userId)
            val userRef = db.collection("users").document(userId)
            val (nextStreak, today) = computeUpdatedStreak(currentProfile?.streakDays ?: 0L, currentProfile?.lastPracticeDate.orEmpty())
            userRef.update(
                mapOf(
                    "xp" to FieldValue.increment(xpAmount),
                    "streakDays" to nextStreak,
                    "lastPracticeDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val langRef = userRef.collection("languageProfiles").document(targetLanguageCode)
            if (langRef.get().await().exists()) {
                langRef.update(
                    mapOf(
                        "xpInLanguage" to FieldValue.increment(xpAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun computeUpdatedStreak(currentStreak: Long, lastDate: String): Pair<Long, String> {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayCal = Calendar.getInstance()
        val today = formatter.format(todayCal.time)
        if (lastDate == today) {
            return maxOf(1L, currentStreak) to today
        }
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterday = formatter.format(yesterdayCal.time)
        val nextStreak = if (lastDate == yesterday) currentStreak + 1L else 1L
        return nextStreak to today
    }
}
