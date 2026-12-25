package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ai.BoardEvaluationResult
import com.example.ai.DoubtChatMessage
import com.example.ai.IntelAiViewModel
import com.example.ai.PaperCheckUiState
import com.example.data.model.MissionThemeMode
import com.example.data.model.SubjectCode
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalProgressBar
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMissionTheme
import java.util.Locale

@Composable
fun AiHubScreen(
    aiViewModel: IntelAiViewModel,
    onAwardXp: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val themeMode = LocalMissionTheme.current
    val aiName = if (themeMode == MissionThemeMode.SPACE_MISSION) "ASTRA-X" else "ORACLE-X"
    var activeSegment by remember { mutableIntStateOf(0) } // 0 = Doubt Solver, 1 = Board Paper Checker

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(
            code = "AI SUITE // ONLINE GEMINI LOGIC",
            title = if (activeSegment == 0) "$aiName Doubt Solver" else "Strict SSC Board Checker",
            trailingBadge = if (activeSegment == 0) "[$aiName]" else "[EXAMINER]",
            badgeColor = cs.primary
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = activeSegment == 0,
                onClick = { activeSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = cs.primaryContainer,
                    activeContentColor = cs.primary,
                    inactiveContainerColor = cs.surface,
                    inactiveContentColor = cs.onSurfaceVariant
                ),
                modifier = Modifier.testTag("ai_tab_doubt")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(aiName, style = MaterialTheme.typography.labelMedium)
            }
            SegmentedButton(
                selected = activeSegment == 1,
                onClick = { activeSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = cs.primaryContainer,
                    activeContentColor = cs.primary,
                    inactiveContainerColor = cs.surface,
                    inactiveContentColor = cs.onSurfaceVariant
                ),
                modifier = Modifier.testTag("ai_tab_checker")
            ) {
                Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PAPER CHECK", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (activeSegment == 0) {
            DoubtSolverPane(
                aiViewModel = aiViewModel,
                aiName = aiName,
                themeMode = themeMode,
                onAwardXp = onAwardXp,
                modifier = Modifier.weight(1f)
            )
        } else {
            BoardPaperCheckerPane(
                aiViewModel = aiViewModel,
                onAwardXp = onAwardXp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DoubtSolverPane(
    aiViewModel: IntelAiViewModel,
    aiName: String,
    themeMode: MissionThemeMode,
    onAwardXp: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val isLoading by aiViewModel.isChatLoading.collectAsStateWithLifecycle()
    val subject by aiViewModel.selectedSubject.collectAsStateWithLifecycle()
    val attachedUri by aiViewModel.chatAttachedUri.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val pickProblemImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) aiViewModel.setChatAttachment(uri)
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Subject selector + clear button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SubjectCode.entries.forEach { subj ->
                    FilterChip(
                        selected = subject == subj,
                        onClick = { aiViewModel.setChatSubject(subj) },
                        label = { Text(subj.shortLabel, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.secondaryContainer,
                            selectedLabelColor = cs.secondary,
                            containerColor = cs.surface,
                            labelColor = cs.onSurfaceVariant
                        )
                    )
                }
            }
            IconButton(onClick = { aiViewModel.clearChat() }) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear chat", tint = cs.onSurfaceVariant)
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(msg = msg, aiName = aiName)
            }
        }

        // Attached image chip
        attachedUri?.let { uri ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cs.primaryContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Attached doubt photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Problem image attached", style = MaterialTheme.typography.labelSmall, color = cs.primary, modifier = Modifier.weight(1f))
                    IconButton(onClick = { aiViewModel.setChatAttachment(null) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove image", tint = cs.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Composer row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    pickProblemImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("doubt_attach_image_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Attach question image", tint = cs.secondary)
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask $aiName any SSC doubt...", style = MaterialTheme.typography.bodySmall) },
                maxLines = 3,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedContainerColor = cs.surface,
                    unfocusedContainerColor = cs.surface,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("doubt_prompt_input")
            )

            IconButton(
                onClick = {
                    val text = input
                    input = ""
                    aiViewModel.sendDoubt(context, text, themeMode) { xp ->
                        onAwardXp(xp, "[$aiName] +$xp XP for solving a doubt!")
                    }
                },
                enabled = !isLoading && (input.isNotBlank() || attachedUri != null),
                modifier = Modifier.testTag("doubt_send_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = cs.primary)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send doubt", tint = cs.primary)
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: DoubtChatMessage, aiName: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f),
            shape = RoundedCornerShape(10.dp),
            color = when {
                msg.isError -> cs.errorContainer
                msg.isUser -> cs.primaryContainer
                else -> cs.surface
            },
            border = BorderStroke(
                1.dp,
                when {
                    msg.isError -> cs.error.copy(alpha = 0.6f)
                    msg.isUser -> cs.primary.copy(alpha = 0.55f)
                    else -> cs.outline
                }
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = if (msg.isUser) "YOU" else aiName,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        msg.isError -> cs.error
                        msg.isUser -> cs.primary
                        else -> cs.secondary
                    }
                )
                if (msg.hasImage) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text("[IMAGE ATTACHED]", style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg.text.ifBlank { "Thinking..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.isError) cs.error else cs.onSurface
                )
            }
        }
    }
}

@Composable
private fun BoardPaperCheckerPane(
    aiViewModel: IntelAiViewModel,
    onAwardXp: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val subject by aiViewModel.checkerSubject.collectAsStateWithLifecycle()
    val totalMarks by aiViewModel.checkerTotalMarks.collectAsStateWithLifecycle()
    val questionUris by aiViewModel.questionUris.collectAsStateWithLifecycle()
    val answerUris by aiViewModel.answerUris.collectAsStateWithLifecycle()
    val checkState by aiViewModel.paperCheckState.collectAsStateWithLifecycle()

    var extraNote by remember { mutableStateOf("") }

    val questionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) aiViewModel.addQuestionUris(uris)
    }

    val answerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) aiViewModel.addAnswerUris(uris)
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Configuration Card
        item {
            TacticalCard(borderColor = cs.outline) {
                Text("SUBJECT & MARKING SCHEME", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectCode.entries.filter { it != SubjectCode.PRACTICAL }.forEach { subj ->
                        FilterChip(
                            selected = subject == subj,
                            onClick = { aiViewModel.setCheckerSubject(subj) },
                            label = { Text(subj.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.primary
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 40, 80).forEach { m ->
                        FilterChip(
                            selected = totalMarks == m,
                            onClick = { aiViewModel.setCheckerTotalMarks(m) },
                            label = { Text("${m}M", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.secondaryContainer,
                                selectedLabelColor = cs.secondary
                            )
                        )
                    }
                }
            }
        }

        // Question Paper Attachment Card
        item {
            AttachmentSlotCard(
                title = "Question Paper Images (Optional · max 4)",
                subtitle = "Attach photos of the question paper for exact mark mapping",
                uris = questionUris,
                buttonLabel = "ATTACH QN PAPER",
                accent = cs.primary,
                onAdd = {
                    questionPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemove = { aiViewModel.removeQuestionUri(it) }
            )
        }

        // Answer Sheet Attachment Card
        item {
            AttachmentSlotCard(
                title = "Answer Sheet Images (Required · max 6)",
                subtitle = "Attach clear photos of your handwritten answer sheets",
                uris = answerUris,
                buttonLabel = "ATTACH ANSWERS",
                accent = cs.secondary,
                onAdd = {
                    answerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemove = { aiViewModel.removeAnswerUri(it) }
            )
        }

        // Extra note + Evaluate button
        item {
            OutlinedTextField(
                value = extraNote,
                onValueChange = { extraNote = it },
                label = { Text("Optional focus (e.g., 'Check Q.2 diagrams strictly')") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedContainerColor = cs.surface,
                    unfocusedContainerColor = cs.surface,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    aiViewModel.evaluatePaper(context, extraNote) { xp ->
                        onAwardXp(xp, "[PAPER AUDITED] +$xp XP earned!")
                    }
                },
                enabled = checkState !is PaperCheckUiState.Checking && answerUris.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("evaluate_paper_button")
            ) {
                if (checkState is PaperCheckUiState.Checking) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = cs.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CHECKING STRICTLY...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("EVALUATE BOARD PAPER", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Evaluation Result
        when (val state = checkState) {
            is PaperCheckUiState.Error -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = cs.errorContainer,
                        border = BorderStroke(1.dp, cs.error)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = cs.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(state.message, style = MaterialTheme.typography.bodySmall, color = cs.error)
                        }
                    }
                }
            }
            is PaperCheckUiState.Success -> {
                item { EvaluationResultCards(state.result) }
            }
            else -> {}
        }
    }
}

@Composable
private fun AttachmentSlotCard(
    title: String,
    subtitle: String,
    uris: List<Uri>,
    buttonLabel: String,
    accent: androidx.compose.ui.graphics.Color,
    onAdd: () -> Unit,
    onRemove: (Uri) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    TacticalCard(borderColor = if (uris.isNotEmpty()) accent.copy(alpha = 0.6f) else cs.outline) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Icon(Icons.Default.Description, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        if (uris.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uris.forEachIndexed { idx, uri ->
                    Box(modifier = Modifier.size(72.dp)) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Page ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .clickable { onRemove(uri) },
                            shape = RoundedCornerShape(10.dp),
                            color = cs.error
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove page", tint = cs.onError, modifier = Modifier.size(16.dp).padding(2.dp))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onAdd,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Image, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(buttonLabel, style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

@Composable
private fun EvaluationResultCards(result: BoardEvaluationResult) {
    val cs = MaterialTheme.colorScheme
    val scoreColor = when {
        result.percentage >= 80 -> cs.secondary
        result.percentage >= 55 -> cs.primary
        else -> cs.error
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Master Score Header
        TacticalCard(borderColor = scoreColor) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("STRICT BOARD SCORE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", result.marksAwarded)} / ${String.format(Locale.US, "%.0f", result.totalMarks)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = scoreColor
                    )
                }
                StatusBadge(
                    text = "${result.percentage}% · ${result.gradeVerdict}",
                    accentColor = scoreColor,
                    containerColor = scoreColor.copy(alpha = 0.16f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            TacticalProgressBar(progress = result.percentage / 100f, color = scoreColor)
            Spacer(modifier = Modifier.height(8.dp))
            Text(result.examinerSummary, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
        }

        // Presentation Audit
        if (result.presentationAudit.isNotEmpty()) {
            TacticalCard(borderColor = cs.outline) {
                Text("PRESENTATION & FORMAT AUDIT", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                Spacer(modifier = Modifier.height(6.dp))
                result.presentationAudit.forEach { item ->
                    Row(modifier = Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(14.dp).padding(top = 2.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(item, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    }
                }
            }
        }

        // Question-by-Question Marks Breakdown
        result.questionEvaluations.forEach { q ->
            val qColor = when (q.status.uppercase()) {
                "FULL" -> cs.secondary
                "PARTIAL" -> cs.primary
                else -> cs.error
            }
            TacticalCard(borderColor = qColor.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(q.qNumber, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    StatusBadge(
                        text = "${String.format(Locale.US, "%.1f", q.awarded)}/${String.format(Locale.US, "%.1f", q.maxMarks)} · ${q.status}",
                        accentColor = qColor,
                        containerColor = qColor.copy(alpha = 0.16f)
                    )
                }
                if (q.missingKeywords.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("DEDUCTION / MISSING: ${q.missingKeywords}", style = MaterialTheme.typography.bodySmall, color = cs.error)
                }
                if (q.correction.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("BOARD FIX: ${q.correction}", style = MaterialTheme.typography.bodySmall, color = cs.secondary)
                }
            }
        }

        // Top Fixes
        if (result.topFixes.isNotEmpty()) {
            TacticalCard(borderColor = cs.primary.copy(alpha = 0.55f)) {
                Text("TOP RECOVERY FIXES", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                Spacer(modifier = Modifier.height(6.dp))
                result.topFixes.forEachIndexed { idx, fix ->
                    Text("${idx + 1}. $fix", style = MaterialTheme.typography.bodySmall, color = cs.onSurface, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }
    }
}
