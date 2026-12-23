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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LoadState
import com.example.data.UserProfile
import com.example.ui.components.FluentLogoBadge
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.CyanSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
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

data class DashboardFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val iconBg: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun DashboardScreen(
    displayName: String,
    profileState: LoadState<UserProfile?>,
    onOpenChat: () -> Unit,
    onOpenGrammar: () -> Unit,
    onOpenSpeaking: () -> Unit,
    onOpenInterview: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? LoadState.Success)?.data
    val firstName = (profile?.displayName ?: displayName).substringBefore(" ").ifBlank { "Learner" }
    val sessions = profile?.totalSessions ?: 0L
    val words = profile?.vocabularyLearned ?: 0L

    val features = listOf(
        DashboardFeature(
            id = "chat",
            title = "AI English Chat",
            subtitle = "Chat with Telugu help",
            icon = Icons.Rounded.ChatBubbleOutline,
            accent = PurpleAccent,
            iconBg = PurpleTintSurface,
            testTag = "card_ai_chat",
            onClick = onOpenChat
        ),
        DashboardFeature(
            id = "grammar",
            title = "Grammar Checker",
            subtitle = "Fix sentences fast",
            icon = Icons.Rounded.Spellcheck,
            accent = EmeraldSuccess,
            iconBg = EmeraldSurface,
            testTag = "card_grammar_checker",
            onClick = onOpenGrammar
        ),
        DashboardFeature(
            id = "speaking",
            title = "Speaking Practice",
            subtitle = "Mic & live feedback",
            icon = Icons.Rounded.Mic,
            accent = CyanInfo,
            iconBg = CyanSurface,
            testTag = "card_speaking_practice",
            onClick = onOpenSpeaking
        ),
        DashboardFeature(
            id = "interview",
            title = "Interview Preparation",
            subtitle = "Role-based Q&A",
            icon = Icons.Rounded.WorkOutline,
            accent = AmberWarning,
            iconBg = AmberSurface,
            testTag = "card_interview_prep",
            onClick = onOpenInterview
        ),
        DashboardFeature(
            id = "vocab",
            title = "Daily Vocabulary",
            subtitle = "5 words + Telugu",
            icon = Icons.Rounded.MenuBook,
            accent = PinkAccent,
            iconBg = PinkSurface,
            testTag = "card_daily_vocab",
            onClick = onOpenVocabulary
        ),
        DashboardFeature(
            id = "progress",
            title = "My Progress",
            subtitle = "Stats & weekly chart",
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            accent = Color(0xFF818CF8),
            iconBg = Color(0xFF1D224C),
            testTag = "card_my_progress",
            onClick = onOpenProgress
        )
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hello, $firstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Ready to practice English today?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    FluentLogoBadge(size = 44.dp)
                }
            }

            // Quick Progress Summary Banner
            item(span = { GridItemSpan(2) }) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, PurpleAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF281F5B), Color(0xFF182042))
                            )
                        )
                        .clickable { onOpenProgress() }
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(PurplePrimary.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = PurpleAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Coaching Snapshot",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$sessions sessions · $words words learned",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PurplePrimary
                        ) {
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Section Title
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "Learning Studio",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextWhite,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 6 Feature Cards
            items(features, key = { it.id }) { feature ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = NavySurface,
                    border = BorderStroke(1.dp, NavyBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(NavySurfaceElevated.copy(alpha = 0.7f), NavySurface)
                            )
                        )
                        .clickable { feature.onClick() }
                        .testTag(feature.testTag)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(feature.iconBg)
                                .border(1.dp, feature.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = feature.icon,
                                contentDescription = feature.title,
                                tint = feature.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = feature.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = feature.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
