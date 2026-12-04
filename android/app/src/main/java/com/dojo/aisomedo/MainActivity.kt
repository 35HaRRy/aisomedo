package com.dojo.aisomedo

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.Manifest
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dojo.aisomedo.auth.*
import com.dojo.aisomedo.ui.DojoApp
import com.dojo.aisomedo.uploads.*
import com.dojo.aisomedo.notifications.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import okhttp3.OkHttpClient

class MainActivity : ComponentActivity() {
    private lateinit var model: AppViewModel
    private lateinit var uploads: UploadRuntime
    private lateinit var push: PushRuntime
    private var packageRequested = false
    /** Where the notification toggle sent the user; its result is toasted once, on that hand-off's return only
     *  (onStart can also fire around the permission dialog, before the user has answered). */
    private enum class PushHandoff { PERMISSION, SETTINGS }
    private var pushHandoff: PushHandoff? = null
    private var rationaleBeforePrompt = false
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (::push.isInitialized) push.refresh()
        // Denied with no rationale before or after: the system showed no prompt (permanent denial) or it was dismissed,
        // so only system settings can turn notifications on. An explicit second "Don't allow" (rationale before) just toasts.
        if (!granted && pushHandoff == PushHandoff.PERMISSION && !rationaleBeforePrompt &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            pushHandoff = PushHandoff.SETTINGS; openNotificationSettings()
        } else showPushResult(PushHandoff.PERMISSION)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        uploads = UploadRuntime.get(this)
        push = PushRuntime.get(this)
        // The server is fixed per build. An unpaired address left by another build has no way out
        // (there is no server screen), so forget it and start at the intro. Paired sessions are kept.
        uploads.sessionStore.let { store -> store.origin?.let { stored ->
            val configured = runCatching { com.dojo.aisomedo.api.ApiConfig.normalizeOrigin(com.dojo.aisomedo.api.ApiConfig.BASE_URL, BuildConfig.DEBUG) }.getOrNull()
            if (stored != configured && runCatching { store.readSession(stored) }.getOrNull() == null) runCatching { store.setOrigin("") }
        } }
        model = ViewModelProvider(this, viewModelFactory {
            initializer {
                AppViewModel(uploads.sessionStore,
                    OkHttpClient(), packageManager.getPackageInfo(packageName, 0).longVersionCode.toInt(),
                    BuildConfig.DEBUG, createSavedStateHandle(), uploads.snapshots, uploads.network.state,
                    draftStore = com.dojo.aisomedo.editor.DraftStore(noBackupFilesDir.resolve("editor-drafts")),
                    onSessionStopped = { uploads.stopSession(); push.stopSession() })
            }
        })[AppViewModel::class.java]
        handleIntent(intent)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                var attached: Triple<String, String, Long>? = null
                val notifications = ReviewNotifications(this@MainActivity)
                model.state.collect { state ->
                uploads.setWriteAccess(state.origin, model.currentBinding, model.writesAllowed)
                if (state.phase == Phase.READY) {
                    state.client?.let { uploads.attach(state.origin, it.id) }
                    if (packageRequested) { packageRequested = false; model.navigate(Destination.PACKAGE) }
                    val binding = model.currentBindingId
                    if (model.writesAllowed && binding != null) {
                        val next = Triple(state.origin, binding, state.dashboardRevision)
                        if (attached != next) {
                            attached = next; push.refresh()
                            state.dashboard?.let { notifications.reconcile(it, state.origin, binding) }
                        }
                    }
                    if (state.review.issue == com.dojo.aisomedo.reviews.ReviewIssue.ALREADY_HANDLED) {
                        state.review.target?.reviewId?.let { ReviewNotifications(this@MainActivity).cancelReview(it) }
                        state.review.target?.occurrenceId?.let { ReviewNotifications(this@MainActivity).cancelOccurrence(it) }
                    }
                }
            } }
            launch { uploads.issue.collect { issue -> if (issue != null) model.observeSessionFailure(issue, uploads.failureBinding) } }
            launch { push.failure.collect { failure -> failure?.let(model::observePushFailure) } }
            launch { push.receipts.collect(model::observePushReceipt) }
            launch {
                var observed = emptySet<String>()
                combine(uploads.rows, model.state) { rows, state -> rows to state }.collect { (rows, state) ->
                    if (state.phase == Phase.READY && !state.busy) {
                        val transitions = rows.flatMap { row -> listOfNotNull(row.status?.uploadId?.let { "init:$it" }, if (row.phase == UploadPhase.FINALIZED) "final:${row.id}" else null) }.toSet()
                        if ((transitions - observed).isNotEmpty()) {
                            observed = transitions; model.refresh()
                            if (state.review.target != null) model.refreshReview()
                        }
                    }
                }
            }
        } }
        setContent { DojoApp(model, uploads, push, ::toggleNotifications, ::openNotificationSettings, ::openUrl) }
    }
    override fun onStart() {
        super.onStart()
        if (::model.isInitialized) {
            model.setForeground(true)
            model.refresh()
            lifecycleScope.launch { uploads.refresh() }
            push.refresh()
            showPushResult(PushHandoff.SETTINGS)
        }
    }
    override fun onStop() {
        if (::model.isInitialized) model.setForeground(false)
        super.onStop()
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }
    private fun handleIntent(intent: Intent) {
        if (intent.getStringExtra("destination") == "PACKAGE") {
            packageRequested = true
            if (model.state.value.phase == Phase.READY) { packageRequested = false; model.navigate(Destination.PACKAGE) }
        }
        val data = runCatching { intent.extras?.keySet()?.mapNotNull { key -> intent.getStringExtra(key)?.let { key to it } }?.toMap() }.getOrNull() ?: return
        val target = parseNotificationTarget(data) ?: return
        val origin = data["notification_origin"] ?: uploads.sessionStore.origin ?: return
        val binding = data["notification_binding"] ?: runCatching { uploads.sessionStore.readSession(origin)?.bindingId }.getOrNull() ?: return
        model.openNotification(target, origin, binding)
        // Rotation/process recreation uses SavedState, never consumes launcher extras twice.
        data.keys.filter { it == "type" || it.startsWith("notification_") }.forEach(intent::removeExtra)
    }
    private fun openNotificationSettings() {
        startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }
    /** Ask for the permission while it is missing; otherwise (already granted, or turning off) only system settings can change it. */
    private fun toggleNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pushHandoff = PushHandoff.PERMISSION
            rationaleBeforePrompt = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else { pushHandoff = PushHandoff.SETTINGS; openNotificationSettings() }
    }
    private fun showPushResult(after: PushHandoff) {
        if (pushHandoff != after) return
        pushHandoff = null
        // Callers refresh push first, so this matches what the toggle will show.
        Toast.makeText(this, if (push.notificationsOn) R.string.push_result_on else R.string.push_result_off, Toast.LENGTH_SHORT).show()
    }
    private fun openUrl(url: String) {
        val safe = safeExternalUrl(url) ?: return
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe))) }
        catch (_: Exception) { Toast.makeText(this, R.string.browser_unavailable, Toast.LENGTH_LONG).show() }
    }
}
