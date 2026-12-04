package com.dojo.aisomedo.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dojo.aisomedo.*
import com.dojo.aisomedo.R
import com.dojo.aisomedo.notifications.PushAvailability
import com.dojo.aisomedo.notifications.notificationsOn
import com.dojo.aisomedo.onboarding.*
import java.time.LocalTime
import java.util.Locale

/** [pager] set (portrait, non-scrolling parent): one full-height widget per page, sized by this modifier.
 *  [notifications] is the push state when the device has a push runtime; the reminders widget then hosts the notification controls. */
@Composable fun SettingsScreen(state: AppUiState, model: AppViewModel, openUrl: (String) -> Unit,
    notifications: PushAvailability? = null, onNotificationToggle: () -> Unit = {}, onNotificationSettings: () -> Unit = {},
    pager: Modifier? = null) {
    val fill = pager != null
    var removeConfirm by remember { mutableStateOf(false) }
    if (state.setup?.ready != true) WidgetCard(stringResource(R.string.setup_incomplete), Modifier.fillMaxWidth()) {
        ActionRow { Button(onClick = model::openSetup, enabled = !state.busy) { IconLabel(Icons.Default.Settings, stringResource(R.string.open_setup)) } }
    }
    val sections = listOf("schedule", "reminders", "logo", "caption_template", "cards", "instagram", "consent")
    val section: @Composable (String) -> Unit = { key -> when (key) {
        "schedule" -> {
            val date = state.drafts["date"].orEmpty()
            val time = state.drafts["time"].orEmpty()
            SettingsSection(key, R.string.schedule, Icons.Default.DateRange, state, model, fill, actions = {
                InfoAction(stringResource(R.string.plan_help))
                IconAction(stringResource(R.string.save), SaveIcon, state.canConfigure("schedule") && date.isNotBlank() && time.isNotBlank(),
                    Modifier.testTag("schedule-save"), tint = MaterialTheme.colorScheme.primary) { model.savePlan(date, time, state.drafts["enabled"] != "false") }
            }) { ScheduleStep(state, model, header = false) }
        }
        // Paged: the card body does not scroll so the settings button sits on its bottom edge; the fields scroll above it.
        "reminders" -> SettingsSection(key, R.string.reminders, Icons.Default.Notifications, state, model, fill, scroll = false, actions = {
            InfoAction(stringResource(R.string.reminder_help) + "\n" + stringResource(R.string.timezone))
            notifications?.let { NotificationToggle(it, onNotificationToggle) }
            IconAction(stringResource(R.string.save_reminders), SaveIcon, state.canConfigure("reminders"), Modifier.testTag("reminder-save"),
                tint = MaterialTheme.colorScheme.primary) {
                model.saveReminders(state.drafts["reminder_interval"].orEmpty(), state.drafts["reminder_start"].orEmpty(), state.drafts["reminder_end"].orEmpty())
            }
        }) {
            Column(if (fill) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReminderSettings(state, model)
                // A denied permission shows on the toggle itself; only states it cannot express stay inline (a build without push is no failure).
                when (notifications) {
                    PushAvailability.UNCONFIGURED -> InfoNote(stringResource(R.string.push_unconfigured))
                    PushAvailability.SERVICES_UNAVAILABLE -> InfoNote(stringResource(R.string.push_services_unavailable), error = true)
                    PushAvailability.REGISTRATION_FAILED -> InfoNote(stringResource(R.string.push_registration_failed), error = true)
                    else -> {}
                }
            }
            if (notifications != null) TextButton(onClick = onNotificationSettings) { IconLabel(Icons.Default.Settings, stringResource(R.string.push_settings)) }
        }
        "logo" -> BrandingSteps(model, false, onboarding = false) { actions, content ->
            SettingsSection(key, R.string.logo, ImageIcon, state, model, fill, actions = actions) { content() } }
        "caption_template" -> {
            val text = state.drafts["caption"].orEmpty()
            // Paged: the field takes the rest of the card and scrolls itself, so the card does not scroll.
            SettingsSection(key, R.string.caption_template, TextIcon, state, model, fill, scroll = false, actions = {
                IconAction(stringResource(R.string.save), SaveIcon, state.canConfigure("caption_template") && text.isNotBlank(),
                    Modifier.testTag("caption-save"), tint = MaterialTheme.colorScheme.primary) { model.saveCaption(text) }
            }) { CaptionStep(state, model, header = false, if (fill) Modifier.weight(1f) else Modifier) }
        }
        "cards" -> BrandingSteps(model, true, onboarding = false) { actions, content ->
            SettingsSection(key, R.string.cards, MovieIcon, state, model, fill, actions = actions) { content() } }
        "instagram" -> SettingsSection(key, R.string.instagram, InstagramIcon, state, model, fill) { InstagramStep(model, openUrl) }
        "consent" -> SettingsSection(key, R.string.consent, ShieldIcon, state, model, fill) { ConsentStep(state.consent, state.busy, {}, canMutate = false, readOnly = true) }
    } }
    if (pager != null) {
        // Portrait: one whole widget per page, snapping, so no swipe stops half-way; widgets fill the height and scroll inside.
        val pages = rememberPagerState { sections.size }
        Column(pager, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Every page stays composed so off-screen widgets keep their state and remain reachable.
            HorizontalPager(pages, Modifier.fillMaxWidth().weight(1f).testTag("settings-widgets"), pageSpacing = 12.dp,
                beyondViewportPageCount = sections.size, verticalAlignment = Alignment.Top) { page ->
                key(sections[page]) { Box(Modifier.fillMaxSize()) { section(sections[page]) } }
            }
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                sections.indices.forEach { index ->
                    Box(Modifier.size(if (index == pages.currentPage) 8.dp else 6.dp).align(Alignment.CenterVertically)
                        .background(if (index == pages.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape))
                }
            }
        }
    } else BoxWithConstraints(Modifier.fillMaxWidth()) {
        val configuration = LocalConfiguration.current
        // Landscape: little height, so a sideways strip would hide most of each widget; use masonry columns instead.
        val columns = if (configuration.screenWidthDp > configuration.screenHeightDp) (maxWidth / 340.dp).toInt().coerceIn(2, 3) else 1
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            (0 until columns).forEach { column ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    sections.filterIndexed { index, _ -> index % columns == column }.forEach { key(it) { section(it) } }
                }
            }
        }
    }

    state.compat?.let { InfoNote(stringResource(R.string.version_context, BuildConfig.VERSION_CODE, it.androidMinVersionCode, it.androidCurrentVersionCode)) }
    state.client?.let { client ->
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.device_identity, client.name, client.id), modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { removeConfirm = true }, enabled = !state.busy,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing)); Text(stringResource(R.string.remove_pairing))
            }
        }
    }
    HorizontalDivider()
    SocialLinks(openUrl)
    if (removeConfirm) AlertDialog(onDismissRequest = { removeConfirm = false }, title = { Text(stringResource(R.string.remove_pairing)) },
        text = { Text(stringResource(R.string.remove_pairing_warning)) },
        confirmButton = { TextButton(onClick = { removeConfirm = false; model.removePairing() },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.remove_pairing_confirm)) } },
        dismissButton = { TextButton(onClick = { removeConfirm = false }) { IconLabel(Icons.Default.Close, stringResource(R.string.cancel)) } })
}

@Composable private fun SettingsSection(key: String, title: Int, icon: ImageVector, state: AppUiState, model: AppViewModel, fill: Boolean,
    scroll: Boolean = true, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    // One-line titles: the headers carry up to four actions and must not break a word at 360dp.
    CollapsiblePanel(stringResource(title), Modifier.testTag("settings-$key").then(if (fill) Modifier.fillMaxHeight() else Modifier), icon = icon, fill = fill, scroll = scroll, titleMaxLines = 1, actions = {
        if (key in state.changedSteps) IconAction(stringResource(R.string.reload_step), Icons.Default.Refresh, !state.busy && state.networkConnected) { model.reloadStep(key) }
        actions()
    }) {
        // A reload clears freshness while busy; showing the note then only makes it flash.
        if (!state.busy && (!state.networkConnected || !state.authoritative || key !in state.configurationFresh)) {
            InfoNote(stringResource(R.string.section_read_only), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (key in state.changedSteps) {
            InfoNote(stringResource(R.string.remote_changed), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        content()
    }
}

@Composable private fun ReminderSettings(state: AppUiState, model: AppViewModel) {
    val interval = state.drafts["reminder_interval"].orEmpty()
    val access = state.canConfigure("reminders")
    OutlinedTextField(interval, { model.setDraft("reminder_interval", it, "reminders") },
        label = { Text(stringResource(R.string.reminder_interval)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
        singleLine = true, enabled = access, modifier = Modifier.fillMaxWidth().testTag("reminder-interval"))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReminderTime(state, model, "reminder_start", R.string.reminder_start, Modifier.weight(1f))
        ReminderTime(state, model, "reminder_end", R.string.reminder_end, Modifier.weight(1f))
    }
}

/** Filled while notifications are allowed. Android cannot revoke a permission in-app, so the host opens the permission
 *  prompt or the system settings and reports the result when the user returns. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun NotificationToggle(availability: PushAvailability, onToggle: () -> Unit) {
    val on = availability.notificationsOn
    val label = stringResource(R.string.push_enable)
    val status = stringResource(if (on) R.string.push_result_on else R.string.push_result_off)
    TooltipBox(TooltipDefaults.rememberPlainTooltipPositionProvider(), tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState()) {
        OutlinedIconToggleButton(on, { onToggle() }, Modifier.testTag("notification-toggle").semantics { stateDescription = status },
            colors = IconButtonDefaults.outlinedIconToggleButtonColors(checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary)) {
            Icon(Icons.Default.Notifications, contentDescription = label)
        }
    }
}

@Composable private fun ReminderTime(state: AppUiState, model: AppViewModel, key: String, label: Int, modifier: Modifier) {
    val context = LocalContext.current
    val value = state.drafts[key].orEmpty()
    PickerField(stringResource(label), hourMinute(value).ifBlank { stringResource(R.string.choose) }, ClockIcon,
        state.canConfigure("reminders"), modifier.testTag(key)) {
        val initial = runCatching { LocalTime.parse(value) }.getOrDefault(LocalTime.NOON)
        TimePickerDialog(context, { _, hour, minute ->
            if (model.state.value.canConfigure("reminders")) model.setDraft(key, String.format(Locale.ROOT, "%02d:%02d", hour, minute), "reminders")
        }, initial.hour, initial.minute, true).show()
    }
}
