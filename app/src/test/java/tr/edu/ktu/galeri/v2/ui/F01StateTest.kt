package tr.edu.ktu.galeri.v2.ui

import org.junit.Assert.*
import org.junit.Test
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.ui.designsystem.*
import tr.edu.ktu.galeri.v2.ui.navigation.*

class F01StateTest {
    @Test fun stableMainRoutes() {
        assertEquals(3, MainDestination.entries.map { it.route }.distinct().size)
        assertEquals(MainDestination.PHOTOS, Routes.main("photos"))
        assertEquals(MainDestination.SEARCH, Routes.main("search"))
        assertNull(Routes.main(Routes.SETTINGS))
    }
    @Test fun mediaRouteUsesTypedId() {
        val id = requireNotNull(MediaId.parse("external_primary:123"))
        assertEquals("media/external_primary:123", Routes.media(id))
    }
    @Test fun albumRouteUsesTypedId() {
        assertEquals("album/album-01", Routes.album(requireNotNull(AlbumId.parse("album-01"))))
    }
    @Test fun rejectsInvalidIdentifiers() {
        listOf(null, "", " ", "..", "/abc", "a/b", "a?x=1", "a#b", "%2F", "a".repeat(129)).forEach {
            assertNull(MediaId.parse(it))
            assertNull(AlbumId.parse(it))
        }
    }
    @Test fun deniedIsNotAnEmptyGallery() {
        assertEquals(ScreenState.PERMISSION_DENIED, photoFoundationState(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE)))
    }
    @Test fun partialAccessIsExplicit() {
        assertEquals(ScreenState.PARTIAL_ACCESS, photoFoundationState(AccessSnapshot(MediaAccess.SELECTED, MediaAccess.NONE)))
        assertEquals(ScreenState.PARTIAL_ACCESS, photoFoundationState(AccessSnapshot(MediaAccess.FULL, MediaAccess.NONE)))
    }
    @Test fun grantsDoNotImplyFeatureImplemented() {
        assertEquals(ScreenState.NOT_IMPLEMENTED, photoFoundationState(AccessSnapshot(MediaAccess.FULL, MediaAccess.FULL)))
    }
    @Test fun selectionToggleAndClear() {
        val initial = SelectionState<String>()
        val selected = initial.toggle("a").toggle("b")
        assertEquals(setOf("a","b"), selected.selected)
        assertEquals(setOf("b"), selected.toggle("a").selected)
        assertTrue(selected.clear().selected.isEmpty())
        assertTrue(initial.selected.isEmpty())
    }
    @Test fun selectionDropsInvisibleItems() {
        assertEquals(setOf("b"), SelectionState(setOf("a","b")).retain(setOf("b","c")).selected)
    }
}
