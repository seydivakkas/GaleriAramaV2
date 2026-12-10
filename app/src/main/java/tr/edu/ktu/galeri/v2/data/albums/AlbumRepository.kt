package tr.edu.ktu.galeri.v2.data.albums

import android.content.Context
import tr.edu.ktu.galeri.v2.media.GalleryScope
import tr.edu.ktu.galeri.v2.media.MediaStoreSource

/** Only Room is mutated. ContentResolver is used solely through the read-only scanner. */
class AlbumRepository(context: Context) {
    private val dao = AlbumDatabase.get(context).albums()
    private val source = MediaStoreSource(context)
    val albums = dao.observeAlbums()

    suspend fun create(raw: String): String {
        val name = requireNotNull(CollectionPolicy.normalizeName(raw))
        val id = CollectionPolicy.newAlbumId()
        dao.insertAlbum(AlbumEntity(id, name, System.currentTimeMillis()))
        return id
    }
    suspend fun rename(id: String, raw: String) {
        check(dao.rename(id, requireNotNull(CollectionPolicy.normalizeName(raw))) == 1)
    }
    suspend fun delete(id: String) {
        check(dao.deleteAlbum(id) == 1)
    }
    suspend fun add(id: String, selected: Map<String, String>, scope: GalleryScope, stillCurrent: () -> Boolean) {
        require(selected.isNotEmpty())
        val visible = CollectionPolicy.visible(source.read(scope), scope)
        val members = CollectionPolicy.membersFor(id, selected.keys, visible, System.currentTimeMillis())
        check(stillCurrent() && members.associate { it.mediaId to it.identityToken } == selected)
        dao.addMembers(id, members)
    }
    suspend fun remove(id: String, selected: Map<String, String>, scope: GalleryScope, stillCurrent: () -> Boolean) {
        require(selected.isNotEmpty())
        val visible = CollectionPolicy.visible(source.read(scope), scope)
        val record = dao.snapshot().firstOrNull { it.album.id == id } ?: error("Album missing")
        val valid = CollectionPolicy.selectedTokens(selected.keys, CollectionPolicy.resolve(record, visible).items)
        check(stillCurrent() && valid == selected)
        dao.removeMembers(id, selected)
    }
    suspend fun cover(id: String, selected: String, expectedToken: String, scope: GalleryScope, stillCurrent: () -> Boolean) {
        val item = CollectionPolicy.visible(source.read(scope), scope).firstOrNull { it.id == selected }
        val token = item?.let(CollectionPolicy::token)
        check(stillCurrent() && token != null && token == expectedToken)
        check(dao.chooseCover(id, selected, token))
    }
}
