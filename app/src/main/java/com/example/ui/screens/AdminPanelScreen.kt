package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AcademicTerm
import com.example.data.Chapter
import com.example.data.ChapterQna
import com.example.data.ClassLink
import com.example.data.Course
import com.example.data.Enrollment
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Lesson
import com.example.data.McqQuestion
import com.example.data.SubChapter
import com.example.data.SubSubject
import com.example.data.Subject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EduMotion
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingSection
import com.example.ui.components.TermBadge

private enum class AdminLevel { COURSES, SUBJECTS, SUB_SUBJECTS, CHAPTERS, CHAPTER_CONTENT, SUB_CHAPTER_CONTENT }

private data class PendingDelete(val title: String, val message: String, val onConfirm: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    coursesState: UiState<List<Course>>,
    subjectsState: UiState<List<Subject>>,
    subSubjectsState: UiState<List<SubSubject>>,
    chaptersState: UiState<List<Chapter>>,
    subChaptersState: UiState<List<SubChapter>>,
    lessonsState: UiState<List<Lesson>>,
    examsState: UiState<List<Exam>>,
    chapterQnaState: UiState<List<ChapterQna>>,
    allUsersState: UiState<List<UserProfile>>,
    allEnrollmentsState: UiState<List<Enrollment>>,
    allExamAttemptsState: UiState<List<ExamAttempt>>,
    isBusy: Boolean,
    onSelectCourse: (String) -> Unit,
    onSelectSubject: (String, String) -> Unit,
    onSelectSubSubject: (String, String, String) -> Unit,
    onSelectChapter: (String, String, String, String) -> Unit,
    onSaveCourse: (
        courseId: String?,
        title: String,
        category: String,
        description: String,
        bannerKey: String,
        orderIndex: Int?,
        isPaid: Boolean,
        priceLabel: String,
        playProductId: String
    ) -> Unit,
    onDuplicateCourse: (Course, Int) -> Unit,
    onSwapCourseOrder: (Course, Course, Int, Int) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onSaveSubject: (courseId: String, subjectId: String?, title: String, description: String, iconKey: String, orderIndex: Int) -> Unit,
    onSwapSubjectOrder: (courseId: String, Subject, Subject, Int, Int) -> Unit,
    onDeleteSubject: (courseId: String, subjectId: String, currentSubjectCount: Int) -> Unit,
    onSaveSubSubject: (courseId: String, subjectId: String, subSubjectId: String?, title: String, summary: String, orderIndex: Int) -> Unit,
    onSwapSubSubjectOrder: (courseId: String, subjectId: String, SubSubject, SubSubject, Int, Int) -> Unit,
    onDeleteSubSubject: (String, String, String) -> Unit,
    onSaveChapter: (courseId: String, subjectId: String, subSubjectId: String, chapterId: String?, chapterNumber: Int, title: String, overview: String, term: AcademicTerm) -> Unit,
    onSwapChapterOrder: (courseId: String, subjectId: String, subSubjectId: String, Chapter, Chapter) -> Unit,
    onDeleteChapter: (String, String, String, String) -> Unit,
    onSaveSubChapter: (
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        subChapterId: String?,
        term: AcademicTerm,
        title: String,
        overview: String,
        orderIndex: Int
    ) -> Unit,
    onSwapSubChapterOrder: (String, String, String, String, SubChapter, SubChapter, Int, Int) -> Unit,
    onDeleteSubChapter: (String, String, String, String, String) -> Unit,
    onSaveLesson: (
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
        subChapterId: String
    ) -> Unit,
    onSwapLessonOrder: (courseId: String, subjectId: String, subSubjectId: String, chapterId: String, Lesson, Lesson, Int, Int) -> Unit,
    onDeleteLesson: (String, String, String, String, String) -> Unit,
    onSaveChapterQna: (
        courseId: String,
        subjectId: String,
        subSubjectId: String,
        chapterId: String,
        qnaId: String?,
        term: AcademicTerm,
        question: String,
        answer: String,
        orderIndex: Int,
        subChapterId: String
    ) -> Unit,
    onSwapChapterQnaOrder: (String, String, String, String, ChapterQna, ChapterQna, Int, Int) -> Unit,
    onDeleteChapterQna: (String, String, String, String, String) -> Unit,
    onSaveExam: (courseId: String, subjectId: String, subSubjectId: String, chapterId: String, examId: String?, term: AcademicTerm, title: String, description: String, durationMinutes: Int, questions: List<McqQuestion>, subChapterId: String) -> Unit,
    onDeleteExam: (String, String, String, String, String) -> Unit,
    onLoadStarterCurriculum: () -> Unit,
    onClose: () -> Unit,
    showBackAtRoot: Boolean = true,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onResetDatabase: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 0: Overview, 1: Curriculum, 2: Students
    var topTab by remember { mutableIntStateOf(0) }
    var level by remember { mutableStateOf(AdminLevel.COURSES) }
    var course by remember { mutableStateOf<Course?>(null) }
    var subject by remember { mutableStateOf<Subject?>(null) }
    var subSubject by remember { mutableStateOf<SubSubject?>(null) }
    var chapter by remember { mutableStateOf<Chapter?>(null) }
    var subChapter by remember { mutableStateOf<SubChapter?>(null) }
    var selectedTerm by remember { mutableStateOf(AcademicTerm.HALF_YEARLY) }
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }

    // Create / Edit dialog states
    var showCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showSubjectDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<Subject?>(null) }
    var showSubSubjectDialog by remember { mutableStateOf(false) }
    var editingSubSubject by remember { mutableStateOf<SubSubject?>(null) }
    var showChapterDialog by remember { mutableStateOf(false) }
    var editingChapter by remember { mutableStateOf<Chapter?>(null) }
    var showSubChapterDialog by remember { mutableStateOf(false) }
    var editingSubChapter by remember { mutableStateOf<SubChapter?>(null) }
    var showLessonDialog by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showChapterQnaDialog by remember { mutableStateOf(false) }
    var editingChapterQna by remember { mutableStateOf<ChapterQna?>(null) }
    var showExamBuilder by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<Exam?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }

    val resetSearch = { searchQuery = "" }
    val allSubChapters = (subChaptersState as? UiState.Success)?.data ?: emptyList()

    val handleBack: () -> Unit = {
        if (showExamBuilder) {
            showExamBuilder = false
            editingExam = null
        } else if (topTab == 1 && level != AdminLevel.COURSES) {
            resetSearch()
            level = when (level) {
                AdminLevel.SUB_CHAPTER_CONTENT -> {
                    subChapter = null
                    AdminLevel.CHAPTER_CONTENT
                }
                AdminLevel.CHAPTER_CONTENT -> {
                    subChapter = null
                    AdminLevel.CHAPTERS
                }
                AdminLevel.CHAPTERS -> AdminLevel.SUB_SUBJECTS
                AdminLevel.SUB_SUBJECTS -> AdminLevel.SUBJECTS
                else -> AdminLevel.COURSES
            }
        } else if (topTab != 0) {
            topTab = 0
        } else {
            onClose()
        }
    }
    BackHandler(enabled = !showExamBuilder, onBack = handleBack)

    // Full-screen multi-question MCQ Exam Builder overlay
    if (showExamBuilder && course != null && subject != null && subSubject != null && chapter != null) {
        McqExamBuilderScreen(
            defaultTerm = selectedTerm,
            subChapters = allSubChapters,
            defaultSubChapterId = if (level == AdminLevel.SUB_CHAPTER_CONTENT) subChapter?.id.orEmpty() else "",
            initialExam = editingExam,
            onDismiss = {
                showExamBuilder = false
                editingExam = null
            },
            onSave = { term, scId, title, desc, dur, qs ->
                onSaveExam(course!!.id, subject!!.id, subSubject!!.id, chapter!!.id, editingExam?.id, term, title, desc, dur, qs, scId)
                showExamBuilder = false
                editingExam = null
            },
            modifier = modifier
        )
        return
    }

    val allCourses = (coursesState as? UiState.Success)?.data ?: emptyList()
    val allUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()
    val allEnrollments = (allEnrollmentsState as? UiState.Success)?.data ?: emptyList()
    val allAttempts = (allExamAttemptsState as? UiState.Success)?.data ?: emptyList()
    val paidCoursesCount = allCourses.count { it.isPaid }

    Box(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
            // Header
            val showBackButton = showBackAtRoot || topTab != 0 || (topTab == 1 && level != AdminLevel.COURSES)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (showBackButton) 8.dp else 16.dp, vertical = 6.dp)
            ) {
                if (showBackButton) {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_panel),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${allCourses.size} courses ($paidCoursesCount paid) • ${allEnrollments.size} enrollments",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = topTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                val tabs = listOf("Overview", "Curriculum", "Students (${allUsers.size})")
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = topTab == idx,
                        onClick = { topTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_tab_$idx")
                    )
                }
            }

            AnimatedContent(
                targetState = topTab,
                transitionSpec = { EduMotion.tabContentTransform(forward = targetState >= initialState) },
                label = "admin_tab_switch",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { tab ->
                when (tab) {
                    0 -> AdminOverviewTab(
                        courses = allCourses,
                        users = allUsers,
                        enrollments = allEnrollments,
                        attempts = allAttempts,
                        isBusy = isBusy,
                        onAddCourse = {
                            editingCourse = null
                            showCourseDialog = true
                        },
                        onOpenCurriculum = { topTab = 1 },
                        onOpenStudents = { topTab = 2 },
                        onLoadStarterCurriculum = onLoadStarterCurriculum,
                        isRefreshing = isRefreshing,
                        onRefresh = onRefresh,
                        onResetDatabase = onResetDatabase
                    )

                    2 -> AdminStudentsTab(
                        usersState = allUsersState,
                        enrollments = allEnrollments,
                        attempts = allAttempts,
                        isRefreshing = isRefreshing,
                        onRefresh = onRefresh
                    )

                    else -> PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                        item(key = "curriculum_search") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search ${level.name.lowercase().replace('_', ' ')}...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_curriculum_search")
                            )
                        }

                        val q = searchQuery.trim().lowercase()
                        when (level) {
                            AdminLevel.COURSES -> {
                                item(key = "course_filters") {
                                    val categories = remember(allCourses) {
                                        listOf("All") + allCourses.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    ) {
                                        categories.forEach { cat ->
                                            FilterChip(
                                                selected = categoryFilter == cat,
                                                onClick = { categoryFilter = cat },
                                                label = { Text(cat) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                                item(key = "add_course_btn") {
                                    Button(
                                        onClick = { editingCourse = null; showCourseDialog = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_add_course_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add New Course")
                                    }
                                }
                                when (coursesState) {
                                    is UiState.Loading -> item { LoadingSection("Loading courses...") }
                                    is UiState.Error -> item { ErrorBannerCard(coursesState.message) }
                                    is UiState.Success -> {
                                        val sorted = coursesState.data
                                        val visible = sorted.filter { c ->
                                            (categoryFilter == "All" || c.category.equals(categoryFilter, ignoreCase = true)) &&
                                                (q.isBlank() || c.title.lowercase().contains(q) || c.category.lowercase().contains(q))
                                        }
                                        val canReorder = q.isBlank() && categoryFilter == "All"
                                        if (visible.isEmpty()) {
                                            item {
                                                EmptyStateCard(
                                                    icon = Icons.Rounded.School,
                                                    title = "No matching courses",
                                                    subtitle = "Add a course above or load starter curriculum from Overview."
                                                )
                                            }
                                        } else {
                                            itemsIndexed(visible, key = { _, c -> c.id }) { idx, c ->
                                                val priceBadge = if (c.isPaid) c.priceLabel.ifBlank { "Paid" } else "Free"
                                                AdminManageRow(
                                                    title = c.title,
                                                    subtitle = "${c.category} • $priceBadge • ${c.subjectCount} subjects",
                                                    canMoveUp = canReorder && idx > 0,
                                                    canMoveDown = canReorder && idx < visible.lastIndex,
                                                    onMoveUp = { onSwapCourseOrder(c, visible[idx - 1], idx - 1, idx) },
                                                    onMoveDown = { onSwapCourseOrder(c, visible[idx + 1], idx + 1, idx) },
                                                    onEdit = { editingCourse = c; showCourseDialog = true },
                                                    onDuplicate = { onDuplicateCourse(c, sorted.size) },
                                                    onDelete = {
                                                        pendingDelete = PendingDelete(
                                                            title = "Delete Course Forever?",
                                                            message = "Permanently delete \"${c.title}\" and ALL its subjects, sub-subjects, chapters, sub-chapters, classes, exams, Q&A, enrollments, and scores from the database forever?",
                                                            onConfirm = { onDeleteCourse(c.id) }
                                                        )
                                                    },
                                                    onOpen = {
                                                        resetSearch()
                                                        course = c
                                                        onSelectCourse(c.id)
                                                        level = AdminLevel.SUBJECTS
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AdminLevel.SUBJECTS -> {
                                val c = course ?: return@LazyColumn
                                item { AdminBreadcrumb("Courses › ${c.title}") }
                                item {
                                    Button(
                                        onClick = { editingSubject = null; showSubjectDialog = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Subject")
                                    }
                                }
                                when (subjectsState) {
                                    is UiState.Loading -> item { LoadingSection() }
                                    is UiState.Error -> item { ErrorBannerCard(subjectsState.message) }
                                    is UiState.Success -> {
                                        val sorted = subjectsState.data
                                        val visible = sorted.filter { q.isBlank() || it.title.lowercase().contains(q) }
                                        val canReorder = q.isBlank()
                                        itemsIndexed(visible, key = { _, s -> s.id }) { idx, s ->
                                            AdminManageRow(
                                                title = s.title,
                                                subtitle = s.description.ifBlank { "Tap to manage sub-subjects" },
                                                canMoveUp = canReorder && idx > 0,
                                                canMoveDown = canReorder && idx < visible.lastIndex,
                                                onMoveUp = { onSwapSubjectOrder(c.id, s, visible[idx - 1], idx - 1, idx) },
                                                onMoveDown = { onSwapSubjectOrder(c.id, s, visible[idx + 1], idx + 1, idx) },
                                                onEdit = { editingSubject = s; showSubjectDialog = true },
                                                onDuplicate = { onSaveSubject(c.id, null, "${s.title} (Copy)", s.description, s.iconKey, sorted.size) },
                                                onDelete = {
                                                    pendingDelete = PendingDelete(
                                                        title = "Delete Subject Forever?",
                                                        message = "Permanently delete \"${s.title}\" and ALL its sub-subjects, chapters, sub-chapters, classes, exams, Q&A, and scores from the database forever?",
                                                        onConfirm = { onDeleteSubject(c.id, s.id, sorted.size) }
                                                    )
                                                },
                                                onOpen = {
                                                    resetSearch()
                                                    subject = s
                                                    onSelectSubject(c.id, s.id)
                                                    level = AdminLevel.SUB_SUBJECTS
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AdminLevel.SUB_SUBJECTS -> {
                                val c = course ?: return@LazyColumn
                                val s = subject ?: return@LazyColumn
                                item { AdminBreadcrumb("${c.title} › ${s.title}") }
                                item {
                                    Button(
                                        onClick = { editingSubSubject = null; showSubSubjectDialog = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Sub-Subject")
                                    }
                                }
                                when (subSubjectsState) {
                                    is UiState.Loading -> item { LoadingSection() }
                                    is UiState.Error -> item { ErrorBannerCard(subSubjectsState.message) }
                                    is UiState.Success -> {
                                        val sorted = subSubjectsState.data
                                        val visible = sorted.filter { q.isBlank() || it.title.lowercase().contains(q) }
                                        val canReorder = q.isBlank()
                                        itemsIndexed(visible, key = { _, ss -> ss.id }) { idx, ss ->
                                            AdminManageRow(
                                                title = ss.title,
                                                subtitle = ss.summary.ifBlank { "Tap to manage chapters" },
                                                canMoveUp = canReorder && idx > 0,
                                                canMoveDown = canReorder && idx < visible.lastIndex,
                                                onMoveUp = { onSwapSubSubjectOrder(c.id, s.id, ss, visible[idx - 1], idx - 1, idx) },
                                                onMoveDown = { onSwapSubSubjectOrder(c.id, s.id, ss, visible[idx + 1], idx + 1, idx) },
                                                onEdit = { editingSubSubject = ss; showSubSubjectDialog = true },
                                                onDuplicate = { onSaveSubSubject(c.id, s.id, null, "${ss.title} (Copy)", ss.summary, sorted.size) },
                                                onDelete = {
                                                    pendingDelete = PendingDelete(
                                                        title = "Delete Sub-Subject Forever?",
                                                        message = "Permanently delete \"${ss.title}\" and ALL its chapters, sub-chapters, classes, exams, Q&A, and scores from the database forever?",
                                                        onConfirm = { onDeleteSubSubject(c.id, s.id, ss.id) }
                                                    )
                                                },
                                                onOpen = {
                                                    resetSearch()
                                                    subSubject = ss
                                                    onSelectSubSubject(c.id, s.id, ss.id)
                                                    level = AdminLevel.CHAPTERS
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AdminLevel.CHAPTERS -> {
                                val c = course ?: return@LazyColumn
                                val s = subject ?: return@LazyColumn
                                val ss = subSubject ?: return@LazyColumn
                                item { AdminBreadcrumb("${s.title} › ${ss.title}") }
                                item { AdminTermRow(selectedTerm) { selectedTerm = it } }
                                item {
                                    Button(
                                        onClick = { editingChapter = null; showChapterDialog = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add ${selectedTerm.label} Chapter")
                                    }
                                }
                                when (chaptersState) {
                                    is UiState.Loading -> item { LoadingSection() }
                                    is UiState.Error -> item { ErrorBannerCard(chaptersState.message) }
                                    is UiState.Success -> {
                                        val termChapters = chaptersState.data.filter { it.academicTerm == selectedTerm }
                                        val visible = termChapters.filter { q.isBlank() || it.title.lowercase().contains(q) }
                                        val canReorder = q.isBlank()
                                        if (visible.isEmpty()) {
                                            item {
                                                EmptyStateCard(
                                                    icon = Icons.Rounded.School,
                                                    title = "No ${selectedTerm.label} chapters",
                                                    subtitle = "Tap Add ${selectedTerm.label} Chapter above."
                                                )
                                            }
                                        } else {
                                            itemsIndexed(visible, key = { _, ch -> ch.id }) { idx, ch ->
                                                AdminManageRow(
                                                    title = "Ch ${ch.chapterNumber}: ${ch.title}",
                                                    subtitle = "${ch.academicTerm.label} • ${ch.overview.ifBlank { "Manage classes & exams" }}",
                                                    canMoveUp = canReorder && idx > 0,
                                                    canMoveDown = canReorder && idx < visible.lastIndex,
                                                    onMoveUp = { onSwapChapterOrder(c.id, s.id, ss.id, ch, visible[idx - 1]) },
                                                    onMoveDown = { onSwapChapterOrder(c.id, s.id, ss.id, ch, visible[idx + 1]) },
                                                    onEdit = { editingChapter = ch; showChapterDialog = true },
                                                    onDuplicate = {
                                                        val nextNum = (chaptersState.data.maxOfOrNull { it.chapterNumber } ?: 0) + 1
                                                        onSaveChapter(c.id, s.id, ss.id, null, nextNum, "${ch.title} (Copy)", ch.overview, ch.academicTerm)
                                                    },
                                                    onDelete = {
                                                        pendingDelete = PendingDelete(
                                                            title = "Delete Chapter Forever?",
                                                            message = "Permanently delete \"${ch.title}\" and ALL its sub-chapters, classes, exams, Q&A, and scores from the database forever?",
                                                            onConfirm = { onDeleteChapter(c.id, s.id, ss.id, ch.id) }
                                                        )
                                                    },
                                                    onOpen = {
                                                        resetSearch()
                                                        chapter = ch
                                                        subChapter = null
                                                        selectedTerm = ch.academicTerm
                                                        onSelectChapter(c.id, s.id, ss.id, ch.id)
                                                        level = AdminLevel.CHAPTER_CONTENT
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AdminLevel.CHAPTER_CONTENT -> {
                                val c = course ?: return@LazyColumn
                                val s = subject ?: return@LazyColumn
                                val ss = subSubject ?: return@LazyColumn
                                val ch = chapter ?: return@LazyColumn
                                val allLessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
                                val allExams = (examsState as? UiState.Success)?.data ?: emptyList()
                                val allQna = (chapterQnaState as? UiState.Success)?.data ?: emptyList()
                                val termSubChapters = allSubChapters.filter { it.academicTerm == selectedTerm }
                                val hasSubChapters = termSubChapters.isNotEmpty()
                                val termLessons = allLessons.filter { it.academicTerm == selectedTerm }
                                val termExams = allExams.filter { it.academicTerm == selectedTerm }
                                val termQna = allQna.filter { it.academicTerm == selectedTerm }

                                item { AdminBreadcrumb("${ss.title} › Ch ${ch.chapterNumber}: ${ch.title}") }
                                item { AdminTermRow(selectedTerm) { selectedTerm = it } }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { editingSubChapter = null; showSubChapterDialog = true },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_add_subchapter_button")
                                        ) {
                                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add Sub-Chapter")
                                        }
                                        if (!hasSubChapters) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                                FilledTonalButton(
                                                    onClick = { editingLesson = null; showLessonDialog = true },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Add Class")
                                                }
                                                FilledTonalButton(
                                                    onClick = { editingExam = null; showExamBuilder = true },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_add_exam_button")
                                                ) {
                                                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Add Exam")
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { editingChapterQna = null; showChapterQnaDialog = true },
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_add_chapter_qna_button")
                                            ) {
                                                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Add Official Q&A")
                                            }
                                        } else {
                                            Text(
                                                text = "Open a sub-chapter below to manage its classes, exams & Q&A.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                item { Text("${selectedTerm.label} Sub-Chapters", style = MaterialTheme.typography.titleMedium) }
                                val visSubChapters = termSubChapters.filter { q.isBlank() || it.title.lowercase().contains(q) }
                                val canReorderSubChapters = q.isBlank()
                                when (subChaptersState) {
                                    is UiState.Loading -> item { LoadingSection("Loading sub-chapters...") }
                                    is UiState.Error -> item { ErrorBannerCard(subChaptersState.message) }
                                    is UiState.Success -> {
                                        if (visSubChapters.isEmpty()) {
                                            item {
                                                Text(
                                                    text = "No sub-chapters yet for ${selectedTerm.label}. Add one to group classes, exams & Q&A.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            itemsIndexed(visSubChapters, key = { _, sc -> "sc_${sc.id}" }) { idx, sc ->
                                                val scLessonsCount = termLessons.count { it.subChapterId == sc.id }
                                                val scExamsCount = termExams.count { it.subChapterId == sc.id }
                                                val scQnaCount = termQna.count { it.subChapterId == sc.id }
                                                val counts = "$scLessonsCount classes • $scExamsCount exams • $scQnaCount Q&A"
                                                AdminManageRow(
                                                    title = sc.title,
                                                    subtitle = if (sc.overview.isNotBlank()) "$counts • ${sc.overview}" else counts,
                                                    canMoveUp = canReorderSubChapters && idx > 0,
                                                    canMoveDown = canReorderSubChapters && idx < visSubChapters.lastIndex,
                                                    onMoveUp = { onSwapSubChapterOrder(c.id, s.id, ss.id, ch.id, sc, visSubChapters[idx - 1], idx - 1, idx) },
                                                    onMoveDown = { onSwapSubChapterOrder(c.id, s.id, ss.id, ch.id, sc, visSubChapters[idx + 1], idx + 1, idx) },
                                                    onEdit = { editingSubChapter = sc; showSubChapterDialog = true },
                                                    onDuplicate = {
                                                        onSaveSubChapter(
                                                            c.id, s.id, ss.id, ch.id, null, sc.academicTerm,
                                                            "${sc.title} (Copy)", sc.overview, allSubChapters.size
                                                        )
                                                    },
                                                    onDelete = {
                                                        pendingDelete = PendingDelete(
                                                            title = "Delete Sub-Chapter Forever?",
                                                            message = "Permanently delete \"${sc.title}\" and ALL its classes, exams, Q&A, and exam scores from the database forever?",
                                                            onConfirm = { onDeleteSubChapter(c.id, s.id, ss.id, ch.id, sc.id) }
                                                        )
                                                    },
                                                    onOpen = {
                                                        resetSearch()
                                                        subChapter = sc
                                                        level = AdminLevel.SUB_CHAPTER_CONTENT
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!hasSubChapters) {
                                    item {
                                        Spacer(Modifier.height(4.dp))
                                        Text("${selectedTerm.label} Classes", style = MaterialTheme.typography.titleMedium)
                                    }
                                    val visLessons = termLessons.filter { q.isBlank() || it.title.lowercase().contains(q) }
                                    val canReorderLessons = q.isBlank()
                                    if (visLessons.isEmpty()) {
                                        item { Text("No classes added for ${selectedTerm.label}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    } else {
                                        itemsIndexed(visLessons, key = { _, l -> "les_${l.id}" }) { idx, l ->
                                            val linkCnt = l.effectiveLinks().size
                                            val ptCnt = l.effectiveNotePoints().size
                                            AdminLeafRow(
                                                term = l.academicTerm,
                                                title = l.title,
                                                subtitle = "${l.durationMinutes} min • $linkCnt links • $ptCnt note pts",
                                                canMoveUp = canReorderLessons && idx > 0,
                                                canMoveDown = canReorderLessons && idx < visLessons.lastIndex,
                                                onMoveUp = { onSwapLessonOrder(c.id, s.id, ss.id, ch.id, l, visLessons[idx - 1], idx - 1, idx) },
                                                onMoveDown = { onSwapLessonOrder(c.id, s.id, ss.id, ch.id, l, visLessons[idx + 1], idx + 1, idx) },
                                                onEdit = { editingLesson = l; showLessonDialog = true },
                                                onDuplicate = {
                                                    onSaveLesson(
                                                        c.id, s.id, ss.id, ch.id, null, l.academicTerm,
                                                        "${l.title} (Copy)", l.durationMinutes, l.videoUrl, l.summary,
                                                        l.notesText, l.effectiveLinks(), l.effectiveNotePoints(), allLessons.size, l.subChapterId
                                                    )
                                                },
                                                onDelete = {
                                                    pendingDelete = PendingDelete(
                                                        title = "Delete Class Forever?",
                                                        message = "Permanently delete \"${l.title}\" from the database?",
                                                        onConfirm = { onDeleteLesson(c.id, s.id, ss.id, ch.id, l.id) }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    item {
                                        Spacer(Modifier.height(4.dp))
                                        Text("${selectedTerm.label} MCQ Exams", style = MaterialTheme.typography.titleMedium)
                                    }
                                    val visExams = termExams.filter { q.isBlank() || it.title.lowercase().contains(q) }
                                    if (visExams.isEmpty()) {
                                        item { Text("No exams added for ${selectedTerm.label}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    } else {
                                        itemsIndexed(visExams, key = { _, e -> "ex_${e.id}" }) { _, e ->
                                            AdminLeafRow(
                                                term = e.academicTerm,
                                                title = e.title,
                                                subtitle = "${e.questions.size} MCQs • ${e.durationMinutes} min timer",
                                                canMoveUp = false,
                                                canMoveDown = false,
                                                onMoveUp = {},
                                                onMoveDown = {},
                                                onEdit = { editingExam = e; showExamBuilder = true },
                                                onDuplicate = {
                                                    onSaveExam(c.id, s.id, ss.id, ch.id, null, e.academicTerm, "${e.title} (Copy)", e.description, e.durationMinutes, e.questions, e.subChapterId)
                                                },
                                                onDelete = {
                                                    pendingDelete = PendingDelete(
                                                        title = "Delete Exam Forever?",
                                                        message = "Permanently delete \"${e.title}\" and ALL its student scores from the database forever?",
                                                        onConfirm = { onDeleteExam(c.id, s.id, ss.id, ch.id, e.id) }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    item {
                                        Spacer(Modifier.height(4.dp))
                                        Text("${selectedTerm.label} Official Q&A", style = MaterialTheme.typography.titleMedium)
                                    }
                                    val visQna = termQna.filter {
                                        q.isBlank() || it.question.lowercase().contains(q) || it.answer.lowercase().contains(q)
                                    }
                                    val canReorderQna = q.isBlank()
                                    if (visQna.isEmpty()) {
                                        item { Text("No official Q&A added for ${selectedTerm.label}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                    } else {
                                        itemsIndexed(visQna, key = { _, qa -> "cqna_${qa.id}" }) { idx, qa ->
                                            AdminLeafRow(
                                                term = qa.academicTerm,
                                                title = qa.question,
                                                subtitle = qa.answer,
                                                canMoveUp = canReorderQna && idx > 0,
                                                canMoveDown = canReorderQna && idx < visQna.lastIndex,
                                                onMoveUp = { onSwapChapterQnaOrder(c.id, s.id, ss.id, ch.id, qa, visQna[idx - 1], idx - 1, idx) },
                                                onMoveDown = { onSwapChapterQnaOrder(c.id, s.id, ss.id, ch.id, qa, visQna[idx + 1], idx + 1, idx) },
                                                onEdit = { editingChapterQna = qa; showChapterQnaDialog = true },
                                                onDuplicate = {
                                                    onSaveChapterQna(c.id, s.id, ss.id, ch.id, null, qa.academicTerm, "${qa.question} (Copy)", qa.answer, allQna.size, qa.subChapterId)
                                                },
                                                onDelete = {
                                                    pendingDelete = PendingDelete(
                                                        title = "Delete Q&A Forever?",
                                                        message = "Permanently delete this official Q&A pair from the database?",
                                                        onConfirm = { onDeleteChapterQna(c.id, s.id, ss.id, ch.id, qa.id) }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AdminLevel.SUB_CHAPTER_CONTENT -> {
                                val c = course ?: return@LazyColumn
                                val s = subject ?: return@LazyColumn
                                val ss = subSubject ?: return@LazyColumn
                                val ch = chapter ?: return@LazyColumn
                                val sc = subChapter ?: return@LazyColumn
                                val allLessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
                                val allExams = (examsState as? UiState.Success)?.data ?: emptyList()
                                val allQna = (chapterQnaState as? UiState.Success)?.data ?: emptyList()

                                item { AdminBreadcrumb("${ss.title} › Ch ${ch.chapterNumber} › ${sc.title}") }
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Button(
                                                onClick = { editingLesson = null; showLessonDialog = true },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Add Class")
                                            }
                                            FilledTonalButton(
                                                onClick = { editingExam = null; showExamBuilder = true },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_sc_add_exam_button")
                                            ) {
                                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Add Exam")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { editingChapterQna = null; showChapterQnaDialog = true },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_sc_add_qna_button")
                                        ) {
                                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add Official Q&A")
                                        }
                                    }
                                }

                                item { Text("Classes in ${sc.title}", style = MaterialTheme.typography.titleMedium) }
                                val visLessons = allLessons.filter {
                                    it.subChapterId == sc.id && (q.isBlank() || it.title.lowercase().contains(q))
                                }
                                val canReorderLessons = q.isBlank()
                                if (visLessons.isEmpty()) {
                                    item { Text("No classes added to this sub-chapter yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                } else {
                                    itemsIndexed(visLessons, key = { _, l -> "scles_${l.id}" }) { idx, l ->
                                        val linkCnt = l.effectiveLinks().size
                                        val ptCnt = l.effectiveNotePoints().size
                                        AdminLeafRow(
                                            term = l.academicTerm,
                                            title = l.title,
                                            subtitle = "${l.durationMinutes} min • $linkCnt links • $ptCnt note pts",
                                            canMoveUp = canReorderLessons && idx > 0,
                                            canMoveDown = canReorderLessons && idx < visLessons.lastIndex,
                                            onMoveUp = { onSwapLessonOrder(c.id, s.id, ss.id, ch.id, l, visLessons[idx - 1], idx - 1, idx) },
                                            onMoveDown = { onSwapLessonOrder(c.id, s.id, ss.id, ch.id, l, visLessons[idx + 1], idx + 1, idx) },
                                            onEdit = { editingLesson = l; showLessonDialog = true },
                                            onDuplicate = {
                                                onSaveLesson(
                                                    c.id, s.id, ss.id, ch.id, null, l.academicTerm,
                                                    "${l.title} (Copy)", l.durationMinutes, l.videoUrl, l.summary,
                                                    l.notesText, l.effectiveLinks(), l.effectiveNotePoints(), allLessons.size, sc.id
                                                )
                                            },
                                            onDelete = {
                                                pendingDelete = PendingDelete(
                                                    title = "Delete Class?",
                                                    message = "Remove \"${l.title}\"?",
                                                    onConfirm = { onDeleteLesson(c.id, s.id, ss.id, ch.id, l.id) }
                                                )
                                            }
                                        )
                                    }
                                }

                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text("MCQ Exams in ${sc.title}", style = MaterialTheme.typography.titleMedium)
                                }
                                val visExams = allExams.filter {
                                    it.subChapterId == sc.id && (q.isBlank() || it.title.lowercase().contains(q))
                                }
                                if (visExams.isEmpty()) {
                                    item { Text("No exams added to this sub-chapter yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                } else {
                                    itemsIndexed(visExams, key = { _, e -> "scex_${e.id}" }) { _, e ->
                                        AdminLeafRow(
                                            term = e.academicTerm,
                                            title = e.title,
                                            subtitle = "${e.questions.size} MCQs • ${e.durationMinutes} min timer",
                                            canMoveUp = false,
                                            canMoveDown = false,
                                            onMoveUp = {},
                                            onMoveDown = {},
                                            onEdit = { editingExam = e; showExamBuilder = true },
                                            onDuplicate = {
                                                onSaveExam(c.id, s.id, ss.id, ch.id, null, e.academicTerm, "${e.title} (Copy)", e.description, e.durationMinutes, e.questions, sc.id)
                                            },
                                            onDelete = {
                                                pendingDelete = PendingDelete(
                                                    title = "Delete Exam Forever?",
                                                    message = "Permanently delete \"${e.title}\" and ALL its student scores from the database forever?",
                                                    onConfirm = { onDeleteExam(c.id, s.id, ss.id, ch.id, e.id) }
                                                )
                                            }
                                        )
                                    }
                                }

                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Official Q&A in ${sc.title}", style = MaterialTheme.typography.titleMedium)
                                }
                                val visQna = allQna.filter {
                                    it.subChapterId == sc.id && (q.isBlank() || it.question.lowercase().contains(q) || it.answer.lowercase().contains(q))
                                }
                                val canReorderQna = q.isBlank()
                                if (visQna.isEmpty()) {
                                    item { Text("No official Q&A added to this sub-chapter yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                } else {
                                    itemsIndexed(visQna, key = { _, qa -> "sccqna_${qa.id}" }) { idx, qa ->
                                        AdminLeafRow(
                                            term = qa.academicTerm,
                                            title = qa.question,
                                            subtitle = qa.answer,
                                            canMoveUp = canReorderQna && idx > 0,
                                            canMoveDown = canReorderQna && idx < visQna.lastIndex,
                                            onMoveUp = { onSwapChapterQnaOrder(c.id, s.id, ss.id, ch.id, qa, visQna[idx - 1], idx - 1, idx) },
                                            onMoveDown = { onSwapChapterQnaOrder(c.id, s.id, ss.id, ch.id, qa, visQna[idx + 1], idx + 1, idx) },
                                            onEdit = { editingChapterQna = qa; showChapterQnaDialog = true },
                                            onDuplicate = {
                                                onSaveChapterQna(c.id, s.id, ss.id, ch.id, null, qa.academicTerm, "${qa.question} (Copy)", qa.answer, allQna.size, sc.id)
                                            },
                                            onDelete = {
                                                pendingDelete = PendingDelete(
                                                    title = "Delete Q&A?",
                                                    message = "Remove this official Q&A pair?",
                                                    onConfirm = { onDeleteChapterQna(c.id, s.id, ss.id, ch.id, qa.id) }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (showCourseDialog) {
        CourseFormDialog(
            initialCourse = editingCourse,
            onDismiss = { showCourseDialog = false; editingCourse = null },
            onSave = { t, cat, d, b, isPaid, priceLabel, playProductId ->
                val ord = editingCourse?.orderIndex ?: allCourses.size
                onSaveCourse(editingCourse?.id, t, cat, d, b, ord, isPaid, priceLabel, playProductId)
                showCourseDialog = false
                editingCourse = null
            }
        )
    }
    if (showSubjectDialog && course != null) {
        val nextOrd = (subjectsState as? UiState.Success)?.data?.size ?: 0
        SimpleNamedItemDialog(
            dialogTitle = if (editingSubject == null) "Add Subject" else "Edit Subject",
            nameLabel = "Subject title",
            descLabel = "Short description",
            initialTitle = editingSubject?.title.orEmpty(),
            initialDescription = editingSubject?.description.orEmpty(),
            showIconPicker = true,
            initialIconKey = editingSubject?.iconKey ?: "book",
            onDismiss = { showSubjectDialog = false; editingSubject = null }
        ) { t, d, icon ->
            onSaveSubject(course!!.id, editingSubject?.id, t, d, icon, editingSubject?.orderIndex ?: nextOrd)
            showSubjectDialog = false
            editingSubject = null
        }
    }
    if (showSubSubjectDialog && course != null && subject != null) {
        val nextOrd = (subSubjectsState as? UiState.Success)?.data?.size ?: 0
        SimpleNamedItemDialog(
            dialogTitle = if (editingSubSubject == null) "Add Sub-Subject" else "Edit Sub-Subject",
            nameLabel = "Sub-subject title",
            descLabel = "Summary",
            initialTitle = editingSubSubject?.title.orEmpty(),
            initialDescription = editingSubSubject?.summary.orEmpty(),
            onDismiss = { showSubSubjectDialog = false; editingSubSubject = null }
        ) { t, d, _ ->
            onSaveSubSubject(course!!.id, subject!!.id, editingSubSubject?.id, t, d, editingSubSubject?.orderIndex ?: nextOrd)
            showSubSubjectDialog = false
            editingSubSubject = null
        }
    }
    if (showChapterDialog && course != null && subject != null && subSubject != null) {
        val list = (chaptersState as? UiState.Success)?.data ?: emptyList()
        val nextNum = (list.maxOfOrNull { it.chapterNumber } ?: 0) + 1
        ChapterFormDialog(
            defaultChapterNumber = nextNum,
            defaultTerm = selectedTerm,
            initialChapter = editingChapter,
            onDismiss = { showChapterDialog = false; editingChapter = null }
        ) { num, t, ov, term ->
            onSaveChapter(course!!.id, subject!!.id, subSubject!!.id, editingChapter?.id, num, t, ov, term)
            showChapterDialog = false
            editingChapter = null
        }
    }
    if (showSubChapterDialog && course != null && subject != null && subSubject != null && chapter != null) {
        val nextOrd = allSubChapters.size
        SubChapterFormDialog(
            defaultTerm = selectedTerm,
            initialSubChapter = editingSubChapter,
            onDismiss = { showSubChapterDialog = false; editingSubChapter = null }
        ) { term, t, ov ->
            onSaveSubChapter(
                course!!.id, subject!!.id, subSubject!!.id, chapter!!.id,
                editingSubChapter?.id, term, t, ov, editingSubChapter?.orderIndex ?: nextOrd
            )
            if (editingSubChapter?.id == subChapter?.id && subChapter != null) {
                subChapter = subChapter!!.copy(term = term.name, title = t, overview = ov)
            }
            showSubChapterDialog = false
            editingSubChapter = null
        }
    }
    if (showLessonDialog && course != null && subject != null && subSubject != null && chapter != null) {
        val nextOrd = (lessonsState as? UiState.Success)?.data?.size ?: 0
        LessonFormDialog(
            defaultTerm = selectedTerm,
            subChapters = allSubChapters,
            defaultSubChapterId = if (level == AdminLevel.SUB_CHAPTER_CONTENT) subChapter?.id.orEmpty() else "",
            initialLesson = editingLesson,
            onDismiss = { showLessonDialog = false; editingLesson = null }
        ) { term, scId, title, dur, sum, links, points ->
            val primaryVideo = links.firstOrNull { it.linkType == com.example.data.ClassLinkType.VIDEO }?.url
            onSaveLesson(
                course!!.id, subject!!.id, subSubject!!.id, chapter!!.id,
                editingLesson?.id, term, title, dur, primaryVideo, sum, "",
                links, points, editingLesson?.orderIndex ?: nextOrd, scId
            )
            showLessonDialog = false
            editingLesson = null
        }
    }
    if (showChapterQnaDialog && course != null && subject != null && subSubject != null && chapter != null) {
        val nextOrd = (chapterQnaState as? UiState.Success)?.data?.size ?: 0
        ChapterQnaFormDialog(
            defaultTerm = selectedTerm,
            subChapters = allSubChapters,
            defaultSubChapterId = if (level == AdminLevel.SUB_CHAPTER_CONTENT) subChapter?.id.orEmpty() else "",
            initialQna = editingChapterQna,
            onDismiss = { showChapterQnaDialog = false; editingChapterQna = null }
        ) { term, scId, qText, aText ->
            onSaveChapterQna(
                course!!.id, subject!!.id, subSubject!!.id, chapter!!.id,
                editingChapterQna?.id, term, qText, aText, editingChapterQna?.orderIndex ?: nextOrd, scId
            )
            showChapterQnaDialog = false
            editingChapterQna = null
        }
    }
    pendingDelete?.let { del ->
        ConfirmDeleteDialog(
            title = del.title,
            message = del.message,
            onConfirm = {
                del.onConfirm()
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun AdminTermRow(selectedTerm: AcademicTerm, onSelect: (AcademicTerm) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        AcademicTerm.entries.forEach { term ->
            val sel = selectedTerm == term
            Surface(
                color = if (sel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(term) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = term.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminBreadcrumb(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun AdminManageRow(
    title: String,
    subtitle: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Open $title", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 8.dp).size(18.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $title up", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $title down", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit $title", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate $title", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete $title", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun AdminLeafRow(
    term: AcademicTerm,
    title: String,
    subtitle: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TermBadge(term = term)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (canMoveUp || canMoveDown) {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $title up", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $title down", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit $title", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate $title", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete $title", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
