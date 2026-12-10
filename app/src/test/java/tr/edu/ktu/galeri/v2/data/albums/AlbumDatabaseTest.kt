package tr.edu.ktu.galeri.v2.data.albums

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class AlbumDatabaseTest {
    private lateinit var context: Context
    private lateinit var name: String
    private var db: AlbumDatabase? = null
    @Before fun setup() {
        context = ApplicationProvider.getApplicationContext()
        name = "test-albums-${UUID.randomUUID()}.db"
    }
    @After fun cleanup() {
        db?.close()
        context.deleteDatabase(name)
    }
    private fun open(): AlbumDao {
        val instance = Room.databaseBuilder(context, AlbumDatabase::class.java, name)
            .addMigrations(AlbumDatabase.MIGRATION_1_2).allowMainThreadQueries().build()
        db = instance
        return instance.albums()
    }
    private fun album(id:String) = AlbumEntity(id,id,1)
    private fun member(album:String, id:String, token:String="generation:v1:1") = AlbumMediaEntity(album,id,token,2)

    @Test fun duplicateMembershipAndMultiAlbumAreIndependent() = runBlocking {
        val dao=open()
        dao.insertAlbum(album("a")); dao.insertAlbum(album("b"))
        dao.addMembers("a",listOf(member("a","m"),member("a","m")))
        dao.addMembers("b",listOf(member("b","m")))
        assertEquals(1,dao.snapshot().single { it.album.id=="a" }.members.size)
        assertEquals(1,dao.deleteAlbum("a"))
        assertNull(dao.findMember("a","m"))
        assertNotNull(dao.findMember("b","m"))
    }
    @Test fun coverMustBeMemberAndRemovalClearsCover() = runBlocking {
        val dao=open(); dao.insertAlbum(album("a"))
        assertFalse(dao.chooseCover("a","m","generation:v1:1"))
        dao.addMembers("a",listOf(member("a","m")))
        assertFalse(dao.chooseCover("a","m","wrong"))
        assertTrue(dao.chooseCover("a","m","generation:v1:1"))
        dao.removeMembers("a",mapOf("m" to "generation:v1:1"))
        assertNull(dao.findAlbum("a")?.coverMediaId)
        assertTrue(dao.snapshot().single().members.isEmpty())
    }
    @Test fun mismatchedBatchIsRejectedAtomically() = runBlocking {
        val dao=open(); dao.insertAlbum(album("a")); dao.insertAlbum(album("b"))
        try {
            dao.addMembers("a",listOf(member("a","m"),member("b","n")))
            fail("expected rejection")
        } catch (_: IllegalArgumentException) {}
        assertNull(dao.findMember("a","m"))
        assertNull(dao.findMember("b","n"))
    }
    @Test fun renameAndMembershipSurviveCloseReopen() = runBlocking {
        val dao=open(); dao.insertAlbum(album("a")); dao.addMembers("a",listOf(member("a","m")))
        assertTrue(dao.chooseCover("a","m","generation:v1:1"))
        assertEquals(1,dao.rename("a","Renamed"))
        db!!.close(); db=null
        val reopened=open().snapshot().single()
        assertEquals("Renamed",reopened.album.name)
        assertEquals("m",reopened.album.coverMediaId)
        assertEquals("m",reopened.members.single().mediaId)
    }
    @Test fun migrationOneToTwoPreservesRows() = runBlocking {
        // Explicit historical-format fixture; v1 never shipped. Room validates migrated schema on open.
        context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null).use { old ->
            old.execSQL("CREATE TABLE albums (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, createdAt INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE album_media (albumId TEXT NOT NULL, mediaId TEXT NOT NULL, identityToken TEXT NOT NULL, addedAt INTEGER NOT NULL, PRIMARY KEY(albumId,mediaId), FOREIGN KEY(albumId) REFERENCES albums(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
            old.execSQL("CREATE INDEX index_album_media_mediaId ON album_media(mediaId)")
            old.execSQL("INSERT INTO albums VALUES ('a','Before',1)")
            old.execSQL("INSERT INTO album_media VALUES ('a','m','generation:v1:1',2)")
            old.version=1
        }
        val record=open().snapshot().single()
        assertEquals("Before",record.album.name)
        assertNull(record.album.coverMediaId)
        assertEquals("m",record.members.single().mediaId)
    }
    @Test fun staleRemovalCannotDeleteReplacementOrOtherMembers() = runBlocking {
        val dao=open(); dao.insertAlbum(album("a"))
        dao.addMembers("a",listOf(member("a","m","generation:v1:2"),member("a","n")))
        try {
            dao.removeMembers("a",linkedMapOf("n" to "generation:v1:1","m" to "generation:v1:1"))
            fail("expected stale selection rejection")
        } catch (_: IllegalStateException) {}
        assertEquals("generation:v1:2",dao.findMember("a","m")?.identityToken)
        assertNotNull(dao.findMember("a","n"))
    }
    @Test fun explicitReplacementClearsOldCover() = runBlocking {
        val dao=open(); dao.insertAlbum(album("a"))
        dao.addMembers("a",listOf(member("a","m")))
        assertTrue(dao.chooseCover("a","m","generation:v1:1"))
        dao.addMembers("a",listOf(member("a","m","generation:v1:2")))
        assertEquals("generation:v1:2",dao.findMember("a","m")?.identityToken)
        assertNull(dao.findAlbum("a")?.coverMediaId)
    }
}
