package tr.edu.ktu.galeri.v2

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse

class FoundationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun launchesAndShowsHonestScope() {
        compose.onNodeWithText("GaleriArama V2").assertIsDisplayed()
        compose.onNodeWithText("F00 — Proje temeli. Galeri ve AI araması henüz uygulanmadı.").assertIsDisplayed()
    }
    @Test fun independentIdentityAndNoInternet() {
        val activity = compose.activity
        assertEquals("tr.edu.ktu.galeri.v2", activity.packageName)
        val permissions = activity.packageManager.getPackageInfo(activity.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(permissions.contains("android.permission.INTERNET"))
    }
}
