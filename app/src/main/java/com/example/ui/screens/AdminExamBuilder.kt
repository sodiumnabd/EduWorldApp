package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademicTerm
import com.example.data.Exam
import com.example.data.McqQuestion
import com.example.data.SubChapter
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSuccessContainer
import java.util.UUID

private const val MAX_EXAM_QUESTIONS = 50

private data class DraftMcqItem(
    val uid: String = UUID.randomUUID().toString(),
    val prompt: String = "",
    val optA: String = "",
    val optB: String = "",
    val optC: String = "",
    val optD: String = "",
    val correctIndex: Int = 0,
    val explanation: String = ""
) {
    fun isValid(): Boolean {
        val hasCore = prompt.trim().isNotBlank() && optA.trim().isNotBlank() && optB.trim().isNotBlank()
        val opts = buildOptions()
        return hasCore && opts.size >= 2
    }

    fun buildOptions(): List<String> =
        listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotBlank() }

    fun toMcqQuestion(): McqQuestion {
        val opts = buildOptions()
        val safeIdx = correctIndex.coerceIn(0, (opts.size - 1).coerceAtLeast(0))
        return McqQuestion(
            prompt = prompt.trim(),
            options = opts,
            correctIndex = safeIdx,
            explanation = explanation.trim()
        )
    }

    companion object {
        fun from(q: McqQuestion) = DraftMcqItem(
            prompt = q.prompt,
            optA = q.options.getOrElse(0) { "" },
            optB = q.options.getOrElse(1) { "" },
            optC = q.options.getOrElse(2) { "" },
            optD = q.options.getOrElse(3) { "" },
            correctIndex = q.correctIndex.coerceIn(0, 3),
            explanation = q.explanation
        )
    }
}

@Composable
fun McqExamBuilderScreen(
    defaultTerm: AcademicTerm,
    subChapters: List<SubChapter> = emptyList(),
    defaultSubChapterId: String = "",
    initialExam: Exam? = null,
    onDismiss: () -> Unit,
    onSave: (term: AcademicTerm, subChapterId: String, title: String, description: String, durationMinutes: Int, questions: List<McqQuestion>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val isEdit = initialExam != null
    var selectedTerm by remember(initialExam?.id) {
        mutableStateOf(initialExam?.academicTerm ?: defaultTerm)
    }
    var selectedSubChapterId by remember(initialExam?.id, defaultSubChapterId) {
        mutableStateOf(initialExam?.subChapterId ?: defaultSubChapterId)
    }
    val termSubChapters = remember(subChapters, selectedTerm) {
        subChapters.filter { it.academicTerm == selectedTerm }
    }
    var title by remember(initialExam?.id) { mutableStateOf(initialExam?.title.orEmpty()) }
    var description by remember(initialExam?.id) { mutableStateOf(initialExam?.description.orEmpty()) }
    var duration by remember(initialExam?.id) {
        mutableStateOf((initialExam?.durationMinutes ?: 15).toString())
    }

    val drafts = remember(initialExam?.id) {
        val seeded = initialExam?.questions?.map { DraftMcqItem.from(it) }.orEmpty()
        mutableStateListOf<DraftMcqItem>().apply {
            if (seeded.isNotEmpty()) addAll(seeded) else add(DraftMcqItem())
        }
    }
    var expandedUid by remember(initialExam?.id) { mutableStateOf(drafts.firstOrNull()?.uid) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    val durInt = duration.toIntOrNull()?.coerceIn(1, 300) ?: 15
    val validCount = drafts.count { it.isValid() }
    val canSave = title.trim().length >= 2 && drafts.isNotEmpty() && drafts.all { it.isValid() }

    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.widthIn(max = 820.dp).fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("exam_builder_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close exam builder")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEdit) "Edit MCQ Exam" else "New MCQ Exam",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$validCount of ${drafts.size} question${if (drafts.size == 1) "" else "s"} ready (max $MAX_EXAM_QUESTIONS)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            if (title.trim().length < 2) {
                                validationMessage = "Enter an exam title (at least 2 characters)."
                            } else if (drafts.isEmpty()) {
                                validationMessage = "Add at least one MCQ question."
                            } else {
                                val badIdx = drafts.indexOfFirst { !it.isValid() }
                                if (badIdx >= 0) {
                                    expandedUid = drafts[badIdx].uid
                                    validationMessage = "Question ${badIdx + 1} needs a prompt and Options A & B."
                                } else {
                                    validationMessage = null
                                    onSave(
                                        selectedTerm,
                                        selectedSubChapterId,
                                        title.trim(),
                                        description.trim(),
                                        durInt,
                                        drafts.map { it.toMcqQuestion() }
                                    )
                                }
                            }
                        },
                        enabled = drafts.isNotEmpty(),
                        modifier = Modifier.padding(end = 8.dp).heightIn(min = 48.dp).testTag("exam_builder_save")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEdit) "Update" else "Publish")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    item(key = "exam_meta") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text("Exam Settings", style = MaterialTheme.typography.titleMedium)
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
                                    onValueChange = { title = it; validationMessage = null },
                                    label = { Text("Exam title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("exam_title_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = description,
                                        onValueChange = { description = it },
                                        label = { Text("Description (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = duration,
                                        onValueChange = { duration = it.filter(Char::isDigit).take(3) },
                                        label = { Text("Min") },
                                        singleLine = true,
                                        modifier = Modifier.width(88.dp)
                                    )
                                }
                                validationMessage?.let { msg ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "questions_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Questions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = if (canSave) EmeraldSuccessContainer else MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${drafts.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canSave) EmeraldSuccess else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            FilledTonalButton(
                                enabled = drafts.size < MAX_EXAM_QUESTIONS,
                                onClick = {
                                    val newItem = DraftMcqItem()
                                    drafts.add(newItem)
                                    expandedUid = newItem.uid
                                    validationMessage = null
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("exam_add_question_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Question")
                            }
                        }
                    }

                    itemsIndexed(drafts, key = { _, item -> item.uid }) { idx, item ->
                        val isExpanded = expandedUid == item.uid
                        McqQuestionEditorCard(
                            index = idx,
                            total = drafts.size,
                            item = item,
                            expanded = isExpanded,
                            canDelete = drafts.size > 1,
                            canDuplicate = drafts.size < MAX_EXAM_QUESTIONS,
                            onToggleExpand = { expandedUid = if (isExpanded) null else item.uid },
                            onUpdate = { updated ->
                                drafts[idx] = updated
                                validationMessage = null
                            },
                            onMoveUp = {
                                if (idx > 0) {
                                    val moved = drafts.removeAt(idx)
                                    drafts.add(idx - 1, moved)
                                }
                            },
                            onMoveDown = {
                                if (idx < drafts.lastIndex) {
                                    val moved = drafts.removeAt(idx)
                                    drafts.add(idx + 1, moved)
                                }
                            },
                            onDuplicate = {
                                val copy = item.copy(uid = UUID.randomUUID().toString())
                                drafts.add(idx + 1, copy)
                                expandedUid = copy.uid
                            },
                            onDelete = {
                                drafts.removeAt(idx)
                                if (expandedUid == item.uid) {
                                    expandedUid = drafts.getOrNull(idx.coerceAtMost(drafts.lastIndex))?.uid
                                }
                            }
                        )
                    }

                    item(key = "bottom_spacer") { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun McqQuestionEditorCard(
    index: Int,
    total: Int,
    item: DraftMcqItem,
    expanded: Boolean,
    canDelete: Boolean,
    canDuplicate: Boolean,
    onToggleExpand: () -> Unit,
    onUpdate: (DraftMcqItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val valid = item.isValid()
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary
            else if (valid) MaterialTheme.colorScheme.outlineVariant
            else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = if (valid) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Q${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (valid) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item.prompt.ifBlank { "Untitled question" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse question" else "Expand question"
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onMoveUp, enabled = index > 0) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move question up", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onMoveDown, enabled = index < total - 1) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move question down", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDuplicate, enabled = canDuplicate) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate question", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onToggleExpand) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit question", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.weight(1f))
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete question",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    OutlinedTextField(
                        value = item.prompt,
                        onValueChange = { onUpdate(item.copy(prompt = it)) },
                        label = { Text("Question prompt") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("mcq_prompt_input_$index")
                    )
                    OutlinedTextField(
                        value = item.optA,
                        onValueChange = { onUpdate(item.copy(optA = it)) },
                        label = { Text("Option A *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = item.optB,
                        onValueChange = { onUpdate(item.copy(optB = it)) },
                        label = { Text("Option B *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = item.optC,
                        onValueChange = { onUpdate(item.copy(optC = it)) },
                        label = { Text("Option C (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = item.optD,
                        onValueChange = { onUpdate(item.copy(optD = it)) },
                        label = { Text("Option D (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Correct answer",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("A", "B", "C", "D").forEachIndexed { optIdx, label ->
                            FilterChip(
                                selected = item.correctIndex == optIdx,
                                onClick = { onUpdate(item.copy(correctIndex = optIdx)) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = item.explanation,
                        onValueChange = { onUpdate(item.copy(explanation = it)) },
                        label = { Text("Explanation (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
