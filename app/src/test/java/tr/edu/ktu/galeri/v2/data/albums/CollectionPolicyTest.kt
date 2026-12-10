package tr.edu.ktu.galeri.v2.data.albums

import org.junit.Assert.*
import org.junit.Test
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.media.*
import tr.edu.ktu.galeri.v2.ui.navigation.*

class CollectionPolicyTest {
    private fun item(id: String, volume: String = "primary", bucket: String? = "123",
        time: Long = 10, generation: Long? = 7, version: String? = "v1", kind: MediaKind = MediaKind.PHOTO) =
        LocalMedia(id, "content://test/$id", kind, id, null, time, null, null, "Camera",
            volume = volume, bucketId = bucket, generationAdded = generation, dateAddedSeconds = 42, providerVersion = version)
    private fun member(media: LocalMedia, album: String = "album-a") =
        AlbumMediaEntity(album, media.id, requireNotNull(CollectionPolicy.token(media)), 1)
    private fun record(members: List<AlbumMediaEntity>, cover: String? = null) =
        AlbumRecord(AlbumEntity("album-a","A",1,cover),members)

    @Test fun nameValidation() {
        assertEquals("Kamera", CollectionPolicy.normalizeName("  Kamera "))
        assertNull(CollectionPolicy.normalizeName("  "))
        assertNull(CollectionPolicy.normalizeName("a".repeat(81)))
        assertNull(CollectionPolicy.normalizeName("x\ny"))
    }
    @Test fun stableFolderIdAndVolumeIsolation() {
        assertEquals(CollectionPolicy.folderId("p","42"), CollectionPolicy.folderId("p","42"))
        assertNotEquals(CollectionPolicy.folderId("p","42"), CollectionPolicy.folderId("sd","42"))
        assertNotNull(AlbumId.parse(CollectionPolicy.folderId("p","42")))
    }
    @Test fun bucketNotDisplayNameIsGroupingKey() {
        val folders = CollectionPolicy.folders(listOf(item("a"),item("b",bucket="456"),item("c",volume="sd")))
        assertEquals(3, folders.size)
    }
    @Test fun photoAndVideoInSameBucketAndDedup() {
        val a = item("a")
        val b = item("b",kind=MediaKind.VIDEO)
        assertEquals(listOf("a","b"),CollectionPolicy.folders(listOf(a,b,a)).single().items.map { it.id })
    }
    @Test fun noInventedFolderForUnknownBucket() {
        assertTrue(CollectionPolicy.folders(listOf(item("a",bucket=null))).isEmpty())
    }
    @Test fun partialScopeFiltersDeniedKinds() {
        val scope = GalleryScope(AccessSnapshot(MediaAccess.SELECTED,MediaAccess.NONE),1,true)
        assertEquals(listOf("a"), CollectionPolicy.visible(listOf(item("a"),item("b",kind=MediaKind.VIDEO)),scope).map { it.id })
        assertTrue(CollectionPolicy.visible(listOf(item("a")),scope.copy(active=false)).isEmpty())
    }
    @Test fun inaccessibleMembershipPreservedAndCoverFallback() {
        val a=item("a",time=10); val b=item("b",time=20)
        val record=record(listOf(member(a),member(b)),a.id)
        val resolved=CollectionPolicy.resolve(record,listOf(b))
        assertEquals(listOf(b),resolved.items)
        assertEquals(b,resolved.cover)
        assertEquals(2,resolved.record.members.size)
        assertEquals(a.id,resolved.record.album.coverMediaId)
    }
    @Test fun explicitCoverWinsWhenVisible() {
        val a=item("a",time=10); val b=item("b",time=20)
        assertEquals(a,CollectionPolicy.resolve(record(listOf(member(a),member(b)),a.id),listOf(a,b)).cover)
    }
    @Test fun recycledIdDoesNotRebind() {
        val a=item("a")
        assertTrue(CollectionPolicy.resolve(record(listOf(member(a))),listOf(a.copy(generationAdded=8))).items.isEmpty())
        assertTrue(CollectionPolicy.resolve(record(listOf(member(a))),listOf(a.copy(providerVersion="v2"))).items.isEmpty())
    }
    @Test fun legacyFallbackAndUnknownToken() {
        assertEquals("added:42",CollectionPolicy.token(item("a",generation=null,version=null)))
        assertNull(CollectionPolicy.token(item("a",generation=null,version=null).copy(dateAddedSeconds=null)))
    }
    @Test fun membersOnlyFromVisibleAndDeduplicate() {
        val a=item("a")
        val members=CollectionPolicy.membersFor("album-a",setOf("a","gone"),listOf(a,a,item("b")),2)
        assertEquals(listOf("a"),members.map { it.mediaId })
        assertEquals(mapOf("a" to requireNotNull(CollectionPolicy.token(a))),CollectionPolicy.selectedTokens(setOf("a","gone"),listOf(a)))
    }
    @Test fun scopedViewerNeverFallsBackToGlobal() {
        val a=item("a"); val b=item("b",bucket="456")
        val record=record(listOf(member(a)))
        assertEquals(listOf(a),CollectionPolicy.collectionItems(record.album.id,listOf(record),listOf(a,b)))
        assertEquals(listOf(b),CollectionPolicy.collectionItems(CollectionPolicy.folderId("primary","456"),listOf(record),listOf(a,b)))
        assertTrue(CollectionPolicy.collectionItems("album-deleted",emptyList(),listOf(a,b)).isEmpty())
    }
    @Test fun typedCollectionRoute() {
        val media=requireNotNull(MediaId.parse("external:photo:12"))
        val album=requireNotNull(AlbumId.parse("album-a"))
        assertEquals("media/external:photo:12?collectionId=album-a",Routes.media(media,album))
        assertEquals("media/external:photo:12",Routes.media(media))
    }
}
