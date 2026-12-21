package com.rickeal.liquidharness.feature.chat

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassCard
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.model.PlanStep
import com.rickeal.liquidharness.core.model.PlanStepStatus

/**
 * 计划进度块（批 E；W110 批3 补「可展开 + 关键路径」）：贴输入区上方，展示当前会话的计划。
 *
 * 只展示不可编辑：真值源在工具侧（`PlanStateHolder`，W110 起随沙箱落盘），UI 是
 * `PlanUpdated` 的镜像；编辑会立刻产生第二个写者（用户改了、模型没看见 ⇒ 下次 `plan_update`
 * 改错行）。展开态是**纯 UI 状态**（`remember(plan.size)`）—— 计划推进不该把展开视图弹回收起。
 * 关键路径当前节点 = **唯一** `IN_PROGRESS` 行（[isCurrentPlanStep] + 加粗 + ` current` 后缀）。
 */
@Composable
internal fun PlanProgress(plan: List<PlanStep>, modifier: Modifier = Modifier) {
    if (plan.isEmpty()) return
    // W102：只数 DONE（见 [planDoneCount]）。SKIPPED 是「有意不做」，并进「已完成 N/M」
    // 会让「做了 2 件、跳过 1 件」被读成 3 件做完；跳过的那步在行内用「-」符号自证。
    val done = planDoneCount(plan)
    val colors = LocalGlassColors.current
    var expanded by remember(plan.size) { mutableStateOf(false) }
    val visible = if (expanded) plan.size else MAX_VISIBLE
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        material = GlassMaterial.THIN,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.chat_plan_title, done, plan.size),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onGlass,
            )
            plan.take(visible).forEachIndexed { index, step ->
                PlanRow(index = index, step = step)
            }
            if (plan.size > MAX_VISIBLE) {
                GlassButton(
                    text = if (expanded) {
                        stringResource(R.string.chat_plan_collapse)
                    } else {
                        stringResource(R.string.chat_plan_more, plan.size - MAX_VISIBLE)
                    },
                    onClick = { expanded = !expanded },
                    material = GlassMaterial.THIN,
                )
            }
        }
    }
}

@Composable
private fun PlanRow(index: Int, step: PlanStep) {
    val colors = LocalGlassColors.current
    val style = statusStyle(step.status)
    val statusLabel = stringResource(style.label)
    // W110 批3：关键路径当前节点 = 唯一 IN_PROGRESS 行（见 [isCurrentPlanStep]）。
    val isCurrent = isCurrentPlanStep(step)
    // TalkBack 整行读成「第 N 步 · 状态 · 标题」；当前节点追加 ASCII `current`（可被 dump 断言）。
    val rowLabel = (index + 1).toString() + ". " + statusLabel + " " + step.title +
        if (isCurrent) CURRENT_SUFFIX else ""
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = rowLabel },
    ) {
        // 符号列固定宽度由内容决定（单字符），文字省略只作用在标题列。
        Text(
            text = style.symbol,
            style = MaterialTheme.typography.labelMedium,
            color = when (step.status) {
                PlanStepStatus.PENDING -> colors.onGlassSubtle
                PlanStepStatus.IN_PROGRESS -> colors.onGlass
                PlanStepStatus.DONE -> colors.onGlassMuted
                PlanStepStatus.BLOCKED -> colors.danger
                PlanStepStatus.SKIPPED -> colors.onGlassSubtle
            },
        )
        Text(
            text = (index + 1).toString() + ". " + step.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            color = if (step.status == PlanStepStatus.DONE) colors.onGlassMuted else colors.onGlass,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 状态 → 符号 + 无障碍文案。五格穷尽：新增状态会让本函数编译失败（唯一的防漏机制）。 */
private data class PlanStatusStyle(val symbol: String, @StringRes val label: Int)

private fun statusStyle(status: PlanStepStatus): PlanStatusStyle = when (status) {
    PlanStepStatus.PENDING -> PlanStatusStyle("o", R.string.chat_plan_status_pending)
    // W110 批3：符号保持单字符（符号列宽度由内容决定，宽字形会与 o/x/!/- 不对齐）；
    // 当前节点的强调走 fontStyle + contentDescription 的 ` current` 后缀。
    PlanStepStatus.IN_PROGRESS -> PlanStatusStyle(">", R.string.chat_plan_status_in_progress)
    PlanStepStatus.DONE -> PlanStatusStyle("x", R.string.chat_plan_status_done)
    PlanStepStatus.BLOCKED -> PlanStatusStyle("!", R.string.chat_plan_status_blocked)
    PlanStepStatus.SKIPPED -> PlanStatusStyle("-", R.string.chat_plan_status_skipped)
}

/** 无障碍 / dump 的当前节点后缀（ASCII，G16 不禁；两端断言共用同一份字面量）。 */
internal const val CURRENT_SUFFIX = " current"

/**
 * 关键路径当前节点（W110 批3 最小可判语义）：**唯一** `IN_PROGRESS` 行；无则不亮 —— 不替
 * 模型猜下一步（首个未完成 ≠ 正在做，否则造出第二真值源）。CPM 式真关键路径须用户字面。
 * 顶层纯函数 ⇒ JVM 可测（真机 Compose 断言不稳）。
 */
internal fun isCurrentPlanStep(step: PlanStep): Boolean =
    step.status == PlanStepStatus.IN_PROGRESS

/** 展示上限（见类头「为什么最多显示 6 条」）。 */
private const val MAX_VISIBLE = 6

/**
 * 「已完成 N / M」里的 N（W102）。
 *
 * 只数 [PlanStepStatus.DONE]。`SKIPPED` 是「有意不做」，不是完成（W101 曾把它并进 N：
 * 2 完成 + 1 跳过会显示 3/3，用户读成三件事都做完了）。
 *
 * 抽成顶层纯函数是为了**可判**：真机造不出 skipped（W101 已记 ⛔vacuous），
 * 内联 `count{}` 在 Compose 里无法 JVM 测试；`PlanProgressTest` 直接调本函数。
 */
internal fun planDoneCount(plan: List<PlanStep>): Int =
    plan.count { it.status == PlanStepStatus.DONE }
