package tr.edu.ktu.galeri.v2.ui.designsystem

import tr.edu.ktu.galeri.v2.core.AccessSnapshot
import tr.edu.ktu.galeri.v2.core.MediaAccess

enum class ScreenState { LOADING, EMPTY, ERROR, PERMISSION_DENIED, PARTIAL_ACCESS, NOT_IMPLEMENTED }

fun photoFoundationState(access: AccessSnapshot): ScreenState = when {
    access.photos == MediaAccess.NONE && access.videos == MediaAccess.NONE -> ScreenState.PERMISSION_DENIED
    access.photos != MediaAccess.FULL || access.videos != MediaAccess.FULL -> ScreenState.PARTIAL_ACCESS
    else -> ScreenState.NOT_IMPLEMENTED
}

data class SelectionState<T>(val selected: Set<T> = emptySet()) {
    fun toggle(id: T): SelectionState<T> = SelectionState(if (id in selected) selected - id else selected + id)
    fun retain(visible: Set<T>): SelectionState<T> = SelectionState(selected.intersect(visible))
    fun clear(): SelectionState<T> = SelectionState()
}
