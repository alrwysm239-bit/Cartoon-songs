package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.Category
import com.example.data.model.QuizBadge
import com.example.data.model.QuizProgress
import com.example.data.model.Song
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

private data class QuizQuestion(
    val target: Song,
    val options: List<Song>,
    val categoryName: String,
    val clueText: String,
)

private fun buildQuestion(songs: List<Song>, categories: Map<String, Category>, excludeId: String?): QuizQuestion? {
    if (songs.size < 2) return null
    val pool = songs.filterNot { it.id == excludeId }.ifEmpty { songs }
    val target = pool.random()
    val distractors = songs.filter { it.id != target.id }.shuffled().take(3)
    val options = (listOf(target) + distractors).shuffled()
    val catName = categories[target.categoryId]?.name.orEmpty()
    val keywordsHint = target.keywordsList.take(3).joinToString(" • ")
    val clueText = when {
        keywordsHint.isNotBlank() && catName.isNotBlank() -> "$catName — $keywordsHint"
        keywordsHint.isNotBlank() -> keywordsHint
        catName.isNotBlank() -> catName
        else -> target.durationFormatted
    }
    return QuizQuestion(
        target = target,
        options = options,
        categoryName = catName,
        clueText = clueText,
    )
}

@Composable
fun GuessNasheedScreen(
    songs: List<Song>,
    categories: List<Category>,
    quizProgress: QuizProgress,
    onBack: () -> Unit,
    onAnswerRecorded: (Boolean) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var roundKey by remember { mutableIntStateOf(0) }
    var lastTargetId by remember { mutableStateOf<String?>(null) }
    var selectedSongId by remember { mutableStateOf<String?>(null) }

    val question = remember(roundKey, songs) {
        buildQuestion(songs, categoryMap, lastTargetId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    top = 10.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 20.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("quiz_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = colors.textPrimary,
                    )
                }
                Text(
                    text = strings.quizTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (colors.isDark) colors.yellow else NavyDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

        // Points & Streak Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = colors.cardBackground,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.yellow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = NavyDeep)
                    }
                    Column {
                        Text(
                            text = formatLocalizedDigits(quizProgress.totalPoints.toString(), strings.language),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.yellow,
                        )
                        Text(
                            text = strings.quizScoreLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = colors.cardBackground,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.turquoise),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = NavyDeep)
                    }
                    Column {
                        Text(
                            text = formatLocalizedDigits(quizProgress.currentStreak.toString(), strings.language),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.turquoise,
                        )
                        Text(
                            text = strings.quizStreakLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }

        // Badges Strip
        Text(
            text = strings.quizBadgesTitle,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuizBadge.entries.forEach { badge ->
                val earned = badge.id in quizProgress.earnedBadges
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (earned) colors.purple else colors.cardBackground,
                    modifier = Modifier.alpha(if (earned) 1f else 0.55f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = if (earned) Icons.Rounded.EmojiEvents else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (earned) colors.yellow else colors.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) badge.titleAr else badge.titleEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (earned) Color.White else colors.textSecondary,
                        )
                        Text(
                            text = if (strings.language == AppLanguage.AR) badge.descAr else badge.descEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (earned) Color.White.copy(alpha = 0.85f) else colors.textSecondary,
                        )
                    }
                }
            }
        }

        if (question == null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.cardBackground,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "يلزم وجود نشيدين على الأقل لبدء المسابقة"
                    } else {
                        "At least 2 published nasheeds are needed to play"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp),
                )
            }
        } else {

        // Clue Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.cardBackground,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.cardElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = question.target.effectiveThumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (selectedSongId != null) 0.95f else 0.22f),
                    )
                    if (selectedSongId == null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(colors.yellow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HelpOutline,
                                    contentDescription = null,
                                    tint = NavyDeep,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (strings.language == AppLanguage.AR) "ما اسم هذا النشيد؟" else "Which Nasheed is this?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.turquoise.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "التلميح: ${question.clueText}"
                        } else {
                            "Clue: ${question.clueText}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.turquoise,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                // Options
                val optionColors = listOf(colors.turquoise, colors.yellow, colors.pink, colors.purple)
                question.options.forEachIndexed { idx, option ->
                    val isAnswered = selectedSongId != null
                    val isSelected = selectedSongId == option.id
                    val isCorrectOption = option.id == question.target.id

                    val cardColor = when {
                        !isAnswered -> colors.cardElevated
                        isCorrectOption -> colors.turquoise.copy(alpha = 0.28f)
                        isSelected -> colors.pink.copy(alpha = 0.28f)
                        else -> colors.cardElevated.copy(alpha = 0.5f)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isAnswered) {
                                selectedSongId = option.id
                                onAnswerRecorded(option.id == question.target.id)
                            }
                            .testTag("quiz_option_$idx"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(optionColors[idx % optionColors.size]),
                                )
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                            }
                            if (isAnswered && isCorrectOption) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.turquoise,
                                )
                            }
                        }
                    }
                }

                if (selectedSongId != null) {
                    val wasCorrect = selectedSongId == question.target.id
                    Text(
                        text = if (wasCorrect) {
                            "${strings.quizCorrect} (+10)"
                        } else {
                            "${strings.quizWrong} ${question.target.title}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (wasCorrect) colors.turquoise else colors.pink,
                        textAlign = TextAlign.Center,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onPlaySong(question.target, songs) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.yellow)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (strings.language == AppLanguage.AR) "تشغيل" else "Play",
                                color = colors.yellow,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                lastTargetId = question.target.id
                                selectedSongId = null
                                roundKey += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quiz_next_btn"),
                        ) {
                            Text(
                                text = strings.quizNextQuestion,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
