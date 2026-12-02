package io.github.ikaridevgit.unofficialmonsender.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ikaridevgit.unofficialmonsender.R
import io.github.ikaridevgit.unofficialmonsender.data.monloader.SendOptions
import io.github.ikaridevgit.unofficialmonsender.data.settings.Destination
import io.github.ikaridevgit.unofficialmonsender.data.settings.DestinationRule
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonButton
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonLink
import io.github.ikaridevgit.unofficialmonsender.ui.components.PromptPrefix
import io.github.ikaridevgit.unofficialmonsender.ui.components.monFieldColors
import io.github.ikaridevgit.unofficialmonsender.ui.folders.DestinationEditor
import io.github.ikaridevgit.unofficialmonsender.ui.folders.DestinationInfo
import io.github.ikaridevgit.unofficialmonsender.ui.folders.FolderSource
import io.github.ikaridevgit.unofficialmonsender.ui.folders.destinationText
import io.github.ikaridevgit.unofficialmonsender.ui.theme.MonColors

/** What the prompt needs to offer folders: where to read them, and the user's favorites. */
class PromptFolders(
    val source: FolderSource,
    val favorites: List<Destination>,
    val onToggleFavorite: (Destination) -> Unit,
)

/** Folder only, from the row under the link; or everything a send can carry, from a long press. */
enum class OptionsEditor { FOLDER, ALL }

/**
 * Where the link will go, under its card: tap to pick another folder. Says which rule chose it,
 * and what else the send carries.
 */
@Composable
fun DestinationRow(
    options: SendOptions,
    fallback: Destination,
    rule: DestinationRule?,
    ruleLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = buildList {
        if (options.tags.isNotEmpty()) add(pluralStringResource(R.plurals.options_tags_summary, options.tags.size, options.tags.size))
        if (options.maxItems > 0) add(pluralStringResource(R.plurals.options_max_summary, options.maxItems, options.maxItems))
        if (rule != null && options.destination == rule.destination && ruleLabel != null) {
            add(stringResource(R.string.destination_from_rule, ruleLabel))
        }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        color = MonColors.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MonColors.border),
    ) {
        Row(
            modifier = Modifier
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.destination_change), onClick = onClick)
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.destination_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MonColors.fgDim,
                )
                Text(
                    text = destinationText(options.destination, fallback),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MonColors.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (extras.isNotEmpty()) {
                    Text(
                        text = extras.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MonColors.fgDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            MonLink(text = stringResource(R.string.destination_change), onClick = onClick)
        }
    }
}

/**
 * The sheet for picking the folder and, from a long press, the rest of a send's options. Changes
 * apply to this send only. Tapping outside or [Done] keeps them; [Send] sends right away.
 */
@Composable
fun SendOptionsSheet(
    editor: OptionsEditor,
    options: SendOptions,
    onChange: (SendOptions) -> Unit,
    folders: PromptFolders,
    info: DestinationInfo,
    category: String?,
    onDone: () -> Unit,
    onSend: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxSheet = maxHeight * 0.88f
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown()
                        onDone()
                    }
                },
        )
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .imePadding()
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = maxSheet),
            color = MonColors.surface,
            border = BorderStroke(1.dp, MonColors.border),
            shadowElevation = 24.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(if (editor == OptionsEditor.ALL) R.string.options_title else R.string.destination_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MonColors.fg,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.options_paused),
                        style = MaterialTheme.typography.labelSmall,
                        color = MonColors.fgDim,
                    )
                }
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    DestinationEditor(
                        value = options.destination,
                        onChange = { onChange(options.copy(destination = it)) },
                        info = info,
                        source = folders.source,
                        favorites = folders.favorites,
                        onToggleFavorite = folders.onToggleFavorite,
                        category = category,
                        startBrowsing = editor == OptionsEditor.FOLDER,
                    )
                    if (editor == OptionsEditor.ALL) {
                        Spacer(Modifier.size(16.dp))
                        TagsField(tags = options.tags, onChange = { onChange(options.copy(tags = it)) })
                        Spacer(Modifier.size(16.dp))
                        MaxItemsField(value = options.maxItems, onChange = { onChange(options.copy(maxItems = it)) })
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonButton(stringResource(R.string.options_done), onClick = onDone)
                    MonButton(stringResource(R.string.overlay_action_send), onClick = onSend, accent = true)
                }
            }
        }
    }
}

/** Extra tags for every post the send adds; a space, comma or Done ends a tag. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsField(tags: List<String>, onChange: (List<String>) -> Unit) {
    var input by remember { mutableStateOf("") }

    fun take(raw: String, all: Boolean) {
        val parts = raw.split(' ', ',', '\n')
        val done = if (all) parts else parts.dropLast(1)
        val added = done.map { it.trim() }.filter { it.isNotEmpty() && it !in tags }.distinct()
        if (added.isNotEmpty()) onChange((tags + added).take(SendOptions.MAX_TAGS))
        input = if (all) "" else parts.last()
    }

    Column {
        Text(
            text = stringResource(R.string.options_tags).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MonColors.fgDim,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                tags.forEach { tag ->
                    val remove = stringResource(R.string.options_tag_remove, tag)
                    Text(
                        text = "$tag ×",
                        style = MaterialTheme.typography.labelLarge,
                        color = MonColors.link,
                        modifier = Modifier
                            .background(MonColors.input)
                            .border(1.dp, MonColors.border)
                            .clickable(role = Role.Button) { onChange(tags - tag) }
                            .semantics { contentDescription = remove }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { value ->
                if (value.any { it == ' ' || it == ',' || it == '\n' }) take(value, all = false) else input = value
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.options_tags_hint)) },
            prefix = { PromptPrefix() },
            colors = monFieldColors(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onDone = { take(input, all = true) }),
        )
    }
}

/** At most this many posts from a search; empty keeps MonLoader's own limit. */
@Composable
private fun MaxItemsField(value: Int, onChange: (Int) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.options_max).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MonColors.fgDim,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        OutlinedTextField(
            value = if (value > 0) value.toString() else "",
            onValueChange = { text ->
                val digits = text.filter(Char::isDigit).take(MAX_DIGITS)
                onChange(digits.toIntOrNull() ?: 0)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.options_max_hint)) },
            prefix = { PromptPrefix() },
            colors = monFieldColors(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        )
        Text(
            text = stringResource(R.string.options_max_detail),
            style = MaterialTheme.typography.bodySmall,
            color = MonColors.fgDim,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private const val MAX_DIGITS = 6
