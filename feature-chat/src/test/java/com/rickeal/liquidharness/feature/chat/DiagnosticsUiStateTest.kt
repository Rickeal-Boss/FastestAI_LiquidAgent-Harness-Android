package com.rickeal.liquidharness.feature.chat

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * W100：导出写盘结果的映射判据。
 *
 * 只钉一件事：`afterExport(null)` 必须**同时**置 `exporting=false` 与 `exportFailed=true`
 * （此前 null 只清 exporting，用户点完导出像什么都没发生）。`file != null` 时失败位必须为 false
 * —— 两条方向都钉，避免「恒置 true」也能过。
 */
class DiagnosticsUiStateTest {

    @Test
    fun nullFileMarksExportFailedAndStopsSpinner() {
        val state = DiagnosticsUiState(exporting = true).afterExport(null)

        assertFalse(state.exporting)
        assertNull(state.exported)
        assertTrue(state.exportFailed, "写盘失败必须置失败态")
    }

    @Test
    fun successfulFileDoesNotMarkFailure() {
        val file = File("diagnostics.txt")
        val state = DiagnosticsUiState(exporting = true).afterExport(file)

        assertFalse(state.exporting)
        assertFalse(state.exportFailed, "成功路径不得置失败位")
        assertSame(file, state.exported)
    }
}
