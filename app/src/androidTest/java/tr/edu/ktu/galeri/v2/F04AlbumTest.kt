package tr.edu.ktu.galeri.v2

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class F04AlbumTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun createCancelRenameDeleteAndRecreation() {
        val name = "Test-" + UUID.randomUUID().toString().take(8)
        val renamed = "$name-R"
        compose.onNodeWithTag("tab_collections").performClick()
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("create_album").fetchSemanticsNodes().any {
                it.config.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) &&
                    !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
            }
        }
        compose.onNodeWithTag("create_album").performClick()
        compose.onNodeWithTag("album_name").performTextInput(name)
        compose.onNodeWithText("İptal").performClick()
        compose.onNodeWithText(name).assertDoesNotExist()
        compose.onNodeWithTag("create_album").performClick()
        compose.onNodeWithTag("album_name").performTextInput(name)
        compose.onNodeWithText("Kaydet").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty() }
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000) { compose.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(name).performClick()
        compose.onNodeWithText("Ad değiştir").performClick()
        compose.onNodeWithTag("album_name").performTextReplacement(renamed)
        compose.onNodeWithText("Kaydet").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText(renamed).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Albümü sil").performClick()
        compose.onNodeWithText("İptal").performClick()
        compose.onNodeWithText(renamed).assertExists()
        compose.onNodeWithText("Albümü sil").performClick()
        compose.onNodeWithText("Onayla").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("create_album").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(renamed).assertDoesNotExist()
    }
}
