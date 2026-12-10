package tr.edu.ktu.galeri.v2.ui.collections

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.video.VideoFrameDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.core.MediaAccess
import tr.edu.ktu.galeri.v2.data.albums.*
import tr.edu.ktu.galeri.v2.media.*
import tr.edu.ktu.galeri.v2.ui.designsystem.*
import tr.edu.ktu.galeri.v2.ui.navigation.AlbumId
import tr.edu.ktu.galeri.v2.ui.navigation.MediaId

private sealed interface VisibleMedia {
    data object Loading : VisibleMedia
    data object Denied : VisibleMedia
    data object Failed : VisibleMedia
    data class Ready(val items: List<LocalMedia>) : VisibleMedia
}
private sealed interface StoredAlbums {
    data object Loading : StoredAlbums
    data object Failed : StoredAlbums
    data class Ready(val records: List<AlbumRecord>) : StoredAlbums
}

@Composable
private fun rememberMedia(scope: GalleryScope, retry: Int): VisibleMedia {
    val context = LocalContext.current.applicationContext
    val source = remember(context) { MediaStoreSource(context) }
    var state by remember(scope, retry) { mutableStateOf<VisibleMedia>(VisibleMedia.Loading) }
    LaunchedEffect(scope, retry, source) {
        if (!scope.active) return@LaunchedEffect
        if (!scope.allows(MediaKind.PHOTO) && !scope.allows(MediaKind.VIDEO)) {
            state = VisibleMedia.Denied
            return@LaunchedEffect
        }
        try {
            source.changes().conflate().collectLatest {
                state = VisibleMedia.Loading
                delay(100)
                state = try { VisibleMedia.Ready(CollectionPolicy.visible(source.read(scope), scope)) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { VisibleMedia.Failed }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { state = VisibleMedia.Failed }
    }
    return state
}

@Composable
private fun rememberAlbums(repository: AlbumRepository, retry: Int): StoredAlbums {
    var state by remember(repository, retry) { mutableStateOf<StoredAlbums>(StoredAlbums.Loading) }
    LaunchedEffect(repository, retry) {
        try { repository.albums.collect { state = StoredAlbums.Ready(it) } }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { state = StoredAlbums.Failed }
    }
    return state
}

@Composable
private fun collectionLoader(): ImageLoader {
    val context = LocalContext.current.applicationContext
    val loader = remember(context) { ImageLoader.Builder(context).components { add(VideoFrameDecoder.Factory()) }.build() }
    DisposableEffect(loader) { onDispose { loader.shutdown() } }
    return loader
}

@Composable
private fun PermissionNote(scope: GalleryScope, media: VisibleMedia, request: () -> Unit, settings: () -> Unit, retry: () -> Unit) {
    when (media) {
        VisibleMedia.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        VisibleMedia.Denied -> {
            StatePanel(ScreenState.PERMISSION_DENIED, onAction = request, actionLabel = stringResource(R.string.request_media))
            TextButton(onClick = settings) { Text(stringResource(R.string.system_permissions)) }
        }
        VisibleMedia.Failed -> StatePanel(ScreenState.ERROR, onAction = retry, actionLabel = stringResource(R.string.retry_gallery))
        is VisibleMedia.Ready -> if (scope.access.photos != MediaAccess.FULL || scope.access.videos != MediaAccess.FULL) {
            Text(stringResource(R.string.state_partial), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = request) { Text(stringResource(R.string.manage_media_access)) }
        }
    }
}

@Composable
fun CollectionsScreen(scope: GalleryScope, onRequestMedia: () -> Unit, onSystemSettings: () -> Unit, onOpen: (AlbumId) -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { AlbumRepository(context) }
    val work = rememberCoroutineScope()
    var retry by remember { mutableIntStateOf(0) }
    val media = rememberMedia(scope, retry)
    val stored = rememberAlbums(repository, retry)
    var create by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    if (!scope.active) return
    val visible = (media as? VisibleMedia.Ready)?.items
    val folders = remember(visible) { CollectionPolicy.folders(visible.orEmpty()) }
    val loader = collectionLoader()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.virtual_albums), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Button(onClick = { create = true }, enabled = !busy && stored is StoredAlbums.Ready,
                    modifier = Modifier.testTag("create_album")) { Text(stringResource(R.string.create_album)) }
            }
            Text(stringResource(R.string.virtual_album_description))
            if (error) Text(stringResource(R.string.album_operation_error), color = MaterialTheme.colorScheme.error)
        }
        when (stored) {
            StoredAlbums.Loading -> item { StatePanel(ScreenState.LOADING) }
            StoredAlbums.Failed -> item { StatePanel(ScreenState.ERROR, onAction = { retry++ }, actionLabel = stringResource(R.string.retry_gallery)) }
            is StoredAlbums.Ready -> {
                if (stored.records.isEmpty()) item { Text(stringResource(R.string.no_albums)) }
                items(stored.records, key = { it.album.id }) { record ->
                    val album = remember(record, visible) { CollectionPolicy.resolve(record, visible.orEmpty()) }
                    CollectionCard(record.album.name, stringResource(R.string.virtual_album_label), visible?.let { album.items.size },
                        album.cover, loader) { AlbumId.parse(record.album.id)?.let(onOpen) }
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.device_folders))
            Text(stringResource(R.string.device_folder_description))
            PermissionNote(scope, media, onRequestMedia, onSystemSettings) { retry++ }
        }
        if (visible != null && folders.isEmpty()) item { Text(stringResource(R.string.no_folders)) }
        items(folders, key = { it.id }) { folder ->
            CollectionCard(folder.name.ifBlank { stringResource(R.string.unnamed_folder) },
                stringResource(R.string.folder_label, folder.volume), folder.items.size, folder.items.firstOrNull(), loader) {
                AlbumId.parse(folder.id)?.let(onOpen)
            }
        }
    }
    if (create) AlbumNameDialog(stringResource(R.string.create_album), "", busy, { create = false }) { raw ->
        busy = true; error = false
        work.launch {
            try { repository.create(raw); create = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true; create = false }
            finally { busy = false }
        }
    }
}

@Composable
private fun CollectionCard(name: String, label: String, count: Int?, cover: LocalMedia?, loader: ImageLoader, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(Modifier.size(76.dp), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                if (cover != null) CollectionThumbnail(cover, loader, Modifier.fillMaxSize())
                else Box(contentAlignment = Alignment.Center) { Icon(GalleryIcons.collections, null) }
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(label, style = MaterialTheme.typography.bodySmall)
                Text(if (count == null) stringResource(R.string.visible_count_unknown) else stringResource(R.string.visible_count, count))
            }
        }
    }
}

@Composable
private fun AlbumNameDialog(title: String, initial: String, busy: Boolean, dismiss: () -> Unit, confirm: (String) -> Unit) {
    var draft by rememberSaveable(initial) { mutableStateOf(initial) }
    val valid = CollectionPolicy.normalizeName(draft)
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(title) },
        text = {
            OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true, enabled = !busy,
                label = { Text(stringResource(R.string.album_name)) },
                isError = draft.isNotEmpty() && valid == null, supportingText = { Text(stringResource(R.string.album_name_rule)) },
                modifier = Modifier.fillMaxWidth().testTag("album_name"))
        }, confirmButton = {
            TextButton(onClick = { valid?.let(confirm) }, enabled = valid != null && !busy) { Text(stringResource(R.string.save_album)) }
        }, dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text(stringResource(R.string.cancel)) } })
}

@Composable
fun AlbumDetailScreen(id: AlbumId, scope: GalleryScope, onRequestMedia: () -> Unit, onSystemSettings: () -> Unit,
                      onOpenMedia: (MediaId, AlbumId) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { AlbumRepository(context) }
    val work = rememberCoroutineScope()
    val latestScope = rememberUpdatedState(scope)
    var retry by remember { mutableIntStateOf(0) }
    val media = rememberMedia(scope, retry)
    val stored = rememberAlbums(repository, retry)
    val folderMode = CollectionPolicy.isFolder(id.value)
    val visible = (media as? VisibleMedia.Ready)?.items
    val record = (stored as? StoredAlbums.Ready)?.records?.firstOrNull { it.album.id == id.value }
    val folder = remember(visible, id.value) { CollectionPolicy.folders(visible.orEmpty()).firstOrNull { it.id == id.value } }
    val album = remember(visible, record) { record?.let { CollectionPolicy.resolve(it, visible.orEmpty()) } }
    val items = if (folderMode) folder?.items.orEmpty() else album?.items.orEmpty()
    var dialog by rememberSaveable(id.value) { mutableStateOf("") }
    var picker by rememberSaveable(id.value) { mutableStateOf(false) }
    var selected by remember(scope, media, id.value, record, picker) { mutableStateOf(emptySet<String>()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val loader = collectionLoader()
    fun perform(action: suspend () -> Unit) {
        if (busy) return
        busy = true; error = false
        work.launch {
            try { action(); selected = emptySet(); dialog = "" }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true; dialog = "" }
            finally { busy = false }
        }
    }
    BackHandler(enabled = picker || selected.isNotEmpty()) {
        if (!busy) { selected = emptySet(); picker = false }
    }
    if (!scope.active) return
    if (!folderMode && stored !is StoredAlbums.Ready) {
        StatePanel(if (stored == StoredAlbums.Failed) ScreenState.ERROR else ScreenState.LOADING,
            onAction = if (stored == StoredAlbums.Failed) ({ retry++ }) else null,
            actionLabel = stringResource(R.string.retry_gallery))
        return
    }
    if ((!folderMode && record == null) || (folderMode && visible != null && folder == null)) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.collection_unavailable))
            TextButton(onClick = onBack) { Text(stringResource(R.string.navigate_back)) }
        }
        return
    }
    val title = if (folderMode) folder?.name?.ifBlank { stringResource(R.string.unnamed_folder) }
        ?: stringResource(R.string.device_folders) else requireNotNull(record).album.name
    val chosen = selected.toSet()
    val memberIds = remember(items) { items.mapTo(hashSetOf()) { it.id } }
    val display = if (picker) visible.orEmpty().filter { CollectionPolicy.token(it) != null && it.id !in memberIds } else items
    val chosenTokens = CollectionPolicy.selectedTokens(chosen, display)
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 8.dp))
        Text(stringResource(if (folderMode) R.string.device_folder_description else R.string.virtual_album_description))
        PermissionNote(scope, media, onRequestMedia, onSystemSettings) { retry++ }
        if (error) Text(stringResource(R.string.album_operation_error), color = MaterialTheme.colorScheme.error)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!folderMode) {
            if (picker) {
                Text(stringResource(R.string.choose_album_media))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { picker = false; selected = emptySet() }, enabled = !busy) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = {
                        val original = scope
                        perform { repository.add(id.value, chosenTokens, original) { latestScope.value == original && original.active }; picker = false }
                    }, enabled = !busy && chosen.isNotEmpty() && chosenTokens.size == chosen.size && visible != null) { Text(stringResource(R.string.add_selected, chosen.size)) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { picker = true }, enabled = visible != null && !busy, modifier = Modifier.testTag("album_add")) { Text(stringResource(R.string.add_media)) }
                    TextButton(onClick = { dialog = "rename" }, enabled = !busy) { Text(stringResource(R.string.rename_album)) }
                    TextButton(onClick = { dialog = "delete" }, enabled = !busy) { Text(stringResource(R.string.delete_album)) }
                }
                if (selected.isNotEmpty()) {
                    SelectionBar(selected.size, { selected = emptySet() })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { dialog = "remove" }, enabled = !busy) { Text(stringResource(R.string.remove_from_album)) }
                        TextButton(onClick = {
                            val original = scope
                            perform { repository.cover(id.value, chosen.single(), chosenTokens.getValue(chosen.single()), original) { latestScope.value == original && original.active } }
                        }, enabled = !busy && chosen.size == 1 && chosenTokens.size == 1) { Text(stringResource(R.string.choose_cover)) }
                    }
                }
                if (visible != null) Text(stringResource(R.string.visible_count, items.size))
                Text(stringResource(R.string.membership_preserved), style = MaterialTheme.typography.bodySmall)
            }
        }
        if (visible != null) {
            if (display.isEmpty()) StatePanel(ScreenState.EMPTY)
            else LazyVerticalGrid(columns = GridCells.Adaptive(104.dp), modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 8.dp)) {
                items(display, key = { it.id }) { item ->
                    val toggle = { selected = if (item.id in selected) selected - item.id else selected + item.id }
                    AlbumTile(item, loader, item.id in selected, !busy, onClick = {
                        if (picker || selected.isNotEmpty()) toggle()
                        else MediaId.parse(item.id)?.let { onOpenMedia(it, id) }
                    }, onLongClick = { if (!folderMode) toggle() })
                }
            }
        }
    }
    if (dialog == "rename" && record != null) AlbumNameDialog(stringResource(R.string.rename_album), record.album.name, busy, { dialog = "" }) { raw ->
        perform { repository.rename(id.value, raw) }
    }
    if (dialog == "delete" || dialog == "remove") {
        val deleting = dialog == "delete"
        AlertDialog(onDismissRequest = { if (!busy) dialog = "" },
            title = { Text(stringResource(if (deleting) R.string.delete_album else R.string.remove_from_album)) },
            text = { Text(stringResource(if (deleting) R.string.delete_album_note else R.string.remove_album_note)) },
            confirmButton = {
                TextButton(enabled = !busy && (deleting || (chosen.isNotEmpty() && visible != null)), onClick = {
                    val original = scope
                    if (deleting) perform { repository.delete(id.value); onBack() }
                    else perform { repository.remove(id.value, chosenTokens, original) { latestScope.value == original && original.active } }
                }) { Text(stringResource(R.string.confirm_album_action)) }
            }, dismissButton = { TextButton(onClick = { dialog = "" }, enabled = !busy) { Text(stringResource(R.string.cancel)) } })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumTile(item: LocalMedia, loader: ImageLoader, checked: Boolean, enabled: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(Modifier.aspectRatio(1f).clip(MaterialTheme.shapes.small).semantics { selected = checked }
        .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick)) {
        CollectionThumbnail(item, loader, Modifier.fillMaxSize())
        if (checked) Surface(Modifier.align(Alignment.TopEnd).padding(4.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Icon(GalleryIcons.selected, stringResource(R.string.selected_media), Modifier.padding(6.dp))
        }
    }
}

@Composable
private fun CollectionThumbnail(item: LocalMedia, loader: ImageLoader, modifier: Modifier) {
    val context = LocalContext.current
    var failed by remember(item.uri) { mutableStateOf(false) }
    val request = remember(item.uri, context) {
        ImageRequest.Builder(context).data(android.net.Uri.parse(item.uri)).size(384,384)
            .memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.DISABLED).build()
    }
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceVariant) {
        Box {
            AsyncImage(model = request, imageLoader = loader, contentDescription = item.name.ifBlank {
                stringResource(if (item.kind == MediaKind.VIDEO) R.string.video_item else R.string.photo_item)
            }, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                onError = { failed = true }, onSuccess = { failed = false })
            if (failed) Text(stringResource(R.string.thumbnail_error), Modifier.align(Alignment.Center), style = MaterialTheme.typography.labelSmall)
            if (item.kind == MediaKind.VIDEO) Surface(Modifier.align(Alignment.BottomEnd).padding(4.dp)) {
                Text(stringResource(R.string.video_item), Modifier.padding(4.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
