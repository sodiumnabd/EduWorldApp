package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Course
import com.example.data.Enrollment
import com.example.data.ExamAttempt
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EduMotion
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingSection
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOverviewTab(
    courses: List<Course>,
    users: List<UserProfile>,
    enrollments: List<Enrollment>,
    attempts: List<ExamAttempt>,
    isBusy: Boolean,
    onAddCourse: () -> Unit,
    onOpenCurriculum: () -> Unit,
    onOpenStudents: () -> Unit,
    onLoadStarterCurriculum: () -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onResetDatabase: () -> Unit = {}
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }

    val paidCoursesCount = courses.count { it.isPaid }
    val avgPct = remember(attempts) {
        if (attempts.isEmpty()) 0
        else attempts.map { it.score.toFloat() / it.totalQuestions.coerceAtLeast(1) * 100f }.average().roundToInt()
    }
    val enrollmentsByCourse = remember(enrollments) {
        enrollments.groupingBy { it.courseId }.eachCount()
    }
    val maxEnr = (enrollmentsByCourse.values.maxOrNull() ?: 1).coerceAtLeast(1)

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
        item(key = "kpi_grid_1") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard(Icons.Rounded.School, "Courses", "${courses.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                AdminKpiCard(Icons.Rounded.Paid, "Paid Courses", "$paidCoursesCount", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            }
        }
        item(key = "kpi_grid_2") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard(Icons.Rounded.MenuBook, "Enrollments", "${enrollments.size}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                AdminKpiCard(Icons.Rounded.PeopleOutline, "Students", "${users.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        item(key = "kpi_grid_3") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard(Icons.Rounded.Quiz, "Exam Attempts", "${attempts.size}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                AdminKpiCard(Icons.Rounded.EmojiEvents, "Avg Score", if (attempts.isEmpty()) "—" else "$avgPct%", EmeraldSuccess, Modifier.weight(1f))
            }
        }

        item(key = "quick_actions") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Quick Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onAddCourse, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Course")
                        }
                        FilledTonalButton(onClick = onOpenCurriculum, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Curriculum")
                        }
                    }
                    OutlinedButton(onClick = onOpenStudents, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View Student Directory (${users.size})")
                    }
                }
            }
        }

        item(key = "enrollment_bars") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Enrollments by Course", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (courses.isEmpty()) {
                        Text("No courses published yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        courses.forEach { course ->
                            val count = enrollmentsByCourse[course.id] ?: 0
                            val targetRatio = (count.toFloat() / maxEnr.toFloat()).coerceIn(0f, 1f)
                            val animatedRatio by animateFloatAsState(
                                targetValue = targetRatio,
                                animationSpec = tween(EduMotion.SLOW_MS),
                                label = "course_bar_${course.id}"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "${course.title} (${if (course.isPaid) course.priceLabel.ifBlank { "Paid" } else "Free"})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    if (animatedRatio > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedRatio)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "seed_card") {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Quick Setup", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        text = "Load sample free & paid courses with subjects, chapters, video/PDF/web class links, study note points, timed MCQ exams, and official chapter Q&A.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    FilledTonalButton(
                        onClick = onLoadStarterCurriculum,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_seed_button")
                    ) {
                        Text(if (isBusy) "Loading..." else stringResource(R.string.load_starter_curriculum))
                    }
                }
            }
        }

        item(key = "danger_zone_card") {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            text = "Danger Zone",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        text = "Permanently deletes all courses, subjects, chapters, sub-chapters, classes, exams, Q&A, enrollments, and exam scores from the database. User accounts are kept.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(
                        onClick = {
                            resetConfirmText = ""
                            showResetDialog = true
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_reset_db_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset Entire Database")
                    }
                }
            }
        }
    }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = {
                showResetDialog = false
                resetConfirmText = ""
            },
            icon = {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            title = { Text("Reset Entire Database?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "This permanently deletes ALL curriculum content, enrollments, Q&A, and exam scores from Firestore forever. This cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Type RESET below to confirm:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedTextField(
                        value = resetConfirmText,
                        onValueChange = { resetConfirmText = it },
                        singleLine = true,
                        placeholder = { Text("RESET") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reset_db_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        resetConfirmText = ""
                        onResetDatabase()
                    },
                    enabled = resetConfirmText == "RESET",
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("admin_reset_db_confirm_button")
                ) {
                    Text("Delete Everything Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    resetConfirmText = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(text = value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStudentsTab(
    usersState: UiState<List<UserProfile>>,
    enrollments: List<Enrollment>,
    attempts: List<ExamAttempt>,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var expandedUserId by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search students by name or email...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).testTag("admin_students_search")
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
            when (usersState) {
                is UiState.Loading -> item { LoadingSection("Loading students...") }
                is UiState.Error -> item { ErrorBannerCard(usersState.message) }
                is UiState.Success -> {
                    val filtered = usersState.data.filter {
                        val q = query.trim().lowercase()
                        q.isBlank() || it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q)
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.PeopleOutline,
                                title = "No students found",
                                subtitle = if (query.isBlank()) "Signed-in learners will appear here automatically." else "Try a different search query."
                            )
                        }
                    } else {
                        items(filtered, key = { it.userId.ifBlank { it.id } }) { student ->
                            val studentId = student.userId.ifBlank { student.id }
                            val stuEnrollments = enrollments.filter { it.userId == studentId }
                            val stuAttempts = attempts.filter { it.userId == studentId }
                            val avgScore = if (stuAttempts.isEmpty()) null else {
                                stuAttempts.map { it.score.toFloat() / it.totalQuestions.coerceAtLeast(1) * 100f }.average().roundToInt()
                            }
                            val expanded = expandedUserId == studentId

                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.clickable {
                                    expandedUserId = if (expanded) null else studentId
                                }.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer)
                                        ) {
                                            Text(
                                                text = student.displayName.firstOrNull()?.uppercase() ?: "S",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(student.displayName.ifBlank { "Student" }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(student.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(
                                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = if (expanded) "Collapse details" else "Expand details",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MiniStatBadge("${stuEnrollments.size} courses", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                        MiniStatBadge("${student.completedLessonIds.size} classes", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                        MiniStatBadge(
                                            if (avgScore != null) "$avgScore% avg" else "${stuAttempts.size} exams",
                                            if (avgScore != null && avgScore >= 60) EmeraldSuccessContainer else MaterialTheme.colorScheme.surfaceVariant,
                                            if (avgScore != null && avgScore >= 60) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    AnimatedVisibility(visible = expanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Text("Enrolled Courses", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            if (stuEnrollments.isEmpty()) {
                                                Text("No enrollments yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            } else {
                                                stuEnrollments.forEach { e ->
                                                    val paidSuffix = if (!e.pricePaidLabel.isNullOrBlank()) " (${e.pricePaidLabel})" else ""
                                                    Text("• ${e.courseTitle}$paidSuffix", style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            if (stuAttempts.isNotEmpty()) {
                                                Text("Recent Exam Results (7 days)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                stuAttempts.take(4).forEach { a ->
                                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                                        Text(a.examTitle, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                        Text(
                                                            "${a.score}/${a.totalQuestions}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = EmeraldSuccess,
                                                            modifier = Modifier.padding(start = 8.dp)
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
            }
        }
    }
    }
}

@Composable
private fun MiniStatBadge(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
