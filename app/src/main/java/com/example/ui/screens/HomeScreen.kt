package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Course
import com.example.data.Subject
import com.example.data.UiState
import com.example.ui.components.CourseSwitcherChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingSection
import com.example.ui.components.subjectIconForKey

@Composable
fun HomeScreen(
    isAdmin: Boolean,
    enrolledCourses: List<Course>,
    activeCourse: Course?,
    homeSubjectsState: UiState<List<Subject>>,
    onSwitchCourse: (Course) -> Unit,
    onOpenSubject: (Course, Subject) -> Unit,
    onGoToCoursesTab: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Compact Course Switcher at top when user has enrolled courses
            if (enrolledCourses.isNotEmpty() && activeCourse != null) {
                item(key = "course_switcher") {
                    CourseSwitcherChip(
                        enrolledCourses = enrolledCourses,
                        activeCourse = activeCourse,
                        onSelectCourse = onSwitchCourse
                    )
                }
            }

            // Admin shortcut bar when signed in as admin
            if (isAdmin) {
                item(key = "admin_quick_bar") {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                        onClick = onOpenAdminPanel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("home_admin_shortcut")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Admin Console Ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Manage courses, subjects, chapters, exams & Q&A.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            if (activeCourse == null) {
                item(key = "no_enrolled_course") {
                    EmptyStateCard(
                        icon = Icons.Rounded.MenuBook,
                        title = "No course enrolled yet",
                        subtitle = "Open the Courses tab to browse available courses and enroll to see your subjects here.",
                        actionLabel = "Browse Courses",
                        onAction = onGoToCoursesTab
                    )
                }
            } else {
                // Active enrolled course subjects directly on Home
                item(key = "my_subjects_header") {
                    Text(
                        text = stringResource(R.string.my_subjects),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                when (homeSubjectsState) {
                    is UiState.Loading -> item(key = "subj_loading") { LoadingSection("Loading subjects...") }
                    is UiState.Error -> item(key = "subj_error") { ErrorBannerCard(homeSubjectsState.message) }
                    is UiState.Success -> {
                        val subjects = homeSubjectsState.data
                        if (subjects.isEmpty()) {
                            item(key = "subj_empty") {
                                EmptyStateCard(
                                    icon = Icons.Rounded.School,
                                    title = "No subjects yet",
                                    subtitle = if (isAdmin)
                                        "Open Admin Panel to add subjects inside ${activeCourse.title}."
                                    else
                                        "Subjects for this course will appear here soon.",
                                    actionLabel = if (isAdmin) "Open Admin Panel" else null,
                                    onAction = if (isAdmin) onOpenAdminPanel else null
                                )
                            }
                        } else {
                            items(subjects, key = { "home_subj_${it.id}" }) { subject ->
                                HomeSubjectCard(
                                    subject = subject,
                                    onClick = { onOpenSubject(activeCourse, subject) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HomeSubjectCard(
    subject: Subject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_subject_${subject.id}")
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
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = subjectIconForKey(subject.iconKey),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = subject.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open ${subject.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
