package com.happypuppy.simplebreathe

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simplebreathe.core.audio.AudioCatalog
import com.happypuppy.simplebreathe.core.time.currentEpochMs
import com.happypuppy.simplebreathe.core.ui.theme.SimpleBreatheTheme
import com.happypuppy.simplebreathe.data.local.dao.ExerciseDao
import com.happypuppy.simplebreathe.data.local.dao.SessionRecordDao
import com.happypuppy.simplebreathe.data.local.entity.ExerciseEntity
import com.happypuppy.simplebreathe.data.local.entity.SessionRecordEntity
import com.happypuppy.simplebreathe.data.repository.ExerciseRepository
import com.happypuppy.simplebreathe.data.repository.ProgressRepository
import com.happypuppy.simplebreathe.domain.engine.BreathingSessionState
import com.happypuppy.simplebreathe.domain.engine.SessionPhase
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.usecase.AggregateProgressUseCase
import com.happypuppy.simplebreathe.domain.usecase.CalculateStreakUseCase
import com.happypuppy.simplebreathe.feature.home.CustomExercisesScreen
import com.happypuppy.simplebreathe.feature.home.ExerciseQuickSettingsSheet
import com.happypuppy.simplebreathe.feature.home.ExercisesViewModel
import com.happypuppy.simplebreathe.feature.progress.ProgressScreen
import com.happypuppy.simplebreathe.feature.progress.ProgressViewModel
import com.happypuppy.simplebreathe.feature.session.AmbientSoundSheet
import com.happypuppy.simplebreathe.feature.session.BreathingCanvas
import com.happypuppy.simplebreathe.feature.session.BreathingSessionContent
import com.happypuppy.simplebreathe.feature.session.SessionScreenUiState
import com.happypuppy.simplebreathe.feature.session.VisualBreathMotion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P1AuditFixesUiTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun f10_breathingCanvasDoesNotRecomposeOnProgressTicks() {
        var progress by mutableFloatStateOf(0f)
        var parentRecompositions = 0
        var drawReads = 0

        rule.setContent {
            SimpleBreatheTheme {
                SideEffect { parentRecompositions++ }
                BreathingCanvas(
                    motion = VisualBreathMotion.EXPANDING,
                    phaseProgress = {
                        drawReads++
                        progress
                    },
                    overallProgress = { progress },
                    centerPrimaryText = "4",
                    centerSecondaryText = null,
                    accessibilityLabel = "Breathe in, 4",
                )
            }
        }

        rule.waitForIdle()
        val initialRecompositions = parentRecompositions

        for (step in 1..10) {
            rule.runOnUiThread { progress = step / 10f }
            rule.waitForIdle()
        }

        assertEquals(initialRecompositions, parentRecompositions)
        assertTrue("Expected draw phase to read phaseProgress lambda", drawReads > 0)
    }

    @Test
    fun f11_customExercisesFooterButtonsStayWithinCardBoundsAt412dp() {
        val dao = FakeExerciseDao(
            initial = listOf(
                ExerciseEntity(
                    id = 10L,
                    name = "Evening Calm",
                    subtitle = "Slow nasal rhythm",
                    isDefault = false,
                    inhaleMs = 4_000L,
                    holdAfterInhaleMs = 2_000L,
                    exhaleMs = 6_000L,
                    defaultCycles = 6,
                    colorArgb = 0xFF3E7B8FL,
                    sortOrder = 0,
                ),
                ExerciseEntity(
                    id = 11L,
                    name = "Morning Focus",
                    isDefault = false,
                    inhaleMs = 4_000L,
                    holdAfterInhaleMs = 4_000L,
                    exhaleMs = 4_000L,
                    holdAfterExhaleMs = 4_000L,
                    defaultCycles = 8,
                    colorArgb = 0xFF2D6A4FL,
                    sortOrder = 1,
                ),
            ),
        )
        val viewModel = ExercisesViewModel(ExerciseRepository(dao))

        rule.setContent {
            SimpleBreatheTheme {
                Box(
                    modifier = Modifier
                        .width(412.dp)
                        .height(800.dp)
                        .testTag("custom_root"),
                ) {
                    CustomExercisesScreen(
                        viewModel = viewModel,
                        onStartExercise = { _, _ -> },
                        onCreatePattern = {},
                        onEditPattern = {},
                        onOpenInfo = {},
                    )
                }
            }
        }

        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithContentDescription("Move earlier").fetchSemanticsNodes().isNotEmpty()
        }

        val rootBounds = rule.onNodeWithTag("custom_root").fetchSemanticsNode().boundsInRoot
        val moveUp = rule.onAllNodesWithContentDescription("Move earlier")[0]
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .fetchSemanticsNode().boundsInRoot
        val moveDown = rule.onAllNodesWithContentDescription("Move later")[0]
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .fetchSemanticsNode().boundsInRoot
        val edit = rule.onAllNodesWithContentDescription("Edit pattern")[0]
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .fetchSemanticsNode().boundsInRoot
        val delete = rule.onAllNodesWithContentDescription("Delete pattern")[0]
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .fetchSemanticsNode().boundsInRoot

        listOf(moveUp, moveDown, edit, delete).forEach { bounds ->
            assertTrue("Footer button clipped on left", bounds.left >= rootBounds.left - 1f)
            assertTrue("Footer button clipped on right", bounds.right <= rootBounds.right + 1f)
        }
        assertTrue("Move up overlaps Move down", moveUp.right <= moveDown.left + 1f)
        assertTrue("Move down overlaps Edit", moveDown.right <= edit.left + 1f)
        assertTrue("Edit overlaps Delete", edit.right <= delete.left + 1f)
    }

    @Test
    fun f12_quickSettingsSheetDisablesCycleDecreaseAtMinAndIncreaseAtMax() {
        val minExercise = Exercise(
            id = 1L,
            name = "Box Breathing",
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            defaultCycles = 1,
            colorArgb = 0xFF3E7B8FL,
        )

        rule.setContent {
            SimpleBreatheTheme {
                ExerciseQuickSettingsSheet(
                    exercise = minExercise,
                    onDismiss = {},
                    onSaveAndStart = { _, _, _, _ -> },
                    onSaveOnly = { _, _, _, _ -> },
                    onOpenInfo = {},
                )
            }
        }

        rule.onNodeWithContentDescription("Decrease cycles").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Increase cycles").assertIsEnabled()
    }

    @Test
    fun f12_quickSettingsSheetDisablesCycleIncreaseAtMax() {
        val maxExercise = Exercise(
            id = 2L,
            name = "Box Breathing",
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            defaultCycles = 60,
            colorArgb = 0xFF3E7B8FL,
        )

        rule.setContent {
            SimpleBreatheTheme {
                ExerciseQuickSettingsSheet(
                    exercise = maxExercise,
                    onDismiss = {},
                    onSaveAndStart = { _, _, _, _ -> },
                    onSaveOnly = { _, _, _, _ -> },
                    onOpenInfo = {},
                )
            }
        }

        rule.onNodeWithContentDescription("Decrease cycles").assertIsEnabled()
        rule.onNodeWithContentDescription("Increase cycles").assertIsNotEnabled()
    }

    @Test
    fun f12_quickSettingsSheetDisablesPrepDecreaseAtZero() {
        val holdExercise = Exercise(
            id = 3L,
            name = "Breath Hold Test",
            isBreathHoldTest = true,
            inhaleMs = 4_000L,
            exhaleMs = 4_000L,
            prepCycles = 0,
            colorArgb = 0xFF3E7B8FL,
        )

        rule.setContent {
            SimpleBreatheTheme {
                ExerciseQuickSettingsSheet(
                    exercise = holdExercise,
                    onDismiss = {},
                    onSaveAndStart = { _, _, _, _ -> },
                    onSaveOnly = { _, _, _, _ -> },
                    onOpenInfo = {},
                )
            }
        }

        rule.onNodeWithContentDescription("Decrease preparation cycles").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Increase preparation cycles").assertIsEnabled()
    }

    @Test
    fun f13_breathingCanvasClearsChildSemantics() {
        rule.setContent {
            SimpleBreatheTheme {
                BreathingCanvas(
                    motion = VisualBreathMotion.EXPANDING,
                    phaseProgress = { 0.5f },
                    overallProgress = { 0.25f },
                    centerPrimaryText = "4",
                    centerSecondaryText = "Prep 1 / 2",
                    accessibilityLabel = "Breathe in, 4",
                )
            }
        }

        val canvasNode = rule.onNodeWithContentDescription("Breathe in, 4")
            .assertIsDisplayed()
            .fetchSemanticsNode()
        assertTrue(
            "Expected cleared canvas node to have no merged TalkBack children",
            canvasNode.children.isEmpty(),
        )
        rule.onNodeWithText("4").assertDoesNotExist()
        rule.onNodeWithText("Prep 1 / 2").assertDoesNotExist()
    }

    @Test
    fun f13_sessionInstructionTextHasPoliteLiveRegion() {
        val activeState = sampleActiveBreathingState()

        rule.setContent {
            SimpleBreatheTheme {
                BreathingSessionContent(
                    state = activeState,
                    phaseProgress = { 0.5f },
                    overallProgress = { 0.25f },
                    onExit = {},
                    onToggleMute = {},
                    onOpenAmbientSheet = {},
                    onTogglePause = {},
                    onRepeatSession = {},
                    onStopAndSaveBreathHold = {},
                )
            }
        }

        rule.onNodeWithText("Breathe in")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun f14_breathingSessionCompactLandscapeKeepsControlsWithinBounds() {
        val activeState = sampleActiveBreathingState()

        rule.setContent {
            SimpleBreatheTheme {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val baseDensity = LocalDensity.current
                    val scale = (maxWidth.value / 800f).coerceAtMost(1f)
                    CompositionLocalProvider(
                        LocalDensity provides Density(
                            density = baseDensity.density * scale,
                            fontScale = 1f,
                        ),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 800.dp, height = 360.dp)
                                .testTag("landscape_root"),
                        ) {
                            BreathingSessionContent(
                                state = activeState,
                                phaseProgress = { 0.5f },
                                overallProgress = { 0.25f },
                                onExit = {},
                                onToggleMute = {},
                                onOpenAmbientSheet = {},
                                onTogglePause = {},
                                onRepeatSession = {},
                                onStopAndSaveBreathHold = {},
                            )
                        }
                    }
                }
            }
        }

        val rootBounds = rule.onNodeWithTag("landscape_root").fetchSemanticsNode().boundsInRoot
        val backBounds = rule.onNodeWithContentDescription("Back")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val canvasBounds = rule.onNodeWithContentDescription("Breathe in, 4")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val pauseBounds = rule.onNodeWithText("Pause")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot

        listOf(backBounds, canvasBounds, pauseBounds).forEach { child ->
            assertTrue("Control clipped on left", child.left >= rootBounds.left - 1f)
            assertTrue("Control clipped on right", child.right <= rootBounds.right + 1f)
            assertTrue("Control clipped on top", child.top >= rootBounds.top - 1f)
            assertTrue("Control clipped on bottom", child.bottom <= rootBounds.bottom + 1f)
        }
        assertTrue(
            "Expected side-by-side canvas and controls in compact landscape",
            canvasBounds.right <= pauseBounds.left + 1f,
        )
    }

    @Test
    fun f15_breathingCanvasStopwatchFitsSingleLineAt2xFontScale() {
        var layoutResult: TextLayoutResult? = null

        rule.setContent {
            SimpleBreatheTheme {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = baseDensity.density,
                        fontScale = 2.0f,
                    ),
                ) {
                    Box(modifier = Modifier.width(360.dp)) {
                        BreathingCanvas(
                            motion = VisualBreathMotion.HOLD_FULL,
                            phaseProgress = { 0.5f },
                            overallProgress = { 0.5f },
                            centerPrimaryText = "01:23.4",
                            centerSecondaryText = null,
                            accessibilityLabel = "Hold comfortably, 01:23.4",
                            onPrimaryTextLayout = { layoutResult = it },
                        )
                    }
                }
            }
        }

        rule.waitForIdle()
        val captured = layoutResult
        assertNotNull("Expected primary text layout result", captured)
        assertEquals(1, captured!!.lineCount)
        assertFalse("Expected no visual overflow for stopwatch text", captured.hasVisualOverflow)
    }

    @Test
    fun f16_ambientSoundSheetExposesRadioButtonsWithoutDuplicateClickables() {
        rule.setContent {
            SimpleBreatheTheme {
                AmbientSoundSheet(
                    selectedTrackId = null,
                    volume = 0.5f,
                    onSelectTrack = {},
                    onVolumeChange = {},
                    onDismiss = {},
                )
            }
        }

        val expectedRows = 1 + AudioCatalog.ambientTracks.size
        val radioNodes = rule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton),
        )
        radioNodes.assertCountEquals(expectedRows)

        for (index in 0 until expectedRows) {
            radioNodes[index].assertHeightIsAtLeast(48.dp)
            val node = radioNodes[index].fetchSemanticsNode()
            assertTrue(SemanticsActions.OnClick in node.config)
            assertTrue(SemanticsProperties.Selected in node.config)
        }

        val unmergedRadios = rule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals(expectedRows, unmergedRadios.size)
        unmergedRadios.forEach { radioNode ->
            val duplicateClickables = radioNode.children.filter { SemanticsActions.OnClick in it.config }
            assertTrue(
                "Expected no duplicate clickable child inside radio row",
                duplicateClickables.isEmpty(),
            )
        }

        rule.onNodeWithText("Off").assertIsSelected()
    }

    @Test
    fun f17_progressScreenMetricsAndChipsDoNotTruncateAt360dpAnd2xFontScale() {
        val dao = FakeSessionRecordDao(
            initial = listOf(
                SessionRecordEntity(
                    id = 1L,
                    exerciseId = 1L,
                    exerciseName = "Box Breathing",
                    kind = SessionKind.BREATHING,
                    durationSeconds = 750.0,
                    completedAtEpochMs = currentEpochMs(),
                ),
            ),
        )
        val viewModel = ProgressViewModel(
            progressRepository = ProgressRepository(dao),
            calculateStreakUseCase = CalculateStreakUseCase(),
            aggregateProgressUseCase = AggregateProgressUseCase(),
        )

        rule.setContent {
            SimpleBreatheTheme {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = baseDensity.density,
                        fontScale = 2.0f,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 360.dp, height = 800.dp)
                            .testTag("progress_root"),
                    ) {
                        ProgressScreen(viewModel = viewModel)
                    }
                }
            }
        }

        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("12m 30s").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onAllNodesWithText("12m 30s")
            .onFirst()
            .performScrollTo()
            .assertIsDisplayed()
        val durationNode = rule.onAllNodesWithText("12m 30s", useUnmergedTree = true)
            .onFirst()
            .fetchSemanticsNode()
        val durationLayouts = mutableListOf<TextLayoutResult>()
        durationNode.config[SemanticsActions.GetTextLayoutResult].action?.invoke(durationLayouts)
        assertTrue("Expected layout result for duration metric", durationLayouts.isNotEmpty())
        val durationLayout = durationLayouts.first()
        assertFalse(
            "Duration metric truncated: lines=${durationLayout.lineCount}, " +
                "overflowW=${durationLayout.didOverflowWidth}, overflowH=${durationLayout.didOverflowHeight}, " +
                "size=${durationLayout.size}, constraints=${durationLayout.layoutInput.constraints}, " +
                "fontSize=${durationLayout.layoutInput.style.fontSize}, " +
                "fontScale=${durationLayout.layoutInput.density.fontScale}",
            durationLayout.hasVisualOverflow,
        )

        rule.onNodeWithText("Month")
            .performScrollTo()
            .assertIsDisplayed()
        val monthChipNode = rule.onNodeWithText("Month", useUnmergedTree = true)
            .fetchSemanticsNode()
        val monthLayouts = mutableListOf<TextLayoutResult>()
        monthChipNode.config[SemanticsActions.GetTextLayoutResult].action?.invoke(monthLayouts)
        assertTrue("Expected layout result for Month chip", monthLayouts.isNotEmpty())
        val monthLayout = monthLayouts.first()
        assertEquals("Month chip label wrapped unexpectedly", 1, monthLayout.lineCount)
        assertFalse("Month chip label ellipsized", monthLayout.isLineEllipsized(0))
        assertFalse("Month chip label clipped vertically", monthLayout.didOverflowHeight)
        assertTrue(
            "Month chip label exceeded container width (${monthLayout.getLineRight(0)} > ${monthLayout.layoutInput.constraints.maxWidth})",
            monthLayout.getLineRight(0) <= monthLayout.layoutInput.constraints.maxWidth + 1f,
        )
    }

    @Test
    fun f17_progressScreenMetricsDoNotTruncateAt360dpNormalFontScale() {
        val dao = FakeSessionRecordDao(
            initial = listOf(
                SessionRecordEntity(
                    id = 1L,
                    exerciseId = 1L,
                    exerciseName = "Box Breathing",
                    kind = SessionKind.BREATHING,
                    durationSeconds = 750.0,
                    completedAtEpochMs = currentEpochMs(),
                ),
            ),
        )
        val viewModel = ProgressViewModel(
            progressRepository = ProgressRepository(dao),
            calculateStreakUseCase = CalculateStreakUseCase(),
            aggregateProgressUseCase = AggregateProgressUseCase(),
        )

        rule.setContent {
            SimpleBreatheTheme {
                Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
                    ProgressScreen(viewModel = viewModel)
                }
            }
        }

        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("12m 30s").fetchSemanticsNodes().isNotEmpty()
        }

        val durationNode = rule.onAllNodesWithText("12m 30s", useUnmergedTree = true)
            .onFirst()
            .fetchSemanticsNode()
        val durationLayouts = mutableListOf<TextLayoutResult>()
        durationNode.config[SemanticsActions.GetTextLayoutResult].action?.invoke(durationLayouts)
        assertTrue("Expected layout result for duration metric at 1.0x", durationLayouts.isNotEmpty())
        assertFalse("Duration metric truncated at 360dp 1.0x", durationLayouts.first().hasVisualOverflow)
    }

    private fun sampleActiveBreathingState(): SessionScreenUiState = SessionScreenUiState(
        isLoaded = true,
        isBreathHoldTest = false,
        exercise = Exercise(
            id = 1L,
            name = "Box Breathing",
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            defaultCycles = 4,
            colorArgb = 0xFF3E7B8FL,
        ),
        breathingState = BreathingSessionState(
            phase = SessionPhase.INHALE,
            title = "Box Breathing",
            colorArgb = 0xFF3E7B8FL,
            currentCycle = 1,
            totalCycles = 4,
            phaseProgress = 0.5f,
            phaseDurationMs = 4_000L,
            remainingPhaseSeconds = 4,
            elapsedActiveMs = 4_000L,
            totalPlannedMs = 64_000L,
            isPaused = false,
            isRunning = true,
        ),
    )

    private class FakeExerciseDao(
        initial: List<ExerciseEntity> = emptyList(),
    ) : ExerciseDao {
        private val items = MutableStateFlow(initial)

        override fun observeDefaultExercises(): Flow<List<ExerciseEntity>> =
            items.map { list -> list.filter { it.isDefault } }

        override fun observeCustomExercises(): Flow<List<ExerciseEntity>> =
            items.map { list -> list.filter { !it.isDefault } }

        override suspend fun getAllExercisesOnce(): List<ExerciseEntity> = items.value

        override fun observeById(id: Long): Flow<ExerciseEntity?> =
            items.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getById(id: Long): ExerciseEntity? =
            items.value.firstOrNull { it.id == id }

        override suspend fun getMaxCustomSortOrder(): Int =
            items.value.filter { !it.isDefault }.maxOfOrNull { it.sortOrder } ?: -1

        override suspend fun insert(entity: ExerciseEntity): Long {
            items.value = items.value + entity
            return entity.id
        }

        override suspend fun insertAll(entities: List<ExerciseEntity>): List<Long> {
            items.value = items.value + entities
            return entities.map { it.id }
        }

        override suspend fun update(entity: ExerciseEntity) {
            items.value = items.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun updateSortOrder(id: Long, sortOrder: Int) {
            items.value = items.value.map { if (it.id == id) it.copy(sortOrder = sortOrder) else it }
        }

        override suspend fun deleteCustomById(id: Long) {
            items.value = items.value.filterNot { it.id == id && !it.isDefault }
        }

        override suspend fun deleteAll() {
            items.value = emptyList()
        }
    }

    private class FakeSessionRecordDao(
        initial: List<SessionRecordEntity> = emptyList(),
    ) : SessionRecordDao {
        private val items = MutableStateFlow(initial)

        override fun observeAll(): Flow<List<SessionRecordEntity>> = items

        override fun observeByKind(kind: SessionKind): Flow<List<SessionRecordEntity>> =
            items.map { list -> list.filter { it.kind == kind } }

        override suspend fun getAllOnce(): List<SessionRecordEntity> = items.value

        override suspend fun insert(entity: SessionRecordEntity): Long {
            items.value = items.value + entity
            return entity.id
        }

        override suspend fun insertAll(entities: List<SessionRecordEntity>) {
            items.value = items.value + entities
        }

        override suspend fun update(entity: SessionRecordEntity) {
            items.value = items.value.map { if (it.id == entity.id) entity else it }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            items.value = emptyList()
        }
    }
}
