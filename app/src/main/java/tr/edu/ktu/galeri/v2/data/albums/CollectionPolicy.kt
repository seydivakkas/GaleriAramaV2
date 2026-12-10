package tr.edu.ktu.galeri.v2.data.albums

import java.security.MessageDigest
import java.util.UUID
import tr.edu.ktu.galeri.v2.media.GalleryScope
import tr.edu.ktu.galeri.v2.media.LocalMedia

data class DeviceFolder(val id: String, val name: String, val volume: String, val items: List<LocalMedia>)
data class VirtualAlbum(val record: AlbumRecord, val items: List<LocalMedia>, val cover: LocalMedia?)

object CollectionPolicy {
    private val ordering = compareByDescending<LocalMedia> { it.timestampMillis ?: Long.MIN_VALUE }.thenBy { it.id }
    fun normalizeName(raw: String): String? =
        raw.trim().takeIf { it.isNotEmpty() && it.length <= 80 && it.none { c -> c.isISOControl() } }
    fun newAlbumId() = "album-" + UUID.randomUUID().toString()
    fun isFolder(id: String) = id.startsWith("folder-")
    fun token(item: LocalMedia): String? =
        item.generationAdded?.takeIf { it > 0 && !item.providerVersion.isNullOrBlank() }?.let { "generation:${item.providerVersion}:$it" }
            ?: item.dateAddedSeconds?.takeIf { it > 0 }?.let { "added:$it" }
    fun visible(items: List<LocalMedia>, scope: GalleryScope): List<LocalMedia> =
        items.filter { scope.allows(it.kind) }.distinctBy { it.id }.sortedWith(ordering)
    fun folderId(volume: String, bucketId: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest((volume + "\u0000" + bucketId).toByteArray(Charsets.UTF_8))
        return "folder-" + bytes.joinToString("") { "%02x".format(java.util.Locale.ROOT, it.toInt() and 255) }
    }
    fun folders(items: List<LocalMedia>): List<DeviceFolder> =
        items.filter { !it.bucketId.isNullOrBlank() && !it.volume.isNullOrBlank() }
            .groupBy { it.volume!! to it.bucketId!! }
            .map { (key, rows) ->
                val sorted = rows.distinctBy { it.id }.sortedWith(ordering)
                DeviceFolder(folderId(key.first, key.second), sorted.firstNotNullOfOrNull { it.bucket?.takeIf(String::isNotBlank) }.orEmpty(),
                    key.first, sorted)
            }.sortedWith(compareBy<DeviceFolder> { it.name.lowercase(java.util.Locale.forLanguageTag("tr-TR")) }.thenBy { it.id })
    fun resolve(record: AlbumRecord, visible: List<LocalMedia>): VirtualAlbum {
        val byId = visible.associateBy { it.id }
        val items = record.members.mapNotNull { member ->
            byId[member.mediaId]?.takeIf { token(it) == member.identityToken }
        }.distinctBy { it.id }.sortedWith(ordering)
        return VirtualAlbum(record, items, items.firstOrNull { it.id == record.album.coverMediaId } ?: items.firstOrNull())
    }
    fun collectionItems(id: String, records: List<AlbumRecord>, visible: List<LocalMedia>): List<LocalMedia> =
        if (isFolder(id)) folders(visible).firstOrNull { it.id == id }?.items.orEmpty()
        else records.firstOrNull { it.album.id == id }?.let { resolve(it, visible).items }.orEmpty()
    fun selectedTokens(selected: Set<String>, visible: List<LocalMedia>): Map<String, String> =
        visible.filter { it.id in selected }.mapNotNull { item -> token(item)?.let { item.id to it } }.toMap()
    fun membersFor(albumId: String, selected: Set<String>, visible: List<LocalMedia>, now: Long): List<AlbumMediaEntity> =
        visible.distinctBy { it.id }.filter { it.id in selected }.mapNotNull { item ->
            token(item)?.let { AlbumMediaEntity(albumId, item.id, it, now) }
        }
}
