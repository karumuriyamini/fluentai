package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.DateUtils
import com.example.data.GrammarCheckRecord
import com.example.data.GrammarCheckResult
import com.example.data.LoadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FluentCard
import com.example.ui.components.FluentTopBar
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun GrammarCheckerScreen(
    grammarState: LoadState<GrammarCheckResult>,
    historyState: LoadState<List<GrammarCheckRecord>>,
    onCheckGrammar: (String) -> Unit,
    onClearResult: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    val history = (historyState as? LoadState.Success)?.data ?: emptyList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "Grammar Checker",
            subtitle = "Instant corrections & explanations",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FluentCard {
                    Text(
                        text = "Enter your English sentence",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                "Example: She don't like going to office yesterday.",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grammar_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GradientPrimaryButton(
                            text = "Check Grammar",
                            isLoading = grammarState is LoadState.Loading,
                            onClick = { onCheckGrammar(inputText) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Spellcheck,
                                    contentDescription = null,
                                    tint = TextWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("check_grammar_button")
                        )
                        OutlinedButton(
                            onClick = {
                                inputText = ""
                                onClearResult()
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NavyBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("clear_grammar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }

            if (grammarState is LoadState.Error) {
                item {
                    ErrorBanner(
                        message = grammarState.message,
                        onRetry = if (inputText.isNotBlank()) ({ onCheckGrammar(inputText) }) else null
                    )
                }
            }

            if (grammarState is LoadState.Success) {
                val res = grammarState.data
                item {
                    GrammarResultCard(result = res)
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Checks",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextWhite,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(history, key = { it.id.ifBlank { it.originalText.hashCode().toString() } }) { item ->
                    FluentCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (item.mistakesCount == 0L) "Perfect" else "${item.mistakesCount} fix${if (item.mistakesCount == 1L) "" else "es"}",
                                color = if (item.mistakesCount == 0L) EmeraldSuccess else PurpleAccent,
                                backgroundColor = if (item.mistakesCount == 0L) EmeraldSurface else NavySurfaceElevated
                            )
                            Text(
                                text = DateUtils.formatShortDateTime(item.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = item.originalText,
                            style = MaterialTheme.typography.bodySmall,
                            color = CoralError
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.correctedText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldSuccess
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun GrammarResultCard(result: GrammarCheckResult) {
    FluentCard(
        containerColor = NavySurface,
        borderColor = PurpleAccent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircleOutline,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Comparison",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite
                )
            }
            StatusPill(
                text = if (result.mistakesCount == 0) "No mistakes" else "${result.mistakesCount} mistake${if (result.mistakesCount == 1) "" else "s"}",
                color = if (result.mistakesCount == 0) EmeraldSuccess else PurpleAccent,
                backgroundColor = if (result.mistakesCount == 0) EmeraldSurface else NavySurfaceElevated
            )
        }

        Spacer(Modifier.height(12.dp))

        // Original
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CoralSurface,
            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "ORIGINAL",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CoralError
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = result.originalText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextWhite
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Corrected
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldSurface,
            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "CORRECTED",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldSuccess
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = result.correctedText,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = TextWhite
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Explanation",
            style = MaterialTheme.typography.titleSmall,
            color = PurpleAccent
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = result.explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
    }
}
