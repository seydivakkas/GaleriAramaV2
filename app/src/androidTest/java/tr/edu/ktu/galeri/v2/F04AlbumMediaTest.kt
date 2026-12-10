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
import tr.edu.ktu.galeri.v2.data.albums.*
import tr.edu.ktu.galeri.v2.media.*

class F04AlbumMediaTest {
    @Test fun realMediaSurvivesAlbumDeletion() = runBlocking {
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val resolver=context.contentResolver
        val uri=requireNotNull(resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME,"f04-test-${System.nanoTime()}.png")
                put(MediaStore.MediaColumns.MIME_TYPE,"image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/GaleriAramaV2Tests")
                put(MediaStore.MediaColumns.IS_PENDING,1)
            }))
        val repository=AlbumRepository(context)
        var albumId:String?=null
        try {
            val bitmap=Bitmap.createBitmap(8,8,Bitmap.Config.ARGB_8888)
            try { requireNotNull(resolver.openOutputStream(uri)).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) } }
            finally { bitmap.recycle() }
            resolver.update(uri,ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING,0) },null,null)
            val scope=GalleryScope(AccessSnapshot(MediaAccess.FULL,MediaAccess.NONE),1,true)
            val media=MediaStoreSource(context).read(scope).single { it.uri==uri.toString() }
            val id=repository.create("F04 test ${System.nanoTime()}")
            albumId=id
            val selected=mapOf(media.id to requireNotNull(CollectionPolicy.token(media)))
            repository.add(id,selected,scope){true}
            assertEquals(1,AlbumDatabase.get(context).albums().snapshot().single { it.album.id==id }.members.size)
            val original=resolver.openInputStream(uri)?.use { it.readBytes() }
            assertNotNull(original)
            repository.delete(id)
            albumId=null
            assertArrayEquals(original,resolver.openInputStream(uri)?.use { it.readBytes() })
        } finally {
            albumId?.let { repository.delete(it) }
            resolver.delete(uri,null,null)
        }
    }
}
