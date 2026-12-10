package tr.edu.ktu.galeri.v2.ui.viewer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Scale
import coil3.video.VideoFrameDecoder
import androidx.compose.ui.layout.ContentScale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import tr.edu.ktu.galeri.v2.data.albums.*
import tr.edu.ktu.galeri.v2.ui.navigation.AlbumId
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.media.*
import tr.edu.ktu.galeri.v2.ui.designsystem.*
import tr.edu.ktu.galeri.v2.ui.navigation.MediaId

private sealed interface ViewerData {
    data object Loading : ViewerData
    data object Unavailable : ViewerData
    data class Ready(val items: List<LocalMedia>) : ViewerData
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaViewer(id: MediaId, scope: GalleryScope, onBack: () -> Unit, onRequestLocation: () -> Unit = {}, collection: AlbumId? = null) {
    val context = LocalContext.current
    val source = remember(context.applicationContext) { MediaStoreSource(context.applicationContext) }
    var currentId by rememberSaveable(id.value) { mutableStateOf(id.value) }
    var savedVideoId by rememberSaveable(id.value) { mutableStateOf("") }
    var savedPosition by rememberSaveable(id.value) { mutableLongStateOf(0L) }
    var muted by rememberSaveable(id.value) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var info by rememberSaveable(id.value) { mutableStateOf(false) }
    var data by remember(scope, retry) { mutableStateOf<ViewerData>(ViewerData.Loading) }
    LaunchedEffect(scope, retry, source, collection) {
        if (!scope.active) return@LaunchedEffect
        if (!scope.allows(MediaKind.PHOTO) && !scope.allows(MediaKind.VIDEO)) {
            data = ViewerData.Unavailable
            return@LaunchedEffect
        }
        try {
            val records = if (collection != null && !CollectionPolicy.isFolder(collection.value))
                AlbumRepository(context.applicationContext).albums else flowOf(emptyList<AlbumRecord>())
            source.changes().conflate().combine(records) { _, albums -> albums }.collectLatest { albums ->
                data = ViewerData.Loading
                try {
                    val visible = ViewerPolicy.ordered(source.read(scope), scope)
                    data = ViewerData.Ready(if (collection == null) visible else CollectionPolicy.collectionItems(collection.value, albums, visible))
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { data = ViewerData.Unavailable }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { data = ViewerData.Unavailable }
    }
    if (!scope.active) return
    when (val result = data) {
        ViewerData.Loading -> StatePanel(ScreenState.LOADING)
        ViewerData.Unavailable -> UnavailableMedia(onBack) { retry++ }
        is ViewerData.Ready -> {
            val start = ViewerPolicy.indexOf(result.items, currentId)
            if (start == null) {
                UnavailableMedia(onBack) { retry++ }
                return
            }
            // Recreate pager only when provider snapshot changes; restore by stable ID, not index.
            key(result.items) {
                val pager = rememberPagerState(initialPage = start, pageCount = { result.items.size })
                var zoomed by remember { mutableStateOf(false) }
                val item = result.items[pager.currentPage.coerceIn(result.items.indices)]
                LaunchedEffect(pager) {
                    snapshotFlow { pager.settledPage }.collect { index ->
                        val next = result.items.getOrNull(index) ?: return@collect
                        if (currentId != next.id) {
                            currentId = next.id
                            info = false
                            zoomed = false
                        }
                    }
                }
                val previewLoader = remember(context.applicationContext) {
                    ImageLoader.Builder(context.applicationContext).components { add(VideoFrameDecoder.Factory()) }.build()
                }
                DisposableEffect(previewLoader) { onDispose { previewLoader.shutdown() } }
                Column(Modifier.fillMaxSize().background(Color.Black)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(GalleryIcons.back, stringResource(R.string.navigate_back), tint = Color.White)
                        }
                        Text(stringResource(R.string.viewer_count, pager.currentPage + 1, result.items.size),
                            color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(onClick = { info = !info }, modifier = Modifier.size(48.dp).testTag("viewer_info")) {
                            Icon(GalleryIcons.info, stringResource(R.string.viewer_info), tint = Color.White)
                        }
                    }
                    HorizontalPager(state = pager, userScrollEnabled = !zoomed,
                        modifier = Modifier.weight(1f).fillMaxWidth().testTag("media_pager"),
                        key = { result.items[it].id }) { page ->
                        val media = result.items[page]
                        // Only the settled, visible page owns a decoder/player.
                        if (page == pager.settledPage && page == pager.currentPage && !pager.isScrollInProgress) {
                            if (media.kind == MediaKind.PHOTO) PhotoViewer(media, { zoomed = it })
                            else LocalVideoViewer(media,
                                initialPosition = if (savedVideoId == media.id) savedPosition else 0L,
                                muted = muted, onMute = { muted = it },
                                onPosition = { position ->
                                    savedVideoId = media.id
                                    savedPosition = position
                                })
                        } else ViewerPreview(media, previewLoader)
                    }
                    if (info && !pager.isScrollInProgress) MediaInfoPanel(item, scope.revision, onRequestLocation, Modifier.heightIn(max = 250.dp))
                }
            }
        }
    }
}

@Composable
private fun UnavailableMedia(onBack: () -> Unit, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.viewer_unavailable), style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry_gallery)) }
        TextButton(onClick = onBack) { Text(stringResource(R.string.navigate_back)) }
    }
}

@Composable
private fun ViewerPreview(item: LocalMedia, loader: ImageLoader) {
    val context = LocalContext.current
    val request = remember(item.uri, context) {
        ImageRequest.Builder(context).data(android.net.Uri.parse(item.uri)).size(512, 512).scale(Scale.FIT)
            .memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.DISABLED).build()
    }
    AsyncImage(model = request, imageLoader = loader, contentDescription = null,
        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
}

@Composable
private fun MediaInfoPanel(item: LocalMedia, revision: Long, onRequestLocation: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val needsPermission = remember(item.id, revision) { requiresMediaLocationPermission(context, item.kind) }
    // A fresh state slot for every authorized media/revision prevents old coordinates
    // from appearing even for the frame before the effect starts.
    var coordinates by remember(item.uri, revision, needsPermission) {
        mutableStateOf<MediaCoordinates?>(null)
    }
    LaunchedEffect(item.uri, revision, needsPermission) {
        if (!needsPermission) {
            coordinates = readMediaLocation(context.applicationContext, item)
        }
    }
    val unknown = stringResource(R.string.unknown_value)
    val locale = Locale.forLanguageTag("tr-TR")
    val date = item.timestampMillis?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMMM yyyy HH:mm", locale))
    } ?: unknown
    val dimensions = if (item.width != null && item.height != null)
        stringResource(R.string.viewer_dimensions_value, item.width, item.height) else unknown
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.viewer_info), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.viewer_name, item.name.ifBlank { unknown }))
            Text(stringResource(R.string.viewer_date, date))
            Text(stringResource(R.string.viewer_type, item.mime ?: unknown))
            Text(stringResource(R.string.viewer_size, item.sizeBytes?.let { android.text.format.Formatter.formatFileSize(LocalContext.current, it) } ?: unknown))
            Text(stringResource(R.string.viewer_dimensions, dimensions))
            if (item.kind == MediaKind.VIDEO) Text(stringResource(R.string.viewer_duration, item.durationMillis?.let { formatPlayback(it) } ?: unknown))
            val location = coordinates
            if (needsPermission) {
                Text(stringResource(R.string.viewer_location_permission_note), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onRequestLocation, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.viewer_location_permission))
                }
            } else if (location != null) {
                Text(stringResource(R.string.viewer_location, location.latitude, location.longitude))
            } else Text(stringResource(R.string.viewer_location_unavailable), style = MaterialTheme.typography.bodySmall)
        }
    }
}
