package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AcademicTerm
import com.example.data.Course
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer

fun courseBannerRes(bannerKey: String): Int = when (bannerKey.lowercase()) {
    "science" -> R.drawable.img_course_science_1798807708116
    "math" -> R.drawable.img_course_math_1798807707861
    "humanities" -> R.drawable.img_course_humanities_1798807708570
    else -> R.drawable.img_login_hero_1798807708044
}

data class SubjectIconSpec(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val lightTint: Color,
    val lightContainer: Color,
    val darkTint: Color,
    val darkContainer: Color
)

data class ResolvedSubjectIconStyle(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color
)

val subjectIconCatalog: List<SubjectIconSpec> = listOf(
    SubjectIconSpec("book", "General", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF1D4ED8), Color(0xFFDBEAFE), Color(0xFF93C5FD), Color(0xFF1E3A5F)),
    SubjectIconSpec("bolt", "Physics", Icons.Rounded.Bolt, Color(0xFFD97706), Color(0xFFFEF3C7), Color(0xFFFCD34D), Color(0xFF452C0A)),
    SubjectIconSpec("science", "Chemistry", Icons.Rounded.Science, Color(0xFF0F766E), Color(0xFFCCFBF1), Color(0xFF5EEAD4), Color(0xFF113836)),
    SubjectIconSpec("biotech", "Biology", Icons.Rounded.Biotech, Color(0xFF15803D), Color(0xFFDCFCE7), Color(0xFF86EFAC), Color(0xFF123822)),
    SubjectIconSpec("calculate", "Math", Icons.Rounded.Calculate, Color(0xFF4338CA), Color(0xFFE0E7FF), Color(0xFFA5B4FC), Color(0xFF232255)),
    SubjectIconSpec("architecture", "Geometry", Icons.Rounded.Architecture, Color(0xFF0369A1), Color(0xFFE0F2FE), Color(0xFF7DD3FC), Color(0xFF0F3147)),
    SubjectIconSpec("code", "ICT / Code", Icons.Rounded.Code, Color(0xFF7C3AED), Color(0xFFEDE9FE), Color(0xFFC4B5FD), Color(0xFF2F1F56)),
    SubjectIconSpec("translate", "English", Icons.Rounded.Translate, Color(0xFFBE123C), Color(0xFFFFE4E6), Color(0xFFFDA4AF), Color(0xFF4A1826)),
    SubjectIconSpec("stories", "Bangla", Icons.Rounded.AutoStories, Color(0xFFA21CAF), Color(0xFFFAE8FF), Color(0xFFF0ABFC), Color(0xFF421947)),
    SubjectIconSpec("history", "History", Icons.Rounded.HistoryEdu, Color(0xFF9A3412), Color(0xFFFFEDD5), Color(0xFFFDBA74), Color(0xFF452110)),
    SubjectIconSpec("public", "Geography", Icons.Rounded.Public, Color(0xFF0E7490), Color(0xFFCFFAFE), Color(0xFF67E8F9), Color(0xFF10343E)),
    SubjectIconSpec("gavel", "Civics", Icons.Rounded.Gavel, Color(0xFF334155), Color(0xFFE2E8F0), Color(0xFFCBD5E1), Color(0xFF252F3F)),
    SubjectIconSpec("trending_up", "Economics", Icons.AutoMirrored.Rounded.TrendingUp, Color(0xFF4D7C0F), Color(0xFFECFCCB), Color(0xFFBEF264), Color(0xFF26380F)),
    SubjectIconSpec("account_balance", "Accounting", Icons.Rounded.AccountBalance, Color(0xFF0F4C81), Color(0xFFD6E9F8), Color(0xFF7EC0EE), Color(0xFF142D46)),
    SubjectIconSpec("business", "Business", Icons.Rounded.BusinessCenter, Color(0xFF92400E), Color(0xFFFDE68A).copy(alpha = 0.7f), Color(0xFFFBBF24), Color(0xFF3D280C)),
    SubjectIconSpec("eco", "Environment", Icons.Rounded.Eco, Color(0xFF166534), Color(0xFFD1FAE5), Color(0xFF6EE7B7), Color(0xFF113626)),
    SubjectIconSpec("health", "Health", Icons.Rounded.HealthAndSafety, Color(0xFFB91C1C), Color(0xFFFEE2E2), Color(0xFFFCA5A5), Color(0xFF471818)),
    SubjectIconSpec("psychology", "Psychology", Icons.Rounded.Psychology, Color(0xFF86198F), Color(0xFFF5D0FE), Color(0xFFE879F9), Color(0xFF3B1542)),
    SubjectIconSpec("astronomy", "Astronomy", Icons.Rounded.AutoAwesome, Color(0xFF3730A3), Color(0xFFDDD6FE), Color(0xFFB4A5FC), Color(0xFF211C52)),
    SubjectIconSpec("engineering", "Engineering", Icons.Rounded.Engineering, Color(0xFF475569), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF212B38)),
    SubjectIconSpec("palette", "Art", Icons.Rounded.Palette, Color(0xFFC2410C), Color(0xFFFFE4D6), Color(0xFFFB923C), Color(0xFF472011)),
    SubjectIconSpec("music", "Music", Icons.Rounded.MusicNote, Color(0xFFBE185D), Color(0xFFFCE7F3), Color(0xFFF9A8D4), Color(0xFF45162E)),
    SubjectIconSpec("sports", "Sports", Icons.Rounded.SportsSoccer, Color(0xFF047857), Color(0xFFD1FAE5), Color(0xFF34D399), Color(0xFF0E382B)),
    SubjectIconSpec("religion", "Religion", Icons.Rounded.Mosque, Color(0xFF3F6212), Color(0xFFE9F5DB), Color(0xFFA3E635), Color(0xFF223311))
)

fun subjectIconSpecForKey(iconKey: String): SubjectIconSpec {
    val norm = iconKey.trim().lowercase()
    return when (norm) {
        "physics" -> subjectIconCatalog.first { it.key == "bolt" }
        "chemistry" -> subjectIconCatalog.first { it.key == "science" }
        "math" -> subjectIconCatalog.first { it.key == "calculate" }
        "humanities" -> subjectIconCatalog.first { it.key == "history" }
        "ict" -> subjectIconCatalog.first { it.key == "code" }
        else -> subjectIconCatalog.firstOrNull { it.key == norm } ?: subjectIconCatalog.first()
    }
}

fun subjectIconForKey(iconKey: String): ImageVector = subjectIconSpecForKey(iconKey).icon

@Composable
fun subjectIconStyleForKey(iconKey: String): ResolvedSubjectIconStyle {
    val spec = subjectIconSpecForKey(iconKey)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return ResolvedSubjectIconStyle(
        key = spec.key,
        label = spec.label,
        icon = spec.icon,
        tint = if (isDark) spec.darkTint else spec.lightTint,
        container = if (isDark) spec.darkContainer else spec.lightContainer
    )
}

@Composable
fun CourseBannerImage(
    bannerKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val resId = courseBannerRes(bannerKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
fun TermBadge(
    term: AcademicTerm,
    modifier: Modifier = Modifier
) {
    val isHalf = term == AcademicTerm.HALF_YEARLY
    val bg = if (isHalf) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
    val fg = if (isHalf) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = term.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CourseSwitcherChip(
    enrolledCourses: List<Course>,
    activeCourse: Course?,
    onSelectCourse: (Course) -> Unit,
    modifier: Modifier = Modifier
) {
    if (enrolledCourses.isEmpty() || activeCourse == null) return
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag("course_switcher_chip")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Switch active course",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = activeCourse.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (enrolledCourses.size > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${enrolledCourses.size} enrolled",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Expand course switcher",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            enrolledCourses.forEach { course ->
                val isSelected = course.id == activeCourse.id
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.School,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = course.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${course.category} • ${if (course.subjectCount == 1) "1 subject" else "${course.subjectCount} subjects"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectCourse(course)
                    }
                )
            }
        }
    }
}

@Composable
fun CourseCatalogCard(
    course: Course,
    isEnrolled: Boolean,
    onActionClick: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onCardClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("course_card_${course.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                CourseBannerImage(
                    bannerKey = course.bannerKey,
                    contentDescription = course.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f))
                            )
                        )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = course.category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (isEnrolled) {
                        Surface(
                            color = EmeraldSuccessContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.enrolled),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = if (course.isPaid) MaterialTheme.colorScheme.tertiaryContainer else EmeraldSuccessContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (course.isPaid) course.priceLabel.ifBlank { "Paid" } else "Free",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (course.isPaid) MaterialTheme.colorScheme.onTertiaryContainer else EmeraldSuccess,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = course.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (course.subjectCount == 1) "1 subject" else "${course.subjectCount} subjects",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    if (isEnrolled) {
                        FilledTonalButton(
                            onClick = onActionClick,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("course_open_${course.id}")
                        ) {
                            Text(stringResource(R.string.open_course))
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = onActionClick,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("course_enroll_${course.id}")
                        ) {
                            Text(stringResource(R.string.enroll))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.Rounded.AutoStories,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ErrorBannerCard(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
fun LoadingSection(
    label: String = "Loading...",
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp)
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
