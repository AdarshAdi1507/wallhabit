package com.dev.habitwallpaper.features.settings.presentation

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dev.habitwallpaper.R
import com.dev.habitwallpaper.core.designsystem.HabitColors
import com.dev.habitwallpaper.core.designsystem.toCompose
import com.dev.habitwallpaper.features.settings.domain.model.AppTheme
import com.dev.habitwallpaper.features.settings.domain.model.StartOfWeek
import com.dev.habitwallpaper.features.settings.presentation.components.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // ── Dialog / Sheet visibility ────────────────────────────────────────
    var showNameDialog            by remember { mutableStateOf(false) }
    var showStartOfWeekSheet      by remember { mutableStateOf(false) }
    var showDurationDialog        by remember { mutableStateOf(false) }
    var showThemeSheet            by remember { mutableStateOf(false) }
    var showResetDataDialog       by remember { mutableStateOf(false) }
    var showResetWallpaperDialog  by remember { mutableStateOf(false) }

    // ── Wallpaper-refresh feedback snackbar ──────────────────────────────
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.wallpaperRefreshed.collect {
            snackbarHostState.showSnackbar(
                message = "Wallpaper updated ✓",
                duration = SnackbarDuration.Short
            )
        }
    }

    // ── App version ──────────────────────────────────────────────────────
    val appVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) { "1.0" }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = HabitColors.FOREST_DEEP.toCompose()
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = HabitColors.FOREST_DEEP.toCompose()
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = HabitColors.BACKGROUND.toCompose()
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = HabitColors.BACKGROUND.toCompose()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {

            // ── GENERAL ──────────────────────────────────────────────────
            item(key = "header_general") {
                SettingsSectionHeader(stringResource(R.string.section_general))
            }
            item(key = "card_general") {
                SettingsSection {
                    SettingsActionItem(
                        title = stringResource(R.string.user_name),
                        icon = Icons.Default.Person,
                        value = uiState.userName.ifEmpty { "Not set" },
                        onClick = { showNameDialog = true }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.start_of_week),
                        icon = Icons.Default.CalendarToday,
                        value = uiState.startOfWeek.name
                            .lowercase()
                            .replaceFirstChar { it.titlecase(Locale.getDefault()) },
                        onClick = { showStartOfWeekSheet = true }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.default_habit_duration),
                        icon = Icons.Default.Timer,
                        value = stringResource(R.string.days_format, uiState.defaultHabitDuration),
                        onClick = { showDurationDialog = true }
                    )
                }
            }

            // ── NOTIFICATIONS ─────────────────────────────────────────────
            item(key = "header_notifications") {
                SettingsSectionHeader(stringResource(R.string.section_notifications))
            }
            item(key = "card_notifications") {
                SettingsSection {
                    SettingsToggleItem(
                        title = stringResource(R.string.enable_notifications),
                        icon = Icons.Default.Notifications,
                        checked = uiState.notificationsEnabled,
                        onCheckedChange = { viewModel.toggleNotifications(it) }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.reminder_time),
                        icon = Icons.Default.AccessTime,
                        value = uiState.reminderTime,
                        onClick = {
                            val parts = uiState.reminderTime.split(":")
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    viewModel.updateReminderTime(
                                        String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
                                    )
                                },
                                parts.getOrElse(0) { "9" }.toIntOrNull() ?: 9,
                                parts.getOrElse(1) { "0" }.toIntOrNull() ?: 0,
                                true
                            ).show()
                        }
                    )
                    SettingsRowDivider()
                    SettingsToggleItem(
                        title = stringResource(R.string.motivational_quotes),
                        icon = Icons.Default.FormatQuote,
                        subtitle = stringResource(R.string.quotes_subtitle),
                        checked = uiState.quotesEnabled,
                        onCheckedChange = { viewModel.toggleQuotes(it) }
                    )
                }
            }

            // ── WALLPAPER ─────────────────────────────────────────────────
            item(key = "header_wallpaper") {
                SettingsSectionHeader(stringResource(R.string.section_wallpaper))
            }
            item(key = "card_wallpaper") {
                SettingsSection {
                    SettingsToggleItem(
                        title = stringResource(R.string.auto_update_wallpaper),
                        icon = Icons.Default.Wallpaper,
                        checked = uiState.wallpaperAutoUpdate,
                        onCheckedChange = { viewModel.toggleWallpaperAutoUpdate(it) }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.refresh_wallpaper),
                        icon = Icons.Default.Refresh,
                        subtitle = "Apply latest habit progress now",
                        onClick = { viewModel.refreshWallpaper() }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.reset_wallpaper),
                        icon = Icons.Default.RestartAlt,
                        subtitle = "Revert to default style",
                        onClick = { showResetWallpaperDialog = true }
                    )
                }
            }

            // ── APPEARANCE ────────────────────────────────────────────────
            item(key = "header_appearance") {
                SettingsSectionHeader(stringResource(R.string.section_appearance))
            }
            item(key = "card_appearance") {
                SettingsSection {
                    SettingsActionItem(
                        title = stringResource(R.string.app_theme),
                        icon = Icons.Default.Palette,
                        value = when (uiState.appTheme) {
                            AppTheme.LIGHT  -> stringResource(R.string.theme_light)
                            AppTheme.DARK   -> stringResource(R.string.theme_dark)
                            AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                        },
                        onClick = { showThemeSheet = true }
                    )
                }
            }

            // ── DATA ──────────────────────────────────────────────────────
            item(key = "header_data") {
                SettingsSectionHeader(stringResource(R.string.section_data))
            }
            item(key = "card_data") {
                SettingsSection {
                    SettingsDestructiveItem(
                        title = stringResource(R.string.reset_all_data),
                        icon = Icons.Default.DeleteForever,
                        subtitle = "Permanently deletes all habits and logs",
                        onClick = { showResetDataDialog = true }
                    )
                }
            }

            // ── ABOUT ─────────────────────────────────────────────────────
            item(key = "header_about") {
                SettingsSectionHeader(stringResource(R.string.section_about))
            }
            item(key = "card_about") {
                SettingsSection {
                    SettingsItemRow(
                        title = stringResource(R.string.app_version),
                        icon = Icons.Default.Info,
                        trailingContent = {
                            Text(
                                text = appVersion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HabitColors.SECONDARY_TEXT.toCompose()
                            )
                        }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.rate_app),
                        icon = Icons.Default.Star,
                        onClick = {
                            val uri = Uri.parse("market://details?id=${context.packageName}")
                            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try { context.startActivity(intent) } catch (_: Exception) {
                                val webUri = Uri.parse(
                                    "https://play.google.com/store/apps/details?id=${context.packageName}"
                                )
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, webUri)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    )
                    SettingsRowDivider()
                    SettingsActionItem(
                        title = stringResource(R.string.share_app),
                        icon = Icons.Default.Share,
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Wall-Habtify")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Build better habits with Wall-Habtify! " +
                                    "https://play.google.com/store/apps/details?id=${context.packageName}"
                                )
                            }
                            context.startActivity(
                                Intent.createChooser(shareIntent, "Share via")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    )
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    // Dialogs & Bottom Sheets
    // ══════════════════════════════════════════════════════════════════════

    // ── User Name ─────────────────────────────────────────────────────────
    if (showNameDialog) {
        var name by remember { mutableStateOf(uiState.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(stringResource(R.string.user_name)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.user_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateUserName(name.trim())
                    showNameDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // ── Default Habit Duration ────────────────────────────────────────────
    if (showDurationDialog) {
        var duration by remember { mutableStateOf(uiState.defaultHabitDuration.toString()) }
        AlertDialog(
            onDismissRequest = { showDurationDialog = false },
            title = { Text(stringResource(R.string.default_habit_duration)) },
            text = {
                OutlinedTextField(
                    value = duration,
                    onValueChange = { if (it.all { c -> c.isDigit() } && it.length <= 4) duration = it },
                    label = { Text("Days (e.g. 21)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    duration.toIntOrNull()?.takeIf { it in 1..999 }
                        ?.let { viewModel.updateDefaultHabitDuration(it) }
                    showDurationDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDurationDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // ── Reset All Data ────────────────────────────────────────────────────
    if (showResetDataDialog) {
        AlertDialog(
            onDismissRequest = { showResetDataDialog = false },
            title = { Text(stringResource(R.string.reset_all_data)) },
            text = { Text(stringResource(R.string.reset_all_data_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetAllData()
                        showResetDataDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDataDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // ── Reset Wallpaper Customization ─────────────────────────────────────
    if (showResetWallpaperDialog) {
        AlertDialog(
            onDismissRequest = { showResetWallpaperDialog = false },
            title = { Text(stringResource(R.string.reset_wallpaper)) },
            text = { Text(stringResource(R.string.reset_wallpaper_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetWallpaperCustomization()
                    showResetWallpaperDialog = false
                }) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetWallpaperDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // ── Start of Week Bottom Sheet ────────────────────────────────────────
    if (showStartOfWeekSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStartOfWeekSheet = false },
            containerColor = Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Text(
                text = stringResource(R.string.start_of_week),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HabitColors.FOREST_DEEP.toCompose(),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            StartOfWeek.entries.forEach { day ->
                val label = day.name.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }
                ListItem(
                    headlineContent = { Text(label) },
                    trailingContent = if (uiState.startOfWeek == day) ({
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = HabitColors.EMERALD_SOFT.toCompose()
                        )
                    }) else null,
                    modifier = Modifier.clickable {
                        viewModel.updateStartOfWeek(day)
                        showStartOfWeekSheet = false
                    }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // ── App Theme Bottom Sheet ────────────────────────────────────────────
    if (showThemeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            containerColor = Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            Text(
                text = stringResource(R.string.app_theme),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HabitColors.FOREST_DEEP.toCompose(),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            AppTheme.entries.forEach { theme ->
                val label = when (theme) {
                    AppTheme.LIGHT  -> stringResource(R.string.theme_light)
                    AppTheme.DARK   -> stringResource(R.string.theme_dark)
                    AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                }
                val icon = when (theme) {
                    AppTheme.LIGHT  -> Icons.Default.LightMode
                    AppTheme.DARK   -> Icons.Default.DarkMode
                    AppTheme.SYSTEM -> Icons.Default.BrightnessAuto
                }
                ListItem(
                    headlineContent = { Text(label) },
                    leadingContent = {
                        Icon(icon, contentDescription = null,
                            tint = HabitColors.FOREST_DEEP.toCompose())
                    },
                    trailingContent = if (uiState.appTheme == theme) ({
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = HabitColors.EMERALD_SOFT.toCompose()
                        )
                    }) else null,
                    modifier = Modifier.clickable {
                        viewModel.updateAppTheme(theme)
                        showThemeSheet = false
                    }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
