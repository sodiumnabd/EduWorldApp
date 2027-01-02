package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val DEFAULT_ADMIN_EMAIL = "sodiumnabd@gmail.com"

enum class AcademicTerm(val label: String, val storageKey: String) {
    HALF_YEARLY("Half-Yearly", "HALF_YEARLY"),
    ANNUAL("Annual", "ANNUAL");

    companion object {
        fun fromRaw(raw: String?): AcademicTerm =
            entries.firstOrNull { it.storageKey == raw || it.name == raw } ?: HALF_YEARLY
    }
}

sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val activeCourseId: String? = null,
    val completedLessonIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ClassLinkType(val label: String, val storageKey: String) {
    VIDEO("Video", "VIDEO"),
    PDF("PDF", "PDF"),
    WEB("Web", "WEB");

    companion object {
        fun fromRaw(raw: String?): ClassLinkType =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: WEB
    }
}

@Keep
@IgnoreExtraProperties
data class ClassLink(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val type: String = ClassLinkType.WEB.storageKey
) {
    val linkType: ClassLinkType get() = ClassLinkType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val orderIndex: Int = 0,
    val bannerKey: String = "general",
    val subjectCount: Int = 0,
    val isPaid: Boolean = false,
    val priceLabel: String = "",
    val playProductId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val description: String = "",
    val iconKey: String = "book",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubSubject(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val summary: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Chapter(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val subSubjectId: String = "",
    val chapterNumber: Int = 1,
    val title: String = "",
    val overview: String = "",
    val term: String = AcademicTerm.HALF_YEARLY.storageKey,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val academicTerm: AcademicTerm get() = AcademicTerm.fromRaw(term)
}

@Keep
@IgnoreExtraProperties
data class SubChapter(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val subSubjectId: String = "",
    val chapterId: String = "",
    val term: String = AcademicTerm.HALF_YEARLY.storageKey,
    val title: String = "",
    val overview: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val academicTerm: AcademicTerm get() = AcademicTerm.fromRaw(term)
}

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val subSubjectId: String = "",
    val chapterId: String = "",
    val subChapterId: String = "",
    val term: String = AcademicTerm.HALF_YEARLY.storageKey,
    val title: String = "",
    val durationMinutes: Int = 15,
    val videoUrl: String? = null,
    val summary: String = "",
    val notesText: String = "",
    val links: List<ClassLink> = emptyList(),
    val notePoints: List<String> = emptyList(),
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val academicTerm: AcademicTerm get() = AcademicTerm.fromRaw(term)

    fun effectiveLinks(): List<ClassLink> {
        if (links.isNotEmpty()) return links.filter { it.url.isNotBlank() }
        val legacy = videoUrl?.trim().orEmpty()
        return if (legacy.isNotBlank()) {
            listOf(
                ClassLink(
                    id = "legacy_video",
                    title = "Video Class",
                    url = legacy,
                    type = ClassLinkType.VIDEO.storageKey
                )
            )
        } else emptyList()
    }

    fun effectiveNotePoints(): List<String> {
        if (notePoints.isNotEmpty()) return notePoints.map { it.trim() }.filter { it.isNotBlank() }
        return notesText.lines()
            .map { it.trim().removePrefix("•").removePrefix("-").removePrefix("*").trim() }
            .filter { it.isNotBlank() }
    }
}

@Keep
@IgnoreExtraProperties
data class ChapterQna(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val subSubjectId: String = "",
    val chapterId: String = "",
    val subChapterId: String = "",
    val term: String = AcademicTerm.HALF_YEARLY.storageKey,
    val question: String = "",
    val answer: String = "",
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val academicTerm: AcademicTerm get() = AcademicTerm.fromRaw(term)
}

@Keep
@IgnoreExtraProperties
data class McqQuestion(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class Exam(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val subSubjectId: String = "",
    val chapterId: String = "",
    val subChapterId: String = "",
    val term: String = AcademicTerm.HALF_YEARLY.storageKey,
    val title: String = "",
    val description: String = "",
    val durationMinutes: Int = 15,
    val questions: List<McqQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val academicTerm: AcademicTerm get() = AcademicTerm.fromRaw(term)
}

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val purchaseToken: String? = null,
    val playProductId: String? = null,
    val pricePaidLabel: String? = null,
    @ServerTimestamp val enrolledAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val courseId: String = "",
    val subjectId: String = "",
    val subSubjectId: String = "",
    val chapterId: String = "",
    val term: String = AcademicTerm.HALF_YEARLY.storageKey,
    val score: Int = 0,
    val totalQuestions: Int = 1,
    @ServerTimestamp val submittedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Question(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val courseId: String? = null,
    val courseTitle: String? = null,
    val chapterId: String? = null,
    val chapterTitle: String? = null,
    val term: String? = null,
    val title: String = "",
    val body: String = "",
    val answerText: String? = null,
    val answeredByName: String? = null,
    val answeredByAdmin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ChapterNavContext(
    val courseId: String,
    val courseTitle: String,
    val subjectId: String,
    val subjectTitle: String,
    val subSubjectId: String,
    val subSubjectTitle: String,
    val chapterId: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val term: AcademicTerm = AcademicTerm.HALF_YEARLY
)
