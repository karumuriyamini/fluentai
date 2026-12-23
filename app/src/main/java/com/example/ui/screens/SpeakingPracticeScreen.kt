package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.LoadState
import com.example.data.SpeakingFeedbackResult
import com.example.data.SpeakingTopics
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FluentCard
import com.example.ui.components.FluentTopBar
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.CyanSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.util.Locale

@Composable
fun SpeakingPracticeScreen(
    selectedTopicIndex: Int,
    speakingState: LoadState<SpeakingFeedbackResult>,
    onSelectTopic: (Int) -> Unit,
    onNextTopic: () -> Unit,
    onEvaluateSpeaking: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var transcript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var speechError by remember { mutableStateOf<String?>(null) }

    val speechAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    val recognizer = remember(speechAvailable) {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                speechError = null
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                speechError = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Please speak clearly and try again."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network error during speech recognition. Check your internet."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required for speaking practice."
                    SpeechRecognizer.ERROR_AUDIO ->
                        "Audio recording error. Please try again or type your sentence below."
                    else -> "Speech recognition unavailable right now. You can type your response below."
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    transcript = matches.first()
                    speechError = null
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!partial.isNullOrEmpty()) {
                    transcript = partial.first()
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            recognizer?.destroy()
        }
    }

    val startListening = {
        if (recognizer != null) {
            speechError = null
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toString())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your answer in English")
            }
            recognizer.startListening(intent)
        } else {
            speechError = "Speech recognition service is not available on this device. You can type your response below."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening()
        } else {
            speechError = "Microphone permission was denied. Enable it in Settings or type your response below."
        }
    }

    val topic = SpeakingTopics.dailyTopics[selectedTopicIndex]
    val pulse by rememberInfiniteTransition(label = "micPulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "Speaking Practice",
            subtitle = "Speech-to-text & AI feedback",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Daily Topic Card
            item {
                FluentCard(borderColor = CyanInfo.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill("Today's Topic", CyanInfo, CyanSurface)
                        IconButton(
                            onClick = {
                                transcript = ""
                                speechError = null
                                onNextTopic()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Next topic",
                                tint = CyanInfo,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = topic,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextWhite
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(SpeakingTopics.dailyTopics) { idx, _ ->
                            val active = idx == selectedTopicIndex
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) PurplePrimary else NavyBackground,
                                border = BorderStroke(1.dp, if (active) PurpleAccent else NavyBorder),
                                modifier = Modifier.clickable {
                                    transcript = ""
                                    speechError = null
                                    onSelectTopic(idx)
                                }
                            ) {
                                Text(
                                    text = "Topic ${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) TextWhite else TextMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Mic Interaction Area
            item {
                FluentCard(
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .scale(if (isListening) pulse else 1f)
                                .clip(CircleShape)
                                .background(
                                    if (isListening) Brush.radialGradient(listOf(CyanInfo.copy(alpha = 0.35f), NavyBackground))
                                    else Brush.radialGradient(listOf(PurplePrimary.copy(alpha = 0.25f), NavyBackground))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isListening) Brush.linearGradient(listOf(CyanInfo, PurplePrimary))
                                        else Brush.linearGradient(listOf(PurplePrimary, PurpleAccent))
                                    )
                                    .clickable {
                                        if (isListening) {
                                            recognizer?.stopListening()
                                            isListening = false
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) startListening()
                                            else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                    .testTag("mic_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = stringResource(
                                        if (isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                                    ),
                                    tint = TextWhite,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isListening) "Listening… Tap to stop" else "Tap the microphone to speak",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isListening) CyanInfo else TextWhite,
                            textAlign = TextAlign.Center
                        )
                        if (!speechAvailable) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Voice recognition unavailable on this device. Type your spoken answer below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (speechError != null) {
                item {
                    ErrorBanner(message = speechError!!, onDismiss = { speechError = null })
                }
            }

            // Recognized Speech Field
            item {
                FluentCard {
                    Text(
                        text = "Recognized Speech",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = transcript,
                        onValueChange = { transcript = it },
                        placeholder = {
                            Text(
                                "Your spoken words will appear here…",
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
                            .testTag("speaking_transcript_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    GradientPrimaryButton(
                        text = "Get AI Feedback",
                        isLoading = speakingState is LoadState.Loading,
                        onClick = { onEvaluateSpeaking(transcript) },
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
                            .testTag("evaluate_speaking_button")
                    )
                }
            }

            if (speakingState is LoadState.Error) {
                item {
                    ErrorBanner(message = speakingState.message)
                }
            }

            if (speakingState is LoadState.Success) {
                val fb = speakingState.data
                item {
                    FluentCard(borderColor = EmeraldSuccess.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Coach Feedback",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            StatusPill(
                                text = "Score: ${fb.score}/100",
                                color = EmeraldSuccess,
                                backgroundColor = EmeraldSurface
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = fb.feedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PurpleTintSurface,
                            border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "SMOOTHER WAY TO SAY IT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PurpleAccent
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = fb.improvedSentence,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = TextWhite
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
