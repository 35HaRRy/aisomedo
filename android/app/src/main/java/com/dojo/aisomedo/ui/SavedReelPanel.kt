package com.dojo.aisomedo.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dojo.aisomedo.R
import com.dojo.aisomedo.editor.MediaEditorState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable fun SavedReelPanel(editor: MediaEditorState, enabled: Boolean, onRender: () -> Unit, load: suspend (String, File) -> Unit) {
    val snapshot = editor.snapshot ?: return
    val ready = snapshot.renderStatus == "ready" && snapshot.renderPreviewUrl != null
    var metadata by remember(snapshot.renderPreviewUrl) { mutableStateOf<Double?>(null) }
    val duration = snapshot.renderDuration ?: metadata
    CollapsiblePanel(stringResource(R.string.media_saved_reel), Modifier.testTag("saved-reel-panel"), icon = MovieIcon, actions = {
        IconAction(stringResource(R.string.media_render), Icons.Default.Build, enabled && snapshot.montage.order.isNotEmpty() && snapshot.montage.durationComplete && !snapshot.montage.overLimit && snapshot.renderStatus !in setOf("queued", "processing"),
            onClick = onRender)
    }) {
        val status = stringResource(when (snapshot.renderStatus) {
            "queued" -> R.string.media_render_queued
            "processing" -> R.string.media_render_processing
            "failed" -> R.string.media_render_failed
            "ready" -> R.string.media_render_ready
            else -> R.string.media_not_rendered_body
        })
        InfoNote(if (ready && duration != null) "$status · ${String.format(Locale.ROOT, "%.2f s", duration)}" else status, error = snapshot.renderStatus == "failed")
        if (editor.dirty) InfoNote(stringResource(R.string.media_preview_draft_warning))
        if (ready) key(snapshot.renderPreviewUrl) {
            ReelPoster(snapshot.renderPreviewUrl!!, stringResource(R.string.media_saved_reel), load, onDuration = { metadata = it })
        }
    }
}

/** Cover frame with a play button; playback happens full screen in the device's default video player, never inline. */
@Composable private fun ReelPoster(url: String, label: String, load: suspend (String, File) -> Unit, onDuration: (Double) -> Unit) {
    val context = LocalContext.current
    val loader by rememberUpdatedState(load)
    val duration by rememberUpdatedState(onDuration)
    var attempt by remember { mutableIntStateOf(0) }
    var file by remember(attempt) { mutableStateOf<File?>(null) }
    var frame by remember(attempt) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(attempt) { mutableStateOf(false) }
    var noPlayer by remember { mutableStateOf(false) }
    DisposableEffect(frame) {
        val bitmap = frame
        onDispose { bitmap?.recycle() }
    }
    LaunchedEffect(url, attempt) {
        try {
            // Fixed name under cache/shared: the external player reads it after this screen may be gone, so it is overwritten, not deleted.
            val target = withContext(Dispatchers.IO) {
                context.cacheDir.resolve("shared").apply { check(isDirectory || mkdirs()) }.resolve("saved-reel.mp4")
            }
            val partial = withContext(Dispatchers.IO) { File.createTempFile("reel-", ".part", target.parentFile) }
            try {
                loader(url, partial)
                withContext(Dispatchers.IO) { check(partial.renameTo(target)) }
            } finally { withContext(Dispatchers.IO) { partial.delete() } }
            frame = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(target.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }?.let { duration(it / 1000.0) }
                    retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 720, 1280)
                } finally { retriever.release() }
            }
            file = target
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    val ready = file
    if (ready != null) Box(Modifier.fillMaxWidth().height(320.dp).background(Color.Black, MaterialTheme.shapes.medium).testTag("saved-reel-poster")
        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.media_play)) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", ready)
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                noPlayer = false
            } catch (_: ActivityNotFoundException) { noPlayer = true }
        }, contentAlignment = Alignment.Center) {
        frame?.let { Image(it.asImageBitmap(), contentDescription = label, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)) {
            Icon(Icons.Default.PlayArrow, contentDescription = stringResource(R.string.media_play), tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(12.dp).size(40.dp))
        }
    }
    else if (!failed) InfoNote(stringResource(R.string.media_preview_loading))
    if (failed) {
        InfoNote(stringResource(R.string.media_preview_failed), error = true)
        ActionRow { TextButton(onClick = { attempt++ }) { IconLabel(Icons.Default.Refresh, stringResource(R.string.retry)) } }
    }
    if (noPlayer) InfoNote(stringResource(R.string.media_player_missing), error = true)
}
