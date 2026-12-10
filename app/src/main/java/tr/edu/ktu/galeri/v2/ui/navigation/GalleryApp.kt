package tr.edu.ktu.galeri.v2.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.ui.designsystem.*
import tr.edu.ktu.galeri.v2.media.GalleryScope
import tr.edu.ktu.galeri.v2.ui.gallery.GalleryScreen
import tr.edu.ktu.galeri.v2.ui.viewer.MediaViewer
import tr.edu.ktu.galeri.v2.ui.collections.CollectionsScreen
import tr.edu.ktu.galeri.v2.ui.collections.AlbumDetailScreen

@Composable
fun GalleryApp(access: AccessSnapshot, onSystemSettings: () -> Unit, navController: NavHostController = rememberNavController(), scope: GalleryScope = GalleryScope(access, 0, true), onRequestMedia: () -> Unit = onSystemSettings, onRequestLocation: () -> Unit = onSystemSettings) {
    val latestScope = rememberUpdatedState(scope)
    val latestAccess = rememberUpdatedState(access)
    val latestRequest = rememberUpdatedState(onRequestMedia)
    val latestSettings = rememberUpdatedState(onSystemSettings)
    val latestLocation = rememberUpdatedState(onRequestLocation)
    GalleryTheme {
        val entry by navController.currentBackStackEntryAsState()
        val route = entry?.destination?.route ?: MainDestination.PHOTOS.route
        val main = Routes.main(route)
        val activeRoute = rememberUpdatedState(route)
        val title = stringResource(when (route) {
            MainDestination.COLLECTIONS.route -> R.string.collections
            MainDestination.SEARCH.route -> R.string.search
            Routes.SETTINGS -> R.string.settings
            Routes.MEDIA -> R.string.media_detail
            Routes.ALBUM -> R.string.album_detail
            else -> R.string.app_name
        })
        Scaffold(
            topBar = {
                if (route != Routes.MEDIA) GalleryTopBar(title, onBack = if (main == null) ({ navController.popBackStack(); Unit }) else null,
                    onSettings = if (main != null) ({ navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }) else null)
            },
            bottomBar = {
                if (main != null) GalleryBottomBar(main) { target ->
                    if (target != main) navController.navigate(target.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        ) { padding ->
            NavHost(navController, startDestination = MainDestination.PHOTOS.route,
                modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                composable(MainDestination.PHOTOS.route) { GalleryScreen(latestScope.value, latestRequest.value, latestSettings.value) { id -> navController.navigate(Routes.media(id)) { launchSingleTop = true } } }
                composable(MainDestination.COLLECTIONS.route) {
                    CollectionsScreen(latestScope.value.copy(active = latestScope.value.active && activeRoute.value == MainDestination.COLLECTIONS.route), latestRequest.value, latestSettings.value) { id ->
                        navController.navigate(Routes.album(id)) { launchSingleTop = true }
                    }
                }
                composable(MainDestination.SEARCH.route) { SearchFoundation() }
                composable(Routes.SETTINGS) { SettingsFoundation(latestAccess.value, latestSettings.value) }
                composable(Routes.MEDIA, arguments = listOf(navArgument(Routes.MEDIA_ARG) { type = NavType.StringType }, navArgument(Routes.COLLECTION_ARG) { type = NavType.StringType; nullable = true; defaultValue = null })) { item ->
                    val id = MediaId.parse(item.arguments?.getString(Routes.MEDIA_ARG))
                    val rawCollection = item.arguments?.getString(Routes.COLLECTION_ARG)
                    val collection = AlbumId.parse(rawCollection)
                    if (id == null || (rawCollection != null && collection == null)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.invalid_route))
                            TextButton(onClick = { navController.popBackStack() }) { Text(stringResource(R.string.navigate_back)) }
                        }
                    } else MediaViewer(id, latestScope.value.copy(active = latestScope.value.active && activeRoute.value == Routes.MEDIA), { navController.popBackStack() }, latestLocation.value, collection)
                }
                composable(Routes.ALBUM, arguments = listOf(navArgument(Routes.ALBUM_ARG) { type = NavType.StringType })) { item ->
                    val id = AlbumId.parse(item.arguments?.getString(Routes.ALBUM_ARG))
                    if (id == null) FoundationPage(R.string.invalid_route)
                    else AlbumDetailScreen(id, latestScope.value.copy(active = latestScope.value.active && activeRoute.value == Routes.ALBUM), latestRequest.value, latestSettings.value,
                        { mediaId, albumId -> navController.navigate(Routes.media(mediaId, albumId)) { launchSingleTop = true } }, { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun FoundationPage(message: Int) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(GallerySpacing.medium)) {
        StatePanel(ScreenState.NOT_IMPLEMENTED)
        Text(stringResource(message), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SearchFoundation() {
    var draft by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(GallerySpacing.medium),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.medium)) {
        OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth().testTag("query_draft"),
            label = { Text(stringResource(R.string.search_draft)) }, singleLine = true,
            leadingIcon = { Icon(GalleryIcons.search, contentDescription = null) })
        StatePanel(ScreenState.NOT_IMPLEMENTED)
        Text(stringResource(R.string.search_pending), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SettingsFoundation(access: AccessSnapshot, onSettings: () -> Unit) {
    val context = LocalContext.current
    fun label(value: MediaAccess) = context.getString(when (value) {
        MediaAccess.NONE -> R.string.access_none
        MediaAccess.SELECTED -> R.string.access_selected
        MediaAccess.FULL -> R.string.access_full
    })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(GallerySpacing.medium),
        verticalArrangement = Arrangement.spacedBy(GallerySpacing.medium)) {
        SectionHeader(stringResource(R.string.privacy))
        Text(stringResource(R.string.photo_access, label(access.photos)))
        Text(stringResource(R.string.video_access, label(access.videos)))
        OutlinedButton(onClick = onSettings, modifier = Modifier.heightIn(min = GallerySpacing.touch)) {
            Text(stringResource(R.string.system_permissions))
        }
        Text(stringResource(R.string.offline_note))
        SectionHeader(stringResource(R.string.about))
        Text(stringResource(R.string.foundation_status))
    }
}
