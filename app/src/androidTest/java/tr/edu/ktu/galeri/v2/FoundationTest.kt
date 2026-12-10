package tr.edu.ktu.galeri.v2

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse

class FoundationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun launchesAndShowsHonestScope() {
        compose.onNodeWithText("GaleriArama V2").assertIsDisplayed()
        compose.onNodeWithTag("tab_photos").assertIsSelected()
        compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithText("F02 — Yerel galeri. Medya görüntüleyici ve AI araması henüz uygulanmadı.").assertExists()
    }

    @Test fun independentIdentityAndNoInternet() {
        val activity = compose.activity
        assertEquals("tr.edu.ktu.galeri.v2", activity.packageName)
        val permissions = activity.packageManager.getPackageInfo(activity.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(permissions.contains("android.permission.INTERNET"))
    }

    @Test fun tabsAndSettingsBack() {
        compose.onNodeWithTag("tab_collections").performClick()
        compose.onNodeWithText("Cihaz klasörleri ve albüm yönetimi F04 ile bağlanacak.").assertIsDisplayed()
        compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithText("Gizlilik ve izinler").assertIsDisplayed()
        compose.onNodeWithContentDescription("Geri").performClick()
        compose.onNodeWithTag("tab_collections").assertIsSelected()
        compose.onNodeWithTag("tab_search").performClick()
        compose.onNodeWithTag("query_draft").assertIsDisplayed()
    }

    @Test fun queryDraftSurvivesTabSwitchAndActivityRecreation() {
        compose.onNodeWithTag("tab_search").performClick()
        compose.onNodeWithTag("query_draft").performTextInput("kırmızı araba")
        compose.onNodeWithTag("tab_photos").performClick()
        compose.onNodeWithTag("tab_search").performClick()
        compose.onNodeWithTag("query_draft").assertTextContains("kırmızı araba")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("tab_search").assertIsSelected()
        compose.onNodeWithTag("query_draft").assertTextContains("kırmızı araba")
    }
}
