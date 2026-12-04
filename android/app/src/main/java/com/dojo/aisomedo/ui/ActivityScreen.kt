package com.dojo.aisomedo.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dojo.aisomedo.R
import com.dojo.aisomedo.api.*
import kotlinx.serialization.json.*
import java.time.Instant

private val actorJson = Json { ignoreUnknownKeys = true }

fun activityActorLabel(actor: JsonElement): String? = when (actor) {
    is JsonPrimitive -> actor.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
    is JsonObject -> runCatching { actorJson.decodeFromJsonElement<ClientRefOut>(actor).name.takeIf { it.isNotBlank() } }.getOrNull()
    else -> null
}

@Composable fun LastFetchedAt(fetchedAt: Long?, tag: String) {
    fetchedAt?.let { Text(stringResource(R.string.last_fetch, formattedTime(Instant.ofEpochMilli(it).toString())),
        modifier = Modifier.testTag(tag), style = MaterialTheme.typography.bodySmall) }
}
@Composable fun ActivityScreen(page: ActivityPageOut?, fetchedAt: Long?) {
    LastFetchedAt(fetchedAt, "activity-fetched-at")
    if (page == null) Text(stringResource(R.string.cache_unavailable))
    else if (page.events.isEmpty()) EmptyState(stringResource(R.string.activity_empty))
    else page.events.forEach { event -> key(event.id) {
        val code = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
        CollapsiblePanel(event.action, compact = true, titleStyle = code,
            leading = { Icon(CodeIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }) {
            ActivityDetail(Icons.Default.DateRange, formattedTime(event.occurredAt))
            ActivityDetail(actorIcon(event.actor), activityActorLabel(event.actor) ?: stringResource(R.string.activity_actor_unknown))
        }
    } }
}

@Composable private fun ActivityDetail(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Literal actors are "cli"/"system"/"worker"; client actors carry kind "device" (mobile) or "browser". */
fun actorIcon(actor: JsonElement): ImageVector {
    val kind = when (actor) {
        is JsonPrimitive -> actor.contentOrNull
        is JsonObject -> (actor["kind"] as? JsonPrimitive)?.contentOrNull
        else -> null
    }?.lowercase()
    return when (kind) {
        "cli" -> TerminalIcon; "device", "mobile", "android" -> PhoneIcon; "browser", "web" -> Globe
        "system", "worker" -> Icons.Default.Build; else -> Icons.Default.Person
    }
}
