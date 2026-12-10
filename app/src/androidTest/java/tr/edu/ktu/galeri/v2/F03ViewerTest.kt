package tr.edu.ktu.galeri.v2

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.media.*
import tr.edu.ktu.galeri.v2.ui.designsystem.GalleryTheme
import tr.edu.ktu.galeri.v2.ui.navigation.MediaId
import tr.edu.ktu.galeri.v2.ui.viewer.MediaViewer

class F03ViewerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun deniedScopeIsUnavailable() {
        val scope = GalleryScope(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE), 1, true)
        compose.setContent { GalleryTheme { MediaViewer(requireNotNull(MediaId.parse("external:photo:1")),scope,{}) } }
        compose.onNodeWithText("Medya artık erişilebilir değil veya açılamadı.").assertIsDisplayed()
    }

    @Test fun actualPhotoOpensAndScopeRevocationHidesIt() {
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME,"viewer-test-${System.nanoTime()}.png")
                put(MediaStore.MediaColumns.MIME_TYPE,"image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/GaleriAramaV2Tests")
                put(MediaStore.MediaColumns.IS_PENDING,1)
            }))
        try {
            val bitmap = Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888)
            try { requireNotNull(resolver.openOutputStream(uri)).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) } }
            finally { bitmap.recycle() }
            resolver.update(uri,ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING,0) },null,null)
            val rawId = requireNotNull(uri.lastPathSegment).toLong()
            val id = requireNotNull(MediaId.parse(mediaKey(MediaStore.VOLUME_EXTERNAL_PRIMARY,MediaKind.PHOTO,rawId)))
            val scope = mutableStateOf(GalleryScope(AccessSnapshot(MediaAccess.FULL,MediaAccess.NONE),1,true))
            compose.setContent { GalleryTheme { MediaViewer(id,scope.value,{}) } }
            compose.waitUntil(10000) { compose.onAllNodesWithTag("photo_viewer").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("viewer_info").performClick()
            compose.onNodeWithText("Medya bilgileri").assertExists()
            compose.runOnIdle { scope.value = GalleryScope(AccessSnapshot(MediaAccess.NONE,MediaAccess.NONE),2,true) }
            compose.waitUntil(5000) { compose.onAllNodesWithTag("photo_viewer").fetchSemanticsNodes().isEmpty() }
            compose.onNodeWithText("Medya artık erişilebilir değil veya açılamadı.").assertExists()
        } finally { resolver.delete(uri,null,null) }
    }
}
