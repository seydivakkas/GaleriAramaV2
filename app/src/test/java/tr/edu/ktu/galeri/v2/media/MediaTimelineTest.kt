package tr.edu.ktu.galeri.v2.media

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import tr.edu.ktu.galeri.v2.core.*

class MediaTimelineTest {
    private val utc = ZoneId.of("UTC")
    private fun item(id: String, millis: Long?, kind: MediaKind = MediaKind.PHOTO) =
        LocalMedia(id, "content://test/$id", kind, id, null, millis, null, null, null)
    private fun at(value: String) = Instant.parse(value).toEpochMilli()

    @Test fun timestampPrefersTaken() {
        assertEquals(1234L, mediaTimestamp(1234, 20))
    }
    @Test fun addedSecondsFallbackAndOverflow() {
        assertEquals(20000L, mediaTimestamp(0, 20))
        assertNull(mediaTimestamp(null, Long.MAX_VALUE))
        assertNull(mediaTimestamp(-1, 0))
    }
    @Test fun unknownDateRemainsUnknown() {
        val rows = Timeline.build(listOf(item("a", null)), utc)
        assertEquals(TimelineRow.Day(null), rows.first())
        assertEquals(2, rows.size)
    }
    @Test fun stableIdentityAcrossVolumesAndKinds() {
        assertNotEquals(mediaKey("external", MediaKind.PHOTO, 1), mediaKey("external", MediaKind.VIDEO, 1))
        assertNotEquals(mediaKey("external", MediaKind.PHOTO, 1), mediaKey("external_primary", MediaKind.PHOTO, 1))
    }
    @Test fun descendingOrderAndStableTie() {
        val rows = Timeline.build(listOf(item("b", 1000), item("a", 1000), item("c", 2000), item("z", null)), utc)
        assertEquals(listOf("c","a","b","z"), rows.filterIsInstance<TimelineRow.Tile>().map { it.media.id })
    }
    @Test fun deduplicatesMediaIdentity() {
        assertEquals(1, Timeline.build(listOf(item("a", 1000), item("a", 1000)), utc).filterIsInstance<TimelineRow.Tile>().size)
    }
    @Test fun localDayAndMonthRespectTimeZone() {
        val media = listOf(item("a", at("2026-01-31T22:30:00Z")))
        val rows = Timeline.build(media, ZoneId.of("Europe/Istanbul"))
        assertEquals(LocalDate.of(2026,2,1), rows.filterIsInstance<TimelineRow.Day>().single().date)
        assertEquals(2, rows.filterIsInstance<TimelineRow.Month>().single().month.monthValue)
    }
    @Test fun monthAndDayHeadersAreUnique() {
        val rows = Timeline.build(listOf(item("a", at("2026-01-01T00:00:00Z")), item("b", at("2026-02-01T00:00:00Z")), item("c", null)), utc)
        assertEquals(rows.size, rows.map { it.key }.distinct().size)
        assertEquals(2, rows.filterIsInstance<TimelineRow.Month>().size)
        assertEquals(3, rows.filterIsInstance<TimelineRow.Day>().size)
    }
    @Test fun emptyAndTenThousandItems() {
        assertTrue(Timeline.build(emptyList(), utc).isEmpty())
        val rows = Timeline.build((1..10000).map { item("media-$it", 1000000L + it) }, utc)
        assertEquals(10000, rows.filterIsInstance<TimelineRow.Tile>().size)
        assertEquals(rows.size, rows.map { it.key }.distinct().size)
    }
    @Test fun pageLimitAndJumpNeverExceedRows() {
        assertEquals(120, Timeline.nextLimit(0, 10000))
        assertEquals(125, Timeline.nextLimit(120, 125))
        assertEquals(6120, Timeline.limitForIndex(120, 6000, 10000))
        assertEquals(10000, Timeline.limitForIndex(120, 9999, 10000))
        assertEquals(0, Timeline.nextLimit(0, 0))
    }
    @Test fun denyAndBackgroundPreventReads() {
        val scope = GalleryScope(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE), 1, true)
        assertFalse(scope.allows(MediaKind.PHOTO))
        assertFalse(scope.allows(MediaKind.VIDEO))
        val full = GalleryScope(AccessSnapshot(MediaAccess.FULL, MediaAccess.FULL), 2, false)
        assertFalse(full.allows(MediaKind.PHOTO))
    }
    @Test fun limitedScopeAndIndependentKind() {
        val scope = GalleryScope(AccessSnapshot(MediaAccess.SELECTED, MediaAccess.NONE), 2, true)
        assertTrue(scope.allows(MediaKind.PHOTO))
        assertFalse(scope.allows(MediaKind.VIDEO))
    }
    @Test fun removedOrRevokedRowsCannotRemainSelected() {
        assertEquals(setOf("b"), Timeline.selectionAfterRefresh(setOf("a","b"), listOf(item("b", 1))))
        assertTrue(Timeline.selectionAfterRefresh(setOf("a"), emptyList()).isEmpty())
    }
}
