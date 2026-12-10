package tr.edu.ktu.galeri.v2.ui.viewer

import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tr.edu.ktu.galeri.v2.media.LocalMedia
import tr.edu.ktu.galeri.v2.media.MediaKind

data class MediaCoordinates(val latitude: Double, val longitude: Double)

fun validCoordinates(latitude: Double, longitude: Double): MediaCoordinates? =
    if (latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0)
        MediaCoordinates(latitude, longitude) else null

fun parseVideoLocation(raw: String?): MediaCoordinates? {
    val pattern = Regex("^([+-][0-9]+(?:\\.[0-9]+)?)([+-][0-9]+(?:\\.[0-9]+)?)(?:[+-][0-9]+(?:\\.[0-9]+)?)?/?$")
    val match = raw?.let { pattern.matchEntire(it) } ?: return null
    return validCoordinates(match.groupValues[1].toDoubleOrNull() ?: return null,
        match.groupValues[2].toDoubleOrNull() ?: return null)
}

fun requiresMediaLocationPermission(context: Context, kind: MediaKind): Boolean =
    kind == MediaKind.PHOTO && Build.VERSION.SDK_INT >= 29 &&
        context.checkSelfPermission("android.permission.ACCESS_MEDIA_LOCATION") != PackageManager.PERMISSION_GRANTED

/** Called only while the user has opened the information panel, for a fresh authorized row. */
internal suspend fun readMediaLocation(context: Context, item: LocalMedia): MediaCoordinates? = withContext(Dispatchers.IO) {
    if (requiresMediaLocationPermission(context, item.kind)) return@withContext null
    try {
        val uri = Uri.parse(item.uri)
        if (uri.scheme != "content") return@withContext null
        when (item.kind) {
            MediaKind.PHOTO -> {
                val original = if (Build.VERSION.SDK_INT >= 29) MediaStore.setRequireOriginal(uri) else uri
                context.contentResolver.openInputStream(original)?.use { stream ->
                    val coordinates = ExifInterface(stream).latLong
                    coordinates?.let { validCoordinates(it[0], it[1]) }
                }
            }
            MediaKind.VIDEO -> {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    parseVideoLocation(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION))
                } finally { retriever.release() }
            }
        }
    } catch (_: java.io.IOException) { null }
    catch (_: RuntimeException) { null }
}
