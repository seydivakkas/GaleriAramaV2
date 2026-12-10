package tr.edu.ktu.galeri.v2

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import tr.edu.ktu.galeri.v2.ui.designsystem.*
import tr.edu.ktu.galeri.v2.ui.navigation.MediaId
import org.junit.Assert.assertEquals

class F01ComponentTest {
    @get:Rule val compose = createComposeRule()

    @Test fun allScreenStatesRenderTruthfully() {
        val state = mutableStateOf(ScreenState.LOADING)
        compose.setContent { GalleryTheme { StatePanel(state.value) } }
        val expected = listOf(
            ScreenState.LOADING to "Yükleniyor…",
            ScreenState.EMPTY to "Gösterilecek öğe yok.",
            ScreenState.ERROR to "İşlem tamamlanamadı.",
            ScreenState.PERMISSION_DENIED to "Medya erişimi verilmedi.",
            ScreenState.PARTIAL_ACCESS to "Medya erişimi sınırlı. Yalnız izinli öğeler kullanılabilir.",
            ScreenState.NOT_IMPLEMENTED to "Bu özellik henüz uygulanmadı."
        )
        expected.forEach { (mode, message) ->
            compose.runOnIdle { state.value = mode }
            compose.onNodeWithText(message).assertIsDisplayed()
        }
    }

    @Test fun realCallbacksAndSelectionSemantics() {
        val selected = mutableStateOf(false)
        var opened = 0
        val fixture = PhotoTileModel(requireNotNull(MediaId.parse("test-1")), ImageBitmap(8,8), "Test görseli")
        compose.setContent {
            GalleryTheme {
                Column {
                    PhotoTile(fixture, selected.value, { opened++ }, { selected.value = true }, Modifier.width(112.dp))
                    SelectionBar(if (selected.value) 1 else 0, { selected.value = false })
                }
            }
        }
        compose.onNodeWithContentDescription("Test görseli").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
        compose.onNodeWithContentDescription("Test görseli").performTouchInput { longClick() }
        compose.onNodeWithText("1 öğe seçildi").assertIsDisplayed()
        compose.onNodeWithContentDescription("Seçimi temizle").performClick()
        compose.onNodeWithText("0 öğe seçildi").assertIsDisplayed()
    }
}
