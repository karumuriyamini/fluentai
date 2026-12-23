package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogRecord
import com.example.data.DateUtils
import com.example.data.LoadState
import com.example.data.SpeakingSessionRecord
import com.example.data.UserProfile
import com.example.ui.components.FluentCard
import com.example.ui.components.FluentTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanInfo
import com.example.ui.theme.CyanSurface
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PinkSurface
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleTintSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun ProgressScreen(
    profileState: LoadState<UserProfile?>,
    activityLogsState: LoadState<List<ActivityLogRecord>>,
    speakingHistoryState: LoadState<List<SpeakingSessionRecord>>,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? LoadState.Success)?.data
    val logs = (activityLogsState as? LoadState.Success)?.data ?: emptyList()
    val speakingHistory = (speakingHistoryState as? LoadState.Success)?.data ?: emptyList()

    val logByDate = logs.associateBy { it.dateKey }
    val weekData = DateUtils.lastSevenDayKeys().map { (key, label) ->
        label to (logByDate[key]?.sessionsCount?.toInt() ?: 0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NavyBackground)
    ) {
        FluentTopBar(
            title = "My Progress",
            subtitle = "Your personal learning analytics",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 2x2 Stat Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            label = "Practice Sessions",
                            value = (profile?.totalSessions ?: 0L).toString(),
                            icon = Icons.Rounded.AutoAwesome,
                            accent = PurpleAccent,
                            iconBg = PurpleTintSurface,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            label = "Grammar Checks",
                            value = (profile?.grammarCorrections ?: 0L).toString(),
                            icon = Icons.Rounded.Spellcheck,
                            accent = EmeraldSuccess,
                            iconBg = EmeraldSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            label = "Words Learned",
                            value = (profile?.vocabularyLearned ?: 0L).toString(),
                            icon = Icons.Rounded.MenuBook,
                            accent = PinkAccent,
                            iconBg = PinkSurface,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            label = "Speaking Practice",
                            value = (profile?.speakingSessions ?: 0L).toString(),
                            icon = Icons.Rounded.Mic,
                            accent = CyanInfo,
                            iconBg = CyanSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Weekly Progress Chart
            item {
                FluentCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Weekly Progress",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextWhite
                        )
                        StatusPill(
                            text = "${weekData.sumOf { it.second }} this week",
                            color = PurpleAccent,
                            backgroundColor = PurpleTintSurface
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    WeeklyBarChart(
                        data = weekData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                    )
                }
            }

            // Speaking Practice History
            item {
                Text(
                    text = "Speaking Practice History",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (speakingHistory.isEmpty()) {
                item {
                    FluentCard(contentPadding = PaddingValues(20.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = CyanInfo,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "No speaking sessions yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextWhite
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Complete a speaking practice exercise to see your scores and feedback here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(speakingHistory, key = { it.id.ifBlank { it.transcript.hashCode().toString() } }) { session ->
                    FluentCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("${session.score}/100", CyanInfo, CyanSurface)
                            Text(
                                text = DateUtils.formatShortDateTime(session.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = session.topic,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextWhite
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "\"${session.transcript}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    FluentCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg)
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = TextWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
private fun WeeklyBarChart(
    data: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val maxVal = (data.maxOfOrNull { it.second } ?: 1).coerceAtLeast(4)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp)
        ) {
            val barCount = data.size
            if (barCount == 0) return@Canvas
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.48f).coerceAtMost(32.dp.toPx())
            val chartHeight = size.height - 20.dp.toPx()

            // Subtle baseline
            drawLine(
                color = NavyBorder,
                start = Offset(0f, chartHeight),
                end = Offset(size.width, chartHeight),
                strokeWidth = 2f
            )

            data.forEachIndexed { idx, (_, value) ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val left = centerX - barWidth / 2f

                // Track bar
                drawRoundRect(
                    color = NavySurfaceElevated,
                    topLeft = Offset(left, 6.dp.toPx()),
                    size = Size(barWidth, chartHeight - 6.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )

                // Value bar
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barHeight = if (value == 0) 0f else (ratio * (chartHeight - 6.dp.toPx())).coerceAtLeast(10.dp.toPx())
                if (barHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(PurpleAccent, PurplePrimary)),
                        topLeft = Offset(left, chartHeight - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            data.forEach { (label, count) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (count > 0) TextWhite else TextMuted
                    )
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (count > 0) PurpleAccent else TextMuted.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
