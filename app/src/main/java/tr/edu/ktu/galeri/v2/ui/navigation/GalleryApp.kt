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
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import tr.edu.ktu.galeri.v2.R
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.ui.designsystem.*

@Composable
fun GalleryApp(access: AccessSnapshot, onSystemSettings: () -> Unit, navController: NavHostController = rememberNavController()) {
    GalleryTheme {
        val entry by navController.currentBackStackEntryAsState()
        val route = entry?.destination?.route ?: MainDestination.PHOTOS.route
        val main = Routes.main(route)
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
                GalleryTopBar(title, onBack = if (main == null) ({ navController.popBackStack(); Unit }) else null,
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
                composable(MainDestination.PHOTOS.route) { PhotosFoundation(access, onSystemSettings) }
                composable(MainDestination.COLLECTIONS.route) { FoundationPage(R.string.collections_pending) }
                composable(MainDestination.SEARCH.route) { SearchFoundation() }
                composable(Routes.SETTINGS) { SettingsFoundation(access, onSystemSettings) }
                composable(Routes.MEDIA, arguments = listOf(navArgument(Routes.MEDIA_ARG) { type = NavType.StringType })) { item ->
                    FoundationPage(if (MediaId.parse(item.arguments?.getString(Routes.MEDIA_ARG)) == null) R.string.invalid_route else R.string.viewer_pending)
                }
                composable(Routes.ALBUM, arguments = listOf(navArgument(Routes.ALBUM_ARG) { type = NavType.StringType })) { item ->
                    FoundationPage(if (AlbumId.parse(item.arguments?.getString(Routes.ALBUM_ARG)) == null) R.string.invalid_route else R.string.album_pending)
                }
            }
        }
    }
}

@Composable
private fun PhotosFoundation(access: AccessSnapshot, onSettings: () -> Unit) {
    val state = photoFoundationState(access)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(GallerySpacing.medium)) {
        SectionHeader(stringResource(R.string.photos))
        if (state != ScreenState.NOT_IMPLEMENTED) StatePanel(state, onAction = onSettings, actionLabel = stringResource(R.string.system_permissions))
        StatePanel(ScreenState.NOT_IMPLEMENTED)
        Text(stringResource(R.string.gallery_pending), style = MaterialTheme.typography.bodyMedium)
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
