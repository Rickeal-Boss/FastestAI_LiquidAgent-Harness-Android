package com.rickeal.liquidharness.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * 破坏性动作的二次确认弹窗（W181）：标题 + 说明 + 取消（中性）/ 确认（Danger）。
 *
 * 回调顺序沿用 W174/W175 纪律：确认键先 `dismiss()` 播完退场动画再 [onConfirm]，
 * 且用 `acted` 守卫挡掉退场动画期间的二次点击（与 MCP / 记忆 / 沙箱页内联删除弹窗同型）。
 */
@Composable
fun GlassConfirmDialog(
    title: String,
    message: String,
    cancelText: String,
    confirmText: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    /** W185：确认键禁用开关（删除在途防「退场动画后再开弹窗确认 ⇒ delete() 静默早退」）。 */
    confirmEnabled: Boolean = true,
    /**
     * W213：确认键染色。默认 Danger（破坏性确认的现行为，零回归）；
     * 非破坏性确认（放行 / 恢复类）传 [GlassTint.Accent]。
     */
    confirmTint: GlassTint = GlassTint.Danger,
) {
    LiquidDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        subtitle = message,
        actions = { dismiss ->
            // W182：取消同样置 acted（防退场动画期间再点确认触发回调）；按标题/正文 key 化防复用残留。
            var acted by remember(title, message) { mutableStateOf(false) }
            GlassButton(
                text = cancelText,
                onClick = { if (!acted) { acted = true; dismiss() } },
                material = GlassMaterial.THIN,
            )
            GlassButton(
                text = confirmText,
                tint = confirmTint,
                enabled = confirmEnabled,
                onClick = {
                    if (!acted) {
                        acted = true
                        dismiss()
                        onConfirm()
                    }
                },
            )
        },
        content = {},
    )
}
