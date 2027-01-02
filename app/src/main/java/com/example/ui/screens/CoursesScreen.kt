package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Course
import com.example.data.UiState
import com.example.ui.components.CourseCatalogCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesScreen(
    coursesState: UiState<List<Course>>,
    enrolledCourseIds: Set<String>,
    onSelectCourseToEnroll: (Course) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val allCourses = (coursesState as? UiState.Success)?.data ?: emptyList()
    // Hide already-enrolled courses from the Courses catalog
    val availableCourses by remember(allCourses, enrolledCourseIds) {
        derivedStateOf { allCourses.filter { it.id !in enrolledCourseIds } }
    }
    val categories by remember(availableCourses) {
        derivedStateOf {
            listOf("All") + availableCourses.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
        }
    }
    val filteredCourses by remember(availableCourses, searchQuery, selectedCategory) {
        derivedStateOf {
            availableCourses.filter { course ->
                val matchesCat = selectedCategory == "All" || course.category.equals(selectedCategory, ignoreCase = true)
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    course.title.contains(q, ignoreCase = true) ||
                    course.category.contains(q, ignoreCase = true) ||
                    course.description.contains(q, ignoreCase = true)
                matchesCat && matchesQuery
            }
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Search Bar & Category Chips
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_courses_hint),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search courses",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("courses_search_input")
                )

                if (categories.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("category_chip_${category.lowercase()}")
                            )
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (coursesState) {
                    is UiState.Loading -> LoadingSection("Loading courses...")
                    is UiState.Error -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        ErrorBannerCard(coursesState.message)
                    }
                    is UiState.Success -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (availableCourses.isEmpty()) {
                                item(key = "all_enrolled") {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.CheckCircle,
                                        title = if (allCourses.isEmpty()) "No courses yet" else "All courses enrolled",
                                        subtitle = if (allCourses.isEmpty())
                                            "Courses added by the admin will appear here."
                                        else
                                            "You are enrolled in every available course. Switch courses from the Home screen."
                                    )
                                }
                            } else if (filteredCourses.isEmpty()) {
                                item(key = "empty_search") {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.SearchOff,
                                        title = "No matching courses",
                                        subtitle = "Try clearing your search or choosing another category.",
                                        actionLabel = if (searchQuery.isNotEmpty() || selectedCategory != "All") "Reset Filters" else null,
                                        onAction = {
                                            searchQuery = ""
                                            selectedCategory = "All"
                                        }
                                    )
                                }
                            } else {
                                items(filteredCourses, key = { it.id }) { course ->
                                    CourseCatalogCard(
                                        course = course,
                                        isEnrolled = false,
                                        onActionClick = { onSelectCourseToEnroll(course) },
                                        onCardClick = { onSelectCourseToEnroll(course) }
                                    )
                                }
                            }

                            item(key = "courses_bottom_space") { Spacer(Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}
