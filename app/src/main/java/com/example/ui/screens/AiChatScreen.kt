package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessageRecord
import com.example.data.DateUtils
import com.example.data.LoadState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FluentTopBar
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

private val quickPrompts = listOf(
    "Help me introduce myself",
    "Practice ordering coffee",
    "Explain 'present perfect' in Telugu",
    "Correct: I am going office daily"
)

@Composable
fun AiChatScreen(
    messagesState: LoadState<List<ChatMessageRecord>>,
    isSending: Boolean,
    streamingReply: String,
    errorMessage: String?,
    onSendMessage: (String, Boolean) -> Unit,
    onClearError: () -> Unit,
    onClearChat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var teluguHelpEnabled by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages = (messagesState as? LoadState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size, streamingReply.length, isSending) {
        val target = messages.size + (if (isSending) 1 else 0)
        if (target > 0) {
            listState.animateScrollToItem(target - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
            .imePadding()
    ) {
        FluentTopBar(
            title = "AI English Chat",
            subtitle = "Simple English · Telugu on request",
            onBack = onBack,
            actions = {
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear chat",
                            tint = TextMuted
                        )
                    }
                }
            }
        )

        // Telugu explanation toggle pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = teluguHelpEnabled,
                onClick = { teluguHelpEnabled = !teluguHelpEnabled },
                label = {
                    Text(
                        text = if (teluguHelpEnabled) "Telugu help ON" else "Include Telugu help",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NavySurface,
                    labelColor = TextMuted,
                    iconColor = TextMuted,
                    selectedContainerColor = PurpleTintSurface,
                    selectedLabelColor = PurpleAccent,
                    selectedLeadingIconColor = PurpleAccent
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = teluguHelpEnabled,
                    borderColor = NavyBorder,
                    selectedBorderColor = PurpleAccent.copy(alpha = 0.6f)
                ),
                modifier = Modifier.testTag("telugu_toggle_chip")
            )
        }

        AnimatedVisibility(visible = errorMessage != null) {
            if (errorMessage != null) {
                ErrorBanner(
                    message = errorMessage,
                    onDismiss = onClearError,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Chat Message Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is LoadState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PurpleAccent)
                    }
                }
                is LoadState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorBanner(message = messagesState.message)
                    }
                }
                else -> {
                    if (messages.isEmpty() && !isSending) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(PurpleTintSurface)
                                    .border(1.dp, PurpleAccent.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = PurpleAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Hi! Let's practice English.",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextWhite
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Ask anything in simple English or request Telugu explanations anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                            Spacer(Modifier.height(18.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                items(quickPrompts) { prompt ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = NavySurface,
                                        border = BorderStroke(1.dp, NavyBorder),
                                        modifier = Modifier.clickable {
                                            onSendMessage(prompt, teluguHelpEnabled || prompt.contains("Telugu"))
                                        }
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextWhite,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages, key = { it.id.ifBlank { "${it.sender}_${it.text.hashCode()}" } }) { msg ->
                                ChatBubble(
                                    text = msg.text,
                                    isUser = msg.sender == "USER",
                                    timestamp = DateUtils.formatShortTime(msg.createdAt)
                                )
                            }
                            if (isSending) {
                                item(key = "streaming_ai") {
                                    if (streamingReply.isNotEmpty()) {
                                        ChatBubble(
                                            text = streamingReply,
                                            isUser = false,
                                            timestamp = "Typing…"
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                                                color = NavySurface,
                                                border = BorderStroke(1.dp, NavyBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = PurpleAccent
                                                    )
                                                    Text(
                                                        text = "Coach is thinking…",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Message Composer Bar
        Surface(
            color = NavySurface,
            border = BorderStroke(1.dp, NavyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (teluguHelpEnabled) "Type in English or ask in Telugu…" else "Type a message…",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurplePrimary,
                        unfocusedBorderColor = NavyBorder,
                        focusedContainerColor = NavyBackground,
                        unfocusedContainerColor = NavyBackground,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        cursorColor = PurpleAccent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isSending) {
                                onSendMessage(inputText, teluguHelpEnabled)
                                inputText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input")
                )
                Spacer(Modifier.width(8.dp))
                val canSend = inputText.isNotBlank() && !isSending
                IconButton(
                    onClick = {
                        if (canSend) {
                            onSendMessage(inputText, teluguHelpEnabled)
                            inputText = ""
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) Brush.linearGradient(listOf(PurplePrimary, PurpleAccent))
                                else Brush.linearGradient(listOf(NavySurfaceElevated, NavySurfaceElevated))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (canSend) TextWhite else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = NavySurface,
            title = { Text("Clear conversation?", color = TextWhite) },
            text = { Text("This deletes your saved chat messages from your account.", color = TextMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearChat()
                    }
                ) { Text("Clear", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    timestamp: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    if (isUser) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                    else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                )
                .background(
                    if (isUser) Brush.linearGradient(listOf(PurplePrimary, Color(0xFF6B4CF5)))
                    else Brush.linearGradient(listOf(NavySurfaceElevated, NavySurface))
                )
                .then(
                    if (!isUser) Modifier.border(
                        1.dp,
                        NavyBorder,
                        RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                    ) else Modifier
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextWhite
            )
        }
        if (timestamp.isNotBlank()) {
            Text(
                text = timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}
