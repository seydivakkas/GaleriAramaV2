package tr.edu.ktu.galeri.v2.ui

import org.junit.Assert.*
import org.junit.Test
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.media.*
import tr.edu.ktu.galeri.v2.ui.viewer.*

class ViewerPolicyTest {
    private val full = GalleryScope(AccessSnapshot(MediaAccess.FULL, MediaAccess.FULL), 1, true)
    private fun item(id: String, time: Long?, kind: MediaKind = MediaKind.PHOTO) =
        LocalMedia(id, "content://test/$id", kind, id, null, time, null, null, null)

    @Test fun orderMatchesTimeline() {
        val items = listOf(item("b", 1), item("a", 1), item("c", 2), item("x", null), item("a", 1))
        assertEquals(listOf("c", "a", "b", "x"), ViewerPolicy.ordered(items, full).map { it.id })
    }
    @Test fun scopeExcludesDeniedKind() {
        val partial = GalleryScope(AccessSnapshot(MediaAccess.SELECTED, MediaAccess.NONE), 2, true)
        assertEquals(listOf("p"), ViewerPolicy.ordered(listOf(item("p", 1), item("v", 2, MediaKind.VIDEO)), partial).map { it.id })
    }
    @Test fun backgroundScopeEmpty() {
        assertTrue(ViewerPolicy.ordered(listOf(item("a",1)), full.copy(active = false)).isEmpty())
    }
    @Test fun missingIdentityNeverSilentlySelectsNeighbor() {
        assertNull(ViewerPolicy.indexOf(listOf(item("b", 2)), "a"))
        assertNull(ViewerPolicy.indexOf(emptyList(), "a"))
    }
    @Test fun stableIdentityAfterReordering() {
        assertEquals(1, ViewerPolicy.indexOf(listOf(item("b",2),item("a",1)), "a"))
    }
    @Test fun seekClamps() {
        assertEquals(0L, ViewerPolicy.position(-10, 100))
        assertEquals(100L, ViewerPolicy.position(150, 100))
        assertEquals(25L, ViewerPolicy.position(25, null))
        assertEquals(25L, ViewerPolicy.position(25, -1))
    }
    @Test fun zoomBounds() {
        val z = ZoomTransform().update(100f, 10000f, -10000f, 100f, 200f)
        assertEquals(4f,z.scale,0f)
        assertEquals(150f,z.x,0f)
        assertEquals(-300f,z.y,0f)
    }
    @Test fun zoomResetClearsPan() {
        assertEquals(ZoomTransform(), ZoomTransform(3f, 40f, 50f).update(0.01f, 0f, 0f, 200f, 200f))
    }
    @Test fun doubleTapToggles() {
        assertEquals(2f, ZoomTransform().doubleTap().scale,0f)
        assertEquals(ZoomTransform(), ZoomTransform(2f, 1f, 1f).doubleTap())
    }
    @Test fun invalidGesturesIgnored() {
        val z = ZoomTransform(2f)
        assertEquals(z,z.update(Float.NaN,0f,0f,200f,200f))
        assertEquals(z,z.update(1f,Float.POSITIVE_INFINITY,0f,200f,200f))
        assertEquals(z,z.update(1f,0f,0f,0f,200f))
    }
    @Test fun noUnsupportedActionButtons() {
        assertTrue(supportedViewerActions(MediaKind.PHOTO, emptySet()).isEmpty())
        assertEquals(setOf(ViewerAction.SHARE), supportedViewerActions(MediaKind.VIDEO,setOf(ViewerAction.SHARE,ViewerAction.EDIT)))
    }
    @Test fun videoLocationParsesSignedCoordinates() {
        assertEquals(MediaCoordinates(41.0,39.5), parseVideoLocation("+41.0+39.5/"))
        assertEquals(MediaCoordinates(-12.5,-45.0), parseVideoLocation("-12.5-45.0+3.0/"))
    }
    @Test fun invalidLocationRejected() {
        assertNull(parseVideoLocation("+91.0+39.0/"))
        assertNull(parseVideoLocation("not coordinates"))
        assertNull(validCoordinates(Double.NaN,0.0))
        assertNull(validCoordinates(10.0,181.0))
    }
    @Test fun playbackFormat() {
        assertEquals("0:00", formatPlayback(-1))
        assertEquals("1:05", formatPlayback(65000))
        assertEquals("1:00:01", formatPlayback(3601000))
    }
}
