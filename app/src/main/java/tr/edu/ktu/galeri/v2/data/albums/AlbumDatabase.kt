package tr.edu.ktu.galeri.v2.data.albums

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val coverMediaId: String? = null
)

@Entity(
    tableName = "album_media",
    primaryKeys = ["albumId", "mediaId"],
    foreignKeys = [ForeignKey(entity = AlbumEntity::class, parentColumns = ["id"],
        childColumns = ["albumId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("mediaId")]
)
data class AlbumMediaEntity(val albumId: String, val mediaId: String, val identityToken: String, val addedAt: Long)

data class AlbumRecord(
    @Embedded val album: AlbumEntity,
    @Relation(parentColumn = "id", entityColumn = "albumId") val members: List<AlbumMediaEntity>
)

@Dao
abstract class AlbumDao {
    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt DESC, id ASC")
    abstract fun observeAlbums(): Flow<List<AlbumRecord>>
    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt DESC, id ASC")
    abstract suspend fun snapshot(): List<AlbumRecord>
    @Insert
    abstract suspend fun insertAlbum(album: AlbumEntity)
    @Query("UPDATE albums SET name = :name WHERE id = :id")
    abstract suspend fun rename(id: String, name: String): Int
    @Query("DELETE FROM albums WHERE id = :id")
    abstract suspend fun deleteAlbum(id: String): Int
    @Query("SELECT * FROM albums WHERE id = :id")
    abstract suspend fun findAlbum(id: String): AlbumEntity?
    @Query("SELECT * FROM album_media WHERE albumId = :albumId AND mediaId = :mediaId")
    abstract suspend fun findMember(albumId: String, mediaId: String): AlbumMediaEntity?
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertMember(member: AlbumMediaEntity): Long
    @Query("DELETE FROM album_media WHERE albumId = :albumId AND mediaId = :mediaId")
    abstract suspend fun deleteMember(albumId: String, mediaId: String): Int
    @Query("UPDATE albums SET coverMediaId = :mediaId WHERE id = :albumId")
    abstract suspend fun updateCover(albumId: String, mediaId: String?): Int

    @Transaction
    open suspend fun addMembers(albumId: String, members: List<AlbumMediaEntity>) {
        requireNotNull(findAlbum(albumId))
        require(members.all { it.albumId == albumId })
        for (member in members) {
            val old = findMember(albumId, member.mediaId)
            if (old != null && old.identityToken != member.identityToken) {
                // Explicit user addition of the currently visible replacement only.
                if (findAlbum(albumId)?.coverMediaId == member.mediaId) updateCover(albumId, null)
                deleteMember(albumId, member.mediaId)
            }
            insertMember(member)
        }
    }

    @Transaction
    open suspend fun removeMembers(albumId: String, expected: Map<String, String>) {
        val album = requireNotNull(findAlbum(albumId))
        // Reject the entire operation if another transaction replaced or removed a selected membership.
        for ((id, token) in expected) check(findMember(albumId, id)?.identityToken == token)
        for (id in expected.keys) deleteMember(albumId, id)
        if (album.coverMediaId?.let { it in expected } == true) updateCover(albumId, null)
    }

    @Transaction
    open suspend fun chooseCover(albumId: String, mediaId: String, token: String): Boolean {
        val member = findMember(albumId, mediaId)
        if (member == null || member.identityToken != token) return false
        return updateCover(albumId, mediaId) == 1
    }
}

@Database(entities = [AlbumEntity::class, AlbumMediaEntity::class], version = 2, exportSchema = true)
abstract class AlbumDatabase : RoomDatabase() {
    abstract fun albums(): AlbumDao

    companion object {
        const val NAME = "galeri-collections.db"
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN coverMediaId TEXT")
            }
        }
        @Volatile private var instance: AlbumDatabase? = null
        fun get(context: Context): AlbumDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AlbumDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
