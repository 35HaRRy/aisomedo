package com.dojo.aisomedo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dojo.aisomedo.R

/** [compact] swaps the arrows for −/+ and tightens padding, for list rows such as activity events.
 *  [fill] makes a fixed-height widget: no toggle, always open, and the body scrolls inside the card
 *  unless [scroll] is false (the body then has a bounded height its children can fill with weight).
 *  [titleMaxLines] truncates the title with an ellipsis; callers with long identifiers (file/folder names) keep wrapping. */
@Composable fun CollapsiblePanel(title: String, modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}, initiallyExpanded: Boolean = true,
    icon: ImageVector? = null, leading: (@Composable () -> Unit)? = null, titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
    compact: Boolean = false, fill: Boolean = false, scroll: Boolean = true, titleMaxLines: Int = Int.MAX_VALUE, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded || fill) }
    val holder = rememberSaveableStateHolder()
    val state = stringResource(if (expanded) R.string.panel_expanded else R.string.panel_collapsed)
    val toggleLabel = stringResource(if (expanded) R.string.panel_collapse else R.string.panel_expand, title)
    // Same bordered card as the web panels (.summary-sheet / .pending-section).
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp).then(if (fill) Modifier.fillMaxHeight() else Modifier), verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(enabled = !fill, onClickLabel = toggleLabel) { expanded = !expanded }.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                icon?.let { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(if (compact) 18.dp else 22.dp)) }
                leading?.invoke()
                Text(title, style = titleStyle, maxLines = titleMaxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            }
            if (expanded) actions()
            if (!fill) IconButton(onClick = { expanded = !expanded }, modifier = Modifier.semantics { stateDescription = state }) {
                Icon(if (compact) (if (expanded) MinusIcon else PlusIcon) else if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = toggleLabel)
            }
        }
        if (expanded) holder.SaveableStateProvider("body") {
            Column(Modifier.padding(bottom = 8.dp).then(if (fill) Modifier.weight(1f).then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier) else Modifier), verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp), content = content)
        }
    }
    }
}
