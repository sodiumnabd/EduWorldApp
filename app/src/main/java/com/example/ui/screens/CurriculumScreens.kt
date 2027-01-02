package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.ChapterNavContext
import com.example.data.ChapterQna
import com.example.data.Course
import com.example.data.Exam
import com.example.data.ExamAttempt
import com.example.data.Lesson
import com.example.data.SubChapter
import com.example.data.SubSubject
import com.example.data.Subject
import com.example.data.UiState
import com.example.ui.components.EduMotion
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingSection
import com.example.ui.components.TermBadge
import com.example.ui.components.subjectIconStyleForKey
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CourseSubjectsScreen(
    course: Course,
    subjectsState: UiState<List<Subject>>,
    onBack: () -> Unit,
    onSelectSubject: (Subject) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    HierarchyListLayout(
        breadcrumb = course.category,
        title = course.title,
        subtitle = "Select a subject to explore its sub-subjects",
        onBack = onBack,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
    ) {
        when (subjectsState) {
            is UiState.Loading -> item { LoadingSection("Loading subjects...") }
            is UiState.Error -> item { ErrorBannerCard(subjectsState.message) }
            is UiState.Success -> {
                val subjects = subjectsState.data
                if (subjects.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = "No subjects added yet",
                            subtitle = "Ask an admin to add subjects inside ${course.title}."
                        )
                    }
                } else {
                    items(subjects, key = { it.id }) { subject ->
                        val iconStyle = subjectIconStyleForKey(subject.iconKey)
                        HierarchyRowCard(
                            leadingIcon = iconStyle.icon,
                            iconTint = iconStyle.tint,
                            iconContainer = iconStyle.container,
                            badgeText = null,
                            title = subject.title,
                            subtitle = subject.description.ifBlank { "Explore sub-subjects and chapters" },
                            onClick = { onSelectSubject(subject) },
                            tag = "subject_row_${subject.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubSubjectsScreen(
    courseTitle: String,
    subject: Subject,
    subSubjectsState: UiState<List<SubSubject>>,
    onBack: () -> Unit,
    onSelectSubSubject: (SubSubject) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    HierarchyListLayout(
        breadcrumb = "$courseTitle › ${subject.title}",
        title = subject.title,
        subtitle = "Choose a sub-subject to view chapters",
        onBack = onBack,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
    ) {
        when (subSubjectsState) {
            is UiState.Loading -> item { LoadingSection("Loading sub-subjects...") }
            is UiState.Error -> item { ErrorBannerCard(subSubjectsState.message) }
            is UiState.Success -> {
                val itemsList = subSubjectsState.data
                if (itemsList.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Layers,
                            title = "No sub-subjects yet",
                            subtitle = "Sub-subjects added by the admin under ${subject.title} will appear here."
                        )
                    }
                } else {
                    items(itemsList, key = { it.id }) { sub ->
                        HierarchyRowCard(
                            leadingIcon = Icons.Rounded.Layers,
                            badgeText = null,
                            title = sub.title,
                            subtitle = sub.summary.ifBlank { "Open chapters inside ${sub.title}" },
                            onClick = { onSelectSubSubject(sub) },
                            tag = "subsubject_row_${sub.id}"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChaptersScreen(
    courseTitle: String,
    subjectTitle: String,
    subSubject: SubSubject,
    chaptersState: UiState<List<Chapter>>,
    onBack: () -> Unit,
    onSelectChapter: (Chapter, AcademicTerm) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var selectedTerm by remember { mutableStateOf(AcademicTerm.HALF_YEARLY) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$courseTitle › $subjectTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subSubject.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Half-Yearly / Annual term selector row directly after Sub-Subject
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(6.dp)
                ) {
                    AcademicTerm.entries.forEach { term ->
                        val selected = selectedTerm == term
                        val container by animateColorAsState(
                            targetValue = when {
                                selected && term == AcademicTerm.HALF_YEARLY -> MaterialTheme.colorScheme.secondary
                                selected && term == AcademicTerm.ANNUAL -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = tween(EduMotion.FAST_MS),
                            label = "term_container"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                if (term == AcademicTerm.HALF_YEARLY) MaterialTheme.colorScheme.onSecondary
                                else MaterialTheme.colorScheme.onPrimary
                            } else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(EduMotion.FAST_MS),
                            label = "term_content"
                        )

                        Surface(
                            color = container,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTerm = term }
                                .testTag("subsubject_term_${term.storageKey.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(
                                    text = term.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = contentColor
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTerm,
                transitionSpec = {
                    EduMotion.tabContentTransform(forward = targetState == AcademicTerm.ANNUAL)
                },
                label = "chapters_term_transition",
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { term ->
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                    when (chaptersState) {
                        is UiState.Loading -> item { LoadingSection("Loading ${term.label} chapters...") }
                        is UiState.Error -> item { ErrorBannerCard(chaptersState.message) }
                        is UiState.Success -> {
                            val filtered = chaptersState.data.filter { it.academicTerm == term }
                            if (filtered.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                                        title = "No ${term.label} chapters yet",
                                        subtitle = "Chapters added for ${term.label} inside ${subSubject.title} will appear here."
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { chapter ->
                                    HierarchyRowCard(
                                        leadingIcon = Icons.AutoMirrored.Rounded.MenuBook,
                                        badgeText = "Ch ${chapter.chapterNumber}",
                                        title = chapter.title,
                                        subtitle = chapter.overview.ifBlank { "Sub-chapters, Classes, Exam & Q&A" },
                                        onClick = { onSelectChapter(chapter, term) },
                                        tag = "chapter_row_${chapter.id}"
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailScreen(
    ctx: ChapterNavContext,
    subChaptersState: UiState<List<SubChapter>>,
    lessonsState: UiState<List<Lesson>>,
    examsState: UiState<List<Exam>>,
    chapterQnaState: UiState<List<ChapterQna>>,
    examAttemptsState: UiState<List<ExamAttempt>>,
    onBack: () -> Unit,
    onOpenClass: (Lesson) -> Unit,
    onOpenStudyNotes: (Lesson) -> Unit,
    onRecordExamAttempt: (exam: Exam, score: Int, total: Int) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeExam by remember { mutableStateOf<Exam?>(null) }
    var activeSubChapterId by rememberSaveable(ctx.chapterId, ctx.term.storageKey) { mutableStateOf<String?>(null) }
    var activeSectionIdx by rememberSaveable(ctx.chapterId, ctx.term.storageKey) { mutableIntStateOf(0) }

    val term = ctx.term
    val allSubChapters = (subChaptersState as? UiState.Success)?.data ?: emptyList()
    val chapterSubChapters = allSubChapters.filter { it.academicTerm == term }
    val activeSubChapter = remember(activeSubChapterId, chapterSubChapters) {
        activeSubChapterId?.let { id -> chapterSubChapters.firstOrNull { it.id == id } }
    }
    val showingSubChaptersOnly = activeSubChapter == null && chapterSubChapters.isNotEmpty()

    BackHandler {
        if (activeSubChapter != null) {
            activeSubChapterId = null
        } else {
            onBack()
        }
    }

    val attempts = (examAttemptsState as? UiState.Success)?.data ?: emptyList()

    val allLessons = (lessonsState as? UiState.Success)?.data ?: emptyList()
    val termLessons = allLessons.filter { it.academicTerm == term }.ifEmpty { allLessons }
    val allExams = (examsState as? UiState.Success)?.data ?: emptyList()
    val termExams = allExams.filter { it.academicTerm == term }.ifEmpty { allExams }
    val allQna = (chapterQnaState as? UiState.Success)?.data ?: emptyList()
    val termQna = allQna.filter { it.academicTerm == term }.ifEmpty { allQna }

    val chapterLessons = if (activeSubChapter != null) {
        termLessons.filter { it.subChapterId == activeSubChapter.id }
    } else if (chapterSubChapters.isNotEmpty()) {
        emptyList()
    } else {
        termLessons
    }
    val chapterExams = if (activeSubChapter != null) {
        termExams.filter { it.subChapterId == activeSubChapter.id }
    } else if (chapterSubChapters.isNotEmpty()) {
        emptyList()
    } else {
        termExams
    }
    val chapterQna = if (activeSubChapter != null) {
        termQna.filter { it.subChapterId == activeSubChapter.id }
    } else if (chapterSubChapters.isNotEmpty()) {
        emptyList()
    } else {
        termQna
    }

    if (activeExam != null) {
        McqExamRunnerScreen(
            exam = activeExam!!,
            onClose = { activeExam = null },
            onSubmitResult = { score, total ->
                onRecordExamAttempt(activeExam!!, score, total)
            }
        )
        return
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
        ) {
            // Header + breadcrumb + Term badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (activeSubChapter != null) activeSubChapterId = null else onBack()
                    },
                    modifier = Modifier.testTag("chapter_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeSubChapter != null) {
                            "${ctx.subjectTitle} › Ch ${ctx.chapterNumber}: ${ctx.chapterTitle}"
                        } else {
                            "${ctx.subjectTitle} › ${ctx.subSubjectTitle} › Ch ${ctx.chapterNumber}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeSubChapter?.title ?: ctx.chapterTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TermBadge(term = term, modifier = Modifier.padding(end = 10.dp))
            }

            // Section switcher pill bar: hidden at chapter root when sub-chapters exist
            if (!showingSubChaptersOnly) {
                val sectionPills = listOf(
                    stringResource(R.string.tab_classes) to Icons.Rounded.PlayCircle,
                    stringResource(R.string.tab_exam) to Icons.Rounded.Quiz,
                    stringResource(R.string.tab_qna) to Icons.Rounded.Forum
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    sectionPills.forEachIndexed { idx, (label, icon) ->
                        val selected = activeSectionIdx == idx
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeSectionIdx = idx }
                                .testTag("chapter_jump_pill_$idx")
                        ) {
                            val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = Triple(activeSectionIdx, activeSubChapter?.id ?: "", showingSubChaptersOnly),
                transitionSpec = { EduMotion.tabContentTransform() },
                label = "chapter_section_transition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { (section, _, subChaptersOnly) ->
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (subChaptersOnly) {
                            item(key = "sec_subchapters_header") {
                                ChapterSectionHeader(
                                    icon = Icons.Rounded.FolderOpen,
                                    title = "Sub-Chapters",
                                    countText = "${chapterSubChapters.size}"
                                )
                            }
                            items(chapterSubChapters, key = { "subch_${it.id}" }) { sc ->
                                val cCount = termLessons.count { it.subChapterId == sc.id }
                                val eCount = termExams.count { it.subChapterId == sc.id }
                                val qCount = termQna.count { it.subChapterId == sc.id }
                                val summaryParts = buildList {
                                    if (cCount > 0) add("$cCount ${if (cCount == 1) "class" else "classes"}")
                                    if (eCount > 0) add("$eCount ${if (eCount == 1) "exam" else "exams"}")
                                    if (qCount > 0) add("$qCount Q&A")
                                }
                                val meta = if (summaryParts.isNotEmpty()) {
                                    summaryParts.joinToString(" • ")
                                } else {
                                    sc.overview.ifBlank { "Open classes, exams & Q&A" }
                                }
                                HierarchyRowCard(
                                    leadingIcon = Icons.Rounded.FolderOpen,
                                    iconTint = MaterialTheme.colorScheme.secondary,
                                    iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                    badgeText = null,
                                    title = sc.title,
                                    subtitle = meta,
                                    onClick = { activeSubChapterId = sc.id },
                                    tag = "subchapter_row_${sc.id}"
                                )
                            }
                        } else {
                            when (section) {
                                0 -> {
                                    item(key = "sec_classes_header") {
                                        ChapterSectionHeader(
                                            icon = Icons.Rounded.PlayCircle,
                                            title = stringResource(R.string.tab_classes),
                                            countText = "${chapterLessons.size}"
                                        )
                                    }
                                    when (lessonsState) {
                                        is UiState.Loading -> item(key = "classes_loading") { LoadingSection("Loading classes...") }
                                        is UiState.Error -> item(key = "classes_error") { ErrorBannerCard(lessonsState.message) }
                                        is UiState.Success -> {
                                            if (chapterLessons.isEmpty()) {
                                                item(key = "classes_empty") {
                                                    EmptyStateCard(
                                                        icon = Icons.Rounded.PlayCircle,
                                                        title = "No classes added yet",
                                                        subtitle = if (activeSubChapter != null)
                                                            "Classes added inside ${activeSubChapter.title} will appear here."
                                                        else
                                                            "Only classes added by the admin for this chapter appear here."
                                                    )
                                                }
                                            } else {
                                                items(chapterLessons, key = { "les_${it.id}" }) { lesson ->
                                                    LessonVideoCard(
                                                        lesson = lesson,
                                                        onOpenClass = { onOpenClass(lesson) },
                                                        onOpenNotes = { onOpenStudyNotes(lesson) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    item(key = "sec_exam_header") {
                                        ChapterSectionHeader(
                                            icon = Icons.Rounded.Quiz,
                                            title = stringResource(R.string.tab_exam),
                                            countText = "${chapterExams.size}"
                                        )
                                    }
                                    when (examsState) {
                                        is UiState.Loading -> item(key = "exams_loading") { LoadingSection("Loading exams...") }
                                        is UiState.Error -> item(key = "exams_error") { ErrorBannerCard(examsState.message) }
                                        is UiState.Success -> {
                                            if (chapterExams.isEmpty()) {
                                                item(key = "exams_empty") {
                                                    EmptyStateCard(
                                                        icon = Icons.Rounded.Quiz,
                                                        title = "No exams added yet",
                                                        subtitle = if (activeSubChapter != null)
                                                            "Exams published inside ${activeSubChapter.title} will appear here."
                                                        else
                                                            "Only exams published by the admin for this chapter appear here."
                                                    )
                                                }
                                            } else {
                                                items(chapterExams, key = { "ex_${it.id}" }) { exam ->
                                                    val best = attempts
                                                        .filter { it.examId == exam.id }
                                                        .maxByOrNull { it.score.toFloat() / it.totalQuestions.coerceAtLeast(1) }
                                                    ExamCard(
                                                        exam = exam,
                                                        bestAttempt = best,
                                                        onStartExam = { activeExam = exam }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    item(key = "sec_qna_header") {
                                        ChapterSectionHeader(
                                            icon = Icons.Rounded.Forum,
                                            title = stringResource(R.string.tab_qna),
                                            countText = "${chapterQna.size}"
                                        )
                                    }
                                    when (chapterQnaState) {
                                        is UiState.Loading -> item(key = "qna_loading") { LoadingSection("Loading Q&A...") }
                                        is UiState.Error -> item(key = "qna_error") { ErrorBannerCard(chapterQnaState.message) }
                                        is UiState.Success -> {
                                            if (chapterQna.isEmpty()) {
                                                item(key = "qna_empty") {
                                                    EmptyStateCard(
                                                        icon = Icons.Rounded.Forum,
                                                        title = "No Q&A added yet",
                                                        subtitle = "Official questions and answers added by the admin will appear here."
                                                    )
                                                }
                                            } else {
                                                items(chapterQna, key = { "cqna_${it.id}" }) { qna ->
                                                    ChapterQnaCard(qna = qna)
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
        }
    }
}

@Composable
private fun ChapterQnaCard(
    qna: ChapterQna,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(qna.id) { mutableStateOf(false) }

    Card(
        onClick = { expanded = !expanded },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chapter_qna_card_${qna.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Q",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = qna.question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "A",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = qna.answer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Text(
                    text = "Tap to view official answer",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ChapterSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    countText: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun LessonVideoCard(
    lesson: Lesson,
    onOpenClass: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val linkCount = remember(lesson) { lesson.effectiveLinks().size }
    val pointCount = remember(lesson) { lesson.effectiveNotePoints().size }
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("lesson_card_${lesson.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onOpenClass)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = "Open class links",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TermBadge(term = lesson.academicTerm)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${lesson.durationMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (lesson.summary.isNotBlank()) {
                Text(
                    text = lesson.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onOpenClass,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lesson_open_class_${lesson.id}")
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (linkCount > 0) "Class ($linkCount)" else "Class")
                }
                OutlinedButton(
                    onClick = onOpenNotes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lesson_open_notes_${lesson.id}")
                ) {
                    Icon(Icons.Rounded.NoteAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pointCount > 0) "Study Notes ($pointCount)" else "Study Notes")
                }
            }
        }
    }
}

@Composable
private fun ExamCard(
    exam: Exam,
    bestAttempt: ExamAttempt?,
    onStartExam: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("exam_card_${exam.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TermBadge(term = exam.academicTerm)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${exam.durationMinutes} min • ${exam.questions.size} MCQs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (bestAttempt != null) {
                    Surface(
                        color = EmeraldSuccessContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Best ${bestAttempt.score}/${bestAttempt.totalQuestions}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            Text(
                text = exam.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (exam.description.isNotBlank()) {
                Text(
                    text = exam.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onStartExam,
                enabled = exam.questions.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("start_exam_${exam.id}")
            ) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (bestAttempt != null) "Retake MCQ Exam" else "Start MCQ Exam")
            }
        }
    }
}

@Composable
private fun McqExamRunnerScreen(
    exam: Exam,
    onClose: () -> Unit,
    onSubmitResult: (score: Int, total: Int) -> Unit
) {
    var currentIndex by rememberSaveable(exam.id) { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var submitted by rememberSaveable(exam.id) { mutableStateOf(false) }
    var timedOut by rememberSaveable(exam.id) { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val durationMs = (exam.durationMinutes.coerceAtLeast(1)) * 60_000L
    val endTimeMillis = rememberSaveable(exam.id) { System.currentTimeMillis() + durationMs }
    var remainingSeconds by remember {
        mutableLongStateOf(((endTimeMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    val total = exam.questions.size
    val currentQuestion = exam.questions.getOrNull(currentIndex)
    val score = exam.questions.indices.count { i -> selectedAnswers[i] == exam.questions[i].correctIndex }

    BackHandler {
        if (submitted) onClose() else showExitConfirm = true
    }

    LaunchedEffect(exam.id, submitted) {
        if (submitted) return@LaunchedEffect
        while (!submitted) {
            val left = ((endTimeMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSeconds = left
            if (left <= 0L) {
                timedOut = true
                submitted = true
                onSubmitResult(score, total)
                break
            }
            delay(1000L)
        }
    }

    val mins = remainingSeconds / 60L
    val secs = remainingSeconds % 60L
    val timerText = "%02d:%02d".format(mins, secs)
    val isUrgent = remainingSeconds in 1L..59L

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { if (submitted) onClose() else showExitConfirm = true }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit exam")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exam.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (submitted) "Results & Explanations" else "Question ${currentIndex + 1} of $total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!submitted) {
                    Surface(
                        color = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("exam_countdown_timer")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Time remaining",
                                tint = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                } else {
                    TermBadge(term = exam.academicTerm)
                }
            }

            if (!submitted && currentQuestion != null) {
                val animatedProgress by animateFloatAsState(
                    targetValue = (currentIndex + 1).toFloat() / total.coerceAtLeast(1),
                    animationSpec = tween(EduMotion.NORMAL_MS),
                    label = "mcq_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                var lastDirection by remember { mutableIntStateOf(1) }
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        EduMotion.questionSlideTransform(forward = targetState >= initialState)
                    },
                    label = "mcq_question_slide"
                ) { qIdx ->
                    val qItem = exam.questions.getOrNull(qIdx) ?: return@AnimatedContent
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = qItem.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            qItem.options.forEachIndexed { optIdx, optText ->
                                val isSelected = selectedAnswers[qIdx] == optIdx
                                val optBg by animateColorAsState(
                                    targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    animationSpec = tween(EduMotion.FAST_MS),
                                    label = "mcq_opt_bg"
                                )
                                Surface(
                                    color = optBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    onClick = { selectedAnswers[qIdx] = optIdx },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("mcq_option_$optIdx")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                        ) {
                                            Text(
                                                text = ('A' + optIdx).toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = optText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            if (currentIndex > 0) {
                                lastDirection = -1
                                currentIndex--
                            }
                        },
                        enabled = currentIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Previous")
                    }
                    if (currentIndex < total - 1) {
                        Button(
                            onClick = {
                                lastDirection = 1
                                currentIndex++
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Next")
                        }
                    } else {
                        Button(
                            onClick = {
                                submitted = true
                                onSubmitResult(score, total)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("submit_exam_button")
                        ) {
                            Text("Submit Exam")
                        }
                    }
                }
            } else {
                // Graded Summary
                val pct = ((score.toFloat() / total.coerceAtLeast(1)) * 100).toInt()
                Surface(
                    color = if (pct >= 60) EmeraldSuccessContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (pct >= 60) EmeraldSuccess else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (timedOut) "Time's Up — Exam Submitted" else "You scored $score / $total ($pct%)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (timedOut) "Final Score: $score / $total ($pct%) • Attempt saved."
                            else "Your attempt has been saved to your profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                exam.questions.forEachIndexed { idx, q ->
                    val chosen = selectedAnswers[idx]
                    val isCorrect = chosen == q.correctIndex
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            1.dp,
                            if (isCorrect) EmeraldSuccess.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "Q${idx + 1}. ${q.prompt}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Correct answer: ${q.options.getOrElse(q.correctIndex) { "" }}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldSuccess
                            )
                            if (q.explanation.isNotBlank()) {
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Exit Exam?") },
            text = { Text("The timer is still running. Leave now without submitting your answers?") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Exit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Keep Going") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HierarchyListLayout(
    breadcrumb: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = breadcrumb,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun HierarchyRowCard(
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeText: String?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    iconContainer: androidx.compose.ui.graphics.Color? = null
) {
    val resolvedTint = iconTint ?: MaterialTheme.colorScheme.primary
    val resolvedContainer = iconContainer ?: MaterialTheme.colorScheme.primaryContainer
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(resolvedContainer)
            ) {
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = resolvedTint
                    )
                } else {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = resolvedTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
