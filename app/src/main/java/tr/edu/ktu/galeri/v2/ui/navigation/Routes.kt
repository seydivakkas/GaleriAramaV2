package tr.edu.ktu.galeri.v2.ui.navigation

enum class MainDestination(val route: String) {
    PHOTOS("photos"), COLLECTIONS("collections"), SEARCH("search")
}

@JvmInline
value class MediaId private constructor(val value: String) {
    companion object {
        fun parse(raw: String?): MediaId? = raw?.takeIf(::validId)?.let(::MediaId)
    }
}

@JvmInline
value class AlbumId private constructor(val value: String) {
    companion object {
        fun parse(raw: String?): AlbumId? = raw?.takeIf(::validId)?.let(::AlbumId)
    }
}

private fun validId(raw: String): Boolean =
    raw.length in 1..128 && raw.matches(Regex("[A-Za-z0-9_-][A-Za-z0-9_.:-]*"))

object Routes {
    const val SETTINGS = "settings"
    const val MEDIA_ARG = "mediaId"
    const val ALBUM_ARG = "albumId"
    const val COLLECTION_ARG = "collectionId"
    const val MEDIA = "media/{$MEDIA_ARG}?collectionId={$COLLECTION_ARG}"
    const val ALBUM = "album/{$ALBUM_ARG}"
    fun media(id: MediaId, collection: AlbumId? = null): String = "media/${id.value}" +
        (collection?.let { "?collectionId=${it.value}" } ?: "")
    fun album(id: AlbumId): String = "album/${id.value}"
    fun main(route: String?): MainDestination? = MainDestination.entries.firstOrNull { it.route == route }
}
