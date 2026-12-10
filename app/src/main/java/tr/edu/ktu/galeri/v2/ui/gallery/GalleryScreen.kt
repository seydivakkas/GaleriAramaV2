package tr.edu.ktu.galeri.v2.ui.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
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
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.core.MediaAccess
import tr.edu.ktu.galeri.v2.media.*
import tr.edu.ktu.galeri.v2.ui.designsystem.*
import tr.edu.ktu.galeri.v2.ui.navigation.MediaId

private sealed interface GalleryData {
    data object Loading : GalleryData
    data object Failed : GalleryData
    data class Ready(val items: List<LocalMedia>) : GalleryData
}

@Composable
fun GalleryScreen(scope: GalleryScope, onRequestMedia: () -> Unit, onSystemSettings: () -> Unit, onOpen: (MediaId) -> Unit) {
    val context = LocalContext.current
    val source = remember(context.applicationContext) { MediaStoreSource(context.applicationContext) }
    var manual by remember { mutableIntStateOf(0) }
    var density by rememberSaveable { mutableIntStateOf(3) }
    var limit by rememberSaveable { mutableIntStateOf(Timeline.PAGE_SIZE) }
    val gridState = rememberLazyGridState()
    var selection by remember(scope.revision, manual) { mutableStateOf(emptySet<String>()) }
    var data by remember(scope, manual) { mutableStateOf<GalleryData>(GalleryData.Loading) }
    val allowed = scope.allows(MediaKind.PHOTO) || scope.allows(MediaKind.VIDEO)
    val partial = scope.access.photos != MediaAccess.FULL || scope.access.videos != MediaAccess.FULL
    LaunchedEffect(scope, manual, source) {
        if (!allowed) return@LaunchedEffect
        try {
            source.changes().conflate().collectLatest {
                // Hide previous rows immediately; never reuse stale selection after a provider event.
                data = GalleryData.Loading
                selection = emptySet()
                delay(100)
                try {
                    data = GalleryData.Ready(source.read(scope))
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { data = GalleryData.Failed }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { data = GalleryData.Failed }
    }
    BackHandler(enabled = selection.isNotEmpty()) { selection = emptySet() }
    if (!scope.active) return
    if (!allowed) {
        Column(Modifier.fillMaxSize().padding(GallerySpacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally) {
            StatePanel(ScreenState.PERMISSION_DENIED, onAction = onRequestMedia,
                actionLabel = stringResource(R.string.request_media))
            TextButton(onClick = onSystemSettings) { Text(stringResource(R.string.system_permissions)) }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        if (partial) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(GallerySpacing.small)) {
                    Text(stringResource(R.string.state_partial), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onRequestMedia) { Text(stringResource(R.string.manage_media_access)) }
                }
            }
        }
        when (val current = data) {
            GalleryData.Loading -> StatePanel(ScreenState.LOADING)
            GalleryData.Failed -> StatePanel(ScreenState.ERROR, onAction = { manual++ },
                actionLabel = stringResource(R.string.retry_gallery))
            is GalleryData.Ready -> {
                if (current.items.isEmpty()) {
                    StatePanel(ScreenState.EMPTY, onAction = { manual++ }, actionLabel = stringResource(R.string.refresh_gallery))
                } else {
                    val rows = remember(current.items, scope.revision) { Timeline.build(current.items, ZoneId.systemDefault()) }
                    val shown = limit.coerceIn(0, rows.size)
                    var jump by remember { mutableStateOf<Int?>(null) }
                    var menu by remember { mutableStateOf(false) }
                    val months = remember(rows) { rows.mapIndexedNotNull { index, row ->
                        (row as? TimelineRow.Month)?.let { index to it.month }
                    } }
                    val locale = remember { Locale.forLanguageTag("tr-TR") }
                    val monthFormat = remember { DateTimeFormatter.ofPattern("LLLL yyyy", locale) }
                    val dayFormat = remember { DateTimeFormatter.ofPattern("d MMMM EEEE", locale) }
                    val loader = remember(context.applicationContext) {
                        ImageLoader.Builder(context.applicationContext).components { add(VideoFrameDecoder.Factory()) }.build()
                    }
                    DisposableEffect(loader) { onDispose { loader.shutdown() } }
                    LaunchedEffect(jump, shown) {
                        val target = jump
                        if (target != null && target < shown) {
                            gridState.scrollToItem(target)
                            jump = null
                        }
                    }
                    LaunchedEffect(gridState, shown, rows.size) {
                        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                            .collect { last ->
                                if (last >= 0 && last >= shown - 18 && shown < rows.size)
                                    limit = Timeline.nextLimit(shown, rows.size)
                            }
                    }
                    if (selection.isNotEmpty()) SelectionBar(selection.size, { selection = emptySet() })
                    else {
                        Row(Modifier.fillMaxWidth().padding(horizontal = GallerySpacing.small),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                TextButton(onClick = { menu = true }, enabled = months.isNotEmpty()) {
                                    Text(stringResource(R.string.jump_to_month))
                                }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    months.forEach { (index, month) ->
                                        DropdownMenuItem(text = { Text(month.format(monthFormat)) }, onClick = {
                                            limit = Timeline.limitForIndex(shown, index, rows.size)
                                            jump = index
                                            menu = false
                                        })
                                    }
                                }
                            }
                            TextButton(onClick = { density = if (density == 5) 2 else density + 1 },
                                modifier = Modifier.testTag("grid_density")) {
                                Text(stringResource(R.string.grid_density, density))
                            }
                            TextButton(onClick = { manual++ }) { Text(stringResource(R.string.refresh_gallery)) }
                        }
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val columns = (maxWidth.value / (360f / density)).toInt().coerceIn(2, 10)
                        LazyVerticalGrid(columns = GridCells.Fixed(columns), state = gridState,
                            modifier = Modifier.fillMaxSize().testTag("gallery_grid"),
                            contentPadding = PaddingValues(GallerySpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(GallerySpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(GallerySpacing.xs)) {
                            items(count = shown, key = { rows[it].key },
                                span = { index -> GridItemSpan(if (rows[index] is TimelineRow.Tile) 1 else maxLineSpan) }) { index ->
                                when (val row = rows[index]) {
                                    is TimelineRow.Month -> SectionHeader(row.month.format(monthFormat), Modifier.padding(horizontal = GallerySpacing.small))
                                    is TimelineRow.Day -> {
                                        val label = row.date?.format(dayFormat) ?: stringResource(R.string.unknown_date)
                                        SectionHeader(label, Modifier.padding(horizontal = GallerySpacing.small))
                                    }
                                    is TimelineRow.Tile -> {
                                        val item = row.media
                                        val toggle = { selection = if (item.id in selection) selection - item.id else selection + item.id }
                                        MediaThumbnail(item, loader, item.id in selection, onClick = {
                                            if (selection.isNotEmpty()) toggle()
                                            else MediaId.parse(item.id)?.let(onOpen)
                                        }, onLongClick = toggle)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaThumbnail(item: LocalMedia, loader: ImageLoader, isSelected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val context = LocalContext.current
    var failed by remember(item.uri) { mutableStateOf(false) }
    val request = remember(item.uri, context) {
        // Deliberately do not reuse thumbnails across grant changes. F10 can add scope-aware caching.
        ImageRequest.Builder(context).data(android.net.Uri.parse(item.uri))
            .memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.DISABLED).build()
    }
    val description = item.name.ifBlank { stringResource(if (item.kind == MediaKind.VIDEO) R.string.video_item else R.string.photo_item) }
    Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.aspectRatio(1f).clip(MaterialTheme.shapes.extraSmall)
            .semantics { selected = isSelected }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.select_media))) {
        Box(Modifier.fillMaxSize()) {
            AsyncImage(model = request, imageLoader = loader, contentDescription = description,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                onError = { failed = true }, onSuccess = { failed = false })
            if (failed) Text(stringResource(R.string.thumbnail_error),
                modifier = Modifier.align(Alignment.Center).padding(4.dp), style = MaterialTheme.typography.labelSmall)
            if (item.kind == MediaKind.VIDEO) {
                val duration = item.durationMillis?.let { ms -> "%d:%02d".format(Locale.ROOT, ms / 60000, ms / 1000 % 60) }
                Surface(Modifier.align(Alignment.BottomEnd).padding(4.dp), shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surface) {
                    Text(duration ?: stringResource(R.string.video_item), Modifier.padding(4.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            if (isSelected) Surface(Modifier.align(Alignment.TopEnd).padding(4.dp),
                color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                Icon(GalleryIcons.selected, stringResource(R.string.selected_media), Modifier.padding(6.dp))
            }
        }
    }
}
