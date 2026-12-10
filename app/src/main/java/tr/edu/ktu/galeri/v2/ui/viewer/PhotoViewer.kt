package tr.edu.ktu.galeri.v2.ui.viewer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Scale
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.media.LocalMedia

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PhotoViewer(media: LocalMedia, onZoomed: (Boolean) -> Unit) {
    val context = LocalContext.current
    var transform by remember(media.id) { mutableStateOf(ZoomTransform()) }
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    var error by remember(media.id) { mutableStateOf(false) }
    var loading by remember(media.id) { mutableStateOf(true) }
    val latestZoom = rememberUpdatedState(onZoomed)
    LaunchedEffect(transform.scale) { latestZoom.value(transform.scale > 1f) }
    DisposableEffect(media.id) { onDispose { latestZoom.value(false) } }
    val gestures = rememberTransformableState { zoom, pan, _ ->
        transform = transform.update(zoom, pan.x, pan.y, bounds.width.toFloat(), bounds.height.toFloat())
    }
    val request = remember(media.uri, context) {
        // Coil's Android decoders honor image orientation; bounded target decode, not original size.
        ImageRequest.Builder(context).data(android.net.Uri.parse(media.uri))
            .size(ViewerPolicy.MAX_DECODE_EDGE, ViewerPolicy.MAX_DECODE_EDGE)
            .scale(Scale.FIT).precision(Precision.EXACT)
            .memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(CachePolicy.DISABLED).build()
    }
    Box(Modifier.fillMaxSize().background(Color.Black).clipToBounds().onSizeChanged { bounds = it }
        .pointerInput(media.id) { detectTapGestures(onDoubleTap = { transform = transform.doubleTap() }) }
        .transformable(state = gestures, canPan = { transform.scale > 1f })
        .testTag("photo_viewer")) {
        AsyncImage(model = request, contentDescription = media.name.ifBlank { stringResource(R.string.photo_item) },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = transform.scale; scaleY = transform.scale
                translationX = transform.x; translationY = transform.y
            }, contentScale = ContentScale.Fit,
            onLoading = { loading = true; error = false },
            onSuccess = { loading = false; error = false },
            onError = { loading = false; error = true })
        if (loading) CircularProgressIndicator(Modifier.align(Alignment.Center))
        if (error) Text(stringResource(R.string.viewer_decode_error), color = Color.White, modifier = Modifier.align(Alignment.Center))
        if (!loading && !error) Row(Modifier.align(Alignment.BottomCenter).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { transform = transform.update(1f / 1.5f, 0f, 0f, bounds.width.toFloat(), bounds.height.toFloat()) },
                enabled = transform.scale > 1f, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.zoom_out)) }
            FilledTonalButton(onClick = { transform = ZoomTransform() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.zoom_reset)) }
            FilledTonalButton(onClick = { transform = transform.update(1.5f, 0f, 0f, bounds.width.toFloat(), bounds.height.toFloat()) },
                enabled = transform.scale < ViewerPolicy.MAX_ZOOM, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.zoom_in)) }
        }
    }
}
