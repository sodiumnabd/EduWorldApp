package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademicTerm
import com.example.data.Chapter
import com.example.data.ChapterQna
import com.example.data.ClassLink
import com.example.data.ClassLinkType
import com.example.data.Course
import com.example.data.Lesson
import com.example.data.SubChapter
import com.example.ui.components.subjectIconCatalog
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseFormDialog(
    initialCourse: Course? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: String,
        description: String,
        bannerKey: String,
        isPaid: Boolean,
        priceLabel: String,
        playProductId: String
    ) -> Unit
) {
    val isEdit = initialCourse != null
    var title by remember(initialCourse?.id) { mutableStateOf(initialCourse?.title.orEmpty()) }
    var category by remember(initialCourse?.id) { mutableStateOf(initialCourse?.category ?: "Science") }
    var description by remember(initialCourse?.id) { mutableStateOf(initialCourse?.description.orEmpty()) }
    var bannerKey by remember(initialCourse?.id) { mutableStateOf(initialCourse?.bannerKey ?: "science") }
    var isPaid by remember(initialCourse?.id) { mutableStateOf(initialCourse?.isPaid ?: false) }
    var priceLabel by remember(initialCourse?.id) { mutableStateOf(initialCourse?.priceLabel.orEmpty()) }
    var playProductId by remember(initialCourse?.id) { mutableStateOf(initialCourse?.playProductId.orEmpty()) }
    val banners = listOf("science", "math", "humanities", "general")

    val valid = title.trim().length >= 2 &&
        category.trim().length >= 2 &&
        (!isPaid || priceLabel.trim().isNotBlank())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Course" else "Add Course") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Course title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("course_title_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("course_category_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Paid Course", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isPaid) "Uses Google Play Billing checkout" else "Free enrollment for all students",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPaid,
                        onCheckedChange = { isPaid = it },
                        modifier = Modifier.testTag("course_paid_switch")
                    )
                }
                if (isPaid) {
                    OutlinedTextField(
                        value = priceLabel,
                        onValueChange = { priceLabel = it.take(40) },
                        label = { Text("Display price (e.g. $4.99)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("course_price_input")
                    )
                    OutlinedTextField(
                        value = playProductId,
                        onValueChange = { playProductId = it.trim().take(120) },
                        label = { Text("Play Billing Product ID") },
                        supportingText = { Text("Matching one-time product ID in Google Play Console") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("course_product_id_input")
                    )
                }
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    banners.forEach { key ->
                        FilterChip(
                            selected = bannerKey == key,
                            onClick = { bannerKey = key },
                            label = { Text(key.replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title.trim(),
                        category.trim(),
                        description.trim(),
                        bannerKey,
                        isPaid,
                        priceLabel.trim(),
                        playProductId.trim()
                    )
                },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp).testTag("course_save_button")
            ) { Text(if (isEdit) "Update" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimpleNamedItemDialog(
    dialogTitle: String,
    nameLabel: String,
    descLabel: String,
    initialTitle: String = "",
    initialDescription: String = "",
    showIconPicker: Boolean = false,
    initialIconKey: String = "book",
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, iconKey: String) -> Unit
) {
    var title by remember(initialTitle, dialogTitle) { mutableStateOf(initialTitle) }
    var desc by remember(initialDescription, dialogTitle) { mutableStateOf(initialDescription) }
    var iconKey by remember(initialIconKey, dialogTitle) { mutableStateOf(initialIconKey) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val valid = title.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(nameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("named_item_title_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(descLabel) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showIconPicker) {
                    Text(
                        text = "Subject Icon & Color (${subjectIconCatalog.size} options)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjectIconCatalog.forEach { spec ->
                            val selected = iconKey.equals(spec.key, ignoreCase = true)
                            val tint = if (isDark) spec.darkTint else spec.lightTint
                            val container = if (isDark) spec.darkContainer else spec.lightContainer
                            Surface(
                                color = if (selected) container else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) tint else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { iconKey = spec.key }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(container)
                                    ) {
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = spec.label,
                                            tint = tint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = spec.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) tint else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), desc.trim(), iconKey) },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp).testTag("named_item_save_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ChapterFormDialog(
    defaultChapterNumber: Int,
    defaultTerm: AcademicTerm,
    initialChapter: Chapter? = null,
    onDismiss: () -> Unit,
    onSave: (chapterNumber: Int, title: String, overview: String, term: AcademicTerm) -> Unit
) {
    val isEdit = initialChapter != null
    var numberText by remember(initialChapter?.id) {
        mutableStateOf((initialChapter?.chapterNumber ?: defaultChapterNumber).toString())
    }
    var title by remember(initialChapter?.id) { mutableStateOf(initialChapter?.title.orEmpty()) }
    var overview by remember(initialChapter?.id) { mutableStateOf(initialChapter?.overview.orEmpty()) }
    var selectedTerm by remember(initialChapter?.id) {
        mutableStateOf(initialChapter?.academicTerm ?: defaultTerm)
    }

    val chapterNum = numberText.toIntOrNull()?.coerceIn(1, 500) ?: defaultChapterNumber
    val valid = title.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Chapter #$chapterNum" else "Add Chapter #$chapterNum") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = numberText,
                    onValueChange = { numberText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Chapter number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Chapter title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("chapter_title_input")
                )
                OutlinedTextField(
                    value = overview,
                    onValueChange = { overview = it },
                    label = { Text("Chapter overview") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AcademicTerm.entries.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = { selectedTerm = term },
                            label = { Text(term.label) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(chapterNum, title.trim(), overview.trim(), selectedTerm) },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp).testTag("chapter_save_button")
            ) { Text(if (isEdit) "Update" else "Save Chapter") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SubChapterFormDialog(
    defaultTerm: AcademicTerm,
    initialSubChapter: SubChapter? = null,
    onDismiss: () -> Unit,
    onSave: (term: AcademicTerm, title: String, overview: String) -> Unit
) {
    val isEdit = initialSubChapter != null
    var title by remember(initialSubChapter?.id) { mutableStateOf(initialSubChapter?.title.orEmpty()) }
    var overview by remember(initialSubChapter?.id) { mutableStateOf(initialSubChapter?.overview.orEmpty()) }
    var selectedTerm by remember(initialSubChapter?.id) {
        mutableStateOf(initialSubChapter?.academicTerm ?: defaultTerm)
    }
    val valid = title.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Sub-Chapter" else "Add Sub-Chapter") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AcademicTerm.entries.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = { selectedTerm = term },
                            label = { Text(term.label) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(160) },
                    label = { Text("Sub-chapter title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("subchapter_title_input")
                )
                OutlinedTextField(
                    value = overview,
                    onValueChange = { overview = it.take(800) },
                    label = { Text("Overview (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedTerm, title.trim(), overview.trim()) },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp).testTag("subchapter_save_button")
            ) { Text(if (isEdit) "Update" else "Save Sub-Chapter") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SubChapterPickerRow(
    subChapters: List<SubChapter>,
    selectedSubChapterId: String,
    onSelect: (String) -> Unit
) {
    if (subChapters.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Sub-Chapter",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = selectedSubChapterId.isBlank(),
                onClick = { onSelect("") },
                label = { Text("General") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            subChapters.forEach { sc ->
                FilterChip(
                    selected = selectedSubChapterId == sc.id,
                    onClick = { onSelect(sc.id) },
                    label = { Text(sc.title) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}

@Composable
fun LessonFormDialog(
    defaultTerm: AcademicTerm,
    subChapters: List<SubChapter> = emptyList(),
    defaultSubChapterId: String = "",
    initialLesson: Lesson? = null,
    onDismiss: () -> Unit,
    onSave: (
        term: AcademicTerm,
        subChapterId: String,
        title: String,
        durationMinutes: Int,
        summary: String,
        links: List<ClassLink>,
        notePoints: List<String>
    ) -> Unit
) {
    val isEdit = initialLesson != null
    var selectedTerm by remember(initialLesson?.id) {
        mutableStateOf(initialLesson?.academicTerm ?: defaultTerm)
    }
    var selectedSubChapterId by remember(initialLesson?.id, defaultSubChapterId) {
        mutableStateOf(initialLesson?.subChapterId ?: defaultSubChapterId)
    }
    var title by remember(initialLesson?.id) { mutableStateOf(initialLesson?.title.orEmpty()) }
    var duration by remember(initialLesson?.id) {
        mutableStateOf((initialLesson?.durationMinutes ?: 20).toString())
    }
    var summary by remember(initialLesson?.id) { mutableStateOf(initialLesson?.summary.orEmpty()) }

    val links = remember(initialLesson?.id) {
        mutableStateListOf<ClassLink>().apply {
            addAll(initialLesson?.effectiveLinks().orEmpty())
        }
    }
    val notePoints = remember(initialLesson?.id) {
        mutableStateListOf<String>().apply {
            addAll(initialLesson?.effectiveNotePoints().orEmpty())
        }
    }

    var newLinkTitle by remember { mutableStateOf("") }
    var newLinkUrl by remember { mutableStateOf("") }
    var newLinkType by remember { mutableStateOf(ClassLinkType.VIDEO) }
    var newPointText by remember { mutableStateOf("") }

    val termSubChapters = remember(subChapters, selectedTerm) {
        subChapters.filter { it.academicTerm == selectedTerm }
    }
    val durInt = duration.toIntOrNull()?.coerceIn(1, 600) ?: 20
    val valid = title.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Class" else "Add ${selectedTerm.label} Class") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AcademicTerm.entries.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = {
                                selectedTerm = term
                                if (subChapters.none { it.id == selectedSubChapterId && it.academicTerm == term }) {
                                    selectedSubChapterId = ""
                                }
                            },
                            label = { Text(term.label) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
                SubChapterPickerRow(
                    subChapters = termSubChapters,
                    selectedSubChapterId = selectedSubChapterId,
                    onSelect = { selectedSubChapterId = it }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Class title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lesson_title_input")
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it.filter(Char::isDigit).take(3) },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Short summary (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Class Links (${links.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                links.forEachIndexed { idx, lnk ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "[${lnk.linkType.label}] ${lnk.title.ifBlank { lnk.url }}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = lnk.url,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val tmp = links[idx]
                                            links[idx] = links[idx - 1]
                                            links[idx - 1] = tmp
                                        }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move link up", modifier = Modifier.size(16.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < links.lastIndex) {
                                            val tmp = links[idx]
                                            links[idx] = links[idx + 1]
                                            links[idx + 1] = tmp
                                        }
                                    },
                                    enabled = idx < links.lastIndex
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move link down", modifier = Modifier.size(16.dp)) }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { links.removeAt(idx) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove link", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ClassLinkType.entries.forEach { t ->
                        FilterChip(
                            selected = newLinkType == t,
                            onClick = { newLinkType = t },
                            label = { Text(t.label) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = newLinkTitle,
                    onValueChange = { newLinkTitle = it.take(120) },
                    label = { Text("Link label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newLinkUrl,
                    onValueChange = { newLinkUrl = it.take(1000) },
                    label = { Text("${newLinkType.label} URL (HTTPS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lesson_new_link_url")
                )
                FilledTonalButton(
                    onClick = {
                        val u = newLinkUrl.trim()
                        if (u.isNotBlank()) {
                            links.add(
                                ClassLink(
                                    id = "lnk_${UUID.randomUUID().toString().take(8)}",
                                    title = newLinkTitle.trim().ifBlank { "${newLinkType.label} Resource" },
                                    url = u,
                                    type = newLinkType.storageKey
                                )
                            )
                            newLinkTitle = ""
                            newLinkUrl = ""
                        }
                    },
                    enabled = newLinkUrl.trim().isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("lesson_add_link_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add ${newLinkType.label} Link")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Study Note Points (${notePoints.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                notePoints.forEachIndexed { idx, pt ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "${idx + 1}. $pt",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val tmp = notePoints[idx]
                                            notePoints[idx] = notePoints[idx - 1]
                                            notePoints[idx - 1] = tmp
                                        }
                                    },
                                    enabled = idx > 0
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move point up", modifier = Modifier.size(16.dp)) }
                                IconButton(
                                    onClick = {
                                        if (idx < notePoints.lastIndex) {
                                            val tmp = notePoints[idx]
                                            notePoints[idx] = notePoints[idx + 1]
                                            notePoints[idx + 1] = tmp
                                        }
                                    },
                                    enabled = idx < notePoints.lastIndex
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move point down", modifier = Modifier.size(16.dp)) }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { notePoints.removeAt(idx) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove point", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newPointText,
                    onValueChange = { newPointText = it.take(1000) },
                    label = { Text("Add a study note point") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("lesson_new_point_input")
                )
                FilledTonalButton(
                    onClick = {
                        val p = newPointText.trim()
                        if (p.isNotBlank()) {
                            notePoints.add(p)
                            newPointText = ""
                        }
                    },
                    enabled = newPointText.trim().isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("lesson_add_point_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Note Point")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalLinks = links.toList().let { list ->
                        val pendingUrl = newLinkUrl.trim()
                        if (pendingUrl.isNotBlank()) {
                            list + ClassLink(
                                id = "lnk_${UUID.randomUUID().toString().take(8)}",
                                title = newLinkTitle.trim().ifBlank { "${newLinkType.label} Resource" },
                                url = pendingUrl,
                                type = newLinkType.storageKey
                            )
                        } else list
                    }
                    val finalPoints = notePoints.toList().let { list ->
                        val pendingPt = newPointText.trim()
                        if (pendingPt.isNotBlank()) list + pendingPt else list
                    }
                    onSave(selectedTerm, selectedSubChapterId, title.trim(), durInt, summary.trim(), finalLinks, finalPoints)
                },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp).testTag("lesson_save_button")
            ) { Text(if (isEdit) "Update Class" else "Add Class") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ChapterQnaFormDialog(
    defaultTerm: AcademicTerm,
    subChapters: List<SubChapter> = emptyList(),
    defaultSubChapterId: String = "",
    initialQna: ChapterQna? = null,
    onDismiss: () -> Unit,
    onSave: (term: AcademicTerm, subChapterId: String, question: String, answer: String) -> Unit
) {
    val isEdit = initialQna != null
    var selectedTerm by remember(initialQna?.id) {
        mutableStateOf(initialQna?.academicTerm ?: defaultTerm)
    }
    var selectedSubChapterId by remember(initialQna?.id, defaultSubChapterId) {
        mutableStateOf(initialQna?.subChapterId ?: defaultSubChapterId)
    }
    var question by remember(initialQna?.id) { mutableStateOf(initialQna?.question.orEmpty()) }
    var answer by remember(initialQna?.id) { mutableStateOf(initialQna?.answer.orEmpty()) }
    val termSubChapters = remember(subChapters, selectedTerm) {
        subChapters.filter { it.academicTerm == selectedTerm }
    }
    val valid = question.trim().length >= 2 && answer.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Official Q&A" else "Add Official Q&A") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AcademicTerm.entries.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = {
                                selectedTerm = term
                                if (subChapters.none { it.id == selectedSubChapterId && it.academicTerm == term }) {
                                    selectedSubChapterId = ""
                                }
                            },
                            label = { Text(term.label) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }
                SubChapterPickerRow(
                    subChapters = termSubChapters,
                    selectedSubChapterId = selectedSubChapterId,
                    onSelect = { selectedSubChapterId = it }
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(500) },
                    label = { Text("Question") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("chapter_qna_question_input")
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it.take(4000) },
                    label = { Text("Official Answer") },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("chapter_qna_answer_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedTerm, selectedSubChapterId, question.trim(), answer.trim()) },
                enabled = valid,
                modifier = Modifier.heightIn(min = 48.dp).testTag("chapter_qna_save_button")
            ) { Text(if (isEdit) "Update Q&A" else "Add Q&A") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_button")
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
