package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyVocabRecord
import com.example.data.DateUtils
import com.example.data.LoadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FluentCard
import com.example.ui.components.FluentTopBar
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PinkSurface
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun VocabularyScreen(
    dateKey: String,
    vocabState: LoadState<DailyVocabRecord?>,
    isGenerating: Boolean,
    errorMessage: String?,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGenerateDay: () -> Unit,
    onToggleLearned: (DailyVocabRecord, String) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val record = (vocabState as? LoadState.Success)?.data
    val learnedCount = record?.learnedWords?.size ?: 0
    val progress = if (record != null && record.words.isNotEmpty()) {
        learnedCount.toFloat() / record.words.size.toFloat()
    } else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "Daily Vocabulary",
            subtitle = "5 English words with Telugu meanings",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Day Navigation Card
            item {
                FluentCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onPreviousDay,
                            modifier = Modifier.testTag("vocab_prev_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                                contentDescription = stringResource(R.string.cd_prev_day),
                                tint = PurpleAccent
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatDisplayDate(dateKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Text(
                                text = "$learnedCount of 5 learned",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (learnedCount == 5) EmeraldSuccess else TextMuted
                            )
                        }
                        IconButton(
                            onClick = onNextDay,
                            modifier = Modifier.testTag("vocab_next_day")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                contentDescription = stringResource(R.string.cd_next_day),
                                tint = PurpleAccent
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (learnedCount == 5) EmeraldSuccess else PurplePrimary,
                        trackColor = NavyBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            if (errorMessage != null) {
                item {
                    ErrorBanner(message = errorMessage, onRetry = onGenerateDay)
                }
            }

            when (vocabState) {
                is LoadState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PurpleAccent)
                        }
                    }
                }
                is LoadState.Error -> {
                    item {
                        ErrorBanner(message = vocabState.message)
                    }
                }
                else -> {
                    if (record == null) {
                        item {
                            FluentCard(
                                contentPadding = PaddingValues(24.dp),
                                borderColor = PinkAccent.copy(alpha = 0.35f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = PinkAccent,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Generate today's 5 words",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Get 5 practical English words with Telugu meanings and simple examples saved privately for this day.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    GradientPrimaryButton(
                                        text = "Load 5 Daily Words",
                                        isLoading = isGenerating,
                                        onClick = onGenerateDay,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("generate_vocab_button")
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(record.words, key = { idx, w -> "${record.dateKey}_${idx}_${w.word}" }) { idx, wordItem ->
                            val isLearned = record.learnedWords.contains(wordItem.word)
                            FluentCard(
                                borderColor = if (isLearned) EmeraldSuccess.copy(alpha = 0.5f) else NavyBorder,
                                containerColor = if (isLearned) EmeraldSurface.copy(alpha = 0.45f) else NavySurface
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. ${wordItem.word}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextWhite
                                            )
                                            if (wordItem.partOfSpeech.isNotBlank()) {
                                                StatusPill(wordItem.partOfSpeech, PinkAccent, PinkSurface)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Translate,
                                                contentDescription = null,
                                                tint = PurpleAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = wordItem.teluguMeaning,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                                color = PurpleAccent
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = NavyBackground,
                                            border = BorderStroke(1.dp, NavyBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "\"${wordItem.example}\"",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextMuted,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isLearned) EmeraldSurface else PurpleTintSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isLearned) EmeraldSuccess.copy(alpha = 0.5f) else PurpleAccent.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleLearned(record, wordItem.word) }
                                        .testTag("vocab_learn_toggle_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isLearned) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isLearned) EmeraldSuccess else PurpleAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isLearned) "Learned" else "Mark as Learned",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isLearned) EmeraldSuccess else PurpleAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
