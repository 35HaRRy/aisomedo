package com.dojo.aisomedo.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.text.format.Formatter
import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.core.content.FileProvider
import com.dojo.aisomedo.R
import com.dojo.aisomedo.api.ResolveConflictIn
import com.dojo.aisomedo.uploads.*
import kotlinx.coroutines.*
import java.io.File

data class ConflictSelection(
    val decision: String = "keep_both", val targetId: String? = null, val applyAll: Boolean = false,
    val previewReady: Boolean = false, val confirmed: Boolean = false,
) {
    fun choose(value: String) = copy(decision = value, confirmed = false)
    fun target(value: String) = copy(targetId = value, previewReady = false, confirmed = false)
    fun bulk(value: Boolean) = copy(applyAll = value, confirmed = false)
    fun preview(ready: Boolean) = copy(previewReady = ready, confirmed = false)
    fun canApply(busy: Boolean) = !busy && decision in conflictDecisions &&
        (decision != "keep_selected" || (!targetId.isNullOrBlank() && previewReady && confirmed))
    fun body(): ResolveConflictIn {
        check(canApply(false))
        return ResolveConflictIn(decision = decision, applyToAll = applyAll,
            targetMediaId = targetId.takeIf { decision == "keep_selected" }, confirmedOverwrite = decision == "keep_selected")
    }
}

/** Conflict resolution as its own bordered widget, so it reads as a separate step from the upload row. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun ConflictControls(
    row: UploadRecord, busy: Boolean, onResolve: (String, ResolveConflictIn) -> Unit, onRefresh: suspend () -> Unit,
    onPreview: suspend (String, ConflictTarget, File) -> Unit,
    canMutate: Boolean = true,
    onDismiss: () -> Unit = {}, dismissEnabled: Boolean = false,
) {
    val context = LocalContext.current
    val targets = remember(row.status?.conflicts) { conflictTargets(row.status) }
    var choice by remember { mutableStateOf(ConflictSelection(targetId = targets.firstOrNull()?.mediaId)) }
    var refreshAttempt by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val blocked = !canMutate || busy || refreshing || row.pendingDecision != null
    LaunchedEffect(canMutate) { if (!canMutate) choice = choice.preview(false) }
    val target = targets.find { it.mediaId == choice.targetId }
    val overwrite = choice.decision == "keep_selected"
    Surface(Modifier.fillMaxWidth().testTag("conflict-widget"), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (overwrite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant)) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(MergeIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.conflict_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).semantics { heading() })
            IconAction(stringResource(R.string.refresh), Icons.Default.Refresh, canMutate && !busy && !refreshing) { scope.launch {
                choice = choice.preview(false); refreshing = true; refreshFailed = false
                try { onRefresh() }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { refreshFailed = true }
                finally { refreshAttempt++; refreshing = false }
            } }
            IconAction(stringResource(R.string.upload_dismiss), Icons.Default.Delete, dismissEnabled, onClick = onDismiss)
        }
        if (targets.size > 1) FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            targets.forEachIndexed { index, value ->
                FilterChip(value == target, onClick = { choice = choice.target(value.mediaId) }, enabled = !blocked,
                    label = { Text("#${index + 1} · ${formattedTime(value.uploadedAt)}") }, leadingIcon = { Icon(ImageIcon, null, Modifier.size(16.dp)) })
            }
        }
        if (target != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(FileIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Text(target.filename, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text(stringResource(R.string.conflict_metadata, Formatter.formatShortFileSize(context, target.sizeBytes), formattedTime(target.uploadedAt)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!canMutate) InfoNote(stringResource(R.string.offline_media))
            else if (!refreshing) key(target, refreshAttempt) { ConflictPreview(row.id, target, onPreview, { choice = choice.preview(it) }) }
        } else InfoNote(stringResource(R.string.conflict_no_target))
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((decision, label, image) in listOf(Triple("keep_both", R.string.conflict_keep_both, Icons.Default.AddCircle),
                Triple("keep_selected", R.string.conflict_keep_selected, UploadIcon), Triple("keep_target", R.string.conflict_keep_target, ShieldIcon))) {
                FilterChip(choice.decision == decision, onClick = { choice = choice.choose(decision) },
                    enabled = !blocked && (decision != "keep_selected" || target != null),
                    label = { Text(stringResource(label)) }, leadingIcon = { Icon(image, null, Modifier.size(16.dp)) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ConflictCheckbox(choice.applyAll, !blocked, R.string.conflict_apply_all) { choice = choice.bulk(it) } }
            InfoNote(stringResource(R.string.conflict_bulk_help), Modifier.width(48.dp))
        }
        if (overwrite) {
            InfoNote(stringResource(R.string.conflict_warning), error = true, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
            if (choice.applyAll) InfoNote(stringResource(R.string.conflict_bulk_warning), error = true)
            ConflictCheckbox(choice.confirmed, !blocked && choice.previewReady, R.string.conflict_confirm) { choice = choice.copy(confirmed = it) }
        }
        if (refreshing) InfoNote(stringResource(R.string.loading), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (refreshFailed) InfoNote(stringResource(R.string.unknown_error), error = true)
        if (row.pendingDecision != null && !busy) InfoNote(stringResource(R.string.conflict_uncertain), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (busy) InfoNote(stringResource(R.string.conflict_resolving), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        ActionRow {
            Button(onClick = {
                val body = choice.body()
                choice = choice.copy(confirmed = false)
                onResolve(row.id, body)
            }, enabled = choice.canApply(blocked), colors = if (overwrite) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError) else ButtonDefaults.buttonColors()) {
                IconLabel(if (overwrite) Icons.Default.Warning else Icons.Default.Check, stringResource(if (overwrite) R.string.conflict_overwrite else R.string.conflict_apply))
            }
        }
    }
    }
}

@Composable private fun ConflictCheckbox(checked: Boolean, enabled: Boolean, label: Int, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun ConflictPreview(id: String, target: ConflictTarget, load: suspend (String, ConflictTarget, File) -> Unit, onReady: (Boolean) -> Unit) {
    val context = LocalContext.current
    val loader by rememberUpdatedState(load)
    val ready by rememberUpdatedState(onReady)
    var attempt by remember { mutableIntStateOf(0) }
    var image by remember(attempt) { mutableStateOf<Bitmap?>(null) }
    var video by remember(attempt) { mutableStateOf<File?>(null) }
    var loading by remember(attempt) { mutableStateOf(true) }
    var failed by remember(attempt) { mutableStateOf(false) }
    val label = stringResource(R.string.conflict_preview, target.filename)
    DisposableEffect(image) {
        val bitmap = image
        onDispose { bitmap?.recycle() }
    }
    LaunchedEffect(target, attempt) {
        var file: File? = null
        try {
            ready(false)
            val temporary = withContext(Dispatchers.IO) {
                val directory = context.cacheDir.resolve("conflict-previews")
                check(directory.isDirectory || directory.mkdirs())
                File.createTempFile("target-", if (target.contentType == "video/mp4") ".mp4" else ".jpg", directory).also { file = it }
            }
            loader(id, target, temporary)
            if (target.contentType == "video/mp4") video = temporary
            else {
                image = withContext(Dispatchers.Default) {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(temporary.absolutePath, options)
                    require(options.outWidth in 1..16384 && options.outHeight in 1..16384)
                    options.inJustDecodeBounds = false
                    options.inSampleSize = 1
                    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 1024) options.inSampleSize *= 2
                    BitmapFactory.decodeFile(temporary.absolutePath, options) ?: error("Invalid preview")
                }
                loading = false
                ready(true)
            }
            awaitCancellation()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            failed = true; loading = false; ready(false)
        }
        catch (_: Exception) { failed = true; loading = false; ready(false) }
        finally { file?.delete() }
    }
    image?.let { Image(it.asImageBitmap(), contentDescription = label, modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)) }
    video?.let { file -> key(file) {
        NativeVideo(file, label, { loading = false; ready(true) }, { file.delete(); failed = true; loading = false; video = null; ready(false) })
    } }
    if (loading) InfoNote(stringResource(R.string.conflict_preview_loading), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    if (failed) {
        InfoNote(stringResource(R.string.conflict_preview_failed), error = true, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        ActionRow { TextButton(onClick = { ready(false); attempt++ }) { IconLabel(Icons.Default.Refresh, stringResource(R.string.retry)) } }
    }
}

/** Cover frame with a play button; playback happens full screen in the device's default video player, never inline. */
@Composable internal fun NativeVideo(file: File, label: String, onReady: () -> Unit, onError: () -> Unit, onDuration: (Double) -> Unit = {}, modifier: Modifier = Modifier.fillMaxWidth().height(240.dp)) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ready by rememberUpdatedState(onReady)
    val error by rememberUpdatedState(onError)
    val duration by rememberUpdatedState(onDuration)
    var frame by remember(file) { mutableStateOf<Bitmap?>(null) }
    var noPlayer by remember(file) { mutableStateOf(false) }
    DisposableEffect(frame) {
        val bitmap = frame
        onDispose { bitmap?.recycle() }
    }
    LaunchedEffect(file) {
        val cover = withContext(Dispatchers.IO) { runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }?.let { duration(it / 1000.0) }
                retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 720, 1280)
            } finally { retriever.release() }
        } }
        cover.onSuccess { frame = it; ready() }.onFailure { error() }
    }
    val play = stringResource(R.string.media_play)
    Box(modifier.background(Color.Black, MaterialTheme.shapes.medium).semantics { contentDescription = label }
        .clickable(role = Role.Button, onClickLabel = play) { scope.launch {
            try {
                // The caller deletes [file] on dispose, but the external player reads after this screen may be gone: hand it an overwritten copy.
                val uri = withContext(Dispatchers.IO) {
                    val target = context.cacheDir.resolve("shared").apply { check(isDirectory || mkdirs()) }.resolve("preview.${file.extension.ifEmpty { "mp4" }}")
                    file.copyTo(target, overwrite = true)
                    FileProvider.getUriForFile(context, "${context.packageName}.files", target)
                }
                context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, context.contentResolver.getType(uri) ?: "video/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                noPlayer = false
            } catch (e: CancellationException) { throw e }
            catch (_: ActivityNotFoundException) { noPlayer = true }
            catch (_: Exception) { error() }
        } }, contentAlignment = Alignment.Center) {
        frame?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)) {
            Icon(Icons.Default.PlayArrow, contentDescription = play, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(12.dp).size(40.dp))
        }
    }
    if (noPlayer) InfoNote(stringResource(R.string.media_player_missing), error = true)
}
