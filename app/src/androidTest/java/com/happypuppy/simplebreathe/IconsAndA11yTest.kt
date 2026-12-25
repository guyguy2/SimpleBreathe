package com.happypuppy.simplebreathe

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simplebreathe.core.ui.components.SettingsActionRow
import com.happypuppy.simplebreathe.core.ui.components.SettingsToggleRow
import com.happypuppy.simplebreathe.core.ui.theme.SimpleBreatheTheme
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.feature.home.ExerciseQuickSettingsSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IconsAndA11yTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun quickSettingsSheetSteppersHaveLocalizedDescriptionsAndTouchTargets() {
        val exercise = Exercise(
            id = 1L,
            name = "Box Breathing",
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            defaultCycles = 4,
            colorArgb = 0xFF3E7B8FL,
        )

        rule.setContent {
            SimpleBreatheTheme {
                ExerciseQuickSettingsSheet(
                    exercise = exercise,
                    onDismiss = {},
                    onSaveAndStart = { _, _, _, _ -> },
                    onSaveOnly = { _, _, _, _ -> },
                    onOpenInfo = {},
                )
            }
        }

        val decrease = rule.onNodeWithContentDescription("Decrease cycles")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        val increase = rule.onNodeWithContentDescription("Increase cycles")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        increase.performClick()
        rule.onNodeWithText("5").assertIsDisplayed()
        decrease.performClick()
        rule.onNodeWithText("4").assertIsDisplayed()
    }

    @Test
    fun settingsRowsSupportIconsAndAccessibleToggleTargets() {
        var vibrationOn by mutableStateOf(true)
        var exportClicked = false
        var saveClicked = false

        rule.setContent {
            SimpleBreatheTheme {
                Column {
                    SettingsToggleRow(
                        title = "Vibration Feedback",
                        checked = vibrationOn,
                        icon = Icons.Outlined.Vibration,
                        onCheckedChange = { vibrationOn = it },
                    )
                    SettingsActionRow(
                        title = "Export JSON Backup",
                        icon = Icons.Outlined.FileDownload,
                        onClick = { exportClicked = true },
                    )
                    IconButton(
                        onClick = { saveClicked = true },
                        modifier = Modifier.size(48.dp).semantics {},
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = "Save")
                    }
                }
            }
        }

        val toggle = rule.onNodeWithText("Vibration Feedback")
            .assertHeightIsAtLeast(48.dp)
            .assertIsOn()
        toggle.performClick()
        rule.waitForIdle()
        assertEquals(false, vibrationOn)
        toggle.assertIsOff()

        rule.onNodeWithText("Export JSON Backup")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(true, exportClicked)

        rule.onNodeWithContentDescription("Save")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(true, saveClicked)
    }
}
