package ren.hieu.sensenapp.ui.settings

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import ren.hieu.sensenapp.domain.Appearance
import ren.hieu.sensenapp.domain.AppearancePreset
import ren.hieu.sensenapp.domain.CardStyle
import ren.hieu.sensenapp.domain.ThemeMode

class AppearanceSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test fun changesAreOnlyCommittedOnApply() {
        var applied: Appearance? = null
        compose.setContent {
            AppearanceSheet(Appearance(), onSelect = { applied = it }, onDismiss = {})
        }
        listOf("松林绿", "柔彩", "深色").forEach { label ->
            compose.onNodeWithText(label).performScrollTo().performClick().assertIsSelected()
        }
        compose.runOnIdle { assertNull(applied) }
        compose.onNodeWithText("应用").performClick()
        compose.runOnIdle {
            assertEquals(Appearance(AppearancePreset.Pine, CardStyle.Soft, ThemeMode.Dark), applied)
        }
    }

    @Test fun cancelAfterResetDoesNotOverwriteSelection() {
        var applied: Appearance? = null
        var cancelled = false
        val current = Appearance(AppearancePreset.Amber, CardStyle.Outline, ThemeMode.Light)
        compose.setContent {
            AppearanceSheet(current, onSelect = { applied = it }, onDismiss = { cancelled = true })
        }
        compose.onNodeWithText("琥珀橙").assertIsSelected()
        compose.onNodeWithText("恢复默认").performScrollTo().performClick()
        listOf("森森经典", "实色", "跟随系统").forEach {
            compose.onNodeWithText(it).assertIsSelected()
        }
        compose.onNodeWithText("取消").performClick()
        compose.runOnIdle {
            assertTrue(cancelled)
            assertNull(applied)
        }
    }
}
