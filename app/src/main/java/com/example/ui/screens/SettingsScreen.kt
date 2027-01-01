package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppSettings
import com.example.data.model.FontScaleLevel
import com.example.data.model.toArabicDigits
import com.example.ui.AppUpdateUiState
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep

@Composable
fun SettingsScreen(
    settings: AppSettings,
    updateState: AppUpdateUiState,
    isSupabaseConfigured: Boolean,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetFontScale: (FontScaleLevel) -> Unit,
    onSetDailyLimitMinutes: (Int) -> Unit,
    onResetTodayWatchTime: () -> Unit,
    onClearHistory: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenAdmin: () -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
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
                    text = "الإعدادات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (colors.isDark) colors.yellow else NavyDeep,
                )
                Text(
                    text = "تحكم الوالدين والمظهر والخصوصية",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        // Theme Toggle: الوضع الليلي / الفاتح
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (settings.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = colors.yellow,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "الوضع الليلي",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (settings.isDarkTheme) "ليلي كحلي مريح للعين" else "نهاري فاتح",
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
                            text = "حجم الخط",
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
                                        text = level.labelAr,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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
                                    .testTag("font_chip_${level.name}"),
                            )
                        }
                    }
                }
            }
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = colors.pink,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "الحد اليومي للمشاهدة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                val watchedMins = settings.watchedSecondsToday / 60
                                Text(
                                    text = "مشاهدة اليوم: ${toArabicDigits(watchedMins.toString())} دقيقة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                        if (settings.watchedSecondsToday > 0) {
                            TextButton(onClick = onResetTodayWatchTime) {
                                Text("تصفير", color = colors.yellow, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val limits = listOf(0, 15, 30, 45, 60)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        limits.forEach { mins ->
                            val selected = settings.dailyLimitMinutes == mins
                            val label = if (mins == 0) "مفتوح" else "${toArabicDigits(mins.toString())}د"
                            FilterChip(
                                selected = selected,
                                onClick = { onSetDailyLimitMinutes(mins) },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.pink,
                                    selectedLabelColor = Color.White,
                                    containerColor = colors.cardElevated,
                                    labelColor = colors.textSecondary,
                                ),
                                border = null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Clear History
        item {
            SettingsActionCard(
                icon = Icons.Rounded.DeleteSweep,
                iconTint = colors.pink,
                title = "مسح سجل الاستماع",
                subtitle = "إزالة قائمة الأناشيد التي تم الاستماع إليها مؤخراً",
                onClick = { showClearConfirm = true },
                testTag = "settings_clear_history_btn",
            )
        }

        // Privacy Policy
        item {
            SettingsActionCard(
                icon = Icons.Rounded.PrivacyTip,
                iconTint = colors.turquoise,
                title = "سياسة الخصوصية",
                subtitle = "بيانات محلية آمنة للأطفال وحماية الخصوصية",
                onClick = { showPrivacyDialog = true },
                testTag = "settings_privacy_btn",
            )
        }

        // About App
        item {
            SettingsActionCard(
                icon = Icons.Rounded.Info,
                iconTint = colors.yellow,
                title = "عن التطبيق",
                subtitle = "أناشيد الكرتون بدون موسيقى • الإصدار ${toArabicDigits(BuildConfig.VERSION_NAME)}",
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
                            text = "البحث عن تحديث",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        val updateSubtitle = updateState.settingsStatusMessage
                            ?: "الإصدار الحالي: ${toArabicDigits(BuildConfig.VERSION_NAME)}"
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = NavyDeep,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "لوحة التحكم (/admin)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep,
                            )
                            Text(
                                text = if (isSupabaseConfigured) {
                                    "إدارة الأقسام والأناشيد والبلاغات عبر Supabase"
                                } else {
                                    "يتطلب إعداد مفاتيح Supabase لتسجيل دخول الأدمن"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = NavyDeep.copy(alpha = 0.8f),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "دخول لوحة التحكم",
                        tint = NavyDeep,
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.cardBackground,
            title = { Text("مسح السجل", color = colors.pink) },
            text = { Text("هل تريد مسح سجل الاستماع الأخير بالكامل؟", color = colors.textPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.pink, contentColor = Color.White),
                ) {
                    Text("مسح", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("إلغاء", color = colors.textSecondary)
                }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("سياسة الخصوصية", color = colors.turquoise) },
            text = {
                Text(
                    text = "• التطبيق موجه للأطفال والآباء ولا يجمع أي بيانات شخصية أو مواقع جغرافية.\n" +
                        "• تُحفظ المفضلة وقوائم التشغيل وسجل الاستماع محلياً على جهازك فقط.\n" +
                        "• يتم تشغيل المرئيات عبر مشغل يوتيوب الرسمي (IFrame Player API) دون تنزيل أو تشغيل بالخلفية.\n" +
                        "• لا يطلب التطبيق أذونات حساسة، ويحمي الإعدادات والروابط الخارجية بقفل الوالدين، ولوحة التحكم بتسجيل دخول المشرف.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("حسناً", color = colors.yellow, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("عن التطبيق", color = colors.yellow) },
            text = {
                Text(
                    text = "أناشيد الكرتون بدون موسيقى\n\n" +
                        "منصة منتقاة بعناية لتقديم أناشيد الكرتون الخالية من الموسيقى للأطفال، مع ضوابط أبوية للحد اليومي ومؤقت النوم.\n\n" +
                        "تُعرض المقاطع عبر مشغل يوتيوب الرسمي مع الحفاظ على حقوق الناشرين وعدم استخدام أي شعارات أو شخصيات مملوكة للقنوات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("إغلاق", color = colors.yellow, fontWeight = FontWeight.Bold)
                }
            },
        )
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
