package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.ReaderPreferences
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.OfflineGlassBadge
import com.example.ui.icons.IosIcons
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: ReaderPreferences,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onPdfInvertChange: (Boolean) -> Unit,
    onShowLineNumbersChange: (Boolean) -> Unit,
    onWrapLinesChange: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDarkTheme.current
    var confirmClearHistory by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OfflineGlassBadge()
            }
            Text(
                text = "Glass appearance, reading comfort & zero-network privacy",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Appearance
            item {
                GlassSettingsSection(title = stringResource(R.string.settings_appearance)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeOptionGlassTile(
                            label = "System",
                            icon = IosIcons.CircleHalf,
                            selected = preferences.themeMode == AppThemeMode.SYSTEM,
                            dark = dark,
                            onClick = { onThemeModeChange(AppThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f).testTag("theme_system"),
                        )
                        ThemeOptionGlassTile(
                            label = "Light",
                            icon = IosIcons.SunMax,
                            selected = preferences.themeMode == AppThemeMode.LIGHT,
                            dark = dark,
                            onClick = { onThemeModeChange(AppThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f).testTag("theme_light"),
                        )
                        ThemeOptionGlassTile(
                            label = "Dark",
                            icon = IosIcons.Moon,
                            selected = preferences.themeMode == AppThemeMode.DARK,
                            dark = dark,
                            onClick = { onThemeModeChange(AppThemeMode.DARK) },
                            modifier = Modifier.weight(1f).testTag("theme_dark"),
                        )
                    }
                }
            }

            // Reading Preferences
            item {
                GlassSettingsSection(title = stringResource(R.string.settings_reading)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_font_size),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${preferences.readerFontSizeSp.roundToInt()} sp",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = preferences.readerFontSizeSp,
                            onValueChange = onFontSizeChange,
                            valueRange = 11f..24f,
                            steps = 12,
                            modifier = Modifier.testTag("reader_font_size_slider"),
                        )
                        Text(
                            text = "Preview: Clear, comfortable reading for every document.",
                            fontSize = preferences.readerFontSizeSp.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    GlassHairline()
                    GlassToggleRow(
                        icon = IosIcons.CircleHalf,
                        title = stringResource(R.string.settings_pdf_invert),
                        subtitle = stringResource(R.string.settings_pdf_invert_desc),
                        checked = preferences.pdfNightInvert,
                        onCheckedChange = onPdfInvertChange,
                        testTag = "toggle_pdf_invert",
                    )
                    GlassHairline()
                    GlassToggleRow(
                        icon = IosIcons.ListNumber,
                        title = stringResource(R.string.reader_line_numbers),
                        subtitle = "Show line numbers in code and plain text files",
                        checked = preferences.showLineNumbers,
                        onCheckedChange = onShowLineNumbersChange,
                        testTag = "toggle_line_numbers",
                    )
                    GlassHairline()
                    GlassToggleRow(
                        icon = IosIcons.TextWrap,
                        title = stringResource(R.string.reader_wrap_lines),
                        subtitle = "Wrap long lines automatically in text and code view",
                        checked = preferences.wrapLines,
                        onCheckedChange = onWrapLinesChange,
                        testTag = "toggle_wrap_lines",
                    )
                }
            }

            // Privacy & Offline Verification
            item {
                GlassSettingsSection(title = stringResource(R.string.settings_privacy)) {
                    GlassActionRow(
                        icon = IosIcons.Sparkles,
                        title = stringResource(R.string.settings_clear_cache),
                        subtitle = "Wipes any temporary decrypted files from cache",
                        onClick = onClearCache,
                        testTag = "clear_cache_button",
                    )
                    GlassHairline()
                    GlassActionRow(
                        icon = IosIcons.Trash,
                        title = stringResource(R.string.settings_clear_history),
                        subtitle = "Removes all entries from your recent documents list",
                        onClick = { confirmClearHistory = true },
                        isDestructive = true,
                        testTag = "clear_history_button",
                    )
                }
            }

            item {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    elevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = IosIcons.ShieldCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "100% Offline · Zero Internet Permission",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_privacy_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(112.dp)) }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("Clear recent history?") },
            text = { Text("This only clears your recent list inside DocVault. Your actual files on disk are never touched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearHistory = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button"),
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun GlassHairline() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun GlassSettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            elevation = 5.dp,
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun ThemeOptionGlassTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    dark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        selected -> MaterialTheme.colorScheme.primary
        dark -> Color(0xFF2C2C2E)
        else -> Color.White.copy(alpha = 0.50f)
    }
    val borderColor = when {
        selected -> Color.White.copy(alpha = 0.38f)
        dark -> Color(0xFF3A3A3C)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .height(66.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
        )
    }
}

@Composable
private fun GlassToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun GlassActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
