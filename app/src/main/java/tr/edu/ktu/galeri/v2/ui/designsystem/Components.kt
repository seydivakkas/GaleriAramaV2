package tr.edu.ktu.galeri.v2.ui.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.ui.navigation.MainDestination
import tr.edu.ktu.galeri.v2.ui.navigation.MediaId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryTopBar(title: String, onBack: (() -> Unit)? = null, onSettings: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.size(GallerySpacing.touch)) {
                Icon(GalleryIcons.back, stringResource(R.string.navigate_back))
            }
        },
        actions = {
            if (onSettings != null) IconButton(onClick = onSettings, modifier = Modifier.size(GallerySpacing.touch).testTag("settings_button")) {
                Icon(GalleryIcons.settings, stringResource(R.string.settings))
            }
        }
    )
}

@Composable
fun GalleryBottomBar(current: MainDestination, navigate: (MainDestination) -> Unit) {
    NavigationBar {
        MainDestination.entries.forEach { destination ->
            val label = stringResource(when (destination) {
                MainDestination.PHOTOS -> R.string.photos
                MainDestination.COLLECTIONS -> R.string.collections
                MainDestination.SEARCH -> R.string.search
            })
            val icon = when (destination) {
                MainDestination.PHOTOS -> GalleryIcons.photos
                MainDestination.COLLECTIONS -> GalleryIcons.collections
                MainDestination.SEARCH -> GalleryIcons.search
            }
            NavigationBarItem(selected = current == destination, onClick = { navigate(destination) },
                modifier = Modifier.testTag("tab_${destination.route}"),
                icon = { Icon(icon, contentDescription = null) }, label = { Text(label) },
                alwaysShowLabel = true)
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier = modifier.padding(vertical = GallerySpacing.small), style = MaterialTheme.typography.titleMedium)
}

@Composable
fun StatePanel(state: ScreenState, modifier: Modifier = Modifier, onAction: (() -> Unit)? = null, actionLabel: String? = null) {
    val message = stringResource(when (state) {
        ScreenState.LOADING -> R.string.state_loading
        ScreenState.EMPTY -> R.string.state_empty
        ScreenState.ERROR -> R.string.state_error
        ScreenState.PERMISSION_DENIED -> R.string.state_permission
        ScreenState.PARTIAL_ACCESS -> R.string.state_partial
        ScreenState.NOT_IMPLEMENTED -> R.string.state_unavailable
    })
    Column(modifier.fillMaxWidth().padding(GallerySpacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.medium)) {
        if (state == ScreenState.LOADING) CircularProgressIndicator()
        else Icon(GalleryIcons.info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(message, style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (onAction != null && actionLabel != null) {
            OutlinedButton(onClick = onAction, modifier = Modifier.heightIn(min = GallerySpacing.touch)) { Text(actionLabel) }
        }
    }
}

data class PhotoTileModel(val id: MediaId, val thumbnail: ImageBitmap, val description: String)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoTile(item: PhotoTileModel, isSelected: Boolean, onOpen: () -> Unit, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(1f).clip(MaterialTheme.shapes.small)
        .semantics { selected = isSelected }
        .combinedClickable(onClick = onOpen, onLongClick = onSelect,
            onLongClickLabel = stringResource(R.string.select_media))) {
        Image(item.thumbnail, item.description, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (isSelected) Surface(Modifier.align(Alignment.TopEnd).padding(6.dp), shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer) {
            Icon(GalleryIcons.selected, stringResource(R.string.selected_media), Modifier.padding(8.dp))
        }
    }
}

@Composable
fun ResponsivePhotoGrid(items: List<PhotoTileModel>, selection: Set<MediaId>, onOpen: (MediaId) -> Unit, onSelect: (MediaId) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(columns = GridCells.Adaptive(GallerySpacing.tileMin), modifier = modifier,
        contentPadding = PaddingValues(GallerySpacing.small),
        horizontalArrangement = Arrangement.spacedBy(GallerySpacing.xs),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.xs)) {
        items(items, key = { it.id.value }) { item ->
            PhotoTile(item, item.id in selection, { onOpen(item.id) }, { onSelect(item.id) })
        }
    }
}

@Composable
fun SelectionBar(count: Int, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClear, modifier = Modifier.size(GallerySpacing.touch)) {
            Icon(GalleryIcons.close, stringResource(R.string.clear_selection))
        }
        Text(stringResource(R.string.selection_count, count), style = MaterialTheme.typography.titleMedium)
    }
}

data class SheetAction(val label: String, val onClick: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionSheet(actions: List<SheetAction>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        actions.forEach { action ->
            TextButton(onClick = { onDismiss(); action.onClick() }, modifier = Modifier.fillMaxWidth().heightIn(min = GallerySpacing.touch)) {
                Text(action.label)
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = GallerySpacing.touch)) {
            Text(stringResource(R.string.cancel))
        }
    }
}
