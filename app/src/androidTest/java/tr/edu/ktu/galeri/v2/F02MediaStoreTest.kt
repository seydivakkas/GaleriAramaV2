package tr.edu.ktu.galeri.v2

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.media.*

class F02MediaStoreTest {
    @Test fun realProviderInsertReadDeleteAndDeniedScope() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "galeriarama-test-${System.nanoTime()}.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/GaleriAramaV2Tests")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = requireNotNull(resolver.insert(collection, values))
        try {
            val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
            try {
                requireNotNull(resolver.openOutputStream(uri)).use {
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            } finally { bitmap.recycle() }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            val scanner = MediaStoreSource(context)
            // Test-owned fixture and explicit scope; does not assert an actual permission grant.
            val full = GalleryScope(AccessSnapshot(MediaAccess.FULL, MediaAccess.NONE), 1, true)
            val result = scanner.read(full).single { it.uri == uri.toString() }
            assertEquals(MediaKind.PHOTO, result.kind)
            assertEquals("image/png", result.mime)
            val denied = GalleryScope(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE), 2, true)
            assertTrue(scanner.read(denied).isEmpty())
            assertEquals(1, resolver.delete(uri, null, null))
            assertFalse(scanner.read(full).any { it.uri == uri.toString() })
        } finally {
            resolver.delete(uri, null, null)
        }
    }
}
