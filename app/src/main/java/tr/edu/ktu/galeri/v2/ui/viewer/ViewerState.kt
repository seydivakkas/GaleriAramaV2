package tr.edu.ktu.galeri.v2.ui.viewer

import tr.edu.ktu.galeri.v2.media.LocalMedia
import tr.edu.ktu.galeri.v2.media.MediaKind
import tr.edu.ktu.galeri.v2.media.GalleryScope

object ViewerPolicy {
    const val MAX_DECODE_EDGE = 2048
    const val MAX_ZOOM = 4f
    fun ordered(items: List<LocalMedia>, scope: GalleryScope): List<LocalMedia> =
        items.filter { scope.allows(it.kind) }.distinctBy { it.id }
            .sortedWith(compareByDescending<LocalMedia> { it.timestampMillis ?: Long.MIN_VALUE }.thenBy { it.id })
    fun indexOf(items: List<LocalMedia>, id: String): Int? =
        items.indexOfFirst { it.id == id }.takeIf { it >= 0 }
    fun position(position: Long, duration: Long?): Long =
        position.coerceAtLeast(0).let { if (duration != null && duration >= 0) it.coerceAtMost(duration) else it }
}

data class ZoomTransform(val scale: Float = 1f, val x: Float = 0f, val y: Float = 0f) {
    fun update(factor: Float, dx: Float, dy: Float, width: Float, height: Float): ZoomTransform {
        if (!factor.isFinite() || factor <= 0 || !dx.isFinite() || !dy.isFinite() ||
            !width.isFinite() || !height.isFinite() || width <= 0 || height <= 0) return this
        val next = (scale * factor).coerceIn(1f, ViewerPolicy.MAX_ZOOM)
        if (next == 1f) return ZoomTransform()
        val boundX = width * (next - 1f) / 2f
        val boundY = height * (next - 1f) / 2f
        return ZoomTransform(next, (x * next / scale + dx).coerceIn(-boundX, boundX),
            (y * next / scale + dy).coerceIn(-boundY, boundY))
    }
    fun doubleTap() = if (scale > 1f) ZoomTransform() else ZoomTransform(2f)
}

/** Explicit future capability contract. No placeholder destructive actions. */
enum class ViewerAction { FAVORITE, SHARE, TRASH, EDIT }
fun supportedViewerActions(kind: MediaKind, available: Set<ViewerAction>): Set<ViewerAction> =
    if (kind == MediaKind.PHOTO) available else available - ViewerAction.EDIT
