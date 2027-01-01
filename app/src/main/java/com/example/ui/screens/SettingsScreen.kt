package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.Category
import com.example.data.model.DailyWatchEntry
import com.example.data.model.FontScaleLevel
import com.example.data.model.Song
import com.example.ui.AppUpdateUiState
import com.example.ui.components.SuggestNasheedDialog
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    updateState: AppUpdateUiState,
    categories: List<Category>,
    publishedSongs: List<Song>,
    weeklyWatchHistory: List<DailyWatchEntry>,
    isSupabaseConfigured: Boolean,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetColorTheme: (AppColorTheme) -> Unit = {},
    onSetLanguage: (AppLanguage) -> Unit,
    onSetFontScale: (FontScaleLevel) -> Unit,
    onSetDailyLimitMinutes: (Int) -> Unit,
    onSetBedtime: (Boolean, Int, Int) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onToggleHiddenCategory: (String) -> Unit,
    onToggleHiddenSong: (String) -> Unit,
    onResetTodayWatchTime: () -> Unit,
    onClearHistory: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onShareApp: () -> Unit = {},
    onSubmitSuggestion: (String, String) -> Unit = { _, _ -> },
    onOpenAdmin: () -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showBedtimeDialog by remember { mutableStateOf(false) }
    var showHideContentDialog by remember { mutableStateOf(false) }
    var showSuggestDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (colors.isDark) colors.yellow else NavyDeep,
                    )
                    Text(
                        text = strings.settingsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            item {
                SettingsSectionHeader(
                    title = strings.generalSectionTitle,
                    accentColor = colors.turquoise,
                )
            }

            // Language Switcher
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = colors.purple,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.languageTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetLanguage(lang) },
                                    label = {
                                        Text(
                                            text = lang.label,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.purple,
                                        selectedLabelColor = Color.White,
                                        containerColor = colors.cardElevated,
                                        labelColor = colors.textSecondary,
                                    ),
                                    border = null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("lang_chip_${lang.name}"),
                                )
                            }
                        }
                    }
                }
            }

            // Theme Toggle: Dark / Light
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (settings.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = colors.yellow,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.darkMode,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = if (settings.isDarkTheme) strings.darkModeSubtitle else strings.lightModeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = settings.isDarkTheme,
                            onCheckedChange = onSetDarkTheme,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyDeep,
                                checkedTrackColor = colors.yellow,
                            ),
                            modifier = Modifier.testTag("theme_switch"),
                        )
                    }
                }
            }

            // UI Color Theme Palette Picker
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = colors.pink,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.colorThemeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppColorTheme.entries.forEach { theme ->
                                val selected = settings.colorTheme == theme
                                val primaryColor = parseHexColor(theme.primaryHex, colors.navyBackground)
                                val accentColor = parseHexColor(theme.accentHex, colors.yellow)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) colors.cardElevated else colors.cardElevated.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(
                                            width = if (selected) 2.dp else 0.dp,
                                            color = if (selected) colors.yellow else Color.Transparent,
                                            shape = RoundedCornerShape(16.dp),
                                        )
                                        .clickable { onSetColorTheme(theme) }
                                        .testTag("color_theme_${theme.name}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(primaryColor)
                                                .border(2.dp, accentColor, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) theme.labelAr else theme.labelEn,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Font Size
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.FormatSize,
                                contentDescription = null,
                                tint = colors.turquoise,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.fontSizeTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FontScaleLevel.entries.forEach { level ->
                                val selected = settings.fontScaleLevel == level
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetFontScale(level) },
                                    label = {
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) level.labelAr else level.labelEn,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.turquoise,
                                        selectedLabelColor = NavyDeep,
                                        containerColor = colors.cardElevated,
                                        labelColor = colors.textSecondary,
                                    ),
                                    border = null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("font_chip_${level.name}"),
                                )
                            }
                        }
                    }
                }
            }

            // Auto-Play Next Toggle
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesomeMotion,
                                contentDescription = null,
                                tint = colors.turquoise,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.autoPlayNext,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = if (strings.language == AppLanguage.AR) {
                                        "الانتقال التلقائي للنشيد التالي عند انتهاء التشغيل"
                                    } else {
                                        "Automatically play next nasheed in queue"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = settings.autoPlayNext,
                            onCheckedChange = onSetAutoPlayNext,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyDeep,
                                checkedTrackColor = colors.turquoise,
                            ),
                            modifier = Modifier.testTag("autoplay_switch"),
                        )
                    }
                }
            }

            // Parents Section (normal accessible section in Settings)
            item {
                SettingsSectionHeader(
                    title = strings.parentsSectionTitle,
                    accentColor = colors.pink,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            // Daily Watch Limit
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = colors.pink,
                                    modifier = Modifier.size(24.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = strings.dailyLimitTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                    )
                                    val watchedMins = settings.watchedSecondsToday / 60
                                    Text(
                                        text = if (strings.language == AppLanguage.AR) {
                                            "مشاهدة اليوم: ${formatLocalizedDigits(watchedMins.toString(), strings.language)} دقيقة"
                                        } else {
                                            "Watched today: $watchedMins min"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            if (settings.watchedSecondsToday > 0) {
                                TextButton(onClick = onResetTodayWatchTime) {
                                    Text(
                                        text = if (strings.language == AppLanguage.AR) "تصفير" else "Reset",
                                        color = colors.yellow,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        val limits = listOf(0, 15, 30, 45, 60)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            limits.forEach { mins ->
                                val selected = settings.dailyLimitMinutes == mins
                                val label = if (mins == 0) {
                                    if (strings.language == AppLanguage.AR) "مفتوح" else "Open"
                                } else {
                                    if (strings.language == AppLanguage.AR) {
                                        "${formatLocalizedDigits(mins.toString(), strings.language)}د"
                                    } else {
                                        "${mins}m"
                                    }
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetDailyLimitMinutes(mins) },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.pink,
                                        selectedLabelColor = Color.White,
                                        containerColor = colors.cardElevated,
                                        labelColor = colors.textSecondary,
                                    ),
                                    border = null,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bedtime Schedule
            item {
                val timeFormatted = "%02d:%02d".format(settings.bedtimeHour, settings.bedtimeMinute)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showBedtimeDialog = true }
                        .testTag("settings_bedtime_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = colors.yellow,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${strings.bedtimeTitle} (${formatLocalizedDigits(timeFormatted, strings.language)})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = strings.bedtimeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = settings.bedtimeEnabled,
                            onCheckedChange = { enabled ->
                                onSetBedtime(enabled, settings.bedtimeHour, settings.bedtimeMinute)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyDeep,
                                checkedTrackColor = colors.yellow,
                            ),
                            modifier = Modifier.testTag("bedtime_switch"),
                        )
                    }
                }
            }

            // Hide Categories or Nasheeds
            item {
                val hiddenCount = settings.hiddenCategoryIds.size + settings.hiddenSongIds.size
                SettingsActionCard(
                    icon = Icons.Rounded.VisibilityOff,
                    iconTint = colors.purple,
                    title = strings.hideContentTitle,
                    subtitle = if (hiddenCount > 0) {
                        if (strings.language == AppLanguage.AR) {
                            "عناصر مخفية حالياً: ${formatLocalizedDigits(hiddenCount.toString(), strings.language)}"
                        } else {
                            "Currently hidden items: $hiddenCount"
                        }
                    } else {
                        strings.hideContentSubtitle
                    },
                    onClick = { showHideContentDialog = true },
                    testTag = "settings_hide_content_btn",
                )
            }

            // Weekly Watch Report
            item {
                WeeklyWatchReportCard(
                    weeklyHistory = weeklyWatchHistory,
                    todaySeconds = settings.watchedSecondsToday,
                    language = strings.language,
                )
            }

            item {
                SettingsSectionHeader(
                    title = if (strings.language == AppLanguage.AR) "البيانات والإدارة" else "Data & Management",
                    accentColor = colors.yellow,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            // Clear History
            item {
                SettingsActionCard(
                    icon = Icons.Rounded.DeleteSweep,
                    iconTint = colors.pink,
                    title = strings.clearHistoryTitle,
                    subtitle = if (strings.language == AppLanguage.AR) {
                        "إزالة قائمة الأناشيد التي تم الاستماع إليها مؤخراً"
                    } else {
                        "Clear recently listened nasheeds history"
                    },
                    onClick = { showClearConfirm = true },
                    testTag = "settings_clear_history_btn",
                )
            }

            // Privacy Policy
            item {
                SettingsActionCard(
                    icon = Icons.Rounded.PrivacyTip,
                    iconTint = colors.turquoise,
                    title = strings.privacyPolicyTitle,
                    subtitle = if (strings.language == AppLanguage.AR) {
                        "بيانات محلية آمنة للأطفال وحماية الخصوصية"
                    } else {
                        "Kid-safe local storage and zero personal tracking"
                    },
                    onClick = { showPrivacyDialog = true },
                    testTag = "settings_privacy_btn",
                )
            }

            // Suggest a Nasheed
            item {
                SettingsActionCard(
                    icon = Icons.Rounded.Lightbulb,
                    iconTint = colors.yellow,
                    title = strings.suggestNasheedTitle,
                    subtitle = strings.suggestNasheedSubtitle,
                    onClick = { showSuggestDialog = true },
                    testTag = "settings_suggest_btn",
                )
            }

            // Share App
            item {
                SettingsActionCard(
                    icon = Icons.Rounded.Share,
                    iconTint = colors.purple,
                    title = strings.shareAppTitle,
                    subtitle = strings.shareAppSubtitle,
                    onClick = onShareApp,
                    testTag = "settings_share_app_btn",
                )
            }

            // About App
            item {
                SettingsActionCard(
                    icon = Icons.Rounded.Info,
                    iconTint = colors.yellow,
                    title = strings.aboutAppTitle,
                    subtitle = "${strings.appTitle} • v${formatLocalizedDigits(BuildConfig.VERSION_NAME, strings.language)}",
                    onClick = { showAboutDialog = true },
                    testTag = "settings_about_btn",
                )
            }

            // Check for Updates
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = !updateState.isChecking, onClick = onCheckForUpdates)
                        .testTag("settings_check_update_btn"),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = colors.turquoise,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.checkUpdateTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            val updateSubtitle = updateState.settingsStatusMessage
                                ?: if (strings.language == AppLanguage.AR) {
                                    "الإصدار الحالي: ${formatLocalizedDigits(BuildConfig.VERSION_NAME, strings.language)}"
                                } else {
                                    "Current version: ${BuildConfig.VERSION_NAME}"
                                }
                            Text(
                                text = updateSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        if (updateState.isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = colors.turquoise,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            // Admin Panel Entry (/admin)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenAdmin)
                        .testTag("settings_open_admin_btn"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.yellow,
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = NavyDeep,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.adminPanelTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep,
                                )
                                Text(
                                    text = if (isSupabaseConfigured) {
                                        if (strings.language == AppLanguage.AR) {
                                            "إدارة الأقسام والأناشيد والإعلانات والبلاغات عبر Supabase"
                                        } else {
                                            "Manage categories, nasheeds, announcements & reports"
                                        }
                                    } else {
                                        if (strings.language == AppLanguage.AR) {
                                            "يتطلب إعداد مفاتيح Supabase لتسجيل دخول الأدمن"
                                        } else {
                                            "Requires Supabase keys for admin login"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NavyDeep.copy(alpha = 0.8f),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = strings.adminPanelTitle,
                            tint = NavyDeep,
                        )
                    }
                }
            }
        }
    }

    if (showBedtimeDialog) {
        var enabled by remember { mutableStateOf(settings.bedtimeEnabled) }
        var hour by remember { mutableIntStateOf(settings.bedtimeHour) }
        var minute by remember { mutableIntStateOf(settings.bedtimeMinute) }

        AlertDialog(
            onDismissRequest = { showBedtimeDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.bedtimeTitle, color = colors.yellow) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "تفعيل وقت النوم" else "Enable bedtime",
                            color = colors.textPrimary,
                        )
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TimeStepperColumn(
                            label = if (strings.language == AppLanguage.AR) "الساعة" else "Hour",
                            valueText = formatLocalizedDigits("%02d".format(hour), strings.language),
                            onIncrement = { hour = (hour + 1) % 24 },
                            onDecrement = { hour = (hour + 23) % 24 },
                        )
                        Text(
                            text = ":",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.yellow,
                        )
                        TimeStepperColumn(
                            label = if (strings.language == AppLanguage.AR) "الدقيقة" else "Min",
                            valueText = formatLocalizedDigits("%02d".format(minute), strings.language),
                            onIncrement = { minute = (minute + 15) % 60 },
                            onDecrement = { minute = (minute + 45) % 60 },
                        )
                    }
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "يستمر الإيقاف التلقائي حتى الساعة ٦:٠٠ صباحاً ما لم يقم الوالدان بالتمديد."
                        } else {
                            "Playback stays paused until 06:00 AM unless unlocked by parents."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetBedtime(enabled, hour, minute)
                        showBedtimeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBedtimeDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
    }

    if (showHideContentDialog) {
        AlertDialog(
            onDismissRequest = { showHideContentDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.hideContentTitle, color = colors.purple) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) "الأقسام:" else "Categories:",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.yellow,
                    )
                    categories.forEach { cat ->
                        val isHidden = cat.id in settings.hiddenCategoryIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleHiddenCategory(cat.id) }
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = !isHidden,
                                onCheckedChange = { onToggleHiddenCategory(cat.id) },
                            )
                            Text(
                                text = cat.name,
                                color = if (isHidden) colors.textSecondary else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (strings.language == AppLanguage.AR) "الأناشيد:" else "Nasheeds:",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.turquoise,
                    )
                    publishedSongs.forEach { song ->
                        val isHidden = song.id in settings.hiddenSongIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleHiddenSong(song.id) }
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = !isHidden,
                                onCheckedChange = { onToggleHiddenSong(song.id) },
                            )
                            Text(
                                text = song.title,
                                color = if (isHidden) colors.textSecondary else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHideContentDialog = false }) {
                    Text(strings.close, color = colors.yellow, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.clearHistoryTitle, color = colors.pink) },
            text = {
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "هل تريد مسح سجل الاستماع الأخير بالكامل؟"
                    } else {
                        "Clear all recently played history?"
                    },
                    color = colors.textPrimary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.pink, contentColor = Color.White),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) "مسح" else "Clear",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.privacyPolicyTitle, color = colors.turquoise) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "• التطبيق موجه للأطفال والآباء ولا يجمع أي بيانات شخصية أو مواقع جغرافية.\n" +
                                "• تُحفظ المفضلة وقوائم التشغيل وسجل الاستماع وملف الطفل محلياً على جهازك فقط.\n" +
                                "• يتم تشغيل المرئيات عبر مشغل يوتيوب الرسمي (IFrame Player API) دون تنزيل أو تشغيل بالخلفية.\n" +
                                "• لا يطلب التطبيق أذونات حساسة، ويوفر ضوابط للوالدين في الإعدادات، كما تبقى لوحة التحكم محمية بتسجيل دخول المشرف."
                        } else {
                            "• Kid-safe and parent-controlled: zero personal data or location tracking.\n" +
                                "• Favorites, playlists, kid profile, quiz points, and watch history stay on your device.\n" +
                                "• Videos play strictly through the official YouTube IFrame Player API with no downloading or background playback.\n" +
                                "• No sensitive permissions required; parent controls live in Settings and admin controls require authenticated Supabase access."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(strings.close, color = colors.yellow, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.aboutAppTitle, color = colors.yellow) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "أناشيد الكرتون بدون موسيقى\n\n" +
                                "منصة منتقاة بعناية لتقديم أناشيد الكرتون الخالية من الموسيقى للأطفال، مع ضوابط أبوية للحد اليومي ووقت النوم ومؤقت النوم.\n\n" +
                                "تُعرض المقاطع عبر مشغل يوتيوب الرسمي مع الحفاظ على حقوق الناشرين وعدم استخدام أي شعارات أو شخصيات مملوكة للقنوات."
                        } else {
                            "Cartoon Nasheeds (Music-Free)\n\n" +
                                "A curated, kid-friendly platform for music-free nasheeds with daily watch limits, bedtime controls, sleep timer, and interactive quizzes.\n\n" +
                                "All videos stream via the official YouTube IFrame Player API without copyrighted channel logos or characters."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(strings.close, color = colors.yellow, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showSuggestDialog) {
        SuggestNasheedDialog(
            onDismiss = { showSuggestDialog = false },
            onSubmit = onSubmitSuggestion,
        )
    }
}

@Composable
private fun WeeklyWatchReportCard(
    weeklyHistory: List<DailyWatchEntry>,
    todaySeconds: Int,
    language: AppLanguage,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current

    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayLabelFormatter = remember(language) {
        SimpleDateFormat("EEE", if (language == AppLanguage.AR) Locale("ar") else Locale.US)
    }

    val last7Days = remember(weeklyHistory, todaySeconds, language) {
        val historyMap = weeklyHistory.associate { it.date to it.seconds }
        val cal = Calendar.getInstance()
        val todayStr = dateFormatter.format(cal.time)
        (6 downTo 0).map { daysAgo ->
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val dateKey = dateFormatter.format(c.time)
            val sec = if (dateKey == todayStr) {
                maxOf(todaySeconds, historyMap[dateKey] ?: 0)
            } else {
                historyMap[dateKey] ?: 0
            }
            Triple(dayLabelFormatter.format(c.time), sec / 60, dateKey == todayStr)
        }
    }

    val totalMinutes = last7Days.sumOf { it.second }
    val maxMinutes = last7Days.maxOfOrNull { it.second }.let { (it ?: 0).coerceAtLeast(10) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_watch_report_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = colors.turquoise,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = strings.weeklyReportTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = strings.weeklyReportSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.turquoise.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = if (language == AppLanguage.AR) {
                            "${formatLocalizedDigits(totalMinutes.toString(), language)} د"
                        } else {
                            "${totalMinutes}m"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.turquoise,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                last7Days.forEach { (dayLabel, mins, isToday) ->
                    val fraction = (mins.toFloat() / maxMinutes.toFloat()).coerceIn(0.08f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Text(
                            text = formatLocalizedDigits(mins.toString(), language),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) colors.yellow else colors.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height((72 * fraction).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(if (isToday) colors.yellow else colors.turquoise),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) colors.yellow else colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    valueText: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    val colors = LocalAppColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        IconButton(onClick = onIncrement) {
            Icon(Icons.Rounded.Add, contentDescription = "+", tint = colors.turquoise)
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.cardElevated,
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleLarge,
                color = colors.yellow,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
        IconButton(onClick = onDecrement) {
            Icon(Icons.Rounded.Remove, contentDescription = "-", tint = colors.pink)
        }
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 8.dp, height = 20.dp)
                .clip(RoundedCornerShape(50))
                .background(accentColor),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor,
        )
    }
}

