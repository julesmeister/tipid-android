package com.julesmeister.tipid.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidDetailHeader
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListDot
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListIcon
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSectionTitle
import com.julesmeister.tipid.ui.components.TipidTabs
import com.julesmeister.tipid.ui.icons.TipidIcons

private data class TipidNoticePreview(
    val title: String,
    val detail: String,
    val time: String,
    val kind: String,
    val tone: TipidListTone,
    val icon: ImageVector
)

private data class TipidNoticeSet(
    val today: List<TipidNoticePreview>,
    val upcoming: List<TipidNoticePreview>
) {
    val total: Int get() = today.size + upcoming.size
}

/** Example reminders that follow the switches saved in Preferences. */
private fun previewNotices(prefs: TipidUserPreferences): TipidNoticeSet {
    val today = mutableListOf<TipidNoticePreview>()
    val upcoming = mutableListOf<TipidNoticePreview>()
    val lead = if (prefs.leadDays == 1) "1 day" else "${prefs.leadDays} days"

    if (prefs.notifyExpiringToday) {
        today += TipidNoticePreview(
            title = "Chicken expires today",
            detail = "Cook it tonight or freeze it",
            time = "8:00 AM",
            kind = "Pantry",
            tone = TipidListTone.Critical,
            icon = TipidIcons.Pantry
        )
    }
    if (prefs.notifyMeals) {
        today += TipidNoticePreview(
            title = "Adobo planned for dinner",
            detail = "All ingredients are in your Pantry",
            time = "5:30 PM",
            kind = "Meal",
            tone = TipidListTone.Accent,
            icon = TipidIcons.Calendar
        )
    }
    if (prefs.notifyExpiringSoon) {
        upcoming += TipidNoticePreview(
            title = "Milk expires in $lead",
            detail = "Use it in breakfast or baking",
            time = "In $lead",
            kind = "Pantry",
            tone = TipidListTone.Warning,
            icon = TipidIcons.Pantry
        )
    }
    if (prefs.notifyGrocery) {
        upcoming += TipidNoticePreview(
            title = "5 grocery items remain",
            detail = "About \u20B1420 estimated",
            time = "Saturday",
            kind = "Grocery",
            tone = TipidListTone.Positive,
            icon = TipidIcons.Receipt
        )
    }
    return TipidNoticeSet(today, upcoming)
}

/** Profile entry row with a live count of enabled reminder types. */
@Composable
internal fun NotificationEntryCard(onOpen: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { TipidPreferencesStore.load(context) }
    val notices = remember(prefs) { previewNotices(prefs) }
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TipidSectionTitle(text = "Notifications")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                TipidListItem(
                    title = "Notification center",
                    supporting = if (notices.total == 0) {
                        "All reminders are off"
                    } else {
                        "${notices.today.size} today \u00B7 ${notices.upcoming.size} upcoming"
                    },
                    leading = {
                        TipidListIcon(
                            icon = TipidIcons.Calendar,
                            tone = if (notices.total == 0) TipidListTone.Neutral else TipidListTone.Warning
                        )
                    },
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (notices.total > 0) {
                                TipidListBadge(text = notices.total.toString(), tone = TipidListTone.Critical)
                            }
                            TipidListChevron()
                        }
                    },
                    showDivider = false,
                    onClick = onOpen
                )
            }
        }
    }
}

@Composable
internal fun NotificationCenterScreen(
    onBack: () -> Unit,
    onOpenPreferences: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { TipidPreferencesStore.load(context) }
    val notices = remember(prefs) { previewNotices(prefs) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val showToday = if (tab == 2) emptyList() else notices.today
    val showUpcoming = if (tab == 1) emptyList() else notices.upcoming

    TipidScreen {
        item {
            TipidDetailHeader(
                eyebrow = "Profile",
                title = "Notifications",
                supporting = "What Tipid will remind you about",
                onBack = onBack
            )
        }

        if (notices.total == 0) {
            item {
                TipidListEmpty(
                    title = "All reminders are off",
                    message = "Turn on reminders in Preferences to see them here.",
                    actionLabel = "Open preferences",
                    onAction = onOpenPreferences
                )
            }
        } else {
            item {
                TipidTabs(
                    tabs = listOf("All", "Today", "Upcoming"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    counts = listOf(notices.total, notices.today.size, notices.upcoming.size)
                )
            }

            if (showToday.isNotEmpty()) {
                item { NoticeGroup(title = "Today", notices = showToday) }
            }
            if (showUpcoming.isNotEmpty()) {
                item { NoticeGroup(title = "Upcoming", notices = showUpcoming) }
            }
            if (showToday.isEmpty() && showUpcoming.isEmpty()) {
                item {
                    TipidListEmpty(
                        title = "Nothing in this view",
                        message = "Switch tabs or turn on more reminders in Preferences.",
                        actionLabel = "Open preferences",
                        onAction = onOpenPreferences
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TipidListDot(tone = TipidListTone.Warning)
                Text(
                    text = "Examples follow your Preferences. Real reminders arrive each morning at about 8:00 AM, only when something needs attention.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NoticeGroup(
    title: String,
    notices: List<TipidNoticePreview>
) {
    TipidListGroup(title = title, count = notices.size) {
        notices.forEachIndexed { index, notice ->
            TipidListItem(
                title = notice.title,
                supporting = notice.detail,
                value = notice.time,
                valueSupporting = notice.kind,
                tone = notice.tone,
                accent = notice.tone,
                leading = { TipidListIcon(icon = notice.icon, tone = notice.tone) },
                density = TipidListDensity.Compact,
                showDivider = index < notices.lastIndex
            )
        }
    }
}
