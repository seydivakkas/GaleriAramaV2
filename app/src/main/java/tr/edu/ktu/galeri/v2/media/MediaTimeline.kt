package tr.edu.ktu.galeri.v2.media

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import tr.edu.ktu.galeri.v2.core.AccessSnapshot
import tr.edu.ktu.galeri.v2.core.MediaAccess

enum class MediaKind { PHOTO, VIDEO }

data class GalleryScope(val access: AccessSnapshot, val revision: Long, val active: Boolean) {
    fun allows(kind: MediaKind): Boolean = active && when (kind) {
        MediaKind.PHOTO -> access.photos != MediaAccess.NONE
        MediaKind.VIDEO -> access.videos != MediaAccess.NONE
    }
}

data class LocalMedia(
    val id: String, val uri: String, val kind: MediaKind,
    val name: String, val mime: String?, val timestampMillis: Long?,
    val sizeBytes: Long?, val durationMillis: Long?, val bucket: String?,
    val width: Int? = null, val height: Int? = null,
    val volume: String? = null, val bucketId: String? = null,
    val generationAdded: Long? = null, val dateAddedSeconds: Long? = null,
    val providerVersion: String? = null
)

fun mediaKey(volume: String, kind: MediaKind, id: Long): String =
    "$volume:${kind.name.lowercase(java.util.Locale.ROOT)}:$id"

fun mediaTimestamp(takenMillis: Long?, addedSeconds: Long?): Long? =
    takenMillis?.takeIf { it > 0 } ?: addedSeconds?.takeIf { it > 0 && it <= Long.MAX_VALUE / 1000 }?.times(1000)

sealed interface TimelineRow {
    val key: String
    data class Month(val month: YearMonth) : TimelineRow { override val key = "month:$month" }
    data class Day(val date: LocalDate?) : TimelineRow { override val key = "day:${date ?: "unknown"}" }
    data class Tile(val media: LocalMedia) : TimelineRow { override val key = "media:${media.id}" }
}

object Timeline {
    const val PAGE_SIZE = 120
    fun build(media: List<LocalMedia>, zone: ZoneId): List<TimelineRow> {
        val sorted = media.distinctBy { it.id }.sortedWith(
            compareByDescending<LocalMedia> { it.timestampMillis ?: Long.MIN_VALUE }.thenBy { it.id }
        )
        val rows = ArrayList<TimelineRow>(sorted.size)
        var previousMonth: YearMonth? = null
        var previousDay: LocalDate? = null
        var first = true
        for (item in sorted) {
            val date = item.timestampMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            val month = date?.let { YearMonth.from(it) }
            if (month != null && month != previousMonth) rows.add(TimelineRow.Month(month))
            if (first || date != previousDay) rows.add(TimelineRow.Day(date))
            rows.add(TimelineRow.Tile(item))
            first = false
            previousDay = date
            previousMonth = month
        }
        return rows
    }
    fun nextLimit(current: Int, total: Int): Int = (current.coerceAtLeast(0).toLong() + PAGE_SIZE).coerceAtMost(total.coerceAtLeast(0).toLong()).toInt()
    fun limitForIndex(current: Int, index: Int, total: Int): Int =
        maxOf(current.toLong(), index.toLong() + PAGE_SIZE).coerceIn(0, total.coerceAtLeast(0).toLong()).toInt()
    fun selectionAfterRefresh(selection: Set<String>, visible: List<LocalMedia>): Set<String> =
        selection.intersect(visible.mapTo(hashSetOf()) { it.id })
}
