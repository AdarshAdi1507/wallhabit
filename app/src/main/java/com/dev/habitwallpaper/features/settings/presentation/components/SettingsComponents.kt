package com.dev.habitwallpaper.features.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dev.habitwallpaper.core.designsystem.HabitColors
import com.dev.habitwallpaper.core.designsystem.toCompose

// ── Soft tinted backgrounds for icon containers ───────────────────────────
private val iconContainerColor: Color
    @Composable get() = HabitColors.EMERALD_SOFT.toCompose().copy(alpha = 0.15f)

private val iconTintColor: Color
    @Composable get() = HabitColors.FOREST_DEEP.toCompose()

// ─────────────────────────────────────────────────────────────────────────

/**
 * A labelled section header (e.g. "GENERAL", "NOTIFICATIONS").
 */
@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold
        ),
        color = HabitColors.FOREST_DEEP.toCompose(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
    )
}

/**
 * A rounded card container that groups related settings items.
 */
@Composable
fun SettingsSection(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = HabitColors.GRID_EMPTY.toCompose()
        )
    ) {
        Column(content = content)
    }
}

/** Alias kept for backward compatibility with any existing call-sites. */
@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) = SettingsSection(content)

/**
 * A thin horizontal divider between rows inside a [SettingsSection].
 */
@Composable
fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 60.dp),
        color = HabitColors.GRID_EMPTY.toCompose(),
        thickness = 0.8.dp
    )
}

/**
 * Base row composable used by every concrete settings item variant.
 *
 * @param icon        Leading icon shown inside a soft circular container.
 * @param title       Primary label text.
 * @param subtitle    Optional secondary description text.
 * @param onClick     When non-null, the whole row becomes clickable with ripple.
 * @param trailingContent  Custom trailing slot (chevron / switch / value).
 */
@Composable
fun SettingsItemRow(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ── Soft icon container ──────────────────────────────────────────
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        // ── Text column ──────────────────────────────────────────────────
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = HabitColors.ON_SURFACE_TEXT.toCompose(),
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HabitColors.SECONDARY_TEXT.toCompose()
                )
            }
        }

        // ── Trailing slot ────────────────────────────────────────────────
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}

/**
 * A settings row with a toggle switch as the trailing element.
 */
@Composable
fun SettingsToggleItem(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    SettingsItemRow(
        title = title,
        icon = icon,
        subtitle = subtitle,
        onClick = { onCheckedChange(!checked) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = HabitColors.EMERALD_SOFT.toCompose(),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = HabitColors.GRID_EMPTY.toCompose()
                )
            )
        }
    )
}

/**
 * A settings row with an optional value label and chevron as the trailing element.
 */
@Composable
fun SettingsActionItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color = HabitColors.SECONDARY_TEXT.toCompose()
) {
    SettingsItemRow(
        title = title,
        icon = icon,
        subtitle = subtitle,
        onClick = onClick,
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (value != null) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = valueColor,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = HabitColors.GRID_LOW.toCompose(),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}

/**
 * A destructive action row — text and icon render in the error color.
 */
@Composable
fun SettingsDestructiveItem(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    val errorRed = MaterialTheme.colorScheme.error
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(errorRed.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = errorRed,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = errorRed,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = errorRed.copy(alpha = 0.7f)
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = errorRed.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}
