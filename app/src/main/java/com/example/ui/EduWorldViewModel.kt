package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicTerm
import com.example.data.Chapter
import com.example.data.ChapterQna
import com.example.data.ClassLink
import com.example.data.Course
import com.example.data.EduWorldRepository
import com.example.data.Enrollment
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Lesson
import com.example.data.McqQuestion
import com.example.data.Question
import com.example.data.StarterCurriculumSeeder
import com.example.data.SubChapter
import com.example.data.SubSubject
import com.example.data.Subject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.unwrapFirestoreError
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class EduWorldViewModel(
    private val uid: String,
    private val user: FirebaseUser,
    private val repo: EduWorldRepository
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repo.isImmediateAdmin(user))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private fun <T> Flow<T>.asUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repo.observeUserProfile(uid).asUiState("Failed to load profile.")

    val coursesState: StateFlow<UiState<List<Course>>> =
        repo.observeCourses(uid).asUiState("Failed to load courses.")

    val enrollmentsState: StateFlow<UiState<List<Enrollment>>> =
        repo.observeEnrollments(uid).asUiState("Failed to load enrollments.")

    val examAttemptsState: StateFlow<UiState<List<ExamAttempt>>> =
        repo.observeExamAttempts(uid).asUiState("Failed to load exam history.")

    val questionsState: StateFlow<UiState<List<Question>>> =
        repo.observeQuestions(uid).asUiState("Failed to load Q&A feed.")

    // Admin-only streams (strictly gated on verified admin state)
    val allUsersState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf<UiState<List<UserProfile>>>(UiState.Success(emptyList()))
            else repo.observeAllUsers(uid)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load students."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val allEnrollmentsState: StateFlow<UiState<List<Enrollment>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf<UiState<List<Enrollment>>>(UiState.Success(emptyList()))
            else repo.observeAllEnrollments(uid)
                .map<List<Enrollment>, UiState<List<Enrollment>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load enrollments."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val allExamAttemptsState: StateFlow<UiState<List<ExamAttempt>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf<UiState<List<ExamAttempt>>>(UiState.Success(emptyList()))
            else repo.observeAllExamAttempts(uid)
                .map<List<ExamAttempt>, UiState<List<ExamAttempt>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load attempts."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    // Dynamic nested selection states
    private val _selectedCourseId = MutableStateFlow<String?>(null)
    private val _selectedSubjectId = MutableStateFlow<String?>(null)
    private val _selectedSubSubjectId = MutableStateFlow<String?>(null)
    private val _selectedChapterId = MutableStateFlow<String?>(null)

    val enrolledCourses: StateFlow<List<Course>> = combine(coursesState, enrollmentsState) { cState, eState ->
        val courses = (cState as? UiState.Success)?.data ?: emptyList()
        val enrolledIds = (eState as? UiState.Success)?.data?.map { it.courseId }?.toSet() ?: emptySet()
        courses.filter { it.id in enrolledIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeCourse: StateFlow<Course?> = combine(profileState, enrolledCourses) { pState, enrolled ->
        val activeId = (pState as? UiState.Success)?.data?.activeCourseId
        enrolled.firstOrNull { it.id == activeId } ?: enrolled.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val homeSubjectsState: StateFlow<UiState<List<Subject>>> = activeCourse
        .flatMapLatest { course ->
            if (course == null) flowOf<UiState<List<Subject>>>(UiState.Success(emptyList()))
            else repo.observeSubjects(uid, course.id)
                .map<List<Subject>, UiState<List<Subject>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load subjects."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedCourseSubjectsState: StateFlow<UiState<List<Subject>>> = _selectedCourseId
        .flatMapLatest { cId ->
            if (cId.isNullOrBlank()) flowOf<UiState<List<Subject>>>(UiState.Success(emptyList()))
            else repo.observeSubjects(uid, cId)
                .map<List<Subject>, UiState<List<Subject>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load subjects."))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedSubSubjectsState: StateFlow<UiState<List<SubSubject>>> =
        combine(_selectedCourseId, _selectedSubjectId) { cId, sId -> cId to sId }
            .flatMapLatest { (cId, sId) ->
                if (cId.isNullOrBlank() || sId.isNullOrBlank()) flowOf<UiState<List<SubSubject>>>(UiState.Success(emptyList()))
                else repo.observeSubSubjects(uid, cId, sId)
                    .map<List<SubSubject>, UiState<List<SubSubject>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsError = unwrapFirestoreError(error)
                        if (fsError == null && error is CancellationException) throw error
                        emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load sub-subjects."))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedChaptersState: StateFlow<UiState<List<Chapter>>> =
        combine(_selectedCourseId, _selectedSubjectId, _selectedSubSubjectId) { cId, sId, ssId ->
            Triple(cId, sId, ssId)
        }.flatMapLatest { (cId, sId, ssId) ->
            if (cId.isNullOrBlank() || sId.isNullOrBlank() || ssId.isNullOrBlank())
                flowOf<UiState<List<Chapter>>>(UiState.Success(emptyList()))
            else repo.observeChapters(uid, cId, sId, ssId)
                .map<List<Chapter>, UiState<List<Chapter>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load chapters."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedSubChaptersState: StateFlow<UiState<List<SubChapter>>> =
        combine(_selectedCourseId, _selectedSubjectId, _selectedSubSubjectId, _selectedChapterId) { cId, sId, ssId, chId ->
            listOf(cId, sId, ssId, chId)
        }.flatMapLatest { ids ->
            val (cId, sId, ssId, chId) = ids
            if (cId.isNullOrBlank() || sId.isNullOrBlank() || ssId.isNullOrBlank() || chId.isNullOrBlank())
                flowOf<UiState<List<SubChapter>>>(UiState.Success(emptyList()))
            else repo.observeSubChapters(uid, cId, sId, ssId, chId)
                .map<List<SubChapter>, UiState<List<SubChapter>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load sub-chapters."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedLessonsState: StateFlow<UiState<List<Lesson>>> =
        combine(_selectedCourseId, _selectedSubjectId, _selectedSubSubjectId, _selectedChapterId) { cId, sId, ssId, chId ->
            listOf(cId, sId, ssId, chId)
        }.flatMapLatest { ids ->
            val (cId, sId, ssId, chId) = ids
            if (cId.isNullOrBlank() || sId.isNullOrBlank() || ssId.isNullOrBlank() || chId.isNullOrBlank())
                flowOf<UiState<List<Lesson>>>(UiState.Success(emptyList()))
            else repo.observeLessons(uid, cId, sId, ssId, chId)
                .map<List<Lesson>, UiState<List<Lesson>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load classes."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedExamsState: StateFlow<UiState<List<Exam>>> =
        combine(_selectedCourseId, _selectedSubjectId, _selectedSubSubjectId, _selectedChapterId) { cId, sId, ssId, chId ->
            listOf(cId, sId, ssId, chId)
        }.flatMapLatest { ids ->
            val (cId, sId, ssId, chId) = ids
            if (cId.isNullOrBlank() || sId.isNullOrBlank() || ssId.isNullOrBlank() || chId.isNullOrBlank())
                flowOf<UiState<List<Exam>>>(UiState.Success(emptyList()))
            else repo.observeExams(uid, cId, sId, ssId, chId)
                .map<List<Exam>, UiState<List<Exam>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load exams."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val selectedChapterQnaState: StateFlow<UiState<List<ChapterQna>>> =
        combine(_selectedCourseId, _selectedSubjectId, _selectedSubSubjectId, _selectedChapterId) { cId, sId, ssId, chId ->
            listOf(cId, sId, ssId, chId)
        }.flatMapLatest { ids ->
            val (cId, sId, ssId, chId) = ids
            if (cId.isNullOrBlank() || sId.isNullOrBlank() || ssId.isNullOrBlank() || chId.isNullOrBlank())
                flowOf<UiState<List<ChapterQna>>>(UiState.Success(emptyList()))
            else repo.observeChapterQna(uid, cId, sId, ssId, chId)
                .map<List<ChapterQna>, UiState<List<ChapterQna>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = unwrapFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).localizedMessage ?: "Failed to load chapter Q&A."))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            if (!_isAdmin.value) {
                runCatching { user.reload().await() }
                if (repo.isImmediateAdmin(user)) {
                    runCatching { user.getIdToken(true).await() }
                }
                _isAdmin.value = repo.checkIsAdmin(user)
            }
        }
        viewModelScope.launch {
            repo.ensureUserProfile(user)
            repo.pruneExpiredExamAttempts(forAdmin = _isAdmin.value)
        }
    }

    fun refreshData() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val res = repo.refreshServerSnapshot(
                courseId = _selectedCourseId.value ?: activeCourse.value?.id,
                subjectId = _selectedSubjectId.value,
                subSubjectId = _selectedSubSubjectId.value,
                chapterId = _selectedChapterId.value,
                isAdmin = _isAdmin.value
            )
            res.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Refresh failed."
            }
            _isRefreshing.value = false
        }
    }

    fun resetDatabase() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.resetDatabase()
            _isBusy.value = false
            res.onSuccess { msg ->
                _selectedCourseId.value = null
                _selectedSubjectId.value = null
                _selectedSubSubjectId.value = null
                _selectedChapterId.value = null
                _snackbarMessage.value = msg
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not reset database."
            }
        }
    }

    fun selectCourse(courseId: String) {
        if (_selectedCourseId.value != courseId) {
            _selectedCourseId.value = courseId
            _selectedSubjectId.value = null
            _selectedSubSubjectId.value = null
            _selectedChapterId.value = null
        }
    }

    fun selectSubject(courseId: String, subjectId: String) {
        _selectedCourseId.value = courseId
        if (_selectedSubjectId.value != subjectId) {
            _selectedSubjectId.value = subjectId
            _selectedSubSubjectId.value = null
            _selectedChapterId.value = null
        }
    }

    fun selectSubSubject(courseId: String, subjectId: String, subSubjectId: String) {
        _selectedCourseId.value = courseId
        _selectedSubjectId.value = subjectId
        if (_selectedSubSubjectId.value != subSubjectId) {
            _selectedSubSubjectId.value = subSubjectId
            _selectedChapterId.value = null
        }
    }

    fun selectChapter(courseId: String, subjectId: String, subSubjectId: String, chapterId: String) {
        _selectedCourseId.value = courseId
        _selectedSubjectId.value = subjectId
        _selectedSubSubjectId.value = subSubjectId
        _selectedChapterId.value = chapterId
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun runMutation(successMessage: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (successMessage != null) _snackbarMessage.value = successMessage
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Action failed. Please try again."
            }
        }
    }

    // --- Student Actions ---
    fun enrollInCourse(
        course: Course,
        purchaseToken: String? = null,
        playProductId: String? = null,
        pricePaidLabel: String? = null,
        onEnrolled: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.enrollInCourse(course, purchaseToken, playProductId, pricePaidLabel)
            _isBusy.value = false
            res.onSuccess {
                _snackbarMessage.value = "Enrolled in ${course.title}"
                onEnrolled()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not enroll."
            }
        }
    }

    fun switchActiveCourse(courseId: String) =
        runMutation { repo.setActiveCourse(courseId) }

    fun toggleLessonComplete(lessonId: String, currentlyCompleted: Boolean) =
        runMutation(if (currentlyCompleted) "Marked incomplete" else "Class completed!") {
            repo.toggleLessonComplete(lessonId, currentlyCompleted)
        }

    fun recordExamAttempt(exam: Exam, score: Int, total: Int) =
        runMutation("Score saved: $score/$total") {
            repo.recordExamAttempt(exam, score, total)
        }

    fun postQuestion(
        title: String,
        body: String,
        courseId: String? = null,
        courseTitle: String? = null,
        chapterId: String? = null,
        chapterTitle: String? = null,
        term: AcademicTerm? = null
    ) = runMutation("Question posted!") {
        repo.postQuestion(title, body, courseId, courseTitle, chapterId, chapterTitle, term)
    }

    fun deleteQuestion(questionId: String) =
        runMutation("Question deleted") { repo.deleteQuestion(questionId) }

    // --- Admin Actions ---
    fun answerQuestion(questionId: String, answerText: String) =
        runMutation("Answer published!") {
            repo.answerQuestionAsAdmin(questionId, answerText)
        }

    fun clearQuestionAnswer(questionId: String) =
        runMutation("Answer cleared") {
            repo.clearQuestionAnswer(questionId)
        }

    fun saveCourse(
        courseId: String?,
        title: String,
        category: String,
        description: String,
        bannerKey: String,
        orderIndex: Int? = null,
        isPaid: Boolean = false,
        priceLabel: String = "",
        playProductId: String = ""
    ) = runMutation(if (courseId == null) "Course added!" else "Course updated!") {
        repo.saveCourse(
            courseId, title, category, description, bannerKey,
            orderIndex = orderIndex,
            isPaid = isPaid,
            priceLabel = priceLabel,
            playProductId = playProductId
        )
    }

    fun duplicateCourse(source: Course, nextOrder: Int) =
        runMutation("Course duplicated") {
            repo.saveCourse(
                null, "${source.title} (Copy)", source.category, source.description, source.bannerKey,
                subjectCount = 0, orderIndex = nextOrder,
                isPaid = source.isPaid, priceLabel = source.priceLabel, playProductId = source.playProductId
            )
        }

    fun swapCourseOrder(first: Course, second: Course, firstNewOrder: Int, secondNewOrder: Int) =
        runMutation { repo.swapCourseOrder(first, second, firstNewOrder, secondNewOrder) }

    fun deleteCourse(courseId: String) =
        runMutation("Course permanently deleted") { repo.deleteCourse(courseId) }

    fun saveSubject(
        courseId: String,
        subjectId: String?,
        title: String,
        description: String,
        iconKey: String,
        orderIndex: Int
    ) = runMutation(if (subjectId == null) "Subject added!" else "Subject updated!") {
        repo.saveSubject(courseId, subjectId, title, description, iconKey, orderIndex)
    }

    fun swapSubjectOrder(courseId: String, first: Subject, second: Subject, firstNewOrder: Int, secondNewOrder: Int) =
        runMutation { repo.swapSubjectOrder(courseId, first, second, firstNewOrder, secondNewOrder) }

    fun deleteSubject(courseId: String, subjectId: String, currentSubjectCount: Int) =
        runMutation("Subject permanently deleted") { repo.deleteSubject(courseId, subjectId, currentSubjectCount) }

    fun saveSubSubject(
        courseId: String,
        subjectId: String,
        subSubjectId: String?,
        title: String,
        summary: String,
        orderIndex: Int
    ) = runMutation(if (subSubjectId == null) "Sub-subject added!" else "Sub-subject updated!") {
        repo.saveSubSubject(courseId, subjectId, subSubjectId, title, summary, orderIndex)
    }

    fun swapSubSubjectOrder(courseId: String, subjectId: String, first: SubSubject, second: SubSubject, firstNewOrder: Int, secondNewOrder: Int) =
        runMutation { repo.swapSubSubjectOrder(courseId, subjectId, first, second, firstNewOrder, secondNewOrder) }

    fun deleteSubSubject(courseId: String, subjectId: String, subSubjectId: String) =
        runMutation("Sub-subject permanently deleted") { repo.deleteSubSubject(courseId, subjectId, subSubjectId) }

    fun saveChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String?,
        chapterNumber: Int,
        title: String,
        overview: String,
        term: AcademicTerm = AcademicTerm.HALF_YEARLY
    ) = runMutation(if (chapterId == null) "Chapter added to ${term.label}!" else "Chapter updated!") {
        repo.saveChapter(courseId, subjectId, subSubjectId, chapterId, chapterNumber, title, overview, term)
    }

    fun swapChapterOrder(courseId: String, subjectId: String, subSubjectId: String, first: Chapter, second: Chapter) =
        runMutation { repo.swapChapterNumbers(courseId, subjectId, subSubjectId, first, second) }

    fun deleteChapter(courseId: String, subjectId: String, subSubjectId: String, chapterId: String) =
        runMutation("Chapter permanently deleted") { repo.deleteChapter(courseId, subjectId, subSubjectId, chapterId) }

    fun saveSubChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        subChapterId: String?,
        term: AcademicTerm,
        title: String,
        overview: String,
        orderIndex: Int
    ) = runMutation(if (subChapterId == null) "Sub-chapter added!" else "Sub-chapter updated!") {
        repo.saveSubChapter(courseId, subjectId, subSubjectId, chapterId, subChapterId, term, title, overview, orderIndex)
    }

    fun swapSubChapterOrder(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        first: SubChapter,
        second: SubChapter,
        firstNewOrder: Int,
        secondNewOrder: Int
    ) = runMutation {
        repo.swapSubChapterOrder(courseId, subjectId, subSubjectId, chapterId, first, second, firstNewOrder, secondNewOrder)
    }

    fun deleteSubChapter(
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        subChapterId: String
    ) = runMutation("Sub-chapter & its contents permanently deleted") {
        repo.deleteSubChapter(courseId, subjectId, subSubjectId, chapterId, subChapterId)
    }

    fun saveLesson(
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
    ) = runMutation(if (lessonId == null) "Class added to ${term.label}!" else "Class updated!") {
        repo.saveLesson(
            courseId, subjectId, subSubjectId, chapterId, lessonId, term, title,
            durationMinutes, videoUrl, summary, notesText, links, notePoints, orderIndex, subChapterId
        )
    }

    fun swapLessonOrder(
        courseId: String, subjectId: String, subSubjectId: String, chapterId: String,
        first: Lesson, second: Lesson, firstNewOrder: Int, secondNewOrder: Int
    ) = runMutation { repo.swapLessonOrder(courseId, subjectId, subSubjectId, chapterId, first, second, firstNewOrder, secondNewOrder) }

    fun deleteLesson(courseId: String, subjectId: String, subSubjectId: String, chapterId: String, lessonId: String) =
        runMutation("Class removed") { repo.deleteLesson(courseId, subjectId, subSubjectId, chapterId, lessonId) }

    fun saveChapterQna(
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
    ) = runMutation(if (qnaId == null) "Q&A added!" else "Q&A updated!") {
        repo.saveChapterQna(courseId, subjectId, subSubjectId, chapterId, qnaId, term, question, answer, orderIndex, subChapterId)
    }

    fun swapChapterQnaOrder(
        courseId: String, subjectId: String, subSubjectId: String, chapterId: String,
        first: ChapterQna, second: ChapterQna, firstNewOrder: Int, secondNewOrder: Int
    ) = runMutation { repo.swapChapterQnaOrder(courseId, subjectId, subSubjectId, chapterId, first, second, firstNewOrder, secondNewOrder) }

    fun deleteChapterQna(courseId: String, subjectId: String, subSubjectId: String, chapterId: String, qnaId: String) =
        runMutation("Q&A removed") { repo.deleteChapterQna(courseId, subjectId, subSubjectId, chapterId, qnaId) }

    fun saveExam(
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
    ) = runMutation(if (examId == null) "Exam added to ${term.label}!" else "Exam updated!") {
        repo.saveExam(courseId, subjectId, subSubjectId, chapterId, examId, term, title, description, durationMinutes, questions, subChapterId)
    }

    fun deleteExam(courseId: String, subjectId: String, subSubjectId: String, chapterId: String, examId: String) =
        runMutation("Exam removed") { repo.deleteExam(courseId, subjectId, subSubjectId, chapterId, examId) }

    fun loadStarterCurriculum() = runMutation {
        StarterCurriculumSeeder.seed(repo)
    }
}
