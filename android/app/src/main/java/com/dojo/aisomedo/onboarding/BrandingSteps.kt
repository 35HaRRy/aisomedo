package com.dojo.aisomedo.onboarding

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.Toast
import android.provider.OpenableColumns
import android.media.MediaMetadataRetriever
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dojo.aisomedo.AppViewModel
import com.dojo.aisomedo.R
import com.dojo.aisomedo.api.readBounded
import com.dojo.aisomedo.ui.*
import kotlinx.coroutines.*
import java.io.InputStream

fun readBrandingImage(input: InputStream): ByteArray = readBounded(input, 10 * 1024 * 1024)

/** [frame] hosts the step inside a settings panel: it receives the header actions and the body. */
@Composable fun BrandingSteps(model: AppViewModel, cards: Boolean, onboarding: Boolean = true,
    frame: (@Composable (actions: @Composable RowScope.() -> Unit, content: @Composable () -> Unit) -> Unit)? = null) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reading by remember { mutableStateOf(false) }
    var selectedField by rememberSaveable { mutableStateOf("logo_asset") }
    var selectionBinding by rememberSaveable { mutableStateOf<String?>(null) }
    val step = if (cards) "cards" else "logo"
    val access = state.canConfigure(step)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && selectionBinding != null && selectionBinding == model.currentBinding) scope.launch {
            val field = selectedField
            val binding = selectionBinding
            reading = true
            try {
                var name: String? = null
                val bytes = withContext(Dispatchers.IO) {
                    val types = if (field == "logo_asset") listOf("image/png", "image/jpeg") else cardMediaTypes
                    require(context.contentResolver.getType(uri) in types)
                    name = try {
                        // The server rejects names with control characters; upload unnamed rather than fail over a cosmetic name.
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
                            ?.takeIf { n -> n.none(Char::isISOControl) }
                    } catch (_: Exception) { null }
                    context.contentResolver.openInputStream(uri)?.use(::readBrandingImage) ?: throw IllegalArgumentException("document")
                }
                model.uploadAsset(field, bytes, binding, name)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { model.pickerFailed() }
            finally { reading = false }
        }
    }
    val fields = if (cards) listOf("intro_asset", "outro_asset") else listOf("logo_asset")
    val choose = { field: String -> selectedField = field; selectionBinding = model.currentBinding; picker.launch(if (cards) cardMediaTypes.toTypedArray() else arrayOf("image/png", "image/jpeg")) }
    val saveCards = {
        state.branding?.let { branding ->
            model.saveCards(branding.introAsset, if (branding.introAsset != null) state.drafts["intro_duration"]?.toDoubleOrNull() else null,
                branding.outroAsset, if (branding.outroAsset != null) state.drafts["outro_duration"]?.toDoubleOrNull() else null)
        }
        Unit
    }
    // Hands the shown logo to an app the user picks; the copy is overwritten each time, like the video previews.
    val openLogo = { bytes: ByteArray, asset: String ->
        scope.launch {
            try {
                val png = asset.endsWith(".png")
                val uri = withContext(Dispatchers.IO) {
                    val target = context.cacheDir.resolve("shared").apply { check(isDirectory || mkdirs()) }.resolve(if (png) "logo-preview.png" else "logo-preview.jpg")
                    target.writeBytes(bytes)
                    FileProvider.getUriForFile(context, "${context.packageName}.files", target)
                }
                val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, if (png) "image/png" else "image/jpeg").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(view, null))
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { Toast.makeText(context, R.string.image_viewer_missing, Toast.LENGTH_LONG).show() }
        }
        Unit
    }
    val field: @Composable (String) -> Unit = { field ->
        val label = when (field) { "intro_asset" -> R.string.intro_card; "outro_asset" -> R.string.outro_card; else -> R.string.logo }
        val asset = when (field) { "intro_asset" -> state.branding?.introAsset; "outro_asset" -> state.branding?.outroAsset; else -> state.branding?.logoAsset }
        val clear = @Composable {
            if (cards && (asset != null || field in state.pendingAssets)) IconAction(
                stringResource(R.string.clear_named_card, stringResource(label)), Icons.Default.Delete, access && !reading) { model.clearCard(field) }
        }
        val retry = @Composable {
            if (field in state.pendingAssets) IconAction(stringResource(R.string.retry_asset), Icons.Default.Refresh, access && !reading) { model.retryAsset(field) }
        }
        if (frame == null) StepHeading(label, leading = { clear() }) {
            Button(onClick = { choose(field) }, enabled = !reading && access) { IconLabel(AddPhotoIcon, stringResource(if (cards) R.string.choose_card_media else R.string.choose_image)) }
            retry()
        } else if (cards) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(ImageIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(label), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            IconAction(stringResource(R.string.choose_card_media), AddPhotoIcon, !reading && access, tint = MaterialTheme.colorScheme.primary) { choose(field) }
            retry(); clear()
        } else ActionRow { retry() }
        val duration = @Composable { modifier: Modifier ->
            val key = field.replace("_asset", "_duration")
            OutlinedTextField(state.drafts[key].orEmpty(), { value -> if (value.isEmpty() || value.matches(Regex("[1-9][0-9]*")) && value.toLongOrNull() != null) model.setDraft(key, value, "cards") }, label = { Text(stringResource(R.string.card_duration)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), leadingIcon = { Icon(ClockIcon, contentDescription = null) },
                enabled = state.networkConnected && state.authoritative && step in state.configurationFresh, modifier = modifier)
        }
        // Only the committed asset is shown: a picked file appears once its upload and save succeed.
        val shown = asset?.takeIf { state.networkConnected }
        if (frame != null && cards) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Settings cards: a small thumbnail beside the duration keeps both cards on screen at once.
            shown?.let { BrandingPreview(model, it, label, thumbnail = Modifier.size(72.dp)) }
            duration(Modifier.weight(1f))
        } else {
            shown?.let {
                if (cards) BrandingPreview(model, it, label)
                else BrandingPreview(model, it, label, if (frame != null) state.branding?.logoName else null,
                    if (frame != null) state.branding?.logoUpdatedAt else null, onOpen = { bytes -> openLogo(bytes, it) })
            }
            if (cards) duration(Modifier.fillMaxWidth())
        }
        if (asset != null && !state.networkConnected) InfoNote(stringResource(R.string.offline_media))
        if (field in state.pendingAssets) InfoNote(stringResource(R.string.upload_pending), error = true)
    }
    val help = stringResource(if (cards) R.string.card_media_help else R.string.branding_help)
    // Progress is the app-wide bar; the settings panel carries the help in its header.
    val body = @Composable {
        if (frame == null) InfoNote(help)
        if (frame != null && cards) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Intro and outro stack as full-width cards so neither needs sideways scrolling.
            fields.forEach { name -> key(name) {
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { field(name) }
                }
            } }
        } else fields.forEach { name -> key(name) { field(name) } }
    }
    if (frame != null) frame({
        InfoAction(help)
        if (cards) IconAction(stringResource(R.string.save_cards), SaveIcon, access && !reading && state.branding != null, tint = MaterialTheme.colorScheme.primary, onClick = saveCards)
        else IconAction(stringResource(R.string.choose_image), AddPhotoIcon, !reading && access, tint = MaterialTheme.colorScheme.primary) { choose("logo_asset") }
    }) { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { body() } }
    else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (cards) StepHeading(R.string.cards) {
            Button(onClick = saveCards, enabled = access && !reading && state.branding != null) { IconLabel(SaveIcon, stringResource(R.string.save_cards)) }
            if (onboarding) TextButton(onClick = model::skipCards, enabled = access && !reading) { IconLabel(Icons.Default.ArrowForward, stringResource(R.string.skip_cards)) }
        }
        body()
    }
}
private val cardMediaTypes = listOf("image/png", "image/jpeg", "video/mp4", "video/quicktime", "video/webm", "video/x-matroska", "video/x-msvideo")

/** [name] and [updatedAt] (ISO time), when given, overlay the image's top-left and bottom-right corners.
 *  [thumbnail] sizes a fixed, cropped thumbnail instead of the full-width preview; [onOpen] makes the image a button that receives its bytes. */
@Composable private fun BrandingPreview(model: AppViewModel, asset: String, label: Int, name: String? = null, updatedAt: String? = null,
    thumbnail: Modifier? = null, onOpen: ((ByteArray) -> Unit)? = null) {
    val context = LocalContext.current
    var bitmap by remember(asset) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failed by remember(asset) { mutableStateOf(false) }
    var retry by remember(asset) { mutableIntStateOf(0) }
    var source by remember(asset) { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(asset, retry) {
        try {
            failed = false
            require(asset.startsWith("branding/assets/"))
            val bytes = model.preview("/api/settings/branding/assets/" + asset.removePrefix("branding/assets/"))
            source = bytes
            bitmap = withContext(Dispatchers.Default) {
                if (asset.substringAfterLast('.') in setOf("mp4", "mov", "webm", "mkv", "avi")) {
                    val temporary = withContext(Dispatchers.IO) { java.io.File.createTempFile("card-preview-", ".video", context.cacheDir).apply { writeBytes(bytes) } }
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(temporary.absolutePath)
                        retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 512, 512)
                    } finally { retriever.release(); temporary.delete() }
                } else {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                require(options.outWidth in 1..4096 && options.outHeight in 1..4096)
                options.inJustDecodeBounds = false
                options.inSampleSize = 1
                while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 1024) options.inSampleSize *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: throw IllegalArgumentException("image")
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failed = true }
    }
    val description = stringResource(R.string.image_preview, stringResource(label))
    if (thumbnail != null) {
        // Fixed box so the duration field beside it does not jump while the image loads or after a failure.
        Box(thumbnail.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            bitmap?.let { Image(it.asImageBitmap(), contentDescription = description, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
            if (failed) IconAction(stringResource(R.string.preview_failed), Icons.Default.Refresh, true, tint = MaterialTheme.colorScheme.error) { retry++ }
        }
        return
    }
    val open = stringResource(R.string.open_image)
    // Min height keeps the top and bottom pills apart on very wide, short images.
    bitmap?.let { image -> Box(Modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
        Image(image.asImageBitmap(), contentDescription = description, modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClickLabel = open) { source?.let(onOpen) } else Modifier))
        // Translucent pills keep the text legible on any image.
        val pill = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        // Capped at 70% width (hugging short names) so a long name never runs under the date.
        name?.let { Surface(Modifier.align(Alignment.TopStart).padding(6.dp).fillMaxWidth(0.7f).wrapContentWidth(Alignment.Start),
            shape = MaterialTheme.shapes.small, color = pill) {
            Text(it, Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } }
        updatedAt?.let { Surface(Modifier.align(Alignment.BottomEnd).padding(6.dp), shape = MaterialTheme.shapes.small, color = pill) {
            Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(12.dp))
                Text(formattedTime(it), style = MaterialTheme.typography.labelSmall)
            }
        } }
    } }
    if (failed) {
        InfoNote(stringResource(R.string.preview_failed), error = true)
        ActionRow { TextButton(onClick = { retry++ }) { IconLabel(Icons.Default.Refresh, stringResource(R.string.retry)) } }
    }
}
