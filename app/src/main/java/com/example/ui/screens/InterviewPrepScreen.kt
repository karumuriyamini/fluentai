package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.InterviewSessionRecord
import com.example.data.LoadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FluentCard
import com.example.ui.components.FluentTopBar
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.components.SuccessBanner
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

private val suggestedRoles = listOf(
    "Java Developer",
    "Python Developer",
    "HR",
    "Software Tester"
)

@Composable
fun InterviewPrepScreen(
    sessionsState: LoadState<List<InterviewSessionRecord>>,
    isGenerating: Boolean,
    evaluatingSessionId: String?,
    errorMessage: String?,
    successMessage: String?,
    onGenerateQuestions: (String) -> Unit,
    onSubmitAnswer: (InterviewSessionRecord, String) -> Unit,
    onDismissMessages: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roleInput by remember { mutableStateOf("") }
    val sessions = (sessionsState as? LoadState.Success)?.data ?: emptyList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "Interview Preparation",
            subtitle = "Personal role-based questions & coaching",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FluentCard(borderColor = AmberWarning.copy(alpha = 0.35f)) {
                    Text(
                        text = "Target Job Role",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = roleInput,
                        onValueChange = { roleInput = it },
                        placeholder = {
                            Text(
                                "e.g., Java Developer, HR, Software Tester",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.WorkOutline,
                                contentDescription = null,
                                tint = AmberWarning
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PurplePrimary,
                            unfocusedBorderColor = NavyBorder,
                            focusedContainerColor = NavyBackground,
                            unfocusedContainerColor = NavyBackground,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            cursorColor = PurpleAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("interview_role_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(suggestedRoles) { role ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (roleInput.equals(role, ignoreCase = true)) PurpleTintSurface else NavyBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (roleInput.equals(role, ignoreCase = true)) PurpleAccent else NavyBorder
                                ),
                                modifier = Modifier.clickable { roleInput = role }
                            ) {
                                Text(
                                    text = role,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (roleInput.equals(role, ignoreCase = true)) PurpleAccent else TextMuted,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientPrimaryButton(
                        text = "Generate Questions",
                        isLoading = isGenerating,
                        onClick = { onGenerateQuestions(roleInput) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = TextWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_questions_button")
                    )
                }
            }

            if (errorMessage != null) {
                item { ErrorBanner(message = errorMessage, onDismiss = onDismissMessages) }
            }
            if (successMessage != null) {
                item { SuccessBanner(message = successMessage, onDismiss = onDismissMessages) }
            }

            when (sessionsState) {
                is LoadState.Loading -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = PurpleAccent)
                        }
                    }
                }
                is LoadState.Error -> {
                    item { ErrorBanner(message = sessionsState.message) }
                }
                else -> {
                    if (sessions.isEmpty()) {
                        item {
                            FluentCard(contentPadding = PaddingValues(24.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkOutline,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "No interview sets yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Enter a role above to generate custom questions and practice answers privately.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "Your Saved Questions (${sessions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(sessions, key = { it.id.ifBlank { it.question.hashCode().toString() } }) { session ->
                            InterviewQuestionCard(
                                session = session,
                                isEvaluating = evaluatingSessionId == session.id,
                                onSubmitAnswer = { ans -> onSubmitAnswer(session, ans) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun InterviewQuestionCard(
    session: InterviewSessionRecord,
    isEvaluating: Boolean,
    onSubmitAnswer: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var userAnswer by remember(session.id) { mutableStateOf(session.userAnswer.orEmpty()) }

    FluentCard(
        borderColor = if (session.score != null) EmeraldSuccess.copy(alpha = 0.4f) else NavyBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(session.jobRole, AmberWarning, AmberSurface)
                    if (session.score != null) {
                        StatusPill("${session.score}/100", EmeraldSuccess, EmeraldSurface)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = session.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavySurfaceElevated,
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "SAMPLE ANSWER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PurpleAccent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = session.sampleAnswer,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextWhite
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = session.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Practice Your Answer",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = userAnswer,
                    onValueChange = { userAnswer = it },
                    placeholder = {
                        Text(
                            "Write how you would answer this in an interview…",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = NavyBorder,
                        focusedContainerColor = NavyBackground,
                        unfocusedContainerColor = NavyBackground,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        cursorColor = PurpleAccent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GradientPrimaryButton(
                    text = "Evaluate My Answer",
                    isLoading = isEvaluating,
                    onClick = { onSubmitAnswer(userAnswer) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!session.aiFeedback.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldSurface,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "AI FEEDBACK${if (session.score != null) " · ${session.score}/100" else ""}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSuccess
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = session.aiFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextWhite
                            )
                        }
                    }
                }
            }
        }
    }
}
