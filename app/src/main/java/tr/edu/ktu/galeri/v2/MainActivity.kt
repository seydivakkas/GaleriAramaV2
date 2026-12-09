package tr.edu.ktu.galeri.v2

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import tr.edu.ktu.galeri.v2.core.*

class MainActivity : ComponentActivity() {
    private var access by mutableStateOf(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE))
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshAccess()
        setContent { FoundationScreen(access) }
    }
    override fun onResume() {
        super.onResume()
        refreshAccess()
    }
    private fun granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    private fun refreshAccess() {
        access = MediaAccessPolicy.resolve(
            Build.VERSION.SDK_INT,
            granted("android.permission.READ_EXTERNAL_STORAGE"),
            granted("android.permission.READ_MEDIA_IMAGES"),
            granted("android.permission.READ_MEDIA_VIDEO"),
            granted("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
        )
    }
}

@Composable
private fun FoundationScreen(access: AccessSnapshot) {
    val context = LocalContext.current
    fun label(value: MediaAccess) = context.getString(when (value) {
        MediaAccess.NONE -> R.string.access_none
        MediaAccess.SELECTED -> R.string.access_selected
        MediaAccess.FULL -> R.string.access_full
    })
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.foundation_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.foundation_status))
                Text(stringResource(R.string.photo_access, label(access.photos)))
                Text(stringResource(R.string.video_access, label(access.videos)))
            }
        }
    }
}
