package com.dojo.aisomedo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dojo.aisomedo.*
import com.dojo.aisomedo.R
import com.dojo.aisomedo.onboarding.OnboardingScreen
import com.dojo.aisomedo.uploads.UploadRuntime
import com.dojo.aisomedo.reviews.*
import com.dojo.aisomedo.notifications.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun DojoApp(model: AppViewModel, uploads: UploadRuntime? = null, push: PushRuntime? = null,
    onNotificationToggle: () -> Unit = {}, onNotificationSettings: () -> Unit = {}, openUrl: (String) -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    val onPending: (com.dojo.aisomedo.api.DashboardActionOut, ReviewAction) -> Unit = { pending, action ->
        if (action == ReviewAction.UPLOAD) model.navigate(Destination.PACKAGE)
        else if (pending.reviewId != null) model.openReview(ReviewTarget(reviewId = pending.reviewId, packageFolder = pending.packageFolder, expectedVersion = pending.version, action = action))
        else if (pending.packageFolder != null) model.openReview(ReviewTarget(occurrenceId = pending.occurrenceId, packageFolder = pending.packageFolder, action = action))
        else model.navigate(Destination.PACKAGE)
    }
    DojoTheme {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val scroll = rememberScrollState()
            var viewport by remember { mutableStateOf(Rect.Zero) }
            val ready = state.phase == Phase.READY
            BackHandler(ready && (state.review.target != null || state.step != null || state.destination != Destination.DASHBOARD)) {
                if (state.review.target != null) model.closeReview()
                else if (state.step != null) model.closeSetup() else model.navigate(Destination.DASHBOARD)
            }
            val onRefresh = if (state.destination == Destination.COMPLETED && state.review.target == null && state.step == null) model::refreshCompleted else model::refresh
            var pulled by remember { mutableStateOf(false) }
            LaunchedEffect(state.busy) { if (!state.busy) pulled = false }
            Scaffold(
                topBar = { if (state.phase != Phase.ADDRESS && state.phase != Phase.PAIRING) Column {
                    TopAppBar(title = { HeaderLogo(model, state.branding?.logoAsset) }, actions = {
                        if (ready) IconButton(onClick = onRefresh, enabled = !state.busy, modifier = Modifier.testTag("refresh")) {
                            Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
                        }
                    }); HorizontalDivider() } },
                bottomBar = { if (ready && !wide) Column { HorizontalDivider(); NavigationBar(Modifier.testTag("navigation-bar")) {
                    Destination.entries.forEach { item -> NavigationBarItem(
                        selected = item == state.destination, onClick = { if (state.review.target != null) model.closeReview(); model.navigate(item) },
                        icon = { NavigationIcon(item) }, label = null, alwaysShowLabel = false) }
                } } },
            ) { padding ->
                Row(Modifier.padding(padding).fillMaxSize()) {
                    if (ready && wide) { NavigationRail(Modifier.testTag("navigation-rail")) {
                        Destination.entries.forEach { item -> NavigationRailItem(
                            selected = item == state.destination, onClick = { if (state.review.target != null) model.closeReview(); model.navigate(item) },
                            icon = { NavigationIcon(item) }, label = null, alwaysShowLabel = false) }
                    }; VerticalDivider() }
                    PullToRefreshBox(isRefreshing = pulled && state.busy, onRefresh = { pulled = true; onRefresh() }, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Overlaid outside the scrolling column so toggling it never shifts content.
                    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter).zIndex(1f).semantics { liveRegion = LiveRegionMode.Polite })
                    // Portrait settings fit the screen as paged widgets, so the page itself must not scroll vertically.
                    val configuration = LocalConfiguration.current
                    val fitted = ready && state.review.target == null && state.step == null && state.destination == Destination.SETTINGS &&
                        configuration.screenWidthDp <= configuration.screenHeightDp
                    Column(Modifier.fillMaxSize().imePadding().onGloballyPositioned { viewport = it.boundsInRoot() }
                        .then(if (fitted) Modifier else Modifier.verticalScroll(scroll)).padding(if (wide) 24.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        state.issue?.let { InfoNote(stringResource(issueLabel(it)), error = true,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
                        if (state.showConnectionNotice) Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().testTag("offline-notice")) {
                            Column(Modifier.padding(12.dp)) {
                                InfoNote(stringResource(if (state.networkConnected) R.string.backend_unavailable_notice else R.string.offline_notice),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            }
                        }
                        if (!ready) StartupScreen(state, model, openUrl)
                        else if (state.review.target != null && state.review.target?.action != ReviewAction.UPLOAD) ReviewScreen(state.review, state.canMutate && !state.stale,
                            model::requestReviewAction, model::approveReview, model::skipReview, model::rescheduleReview,
                            model::refreshReview, model::closeReview, preview = { detail ->
                                if (state.networkConnected && state.authoritative) ReviewPreview(detail, model::downloadReviewPreview, model::markReviewPreviewReady)
                                else Text(stringResource(R.string.offline_media), modifier = Modifier.testTag("review-offline-preview"))
                            }, onEdit = { model.closeReview(); model.navigate(Destination.PACKAGE) })
                        else if (state.step != null) OnboardingScreen(model, openUrl)
                        else when (state.destination) {
                            Destination.DASHBOARD -> DashboardScreen(state.dashboard, state.setup, state.stale, wide, model::openSetup, onPending,
                                canMutate = state.canMutate && state.issue == null, onChangeOneoffDate = model::changeOneoffDate,
                                onDecideOneoff = model::decideOneoff, oneoffDecision = state.oneoffDecision, oneoffDecisionIssue = state.oneoffDecisionIssue)
                            Destination.PACKAGE -> {
                                CollapsiblePanel(stringResource(R.string.package_summary), icon = PackageIcon) {
                                    PackageSummary(state.dashboard)
                                    LastFetchedAt(state.dashboardFetchedAt, "package-fetched-at")
                                    LastFetchedAt(state.editorFetchedAt, "editor-fetched-at")
                                }
                                if (uploads != null) {
                                    val rows by uploads.rows.collectAsStateWithLifecycle()
                                    val runningSinceMillis by uploads.runningSinceMillis.collectAsStateWithLifecycle()
                                    val issue by uploads.issue.collectAsStateWithLifecycle()
                                    val resolving by uploads.resolvingId.collectAsStateWithLifecycle()
                                    val writeAccess by uploads.writeAccess.collectAsStateWithLifecycle()
                                    val network by uploads.network.state.collectAsStateWithLifecycle()
                                    // Queued rows were only re-polled on app start, so a file already in the montage stayed listed here; a montage change is the cue to re-poll.
                                    LaunchedEffect(state.editor.snapshot?.media) { uploads.refresh() }
                                     UploadPanel(rows, issue, uploads::enqueue, uploads::pause, uploads::resume, uploads::retry, uploads::dismiss,
                                        resolving, uploads::resolve, uploads::refresh, uploads::preview,
                                        selectionEnabled = state.review.target?.action != ReviewAction.UPLOAD || model.reviewUploadPackageId != null,
                                        selectionPackageId = model.reviewUploadPackageId,
                                        onSelectPackage = { uris, expected ->
                                            if (expected != null) model.enqueueReviewUploads(expected) { uploads.enqueue(uris, it) }
                                            else if (state.review.target?.action != ReviewAction.UPLOAD) uploads.enqueue(uris)
                                        }, canMutate = state.canMutate && writeAccess != null && writeAccess == model.currentBinding,
                                        runningSinceMillis = runningSinceMillis,
                                        defaultExpanded = false,
                                        selectionContext = model.currentBinding?.takeIf { state.networkConnected && network.connected }?.let {
                                            "${state.origin}:$it:${network.epoch}:${state.review.target?.occurrenceId}:${state.review.target?.reviewId}:${state.review.target?.action}"
                                        })
                                }
                                if (state.editor.snapshot == null && state.editor.storedDraft == null && state.editor.persistenceIssue == null && state.editorFetchedAt == null && (state.dashboardFetchedAt == null || state.dashboard?.`package` != null)) {
                                    Text(stringResource(R.string.cache_unavailable))
                                } else MediaEditorPanel(state.editor, state.busy, scroll, viewport, model::refreshEditor, model::reorderMedia,
                                    model::removeMedia, model::restoreMedia, model::editRanges, model::saveMedia, model::discardMedia,
                                    canMutate = state.canEditMedia, onPreview = model::downloadMediaPreview,
                                    previewEnabled = state.networkConnected && state.authoritative,
                                    canResolve = state.canMutate, onResolveConflict = model::resolveMediaConflict,
                                    onRetryPersistence = model::retryEditorPersistence, onPhotoDuration = model::editPhotoDuration,
                                    onRetryPreview = model::retrySectionPreview, onClear = model::clearActivePackage,
                                    onDiscardReplaced = model::discardReplacedMediaDraft,
                                    pendingClearFolder = state.pendingClearFolder,
                                    canClear = state.canMutate && (state.canEditMedia || state.pendingClearFolder != null && !state.clearReadRequired))
                                SavedReelPanel(state.editor, state.canEditMedia && state.networkConnected, model::renderActivePackage, model::downloadMediaPreview)
                                PendingPanel(state.dashboard, state.canMutate && !state.stale, onPending)
                            }
                            Destination.COMPLETED -> CompletedPackagesScreen(state, model::selectCompleted, model::downloadMediaPreview)
                            Destination.ACTIVITY -> {
                                state.outcomePackage?.let { Text(stringResource(R.string.publication_context, it)) }
                                val inbox = @Composable { ApprovalInbox(state.dashboard, state.stale, onPending, canMutate = state.canMutate) }
                                val events = @Composable { ActivityScreen(state.activity, state.activityFetchedAt) }
                                if (wide) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { inbox() }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { events() }
                                } else { inbox(); events() }
                            }
                            Destination.SETTINGS -> SettingsScreen(state, model, openUrl,
                                notifications = push?.let { it.availability.collectAsStateWithLifecycle().value },
                                onNotificationToggle = onNotificationToggle, onNotificationSettings = onNotificationSettings,
                                pager = if (fitted) Modifier.weight(1f) else null)
                        }
                    }
                    }
                }
            }
        }
    }
}
@Composable private fun NavigationIcon(item: Destination) {
    Icon(when (item) { Destination.DASHBOARD -> DashboardIcon; Destination.PACKAGE -> PackageIcon;
        Destination.COMPLETED -> CompletedIcon; Destination.ACTIVITY -> HistoryIcon; Destination.SETTINGS -> TuneIcon },
        contentDescription = stringResource(destinationLabel(item)))
}
fun destinationLabel(item: Destination) = when (item) {
    Destination.DASHBOARD -> R.string.dashboard; Destination.PACKAGE -> R.string.package_nav
    Destination.COMPLETED -> R.string.completed_nav; Destination.ACTIVITY -> R.string.activity; Destination.SETTINGS -> R.string.settings
}
@Composable fun Heading(label: Int) { Text(stringResource(label), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() }) }
@Composable fun SectionHeading(label: Int) { Text(stringResource(label), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() }) }
@Composable private fun StartupScreen(state: AppUiState, model: AppViewModel, openUrl: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (state.phase) {
            Phase.ADDRESS -> IntroScreen(state, model, openUrl)
            Phase.PAIRING -> PairingScreen(state, model, openUrl)
            Phase.UPDATE_REQUIRED -> {
                Heading(R.string.update_title); Text(stringResource(R.string.update_help))
                state.updateUrl?.let { url -> Button(onClick = { openUrl(url) }) { IconLabel(Icons.Default.Refresh, stringResource(R.string.update_download)) } }
                    ?: Text(stringResource(R.string.update_download_unavailable))
                TextButton(onClick = model::refresh, enabled = !state.busy) { IconLabel(Icons.Default.Refresh, stringResource(R.string.retry)) }
            }
            Phase.CONNECTION_ERROR -> {
                Heading(R.string.connection_title); Text(stringResource(R.string.network_error))
                Button(onClick = model::refresh, enabled = !state.busy) { IconLabel(Icons.Default.Refresh, stringResource(R.string.retry)) }
            }
            else -> Text(stringResource(R.string.loading))
        }
    }
}
fun issueLabel(issue: UiIssue) = when (issue) {
    UiIssue.INVALID_SERVER -> R.string.invalid_server; UiIssue.NETWORK -> R.string.network_error
    UiIssue.INVALID_CODE -> R.string.invalid_code; UiIssue.RATE_LIMIT -> R.string.rate_limit
    UiIssue.INVALID_INPUT -> R.string.invalid_input; UiIssue.PROVIDER_UNAVAILABLE -> R.string.provider_unavailable
    UiIssue.POLICY_MISSING -> R.string.policy_missing; UiIssue.POLICY_CHANGED -> R.string.policy_changed
    UiIssue.STORAGE -> R.string.storage_error; UiIssue.UNKNOWN -> R.string.unknown_error
}
