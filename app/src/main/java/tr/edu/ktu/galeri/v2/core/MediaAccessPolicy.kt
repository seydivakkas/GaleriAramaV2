package tr.edu.ktu.galeri.v2.core

enum class MediaAccess { NONE, SELECTED, FULL }
data class AccessSnapshot(val photos: MediaAccess, val videos: MediaAccess)

object MediaAccessPolicy {
    fun resolve(api: Int, legacy: Boolean, images: Boolean, videos: Boolean, selected: Boolean): AccessSnapshot {
        require(api >= 26)
        if (api < 33) {
            val access = if (legacy) MediaAccess.FULL else MediaAccess.NONE
            return AccessSnapshot(access, access)
        }
        val fallback = if (api >= 34 && selected) MediaAccess.SELECTED else MediaAccess.NONE
        return AccessSnapshot(
            if (images) MediaAccess.FULL else fallback,
            if (videos) MediaAccess.FULL else fallback
        )
    }

    fun requestPermissions(api: Int): List<String> {
        require(api >= 26)
        if (api < 33) return listOf("android.permission.READ_EXTERNAL_STORAGE")
        val modern = listOf("android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO")
        return if (api >= 34) modern + "android.permission.READ_MEDIA_VISUAL_USER_SELECTED" else modern
    }
}
