package tr.edu.ktu.galeri.v2.ui.viewer

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.media.LocalMedia
import java.util.Locale

internal fun formatPlayback(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return if (seconds >= 3600) "%d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
        else "%d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun LocalVideoViewer(media: LocalMedia, initialPosition: Long, muted: Boolean,
    onMute: (Boolean) -> Unit, onPosition: (Long) -> Unit) {
    val context = LocalContext.current
    val latestPosition = rememberUpdatedState(onPosition)
    var player by remember(media.id) { mutableStateOf<ExoPlayer?>(null) }
    var playing by remember(media.id) { mutableStateOf(false) }
    var error by remember(media.id) { mutableStateOf(false) }
    var position by remember(media.id) { mutableLongStateOf(initialPosition) }
    var duration by remember(media.id) { mutableLongStateOf(media.durationMillis ?: 0L) }
    var seekDraft by remember(media.id) { mutableStateOf<Float?>(null) }
    DisposableEffect(media.uri, context.applicationContext) {
        var created: ExoPlayer? = null
        try {
            val uri = Uri.parse(media.uri)
            require(uri.scheme == "content")
            val instance = ExoPlayer.Builder(context.applicationContext).build()
            created = instance
            instance.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
                override fun onPlayerError(playbackError: PlaybackException) { error = true }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (instance.duration != C.TIME_UNSET && instance.duration >= 0) duration = instance.duration
                }
            })
            instance.setMediaItem(MediaItem.fromUri(uri))
            instance.seekTo(ViewerPolicy.position(initialPosition, media.durationMillis))
            instance.volume = if (muted) 0f else 1f
            instance.playWhenReady = false
            instance.prepare()
            player = instance
        } catch (_: Exception) {
            created?.release()
            created = null
            error = true
        }
        onDispose {
            created?.let {
                latestPosition.value(it.currentPosition.coerceAtLeast(0))
                it.release()
            }
            player = null
        }
    }
    LaunchedEffect(player, muted) { player?.volume = if (muted) 0f else 1f }
    LaunchedEffect(player) {
        val active = player ?: return@LaunchedEffect
        while (true) {
            position = active.currentPosition.coerceAtLeast(0)
            if (active.duration != C.TIME_UNSET && active.duration >= 0) duration = active.duration
            latestPosition.value(position)
            delay(250)
        }
    }
    Column(Modifier.fillMaxSize().background(Color.Black).testTag("video_viewer")) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val active = player
            if (active != null && !error) AndroidView(
                factory = { PlayerView(it).apply { useController = false; this.player = active } },
                update = { it.player = active }, onRelease = { it.player = null }, modifier = Modifier.fillMaxSize())
            if (error) Text(stringResource(R.string.viewer_decode_error), color = Color.White, modifier = Modifier.align(Alignment.Center))
        }
        if (!error && player != null) Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Slider(value = (seekDraft ?: position.toFloat()).coerceIn(0f, duration.coerceAtLeast(1L).toFloat()),
                    onValueChange = { seekDraft = it }, onValueChangeFinished = {
                        seekDraft?.let { value -> player?.seekTo(ViewerPolicy.position(value.toLong(), duration)) }
                        seekDraft = null
                    }, valueRange = 0f..duration.coerceAtLeast(1L).toFloat(), enabled = duration > 0,
                    modifier = Modifier.testTag("video_seek"))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatPlayback(position) + " / " + formatPlayback(duration), Modifier.weight(1f))
                    TextButton(onClick = {
                        player?.let { if (it.isPlaying) it.pause() else { if (it.playbackState == Player.STATE_ENDED) it.seekTo(0); it.play() } }
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (playing) R.string.video_pause else R.string.video_play)) }
                    TextButton(onClick = { onMute(!muted) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(if (muted) R.string.video_unmute else R.string.video_mute))
                    }
                }
            }
        }
    }
}
