package io.github.ikaridevgit.unofficialmonsender.ui.folders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.ikaridevgit.unofficialmonsender.R
import io.github.ikaridevgit.unofficialmonsender.appContainer
import io.github.ikaridevgit.unofficialmonsender.data.settings.AppSettings
import io.github.ikaridevgit.unofficialmonsender.data.settings.Destination
import io.github.ikaridevgit.unofficialmonsender.link.Links
import io.github.ikaridevgit.unofficialmonsender.ui.components.GroupDivider
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonButton
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonLink
import io.github.ikaridevgit.unofficialmonsender.ui.components.PromptPrefix
import io.github.ikaridevgit.unofficialmonsender.ui.components.SectionHeader
import io.github.ikaridevgit.unofficialmonsender.ui.components.SettingsGroup
import io.github.ikaridevgit.unofficialmonsender.ui.components.SettingsRow
import io.github.ikaridevgit.unofficialmonsender.ui.components.SwitchRow
import io.github.ikaridevgit.unofficialmonsender.ui.components.monFieldColors
import io.github.ikaridevgit.unofficialmonsender.ui.filters.AppIcon
import io.github.ikaridevgit.unofficialmonsender.ui.filters.FilterScaffold
import io.github.ikaridevgit.unofficialmonsender.ui.theme.MonColors
import io.github.ikaridevgit.unofficialmonsender.util.InstalledApp
import io.github.ikaridevgit.unofficialmonsender.util.appLabel
import io.github.ikaridevgit.unofficialmonsender.util.launchableApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the destination dialog is editing: a new favorite, or the folder of a site or an app. */
private sealed interface Editing {
    val initial: Destination

    data class Favorite(override val initial: Destination = Destination(), val replacing: Destination? = null) : Editing
    data class Site(val host: String, override val initial: Destination) : Editing
    data class App(val pkg: String, override val initial: Destination) : Editing
}

/**
 * Favorite folders, and the folder each site or app sends to. A folder picked on the prompt wins,
 * then a site's, then an app's; with none, MonLoader's own settings decide.
 */
@Composable
fun FoldersScreen(
    settings: AppSettings,
    suggestions: List<String>,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val source = remember { context.appContainer.folderSource }
    val info = rememberDestinationInfo(source)
    var editing by remember { mutableStateOf<Editing?>(null) }
    var pickingApp by rememberSaveable { mutableStateOf(false) }
    val fallback = info.fallback(null)

    FilterScaffold(title = stringResource(R.string.folders_title), onBack = onBack) { padding ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
            item {
                Text(
                    text = stringResource(R.string.folders_explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            item {
                SettingsGroup {
                    SwitchRow(
                        title = stringResource(R.string.setting_folder_row),
                        subtitle = stringResource(R.string.setting_folder_row_detail),
                        checked = settings.folderRow,
                        onCheckedChange = { on -> onUpdate { it.copy(folderRow = on) } },
                    )
                }
            }

            item { SectionHeader(stringResource(R.string.favorites_label)) }
            item {
                SettingsGroup {
                    settings.favoriteFolders.forEachIndexed { index, fav ->
                        if (index > 0) GroupDivider()
                        RuleRow(
                            title = favoriteLabel(fav),
                            subtitle = null,
                            onEdit = { editing = Editing.Favorite(fav, replacing = fav) },
                            onRemove = { onUpdate { it.copy(favoriteFolders = it.favoriteFolders - fav) } },
                        )
                    }
                    if (settings.favoriteFolders.isNotEmpty()) GroupDivider()
                    AddRow(stringResource(R.string.favorites_add)) { editing = Editing.Favorite() }
                }
            }

            item { SectionHeader(stringResource(R.string.folders_sites)) }
            item {
                SettingsGroup {
                    HostInput(
                        suggestions = suggestions.filter { it !in settings.siteFolders },
                        onAdd = { host -> editing = Editing.Site(host, settings.siteFolders[host] ?: Destination()) },
                    )
                    settings.siteFolders.toSortedMap().forEach { (host, dest) ->
                        GroupDivider()
                        RuleRow(
                            title = host,
                            subtitle = destinationText(dest, fallback).text,
                            onEdit = { editing = Editing.Site(host, dest) },
                            onRemove = { onUpdate { it.copy(siteFolders = it.siteFolders - host) } },
                        )
                    }
                }
            }

            item { SectionHeader(stringResource(R.string.folders_apps)) }
            item {
                SettingsGroup {
                    val labeled = settings.appFolders.entries
                        .map { (pkg, dest) -> Triple(pkg, context.appLabel(pkg) ?: pkg, dest) }
                        .sortedBy { it.second.lowercase() }
                    labeled.forEach { (pkg, label, dest) ->
                        RuleRow(
                            title = label,
                            subtitle = destinationText(dest, fallback).text,
                            leading = { AppIcon(pkg) },
                            onEdit = { editing = Editing.App(pkg, dest) },
                            onRemove = { onUpdate { it.copy(appFolders = it.appFolders - pkg) } },
                        )
                        GroupDivider()
                    }
                    AddRow(stringResource(R.string.folders_add_app)) { pickingApp = true }
                }
            }
        }
    }

    if (pickingApp) {
        AppPickerDialog(
            exclude = settings.appFolders.keys,
            onPick = { pkg ->
                pickingApp = false
                editing = Editing.App(pkg, Destination())
            },
            onDismiss = { pickingApp = false },
        )
    }

    editing?.let { edit ->
        DestinationDialog(
            title = when (edit) {
                is Editing.Favorite -> stringResource(R.string.favorites_add)
                is Editing.Site -> edit.host
                is Editing.App -> context.appLabel(edit.pkg) ?: edit.pkg
            },
            initial = edit.initial,
            source = source,
            info = info,
            favorites = settings.favoriteFolders,
            onDismiss = { editing = null },
            onSave = { dest ->
                editing = null
                onUpdate {
                    when (edit) {
                        is Editing.Favorite -> it.copy(
                            favoriteFolders = (it.favoriteFolders.filter { f -> f != edit.replacing && f != dest } + dest),
                        )
                        is Editing.Site -> it.copy(siteFolders = it.siteFolders + (edit.host to dest))
                        is Editing.App -> it.copy(appFolders = it.appFolders + (edit.pkg to dest))
                    }
                }
            },
            onToggleFavorite = { dest ->
                onUpdate {
                    it.copy(favoriteFolders = if (dest in it.favoriteFolders) it.favoriteFolders - dest else it.favoriteFolders + dest)
                }
            },
            showFavorites = edit !is Editing.Favorite,
        )
    }
}

@Composable
private fun RuleRow(
    title: String,
    subtitle: String?,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
) {
    val remove = stringResource(R.string.action_remove_host, title)
    SettingsRow(
        title = title,
        subtitle = subtitle,
        leading = leading,
        onClick = onEdit,
        trailing = {
            MonLink(
                text = "×",
                onClick = onRemove,
                color = MonColors.error,
                modifier = Modifier.semantics { contentDescription = remove },
            )
        },
    )
}

@Composable
private fun AddRow(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "[$text]", style = MaterialTheme.typography.labelLarge, color = MonColors.link)
    }
}

/** A site to give a folder: typed, or one of MonLoader's sites as the typing narrows them. */
@Composable
private fun HostInput(suggestions: List<String>, onAdd: (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var invalid by rememberSaveable { mutableStateOf(false) }

    fun add(raw: String) {
        val host = Links.normalizeHostRule(raw)
        if (host == null) {
            invalid = true
        } else {
            onAdd(host)
            input = ""
            invalid = false
        }
    }

    Column {
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                invalid = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
            placeholder = { Text(stringResource(R.string.sites_input_hint)) },
            prefix = { PromptPrefix() },
            colors = monFieldColors(),
            singleLine = true,
            isError = invalid,
            supportingText = if (invalid) {
                { Text(stringResource(R.string.sites_input_invalid)) }
            } else {
                null
            },
            trailingIcon = {
                IconButton(onClick = { add(input) }, enabled = input.isNotBlank()) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add))
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) add(input) }),
        )
        val query = input.trim().lowercase().removePrefix("www.")
        val matches = if (query.isEmpty()) emptyList() else suggestions.filter { query in it }.take(MAX_SUGGESTIONS)
        if (matches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                matches.forEach { domain ->
                    Text(
                        text = "+ $domain",
                        style = MaterialTheme.typography.labelLarge,
                        color = MonColors.link,
                        modifier = Modifier
                            .background(MonColors.input)
                            .border(1.dp, MonColors.border)
                            .clickable(role = Role.Button) { add(domain) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationDialog(
    title: String,
    initial: Destination,
    source: FolderSource,
    info: DestinationInfo,
    favorites: List<Destination>,
    onDismiss: () -> Unit,
    onSave: (Destination) -> Unit,
    onToggleFavorite: (Destination) -> Unit,
    showFavorites: Boolean,
) {
    var value by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .imePadding()
                .fillMaxWidth(),
            color = MonColors.surface,
            border = BorderStroke(1.dp, MonColors.border),
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MonColors.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp),
                )
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    DestinationEditor(
                        value = value,
                        onChange = { value = it },
                        info = info,
                        source = source,
                        favorites = if (showFavorites) favorites else emptyList(),
                        onToggleFavorite = onToggleFavorite,
                        startBrowsing = true,
                        showSaveFavorite = showFavorites,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    MonButton(stringResource(R.string.action_cancel), onClick = onDismiss)
                    MonButton(
                        text = stringResource(R.string.action_save),
                        onClick = { onSave(value.cleaned()) },
                        enabled = !value.cleaned().isDefault,
                        accent = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppPickerDialog(exclude: Set<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { context.launchableApps() }
    }
    var query by rememberSaveable { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .imePadding()
                .fillMaxWidth(),
            color = MonColors.surface,
            border = BorderStroke(1.dp, MonColors.border),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.folders_add_app),
                    style = MaterialTheme.typography.titleMedium,
                    color = MonColors.fg,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.apps_search)) },
                    prefix = { PromptPrefix() },
                    colors = monFieldColors(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
                val list = apps
                if (list == null) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MonColors.link)
                    }
                } else {
                    val filtered = list.filter {
                        it.packageName !in exclude &&
                            (query.isBlank() || it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true))
                    }
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        items(filtered, key = { it.packageName }) { app ->
                            SettingsRow(
                                title = app.label,
                                subtitle = app.packageName,
                                leading = { AppIcon(app.packageName) },
                                onClick = { onPick(app.packageName) },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 14.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    MonButton(stringResource(R.string.action_cancel), onClick = onDismiss)
                }
            }
        }
    }
}

private const val MAX_SUGGESTIONS = 6
