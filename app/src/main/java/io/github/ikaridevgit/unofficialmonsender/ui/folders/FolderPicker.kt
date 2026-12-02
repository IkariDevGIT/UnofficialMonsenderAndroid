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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.ikaridevgit.unofficialmonsender.R
import io.github.ikaridevgit.unofficialmonsender.data.monloader.Defaults
import io.github.ikaridevgit.unofficialmonsender.data.monloader.Folder
import io.github.ikaridevgit.unofficialmonsender.data.monloader.FolderPage
import io.github.ikaridevgit.unofficialmonsender.data.monloader.Gallery
import io.github.ikaridevgit.unofficialmonsender.data.monloader.MonLoaderRepository
import io.github.ikaridevgit.unofficialmonsender.data.settings.Destination
import io.github.ikaridevgit.unofficialmonsender.ui.components.MonLink
import io.github.ikaridevgit.unofficialmonsender.ui.components.PromptPrefix
import io.github.ikaridevgit.unofficialmonsender.ui.components.monFieldColors
import io.github.ikaridevgit.unofficialmonsender.ui.theme.MonColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the pickers read monbooru's galleries and folders from; null means they can't be listed. */
interface FolderSource {
    suspend fun galleries(): List<Gallery>?
    suspend fun defaults(): Defaults?
    suspend fun folders(gallery: String, path: String, page: Int): FolderPage?
    suspend fun search(gallery: String, query: String): List<Folder>?
}

class MonLoaderFolderSource(private val monLoader: MonLoaderRepository) : FolderSource {
    override suspend fun galleries() = monLoader.galleries()
    override suspend fun defaults() = monLoader.defaults()
    override suspend fun folders(gallery: String, path: String, page: Int) = monLoader.folders(gallery, path, page)
    override suspend fun search(gallery: String, query: String) = monLoader.searchFolders(gallery, query)
}

/**
 * MonLoader's galleries and defaults, read in the background. Until they arrive, or when they
 * can't be read, the fields still take typing.
 */
@Stable
class DestinationInfo internal constructor() {
    var galleries by mutableStateOf<List<Gallery>>(emptyList())
        internal set
    var defaults by mutableStateOf(Defaults())
        internal set

    /** Where a send goes for what it leaves empty: the site's own setting, else MonLoader's default. */
    fun fallback(category: String?): Destination {
        val site = category?.let { c -> defaults.sites.firstOrNull { it.name == c } }
        val gallery = site?.gallery?.ifEmpty { null }
            ?: defaults.gallery.ifEmpty { null }
            ?: galleries.firstOrNull { it.active }?.name.orEmpty()
        val folder = site?.folder?.ifEmpty { null } ?: defaults.folder
        return Destination(gallery, folder)
    }
}

@Composable
fun rememberDestinationInfo(source: FolderSource): DestinationInfo {
    val info = remember(source) { DestinationInfo() }
    LaunchedEffect(source) {
        launch { source.galleries()?.let { info.galleries = it } }
        launch { source.defaults()?.let { info.defaults = it } }
    }
    return info
}

/** "(inbox)" for a known fallback, "(default)" when MonLoader leaves it to monbooru. */
@Composable
fun blankLabel(fallback: String): String =
    if (fallback.isEmpty()) stringResource(R.string.destination_default) else "($fallback)"

/** "gallery: folder/" in one line, with the parts MonLoader decides shown dim and in parentheses. */
@Composable
fun destinationText(value: Destination, fallback: Destination) = buildAnnotatedString {
    val d = value.cleaned()
    val galleryBlank = blankLabel(fallback.gallery)
    val folderBlank = blankLabel(fallback.folder)
    if (d.gallery.isNotEmpty()) append(d.gallery) else withStyle(SpanStyle(color = MonColors.fgDim)) { append(galleryBlank) }
    withStyle(SpanStyle(color = MonColors.fgDim)) { append(" / ") }
    if (d.folder.isNotEmpty()) append(d.folder + "/") else withStyle(SpanStyle(color = MonColors.fgDim)) { append(folderBlank) }
}

/** A favorite as one short label: "folder/", or "gallery: folder/" when it names a gallery. */
@Composable
fun favoriteLabel(d: Destination): String {
    val folder = if (d.folder.isEmpty()) stringResource(R.string.destination_default) else d.folder + "/"
    return if (d.gallery.isEmpty()) folder else "${d.gallery}: $folder"
}

/**
 * Gallery, folder and favorites together, as one destination. [category] is MonLoader's name for
 * the link's site, so the blanks show that site's own defaults.
 */
@Composable
fun DestinationEditor(
    value: Destination,
    onChange: (Destination) -> Unit,
    info: DestinationInfo,
    source: FolderSource,
    favorites: List<Destination>,
    onToggleFavorite: (Destination) -> Unit,
    modifier: Modifier = Modifier,
    category: String? = null,
    startBrowsing: Boolean = false,
    showSaveFavorite: Boolean = true,
) {
    val fallback = info.fallback(category)
    Column(modifier) {
        FavoriteChips(
            favorites = favorites,
            current = value,
            onPick = onChange,
            onToggle = onToggleFavorite,
            showSave = showSaveFavorite,
        )
        GalleryField(
            value = value.gallery,
            galleries = info.galleries,
            blank = blankLabel(fallback.gallery),
            onChange = { onChange(value.copy(gallery = it)) },
        )
        Spacer(Modifier.size(12.dp))
        FolderPicker(
            value = value.folder,
            onValueChange = { onChange(value.copy(folder = it)) },
            gallery = value.gallery.ifEmpty { fallback.gallery },
            blank = blankLabel(fallback.folder),
            source = source,
            startBrowsing = startBrowsing,
        )
    }
}

/** One tap on a favorite takes its gallery and folder; the last chip saves or forgets the current one. */
@Composable
fun FavoriteChips(
    favorites: List<Destination>,
    current: Destination,
    onPick: (Destination) -> Unit,
    onToggle: (Destination) -> Unit,
    showSave: Boolean = true,
) {
    val here = current.cleaned()
    val saved = here in favorites
    val canSave = showSave && !here.isDefault
    if (favorites.isEmpty() && !canSave) return
    Column(Modifier.padding(bottom = 12.dp)) {
        FieldLabel(stringResource(R.string.favorites_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            favorites.forEach { fav ->
                Chip(text = "★ " + favoriteLabel(fav), active = fav == here, onClick = { onPick(fav) })
            }
            if (canSave) {
                Chip(
                    text = stringResource(if (saved) R.string.favorite_remove else R.string.favorite_add),
                    active = false,
                    color = if (saved) MonColors.error else MonColors.link,
                    onClick = { onToggle(here) },
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String, active: Boolean, onClick: () -> Unit, color: Color = MonColors.link) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (active) Color.White else color,
        maxLines = 1,
        modifier = Modifier
            .background(if (active) MonColors.accent else MonColors.input)
            .border(1.dp, if (active) MonColors.accent else MonColors.border)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MonColors.fgDim,
        modifier = modifier.padding(bottom = 6.dp),
    )
}

/** A gallery menu; the first entry leaves the gallery to MonLoader, as [blank] says. */
@Composable
fun GalleryField(value: String, galleries: List<Gallery>, blank: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val names = galleries.map { it.name }.let { if (value.isEmpty() || value in it) it else it + value }
    Column {
        FieldLabel(stringResource(R.string.gallery_label))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(MonColors.input)
                    .border(1.dp, MonColors.border)
                    .clickable(role = Role.DropdownList) { open = true }
                    .padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value.ifEmpty { blank },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (value.isEmpty()) MonColors.fgDim else MonColors.fg,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MonColors.fgDim)
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                offset = DpOffset(0.dp, 2.dp),
                shape = MaterialTheme.shapes.small,
                containerColor = MonColors.surface,
                border = BorderStroke(1.dp, MonColors.border),
            ) {
                (listOf("") + names).forEach { name ->
                    val selected = name == value
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = name.ifEmpty { blank },
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    selected -> MonColors.link
                                    name.isEmpty() -> MonColors.fgDim
                                    else -> MonColors.fg
                                },
                            )
                        },
                        trailingIcon = if (selected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = MonColors.link) }
                        } else {
                            null
                        },
                        onClick = {
                            open = false
                            onChange(name)
                        },
                    )
                }
            }
        }
    }
}

/**
 * The folder field of monbooru's and MonLoader's web UI: type a path (suggestions follow), or
 * [browse] the gallery's tree, or make a new folder under the current one. A folder that doesn't
 * exist yet is made by the send itself.
 */
@Composable
fun FolderPicker(
    value: String,
    onValueChange: (String) -> Unit,
    gallery: String,
    blank: String,
    source: FolderSource,
    modifier: Modifier = Modifier,
    startBrowsing: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    var browsing by remember { mutableStateOf(startBrowsing) }
    var focused by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<Folder>>(emptyList()) }
    var picked by remember { mutableStateOf<String?>(null) }
    val tree = remember(gallery, source) { FolderTree(source, gallery, scope) }
    val current = Destination.cleanFolder(value)

    LaunchedEffect(current, focused, gallery) {
        suggestions = emptyList()
        if (!focused || current.isEmpty() || current == picked) return@LaunchedEffect
        delay(SUGGEST_DELAY_MS)
        suggestions = source.search(gallery, current).orEmpty()
    }
    LaunchedEffect(browsing, tree) {
        if (browsing) tree.reload(current)
    }

    fun pick(path: String) {
        picked = path
        suggestions = emptyList()
        onValueChange(path)
    }

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(stringResource(R.string.folder_label), Modifier.weight(1f))
            MonLink(
                text = stringResource(if (browsing) R.string.folder_close else R.string.folder_browse),
                onClick = { browsing = !browsing },
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = {
                picked = null
                onValueChange(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused },
            placeholder = { Text(blank) },
            prefix = { PromptPrefix() },
            colors = monFieldColors(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, autoCorrectEnabled = false),
            keyboardActions = KeyboardActions(onDone = { suggestions = emptyList() }),
        )
        if (suggestions.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .background(MonColors.surface)
                    .border(1.dp, MonColors.border),
            ) {
                suggestions.forEach { folder ->
                    FolderLine(
                        text = folder.path + "/",
                        count = folder.images,
                        active = folder.path == current,
                        onClick = { pick(folder.path) },
                    )
                }
            }
        }
        if (browsing) {
            FolderTreePanel(tree = tree, value = current, blank = blank, onPick = ::pick)
        }
    }
}

@Composable
private fun FolderTreePanel(tree: FolderTree, value: String, blank: String, onPick: (String) -> Unit) {
    var adding by remember(tree) { mutableStateOf(false) }
    var newName by remember(tree) { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val under = if (value.isEmpty()) "" else "$value/"

    fun takeNew() {
        val name = Destination.cleanFolder(newName)
        if (name.isNotEmpty()) onPick(under + name)
        adding = false
        newName = ""
    }

    LaunchedEffect(adding) { if (adding) focus.requestFocus() }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .heightIn(max = TREE_MAX_HEIGHT)
            .background(MonColors.input)
            .border(1.dp, MonColors.border),
    ) {
        item(key = "blank") {
            FolderLine(text = blank, dim = true, active = value.isEmpty(), onClick = { onPick("") })
        }
        items(tree.items(), key = { it.key }) { entry ->
            when (entry) {
                is TreeEntry.Node -> {
                    val f = entry.folder
                    val label = stringResource(if (entry.open) R.string.folder_collapse else R.string.folder_expand, f.name)
                    FolderLine(
                        text = f.name + "/",
                        count = f.images,
                        depth = entry.depth,
                        active = f.path == value,
                        onClick = { onPick(f.path) },
                        toggle = if (f.folders > 0) {
                            { TreeToggle(open = entry.open, label = label) { tree.toggle(f.path, value) } }
                        } else {
                            null
                        },
                    )
                }
                is TreeEntry.More -> Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = indent(entry.depth) + TOGGLE_WIDTH),
                ) {
                    MonLink(
                        text = stringResource(R.string.folder_more),
                        onClick = { tree.more(entry.path, value) },
                        color = MonColors.fgDim,
                    )
                }
                is TreeEntry.Loading -> Box(
                    Modifier
                        .padding(start = indent(entry.depth) + TOGGLE_WIDTH, top = 10.dp, bottom = 10.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = MonColors.link)
                }
                is TreeEntry.Unavailable -> Text(
                    text = stringResource(R.string.folders_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MonColors.fgDim,
                    modifier = Modifier.padding(start = indent(entry.depth) + TOGGLE_WIDTH, top = 10.dp, bottom = 10.dp),
                )
            }
        }
        item(key = "new") {
            if (!adding) {
                Row(Modifier.padding(start = TOGGLE_WIDTH)) {
                    MonLink(text = stringResource(R.string.folder_new), onClick = { adding = true })
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp + TOGGLE_WIDTH, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (under.isNotEmpty()) {
                        Text(
                            text = under,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MonColors.fgDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    BasicTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MonColors.fg),
                        cursorBrush = SolidColor(MonColors.link),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done, autoCorrectEnabled = false),
                        keyboardActions = KeyboardActions(onDone = { takeNew() }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focus)
                            .background(MonColors.surface)
                            .border(1.dp, MonColors.accent)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        decorationBox = { inner ->
                            if (newName.isEmpty()) {
                                Text(stringResource(R.string.folder_new_hint), style = MaterialTheme.typography.bodyMedium, color = MonColors.fgDim)
                            }
                            inner()
                        },
                    )
                    MonLink(text = stringResource(R.string.folder_new_ok), onClick = ::takeNew)
                }
            }
        }
    }
}

@Composable
private fun TreeToggle(open: Boolean, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(TOGGLE_WIDTH, 40.dp)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (open) "▼" else "▶", style = MaterialTheme.typography.labelSmall, color = MonColors.fgDim)
    }
}

@Composable
private fun FolderLine(
    text: String,
    onClick: () -> Unit,
    active: Boolean,
    count: Int? = null,
    depth: Int = 0,
    dim: Boolean = false,
    toggle: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .background(if (active) MonColors.surface else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = indent(depth), end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (toggle != null) toggle() else Spacer(Modifier.width(TOGGLE_WIDTH))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                active -> MonColors.link
                dim -> MonColors.fgDim
                else -> MonColors.fg
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                text = abbrevCount(count),
                style = MaterialTheme.typography.labelSmall,
                color = MonColors.fgDim,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

private sealed interface TreeEntry {
    val key: String

    data class Node(val folder: Folder, val depth: Int, val open: Boolean) : TreeEntry {
        override val key get() = "n:" + folder.path
    }

    data class More(val path: String, val depth: Int, val left: Int) : TreeEntry {
        override val key get() = "m:$path"
    }

    data class Loading(val path: String, val depth: Int) : TreeEntry {
        override val key get() = "l:$path"
    }

    data class Unavailable(val path: String, val depth: Int) : TreeEntry {
        override val key get() = "u:$path"
    }
}

/**
 * The open part of a gallery's folder tree, a level at a time and a page at a time. Every opening
 * reads it again, so folders made since show; the branch holding the field's folder opens itself.
 */
@Stable
private class FolderTree(private val source: FolderSource, private val gallery: String, private val scope: CoroutineScope) {
    private class Level {
        var rows by mutableStateOf<List<Folder>>(emptyList())
        var total by mutableIntStateOf(0)
        var page by mutableIntStateOf(0)
        var loading by mutableStateOf(true)
        var failed by mutableStateOf(false)
    }

    private val levels = mutableStateMapOf<String, Level>()
    private val open = mutableStateListOf<String>()
    private var generation = 0

    fun reload(value: String) {
        generation++
        levels.clear()
        open.clear()
        load("", 1, value)
    }

    fun toggle(path: String, value: String) {
        if (path in open) {
            open.remove(path)
        } else {
            open.add(path)
            load(path, 1, value)
        }
    }

    fun more(path: String, value: String) {
        val level = levels[path] ?: return
        load(path, level.page + 1, value)
    }

    private fun load(path: String, page: Int, value: String) {
        val level = if (page == 1) Level().also { levels[path] = it } else levels[path] ?: return
        level.loading = true
        val gen = generation
        scope.launch {
            val result = source.folders(gallery, path, page)
            if (gen != generation) return@launch
            level.loading = false
            if (result == null) {
                if (page == 1) level.failed = true
                return@launch
            }
            level.rows = if (page == 1) result.results else level.rows + result.results
            level.total = result.total
            level.page = page
            result.results
                .filter { it.folders > 0 && value.startsWith(it.path + "/") && it.path !in open }
                .forEach {
                    open.add(it.path)
                    load(it.path, 1, value)
                }
        }
    }

    fun items(): List<TreeEntry> = buildList { addLevel("", 0) }

    private fun MutableList<TreeEntry>.addLevel(path: String, depth: Int) {
        val level = levels[path] ?: return
        if (level.failed) {
            add(TreeEntry.Unavailable(path, depth))
            return
        }
        level.rows.forEach { f ->
            val isOpen = f.path in open
            add(TreeEntry.Node(f, depth, isOpen))
            if (isOpen) addLevel(f.path, depth + 1)
        }
        when {
            level.loading -> add(TreeEntry.Loading(path, depth))
            level.rows.size < level.total -> add(TreeEntry.More(path, depth, level.total - level.rows.size))
        }
    }
}

/** 1234 as "1.2k", as monbooru's folder counts read. */
fun abbrevCount(n: Int): String = when {
    n < 1000 -> n.toString()
    n < 999_500 -> abbrevUnit(n, 1000, "k")
    else -> abbrevUnit(n, 1_000_000, "M")
}

private fun abbrevUnit(n: Int, div: Int, suffix: String): String {
    val tenths = (n.toLong() * 10 + div / 2) / div
    return if (tenths < 100) "${tenths / 10}.${tenths % 10}$suffix" else "${(n.toLong() + div / 2) / div}$suffix"
}

private fun indent(depth: Int) = (4 + depth * 14).dp

private val TOGGLE_WIDTH = 32.dp
private val TREE_MAX_HEIGHT = 300.dp
private const val SUGGEST_DELAY_MS = 200L
