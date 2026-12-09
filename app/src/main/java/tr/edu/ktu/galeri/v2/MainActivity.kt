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
import androidx.compose.runtime.*
import tr.edu.ktu.galeri.v2.core.*
import tr.edu.ktu.galeri.v2.ui.navigation.GalleryApp

class MainActivity : ComponentActivity() {
    private var access by mutableStateOf(AccessSnapshot(MediaAccess.NONE, MediaAccess.NONE))
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshAccess()
        setContent { GalleryApp(access, ::openSystemSettings) }
    }
    override fun onResume() {
        super.onResume()
        refreshAccess()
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
