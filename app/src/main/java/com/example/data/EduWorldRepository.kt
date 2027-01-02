package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val EXAM_SCORE_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L
private const val DELETE_BATCH_LIMIT = 400

class EduWorldRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun <T> Flow<T>.handleStreamError(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Admin Role Check ---
    fun isImmediateAdmin(user: FirebaseUser): Boolean {
        val matchesPrimary = user.email?.trim().equals(DEFAULT_ADMIN_EMAIL, ignoreCase = true)
        val matchesGoogleProvider = user.providerData.any {
            it.providerId == "google.com" && it.email?.trim().equals(DEFAULT_ADMIN_EMAIL, ignoreCase = true)
        }
        return user.isEmailVerified && (matchesPrimary || matchesGoogleProvider)
    }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (isImmediateAdmin(user)) return true
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            false
        }
    }

    // --- User Profile ---
    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val ref = db.collection("users").document(user.uid)
            val snapshot = ref.get().await()
            val safeName = user.displayName?.takeIf { it.isNotBlank() }?.take(100)
                ?: user.email?.substringBefore("@")?.take(100)
                ?: "Learner"
            val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(200) ?: "unknown@eduworld.app"
            val safePhoto = user.photoUrl?.toString()?.take(600)

            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "completedLessonIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) updates["photoUrl"] = safePhoto
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleStreamError(OperationType.GET, path, uid)
        )
    }

    // --- Admin Analytics & Directory Streams (admin-gated by Firestore rules) ---
    fun observeAllUsers(uid: String): Flow<List<UserProfile>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .handleStreamError(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllEnrollments(uid: String): Flow<List<Enrollment>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("enrollments")
                .snapshots()
                .map { snap -> snap.toObjects(Enrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, "enrollments", uid)
        )
    }

    fun observeAllExamAttempts(uid: String): Flow<List<ExamAttempt>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("examAttempts")
                .snapshots()
                .map { snap ->
                    val cutoffMs = System.currentTimeMillis() - EXAM_SCORE_RETENTION_MS
                    snap.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.submittedAt == null || it.submittedAt.toDate().time >= cutoffMs }
                        .sortedByDescending { it.submittedAt?.seconds ?: 0L }
                }
                .handleStreamError(OperationType.LIST, "examAttempts", uid)
        )
    }

    // --- Batch Delete & Cascade Helpers ---
    private suspend fun deleteDocRefs(refs: List<DocumentReference>) {
        refs.distinctBy { it.path }.chunked(DELETE_BATCH_LIMIT).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private suspend fun deleteSubChapterCascadeInternal(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        subChapterId: String
    ) {
        val lessonsSnap = lessonsRef(courseId, subjectId, subSubjectId, chapterId)
            .whereEqualTo("subChapterId", subChapterId).get(Source.SERVER).await()
        val examsSnap = examsRef(courseId, subjectId, subSubjectId, chapterId)
            .whereEqualTo("subChapterId", subChapterId).get(Source.SERVER).await()
        val qnaSnap = chapterQnaRef(courseId, subjectId, subSubjectId, chapterId)
            .whereEqualTo("subChapterId", subChapterId).get(Source.SERVER).await()

        val refs = mutableListOf<DocumentReference>()
        lessonsSnap.documents.forEach { refs.add(it.reference) }
        examsSnap.documents.forEach { refs.add(it.reference) }
        qnaSnap.documents.forEach { refs.add(it.reference) }

        val examIds = examsSnap.documents.map { it.id }.toSet()
        if (examIds.isNotEmpty()) {
            val attemptsSnap = db.collection("examAttempts")
                .whereEqualTo("chapterId", chapterId).get(Source.SERVER).await()
            attemptsSnap.documents.filter { it.getString("examId") in examIds }
                .forEach { refs.add(it.reference) }
        }
        refs.add(subChaptersRef(courseId, subjectId, subSubjectId, chapterId).document(subChapterId))
        deleteDocRefs(refs)
    }

    private suspend fun deleteChapterCascadeInternal(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String
    ) {
        val subChSnap = subChaptersRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
        val lessonsSnap = lessonsRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
        val examsSnap = examsRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
        val qnaSnap = chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
        val attemptsSnap = db.collection("examAttempts")
            .whereEqualTo("chapterId", chapterId).get(Source.SERVER).await()
        val questionsSnap = db.collection("questions")
            .whereEqualTo("chapterId", chapterId).get(Source.SERVER).await()

        val refs = mutableListOf<DocumentReference>()
        subChSnap.documents.forEach { refs.add(it.reference) }
        lessonsSnap.documents.forEach { refs.add(it.reference) }
        examsSnap.documents.forEach { refs.add(it.reference) }
        qnaSnap.documents.forEach { refs.add(it.reference) }
        attemptsSnap.documents.forEach { refs.add(it.reference) }
        questionsSnap.documents.forEach { refs.add(it.reference) }
        refs.add(chaptersRef(courseId, subjectId, subSubjectId).document(chapterId))
        deleteDocRefs(refs)
    }

    private suspend fun deleteSubSubjectCascadeInternal(
        courseId: String,
        subjectId: String,
        subSubjectId: String
    ) {
        val chaptersSnap = chaptersRef(courseId, subjectId, subSubjectId).get(Source.SERVER).await()
        chaptersSnap.documents.forEach { ch ->
            deleteChapterCascadeInternal(courseId, subjectId, subSubjectId, ch.id)
        }
        subSubjectsRef(courseId, subjectId).document(subSubjectId).delete().await()
    }

    private suspend fun deleteSubjectCascadeInternal(
        courseId: String,
        subjectId: String
    ) {
        val subSubjectsSnap = subSubjectsRef(courseId, subjectId).get(Source.SERVER).await()
        subSubjectsSnap.documents.forEach { ss ->
            deleteSubSubjectCascadeInternal(courseId, subjectId, ss.id)
        }
        subjectsRef(courseId).document(subjectId).delete().await()
    }

    private suspend fun deleteCourseCascadeInternal(courseId: String) {
        val subjectsSnap = subjectsRef(courseId).get(Source.SERVER).await()
        subjectsSnap.documents.forEach { subj ->
            deleteSubjectCascadeInternal(courseId, subj.id)
        }
        val enrollmentsSnap = db.collection("enrollments")
            .whereEqualTo("courseId", courseId).get(Source.SERVER).await()
        val attemptsSnap = db.collection("examAttempts")
            .whereEqualTo("courseId", courseId).get(Source.SERVER).await()
        val questionsSnap = db.collection("questions")
            .whereEqualTo("courseId", courseId).get(Source.SERVER).await()

        val refs = mutableListOf<DocumentReference>()
        enrollmentsSnap.documents.forEach { refs.add(it.reference) }
        attemptsSnap.documents.forEach { refs.add(it.reference) }
        questionsSnap.documents.forEach { refs.add(it.reference) }
        refs.add(db.collection("courses").document(courseId))
        deleteDocRefs(refs)
    }

    suspend fun resetDatabase(): Result<String> {
        return try {
            requireUserId()
            val coursesSnap = db.collection("courses").get(Source.SERVER).await()
            coursesSnap.documents.forEach { c ->
                deleteCourseCascadeInternal(c.id)
            }
            val enrollmentsSnap = db.collection("enrollments").get(Source.SERVER).await()
            val attemptsSnap = db.collection("examAttempts").get(Source.SERVER).await()
            val questionsSnap = db.collection("questions").get(Source.SERVER).await()

            val leftoverRefs = mutableListOf<DocumentReference>()
            enrollmentsSnap.documents.forEach { leftoverRefs.add(it.reference) }
            attemptsSnap.documents.forEach { leftoverRefs.add(it.reference) }
            questionsSnap.documents.forEach { leftoverRefs.add(it.reference) }
            deleteDocRefs(leftoverRefs)

            Result.success(
                "Database reset complete (${coursesSnap.size()} courses, ${enrollmentsSnap.size()} enrollments, ${attemptsSnap.size()} scores, ${questionsSnap.size()} Q&A deleted)."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "resetDatabase")
            Result.failure(e)
        }
    }

    suspend fun pruneExpiredExamAttempts(forAdmin: Boolean): Result<Int> {
        return try {
            val uid = requireUserId()
            val cutoffMs = System.currentTimeMillis() - EXAM_SCORE_RETENTION_MS
            val cutoff = Timestamp(Date(cutoffMs))
            val expiredDocs = if (forAdmin) {
                db.collection("examAttempts")
                    .whereLessThan("submittedAt", cutoff)
                    .get(Source.SERVER)
                    .await()
                    .documents
            } else {
                db.collection("examAttempts")
                    .whereEqualTo("userId", uid)
                    .get(Source.SERVER)
                    .await()
                    .documents
                    .filter { doc ->
                        val ts = doc.getTimestamp("submittedAt")
                        ts != null && ts.toDate().time < cutoffMs
                    }
            }
            if (expiredDocs.isNotEmpty()) {
                deleteDocRefs(expiredDocs.map { it.reference })
            }
            Result.success(expiredDocs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "examAttempts")
            Result.failure(e)
        }
    }

    suspend fun refreshServerSnapshot(
        courseId: String? = null,
        subjectId: String? = null,
        subSubjectId: String? = null,
        chapterId: String? = null,
        isAdmin: Boolean = false
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("courses").get(Source.SERVER).await()
            db.collection("enrollments").whereEqualTo("userId", uid).get(Source.SERVER).await()
            if (!courseId.isNullOrBlank()) {
                subjectsRef(courseId).get(Source.SERVER).await()
                if (!subjectId.isNullOrBlank()) {
                    subSubjectsRef(courseId, subjectId).get(Source.SERVER).await()
                    if (!subSubjectId.isNullOrBlank()) {
                        chaptersRef(courseId, subjectId, subSubjectId).get(Source.SERVER).await()
                        if (!chapterId.isNullOrBlank()) {
                            subChaptersRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
                            lessonsRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
                            examsRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
                            chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).get(Source.SERVER).await()
                        }
                    }
                }
            }
            pruneExpiredExamAttempts(forAdmin = isAdmin)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "refresh")
            Result.failure(e)
        }
    }

    suspend fun setActiveCourse(courseId: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            require(courseId.isNotBlank() && courseId.length <= 128) { "Invalid course ID" }
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "activeCourseId" to courseId,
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

    suspend fun toggleLessonComplete(lessonId: String, currentlyCompleted: Boolean): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            require(lessonId.isNotBlank() && lessonId.length <= 128) { "Invalid lesson ID" }
            path = "users/$uid"
            val op = if (currentlyCompleted) FieldValue.arrayRemove(lessonId) else FieldValue.arrayUnion(lessonId)
            db.collection("users").document(uid).update(
                mapOf(
                    "completedLessonIds" to op,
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

    // --- Courses ---
    fun observeCourses(uid: String): Flow<List<Course>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("courses")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Course> { it.orderIndex }.thenBy { it.createdAt?.seconds ?: 0L })
                }
                .handleStreamError(OperationType.LIST, "courses", uid)
        )
    }

    suspend fun saveCourse(
        courseId: String?,
        title: String,
        category: String,
        description: String,
        bannerKey: String,
        subjectCount: Int = 0,
        orderIndex: Int? = null,
        isPaid: Boolean = false,
        priceLabel: String = "",
        playProductId: String = ""
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanCategory = category.trim()
        val cleanDesc = description.trim()
        val cleanBanner = bannerKey.takeIf { it in setOf("science", "math", "humanities", "general") } ?: "general"
        val cleanPrice = if (isPaid) priceLabel.trim().take(40) else ""
        val cleanProductId = if (isPaid) playProductId.trim().take(120) else ""

        if (cleanTitle.length < 2 || cleanTitle.length > 120) return Result.failure(IllegalArgumentException("Title must be 2–120 characters."))
        if (cleanCategory.length < 2 || cleanCategory.length > 60) return Result.failure(IllegalArgumentException("Category must be 2–60 characters."))
        if (isPaid && cleanPrice.isBlank()) return Result.failure(IllegalArgumentException("Enter a price label for a paid course."))

        val ref = if (courseId.isNullOrBlank()) db.collection("courses").document() else db.collection("courses").document(courseId)
        return try {
            requireUserId()
            if (courseId.isNullOrBlank()) {
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "category" to cleanCategory,
                    "description" to cleanDesc.take(1000),
                    "bannerKey" to cleanBanner,
                    "subjectCount" to subjectCount.coerceIn(0, 500),
                    "orderIndex" to (orderIndex ?: 0).coerceIn(0, 500),
                    "isPaid" to isPaid,
                    "priceLabel" to cleanPrice,
                    "playProductId" to cleanProductId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "category" to cleanCategory,
                    "description" to cleanDesc.take(1000),
                    "bannerKey" to cleanBanner,
                    "isPaid" to isPaid,
                    "priceLabel" to cleanPrice,
                    "playProductId" to cleanProductId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (orderIndex != null) updates["orderIndex"] = orderIndex.coerceIn(0, 500)
                ref.update(updates).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapCourseOrder(first: Course, second: Course, firstNewOrder: Int, secondNewOrder: Int): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("courses").document(first.id),
                mapOf("orderIndex" to firstNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("courses").document(second.id),
                mapOf("orderIndex" to secondNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "courses")
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> {
        val ref = db.collection("courses").document(courseId)
        return try {
            requireUserId()
            deleteCourseCascadeInternal(courseId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Subjects ---
    private fun subjectsRef(courseId: String) =
        db.collection("courses").document(courseId).collection("subjects")

    fun observeSubjects(uid: String, courseId: String): Flow<List<Subject>> = flow {
        require(uid.isNotBlank() && courseId.isNotBlank())
        val path = "courses/$courseId/subjects"
        emitAll(
            subjectsRef(courseId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveSubject(
        courseId: String,
        subjectId: String?,
        title: String,
        description: String,
        iconKey: String,
        orderIndex: Int
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 120) return Result.failure(IllegalArgumentException("Subject title must be 2–120 characters."))
        val ref = if (subjectId.isNullOrBlank()) subjectsRef(courseId).document() else subjectsRef(courseId).document(subjectId)
        return try {
            requireUserId()
            if (subjectId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "title" to cleanTitle,
                        "description" to description.trim().take(600),
                        "iconKey" to iconKey.take(40),
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("courses").document(courseId).update(
                    mapOf(
                        "subjectCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to description.trim().take(600),
                        "iconKey" to iconKey.take(40),
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapSubjectOrder(courseId: String, first: Subject, second: Subject, firstNewOrder: Int, secondNewOrder: Int): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                subjectsRef(courseId).document(first.id),
                mapOf("orderIndex" to firstNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                subjectsRef(courseId).document(second.id),
                mapOf("orderIndex" to secondNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "courses/$courseId/subjects")
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(courseId: String, subjectId: String, currentSubjectCount: Int = 0): Result<Unit> {
        val ref = subjectsRef(courseId).document(subjectId)
        return try {
            requireUserId()
            deleteSubjectCascadeInternal(courseId, subjectId)
            if (currentSubjectCount > 0) {
                db.collection("courses").document(courseId).update(
                    mapOf(
                        "subjectCount" to (currentSubjectCount - 1).coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Sub-Subjects ---
    private fun subSubjectsRef(courseId: String, subjectId: String) =
        subjectsRef(courseId).document(subjectId).collection("subSubjects")

    fun observeSubSubjects(uid: String, courseId: String, subjectId: String): Flow<List<SubSubject>> = flow {
        require(uid.isNotBlank() && courseId.isNotBlank() && subjectId.isNotBlank())
        val path = "courses/$courseId/subjects/$subjectId/subSubjects"
        emitAll(
            subSubjectsRef(courseId, subjectId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(SubSubject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveSubSubject(
        courseId: String,
        subjectId: String,
        subSubjectId: String?,
        title: String,
        summary: String,
        orderIndex: Int
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 120) return Result.failure(IllegalArgumentException("Sub-subject title must be 2–120 characters."))
        val ref = if (subSubjectId.isNullOrBlank()) subSubjectsRef(courseId, subjectId).document()
        else subSubjectsRef(courseId, subjectId).document(subSubjectId)
        return try {
            requireUserId()
            if (subSubjectId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "subjectId" to subjectId,
                        "title" to cleanTitle,
                        "summary" to summary.trim().take(600),
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "summary" to summary.trim().take(600),
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapSubSubjectOrder(
        courseId: String,
        subjectId: String,
        first: SubSubject,
        second: SubSubject,
        firstNewOrder: Int,
        secondNewOrder: Int
    ): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                subSubjectsRef(courseId, subjectId).document(first.id),
                mapOf("orderIndex" to firstNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                subSubjectsRef(courseId, subjectId).document(second.id),
                mapOf("orderIndex" to secondNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "courses/$courseId/subjects/$subjectId/subSubjects")
            Result.failure(e)
        }
    }

    suspend fun deleteSubSubject(courseId: String, subjectId: String, subSubjectId: String): Result<Unit> {
        val ref = subSubjectsRef(courseId, subjectId).document(subSubjectId)
        return try {
            requireUserId()
            deleteSubSubjectCascadeInternal(courseId, subjectId, subSubjectId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Chapters ---
    private fun chaptersRef(courseId: String, subjectId: String, subSubjectId: String) =
        subSubjectsRef(courseId, subjectId).document(subSubjectId).collection("chapters")

    fun observeChapters(
        uid: String,
        courseId: String,
        subjectId: String,
        subSubjectId: String
    ): Flow<List<Chapter>> = flow {
        require(uid.isNotBlank() && courseId.isNotBlank() && subjectId.isNotBlank() && subSubjectId.isNotBlank())
        val path = "courses/$courseId/subjects/$subjectId/subSubjects/$subSubjectId/chapters"
        emitAll(
            chaptersRef(courseId, subjectId, subSubjectId)
                .orderBy("chapterNumber", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Chapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String?,
        chapterNumber: Int,
        title: String,
        overview: String,
        term: AcademicTerm = AcademicTerm.HALF_YEARLY
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 160) return Result.failure(IllegalArgumentException("Chapter title must be 2–160 characters."))
        val ref = if (chapterId.isNullOrBlank()) chaptersRef(courseId, subjectId, subSubjectId).document()
        else chaptersRef(courseId, subjectId, subSubjectId).document(chapterId)
        return try {
            requireUserId()
            if (chapterId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "subjectId" to subjectId,
                        "subSubjectId" to subSubjectId,
                        "chapterNumber" to chapterNumber.coerceIn(1, 500),
                        "title" to cleanTitle,
                        "overview" to overview.trim().take(800),
                        "term" to term.storageKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "chapterNumber" to chapterNumber.coerceIn(1, 500),
                        "title" to cleanTitle,
                        "overview" to overview.trim().take(800),
                        "term" to term.storageKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapChapterNumbers(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        first: Chapter,
        second: Chapter
    ): Result<Unit> {
        return try {
            requireUserId()
            val num1 = first.chapterNumber.coerceIn(1, 500)
            val num2 = second.chapterNumber.coerceIn(1, 500)
            val (new1, new2) = if (num1 == num2) num1 + 1 to num2 else num2 to num1
            val batch = db.batch()
            batch.update(
                chaptersRef(courseId, subjectId, subSubjectId).document(first.id),
                mapOf("chapterNumber" to new1.coerceIn(1, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                chaptersRef(courseId, subjectId, subSubjectId).document(second.id),
                mapOf("chapterNumber" to new2.coerceIn(1, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "courses/$courseId/subjects/$subjectId/subSubjects/$subSubjectId/chapters")
            Result.failure(e)
        }
    }

    suspend fun deleteChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String
    ): Result<Unit> {
        val ref = chaptersRef(courseId, subjectId, subSubjectId).document(chapterId)
        return try {
            requireUserId()
            deleteChapterCascadeInternal(courseId, subjectId, subSubjectId, chapterId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Sub-Chapters (inside Chapter, under Half-Yearly / Annual) ---
    private fun subChaptersRef(courseId: String, subjectId: String, subSubjectId: String, chapterId: String) =
        chaptersRef(courseId, subjectId, subSubjectId).document(chapterId).collection("subChapters")

    fun observeSubChapters(
        uid: String,
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String
    ): Flow<List<SubChapter>> = flow {
        require(uid.isNotBlank() && chapterId.isNotBlank())
        val path = "courses/$courseId/subjects/$subjectId/subSubjects/$subSubjectId/chapters/$chapterId/subChapters"
        emitAll(
            subChaptersRef(courseId, subjectId, subSubjectId, chapterId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(SubChapter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveSubChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        subChapterId: String?,
        term: AcademicTerm,
        title: String,
        overview: String,
        orderIndex: Int
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 160) {
            return Result.failure(IllegalArgumentException("Sub-chapter title must be 2–160 characters."))
        }
        val ref = if (subChapterId.isNullOrBlank()) {
            subChaptersRef(courseId, subjectId, subSubjectId, chapterId).document()
        } else {
            subChaptersRef(courseId, subjectId, subSubjectId, chapterId).document(subChapterId)
        }
        return try {
            requireUserId()
            if (subChapterId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "subjectId" to subjectId,
                        "subSubjectId" to subSubjectId,
                        "chapterId" to chapterId,
                        "term" to term.storageKey,
                        "title" to cleanTitle,
                        "overview" to overview.trim().take(800),
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "term" to term.storageKey,
                        "title" to cleanTitle,
                        "overview" to overview.trim().take(800),
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapSubChapterOrder(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        first: SubChapter,
        second: SubChapter,
        firstNewOrder: Int,
        secondNewOrder: Int
    ): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                subChaptersRef(courseId, subjectId, subSubjectId, chapterId).document(first.id),
                mapOf("orderIndex" to firstNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                subChaptersRef(courseId, subjectId, subSubjectId, chapterId).document(second.id),
                mapOf("orderIndex" to secondNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "subChapters")
            Result.failure(e)
        }
    }

    suspend fun deleteSubChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        subChapterId: String
    ): Result<Unit> {
        val ref = subChaptersRef(courseId, subjectId, subSubjectId, chapterId).document(subChapterId)
        return try {
            requireUserId()
            deleteSubChapterCascadeInternal(courseId, subjectId, subSubjectId, chapterId, subChapterId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Lessons (Classes + Notes) ---
    private fun lessonsRef(courseId: String, subjectId: String, subSubjectId: String, chapterId: String) =
        chaptersRef(courseId, subjectId, subSubjectId).document(chapterId).collection("lessons")

    fun observeLessons(
        uid: String,
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String
    ): Flow<List<Lesson>> = flow {
        require(uid.isNotBlank() && chapterId.isNotBlank())
        val path = "courses/$courseId/subjects/$subjectId/subSubjects/$subSubjectId/chapters/$chapterId/lessons"
        emitAll(
            lessonsRef(courseId, subjectId, subSubjectId, chapterId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveLesson(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        lessonId: String?,
        term: AcademicTerm,
        title: String,
        durationMinutes: Int,
        videoUrl: String?,
        summary: String,
        notesText: String,
        links: List<ClassLink>,
        notePoints: List<String>,
        orderIndex: Int,
        subChapterId: String = ""
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 160) return Result.failure(IllegalArgumentException("Class title must be 2–160 characters."))
        val ref = if (lessonId.isNullOrBlank()) lessonsRef(courseId, subjectId, subSubjectId, chapterId).document()
        else lessonsRef(courseId, subjectId, subSubjectId, chapterId).document(lessonId)
        return try {
            requireUserId()
            val mappedLinks = links
                .filter { it.url.isNotBlank() }
                .take(40)
                .mapIndexed { idx, link ->
                    mapOf(
                        "id" to link.id.ifBlank { "lnk_$idx" }.take(64),
                        "title" to link.title.trim().ifBlank { link.linkType.label }.take(120),
                        "url" to link.url.trim().take(1000),
                        "type" to link.linkType.storageKey
                    )
                }
            val cleanPoints = notePoints.map { it.trim() }.filter { it.isNotBlank() }.take(100).map { it.take(1000) }
            val derivedNotesText = notesText.trim().ifBlank { cleanPoints.joinToString("\n") }.take(12000)
            val primaryVideo = videoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(500)
                ?: links.firstOrNull { it.linkType == ClassLinkType.VIDEO && it.url.isNotBlank() }?.url?.trim()?.take(500)
            val cleanSubChapterId = subChapterId.trim().take(128)

            if (lessonId.isNullOrBlank()) {
                val payload = mutableMapOf<String, Any?>(
                    "courseId" to courseId,
                    "subjectId" to subjectId,
                    "subSubjectId" to subSubjectId,
                    "chapterId" to chapterId,
                    "subChapterId" to cleanSubChapterId,
                    "term" to term.storageKey,
                    "title" to cleanTitle,
                    "durationMinutes" to durationMinutes.coerceIn(1, 600),
                    "videoUrl" to primaryVideo,
                    "summary" to summary.trim().take(1000),
                    "notesText" to derivedNotesText,
                    "links" to mappedLinks,
                    "notePoints" to cleanPoints,
                    "orderIndex" to orderIndex.coerceIn(0, 500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "subChapterId" to cleanSubChapterId,
                    "term" to term.storageKey,
                    "title" to cleanTitle,
                    "durationMinutes" to durationMinutes.coerceIn(1, 600),
                    "videoUrl" to (primaryVideo ?: ""),
                    "summary" to summary.trim().take(1000),
                    "notesText" to derivedNotesText,
                    "links" to mappedLinks,
                    "notePoints" to cleanPoints,
                    "orderIndex" to orderIndex.coerceIn(0, 500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapLessonOrder(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        first: Lesson,
        second: Lesson,
        firstNewOrder: Int,
        secondNewOrder: Int
    ): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                lessonsRef(courseId, subjectId, subSubjectId, chapterId).document(first.id),
                mapOf("orderIndex" to firstNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                lessonsRef(courseId, subjectId, subSubjectId, chapterId).document(second.id),
                mapOf("orderIndex" to secondNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "lessons")
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        lessonId: String
    ): Result<Unit> {
        val ref = lessonsRef(courseId, subjectId, subSubjectId, chapterId).document(lessonId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Chapter Q&A (Admin-Authored Official Q&A) ---
    private fun chapterQnaRef(courseId: String, subjectId: String, subSubjectId: String, chapterId: String) =
        chaptersRef(courseId, subjectId, subSubjectId).document(chapterId).collection("chapterQna")

    fun observeChapterQna(
        uid: String,
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String
    ): Flow<List<ChapterQna>> = flow {
        require(uid.isNotBlank() && chapterId.isNotBlank())
        val path = "courses/$courseId/subjects/$subjectId/subSubjects/$subSubjectId/chapters/$chapterId/chapterQna"
        emitAll(
            chapterQnaRef(courseId, subjectId, subSubjectId, chapterId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChapterQna::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveChapterQna(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        qnaId: String?,
        term: AcademicTerm,
        question: String,
        answer: String,
        orderIndex: Int,
        subChapterId: String = ""
    ): Result<String> {
        val cleanQ = question.trim()
        val cleanA = answer.trim()
        if (cleanQ.length < 2 || cleanQ.length > 500) return Result.failure(IllegalArgumentException("Question must be 2–500 characters."))
        if (cleanA.length < 2 || cleanA.length > 4000) return Result.failure(IllegalArgumentException("Answer must be 2–4000 characters."))
        val cleanSubChapterId = subChapterId.trim().take(128)
        val ref = if (qnaId.isNullOrBlank()) chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).document()
        else chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).document(qnaId)
        return try {
            requireUserId()
            if (qnaId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "subjectId" to subjectId,
                        "subSubjectId" to subSubjectId,
                        "chapterId" to chapterId,
                        "subChapterId" to cleanSubChapterId,
                        "term" to term.storageKey,
                        "question" to cleanQ,
                        "answer" to cleanA,
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "subChapterId" to cleanSubChapterId,
                        "term" to term.storageKey,
                        "question" to cleanQ,
                        "answer" to cleanA,
                        "orderIndex" to orderIndex.coerceIn(0, 500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun swapChapterQnaOrder(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        first: ChapterQna,
        second: ChapterQna,
        firstNewOrder: Int,
        secondNewOrder: Int
    ): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).document(first.id),
                mapOf("orderIndex" to firstNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).document(second.id),
                mapOf("orderIndex" to secondNewOrder.coerceIn(0, 500), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "chapterQna")
            Result.failure(e)
        }
    }

    suspend fun deleteChapterQna(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        qnaId: String
    ): Result<Unit> {
        val ref = chapterQnaRef(courseId, subjectId, subSubjectId, chapterId).document(qnaId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Exams ---
    private fun examsRef(courseId: String, subjectId: String, subSubjectId: String, chapterId: String) =
        chaptersRef(courseId, subjectId, subSubjectId).document(chapterId).collection("exams")

    fun observeExams(
        uid: String,
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String
    ): Flow<List<Exam>> = flow {
        require(uid.isNotBlank() && chapterId.isNotBlank())
        val path = "courses/$courseId/subjects/$subjectId/subSubjects/$subSubjectId/chapters/$chapterId/exams"
        emitAll(
            examsRef(courseId, subjectId, subSubjectId, chapterId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveExam(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        examId: String?,
        term: AcademicTerm,
        title: String,
        description: String,
        durationMinutes: Int,
        questions: List<McqQuestion>,
        subChapterId: String = ""
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2 || cleanTitle.length > 160) return Result.failure(IllegalArgumentException("Exam title must be 2–160 characters."))
        if (questions.isEmpty()) return Result.failure(IllegalArgumentException("Add at least one MCQ question."))
        val cleanSubChapterId = subChapterId.trim().take(128)
        val ref = if (examId.isNullOrBlank()) examsRef(courseId, subjectId, subSubjectId, chapterId).document()
        else examsRef(courseId, subjectId, subSubjectId, chapterId).document(examId)
        return try {
            requireUserId()
            val mappedQuestions = questions.take(50).map { q ->
                val cleanOpts = q.options.map { it.trim() }.filter { it.isNotBlank() }
                mapOf(
                    "prompt" to q.prompt.trim(),
                    "options" to cleanOpts,
                    "correctIndex" to q.correctIndex.coerceIn(0, (cleanOpts.size - 1).coerceAtLeast(0)),
                    "explanation" to q.explanation.trim()
                )
            }
            if (examId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "subjectId" to subjectId,
                        "subSubjectId" to subSubjectId,
                        "chapterId" to chapterId,
                        "subChapterId" to cleanSubChapterId,
                        "term" to term.storageKey,
                        "title" to cleanTitle,
                        "description" to description.trim().take(600),
                        "durationMinutes" to durationMinutes.coerceIn(1, 300),
                        "questions" to mappedQuestions,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "subChapterId" to cleanSubChapterId,
                        "term" to term.storageKey,
                        "title" to cleanTitle,
                        "description" to description.trim().take(600),
                        "durationMinutes" to durationMinutes.coerceIn(1, 300),
                        "questions" to mappedQuestions,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExam(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        examId: String
    ): Result<Unit> {
        val ref = examsRef(courseId, subjectId, subSubjectId, chapterId).document(examId)
        return try {
            requireUserId()
            val attemptsSnap = db.collection("examAttempts")
                .whereEqualTo("examId", examId).get(Source.SERVER).await()
            val refs = mutableListOf<DocumentReference>(ref)
            attemptsSnap.documents.forEach { refs.add(it.reference) }
            deleteDocRefs(refs)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Enrollments (Filtered to owner UID) ---
    fun observeEnrollments(uid: String): Flow<List<Enrollment>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("enrollments")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Enrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, "enrollments", uid)
        )
    }

    suspend fun enrollInCourse(
        course: Course,
        purchaseToken: String? = null,
        playProductId: String? = null,
        pricePaidLabel: String? = null
    ): Result<Unit> {
        var path = "enrollments/unknown"
        return try {
            val uid = requireUserId()
            val enrollmentId = "${uid}_${course.id}".take(128)
            val ref = db.collection("enrollments").document(enrollmentId)
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "courseId" to course.id,
                "courseTitle" to course.title.take(120),
                "enrolledAt" to FieldValue.serverTimestamp()
            )
            purchaseToken?.trim()?.takeIf { it.isNotBlank() }?.let { payload["purchaseToken"] = it.take(1000) }
            playProductId?.trim()?.takeIf { it.isNotBlank() }?.let { payload["playProductId"] = it.take(120) }
            pricePaidLabel?.trim()?.takeIf { it.isNotBlank() }?.let { payload["pricePaidLabel"] = it.take(40) }
            ref.set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "activeCourseId" to course.id,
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

    // --- Exam Attempts (Filtered to owner UID, 7-day retention) ---
    fun observeExamAttempts(uid: String): Flow<List<ExamAttempt>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("examAttempts")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    val cutoffMs = System.currentTimeMillis() - EXAM_SCORE_RETENTION_MS
                    snap.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.submittedAt == null || it.submittedAt.toDate().time >= cutoffMs }
                        .sortedByDescending { it.submittedAt?.seconds ?: 0L }
                }
                .handleStreamError(OperationType.LIST, "examAttempts", uid)
        )
    }

    suspend fun recordExamAttempt(exam: Exam, score: Int, totalQuestions: Int): Result<Unit> {
        var path = "examAttempts/new"
        return try {
            val uid = requireUserId()
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val safeScore = score.coerceIn(0, safeTotal)
            val ref = db.collection("examAttempts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "examId" to exam.id,
                    "examTitle" to exam.title.take(160),
                    "courseId" to exam.courseId,
                    "subjectId" to exam.subjectId,
                    "subSubjectId" to exam.subSubjectId,
                    "chapterId" to exam.chapterId,
                    "term" to exam.term,
                    "score" to safeScore,
                    "totalQuestions" to safeTotal,
                    "submittedAt" to FieldValue.serverTimestamp()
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

    // --- Q&A ---
    fun observeQuestions(uid: String): Flow<List<Question>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("questions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Question::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamError(OperationType.LIST, "questions", uid)
        )
    }

    suspend fun postQuestion(
        title: String,
        body: String,
        courseId: String? = null,
        courseTitle: String? = null,
        chapterId: String? = null,
        chapterTitle: String? = null,
        term: AcademicTerm? = null
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.length < 3 || cleanTitle.length > 200) return Result.failure(IllegalArgumentException("Question title must be 3–200 characters."))
        if (cleanBody.length < 3 || cleanBody.length > 2000) return Result.failure(IllegalArgumentException("Details must be 3–2000 characters."))
        val ref = db.collection("questions").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "courseId" to courseId?.takeIf { it.isNotBlank() }?.take(128),
                "courseTitle" to courseTitle?.takeIf { it.isNotBlank() }?.take(120),
                "chapterId" to chapterId?.takeIf { it.isNotBlank() }?.take(128),
                "chapterTitle" to chapterTitle?.takeIf { it.isNotBlank() }?.take(160),
                "term" to term?.storageKey,
                "title" to cleanTitle,
                "body" to cleanBody,
                "answeredByAdmin" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun answerQuestionAsAdmin(questionId: String, answerText: String): Result<Unit> {
        val cleanAnswer = answerText.trim()
        if (cleanAnswer.length < 2 || cleanAnswer.length > 4000) return Result.failure(IllegalArgumentException("Answer must be 2–4000 characters."))
        val ref = db.collection("questions").document(questionId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "answerText" to cleanAnswer,
                    "answeredByAdmin" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun clearQuestionAnswer(questionId: String): Result<Unit> {
        val ref = db.collection("questions").document(questionId)
        return try {
            requireUserId()
            ref.update(
                mapOf(
                    "answerText" to "",
                    "answeredByAdmin" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        val ref = db.collection("questions").document(questionId)
        return try {
            requireUserId()
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }
}
