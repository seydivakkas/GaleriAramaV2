package tr.edu.ktu.galeri.v2

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.media.GalleryScope
import tr.edu.ktu.galeri.v2.ui.navigation.GalleryApp

class MainActivity : ComponentActivity() {
    private var scope by mutableStateOf(GalleryScope(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE), 0, false))
    private val requestMedia = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshAccess(scope.active)
    }

    private val requestLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshAccess(scope.active)
    }
    private fun requestMediaLocation() {
        if (Build.VERSION.SDK_INT >= 29) requestLocation.launch("android.permission.ACCESS_MEDIA_LOCATION")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GalleryApp(scope.access, ::openSystemSettings, scope = scope, onRequestMedia = ::requestAccess, onRequestLocation = ::requestMediaLocation) }
    }
    override fun onResume() {
        super.onResume()
        refreshAccess(true)
    }
    override fun onPause() {
        // Clear displayed authorization scope before a permission dialog or background transition.
        scope = scope.copy(revision = scope.revision + 1, active = false)
        super.onPause()
    }
    private fun requestAccess() {
        requestMedia.launch(MediaAccessPolicy.requestPermissions(Build.VERSION.SDK_INT).toTypedArray())
    }
    private fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        try { startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(this, R.string.settings_unavailable, android.widget.Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            android.widget.Toast.makeText(this, R.string.settings_unavailable, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    private fun granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    private fun refreshAccess(active: Boolean) {
        scope = GalleryScope(MediaAccessPolicy.resolve(
            Build.VERSION.SDK_INT,
            granted("android.permission.READ_EXTERNAL_STORAGE"),
            granted("android.permission.READ_MEDIA_IMAGES"),
            granted("android.permission.READ_MEDIA_VIDEO"),
            granted("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
        ), scope.revision + 1, active)
    }
}
