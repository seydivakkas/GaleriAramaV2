package tr.edu.ktu.galeri.v2.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/** Read-only scanner: never assumes limited permission implies any specific row is accessible. */
class MediaStoreSource(context: Context) {
    private val app = context.applicationContext
    private val resolver: ContentResolver = app.contentResolver

    private fun volumes(): Set<String> = if (Build.VERSION.SDK_INT >= 29)
        MediaStore.getExternalVolumeNames(app) else setOf("external")

    private fun uri(kind: MediaKind, volume: String): Uri = when (kind) {
        MediaKind.PHOTO -> MediaStore.Images.Media.getContentUri(volume)
        MediaKind.VIDEO -> MediaStore.Video.Media.getContentUri(volume)
    }

    fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        try {
            resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
            resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
            if (Build.VERSION.SDK_INT >= 29) {
                volumes().forEach { volume ->
                    resolver.registerContentObserver(uri(MediaKind.PHOTO, volume), true, observer)
                    resolver.registerContentObserver(uri(MediaKind.VIDEO, volume), true, observer)
                }
            }
            // Initial event after registration closes the initial-query/observer race.
            trySend(Unit)
            awaitClose { resolver.unregisterContentObserver(observer) }
        } catch (e: Exception) {
            resolver.unregisterContentObserver(observer)
            throw e
        }
    }

    suspend fun read(scope: GalleryScope): List<LocalMedia> = withContext(Dispatchers.IO) {
        if (!scope.allows(MediaKind.PHOTO) && !scope.allows(MediaKind.VIDEO)) return@withContext emptyList()
        val output = ArrayList<LocalMedia>()
        val jobContext = currentCoroutineContext()
        val columns = listOf("_id", "_display_name", "mime_type", "datetaken", "date_added", "_size", "bucket_display_name", "bucket_id", "width", "height") +
            if (Build.VERSION.SDK_INT >= 30) listOf("generation_added") else emptyList()
        for (volume in volumes().sorted()) {
            val providerVersion = if (Build.VERSION.SDK_INT >= 30) MediaStore.getVersion(app, volume) else null
            for (kind in MediaKind.entries) {
                jobContext.ensureActive()
                if (!scope.allows(kind)) continue
                val collection = uri(kind, volume)
                val projection = (if (kind == MediaKind.VIDEO) columns + "duration" else columns).toTypedArray()
                // The OS filters partial grants. Do not query a denied kind or request filesystem paths.
                val cursor = resolver.query(collection, projection, null, null, null)
                    ?: throw IllegalStateException("MediaStore returned no cursor")
                cursor.use { c ->
                    while (c.moveToNext()) {
                        jobContext.ensureActive()
                        val id = c.getLong(c.getColumnIndexOrThrow("_id"))
                        output.add(LocalMedia(
                            mediaKey(volume, kind, id), ContentUris.withAppendedId(collection, id).toString(), kind,
                            c.stringOrNull("_display_name").orEmpty(), c.stringOrNull("mime_type"),
                            mediaTimestamp(c.longOrNull("datetaken"), c.longOrNull("date_added")),
                            c.longOrNull("_size")?.takeIf { it >= 0 },
                            if (kind == MediaKind.VIDEO) c.longOrNull("duration")?.takeIf { it >= 0 } else null,
                            c.stringOrNull("bucket_display_name"),
                            c.longOrNull("width")?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt(),
                            c.longOrNull("height")?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt(),
                            volume, c.stringOrNull("bucket_id"), c.longOrNull("generation_added"), c.longOrNull("date_added"), providerVersion
                        ))
                    }
                }
            }
        }
        jobContext.ensureActive()
        output
    }

    private fun Cursor.stringOrNull(name: String): String? {
        val index = getColumnIndex(name)
        return if (index < 0 || isNull(index)) null else getString(index)
    }
    private fun Cursor.longOrNull(name: String): Long? {
        val index = getColumnIndex(name)
        return if (index < 0 || isNull(index)) null else getLong(index)
    }
}
