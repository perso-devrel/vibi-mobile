package com.vibi.shared.ui.timeline

import com.vibi.shared.domain.model.Segment
import com.vibi.shared.domain.model.SegmentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TimelineExportTest {
    private val video = Segment("video", "project", SegmentType.VIDEO, 0, "fixture.mp4", 1000, 640, 480)
    private val state = MutableStateFlow(TimelineUiState(segments = listOf(video)))

    @Test
    fun repeatedSaveAndShareRequestsCannotStartAnotherExport() {
        for (first in ExportAction.entries) {
            state.value = TimelineUiState(segments = listOf(video))
            assertTrue(state.tryStartExport(first))
            val running = state.value
            assertFalse(state.tryStartExport(ExportAction.SAVE))
            assertFalse(state.tryStartExport(ExportAction.SHARE))
            assertEquals(running, state.value)
        }
    }

    @Test
    fun failedExportAllowsRetryOrSwitchToOtherAction() {
        state.value = state.value.copy(saveStatus = SaveStatus.FAILED("fixture"))
        assertTrue(state.tryStartExport(ExportAction.SAVE))
        assertEquals(SaveStatus.RUNNING(0), state.value.saveStatus)
        state.value = state.value.copy(saveStatus = SaveStatus.FAILED("fixture"))
        assertTrue(state.tryStartExport(ExportAction.SHARE))
        assertEquals(SaveStatus.IDLE, state.value.saveStatus)
        assertEquals(ShareStatus.RUNNING(0), state.value.shareStatus)
    }

    @Test
    fun emptyTimelineCannotStartExport() {
        state.value = TimelineUiState()
        assertFalse(state.tryStartExport(ExportAction.SAVE))
        assertFalse(state.tryStartExport(ExportAction.SHARE))
    }
}
