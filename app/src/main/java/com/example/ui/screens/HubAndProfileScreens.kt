package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LoadState
import com.example.data.UserProfile
import com.example.ui.components.FluentCard
import com.example.ui.components.FluentTopBar
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.CyanSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun PracticeHubScreen(
    onOpenChat: () -> Unit,
    onOpenGrammar: () -> Unit,
    onOpenSpeaking: () -> Unit,
    onOpenInterview: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "Practice",
            subtitle = "Choose a coaching session"
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PracticeRowCard(
                    title = "AI English Chat",
                    description = "Have natural conversations with optional Telugu help.",
                    icon = Icons.Rounded.ChatBubbleOutline,
                    accent = PurpleAccent,
                    iconBg = PurpleTintSurface,
                    onClick = onOpenChat
                )
            }
            item {
                PracticeRowCard(
                    title = "Grammar Checker",
                    description = "Check sentences, compare before & after, and learn why.",
                    icon = Icons.Rounded.Spellcheck,
                    accent = EmeraldSuccess,
                    iconBg = EmeraldSurface,
                    onClick = onOpenGrammar
                )
            }
            item {
                PracticeRowCard(
                    title = "Speaking Practice",
                    description = "Practice speaking aloud with speech-to-text feedback.",
                    icon = Icons.Rounded.Mic,
                    accent = CyanInfo,
                    iconBg = CyanSurface,
                    onClick = onOpenSpeaking
                )
            }
            item {
                PracticeRowCard(
                    title = "Interview Preparation",
                    description = "Generate job-specific questions and refine your answers.",
                    icon = Icons.Rounded.WorkOutline,
                    accent = AmberWarning,
                    iconBg = AmberSurface,
                    onClick = onOpenInterview
                )
            }
        }
    }
}

@Composable
private fun PracticeRowCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    iconBg: Color,
    onClick: () -> Unit
) {
    FluentCard(
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg)
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                Spacer(Modifier.height(2.dp))
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                contentDescription = null,
                tint = TextMuted
            )
        }
    }
}

@Composable
fun ProfileScreen(
    displayName: String,
    email: String?,
    photoUrl: String?,
    profileState: LoadState<UserProfile?>,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? LoadState.Success)?.data
    val shownName = (profile?.displayName ?: displayName).ifBlank { "FluentAI Learner" }
    val initial = shownName.firstOrNull()?.uppercaseChar()?.toString() ?: "F"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "Profile",
            subtitle = "Your personal FluentAI account"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                FluentCard(contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = shownName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, PurpleAccent, CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(PurpleTintSurface)
                                    .border(2.dp, PurpleAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = PurpleAccent
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shownName,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextWhite
                            )
                            if (!email.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            item {
                FluentCard {
                    Text(
                        text = "Personal Totals",
                        style = MaterialTheme.typography.titleSmall,
                        color = PurpleAccent
                    )
                    Spacer(Modifier.height(12.dp))
                    ProfileStatRow("Practice Sessions", (profile?.totalSessions ?: 0L).toString())
                    ProfileStatRow("Grammar Checks", (profile?.grammarCorrections ?: 0L).toString())
                    ProfileStatRow("Words Learned", (profile?.vocabularyLearned ?: 0L).toString())
                    ProfileStatRow("Speaking Sessions", (profile?.speakingSessions ?: 0L).toString())
                    ProfileStatRow("Interview Questions", (profile?.interviewSessions ?: 0L).toString())
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldSurface.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "All your chats, interview answers, vocabulary, and progress are stored privately under your Google account only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextWhite
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = TextWhite)
    }
}
