package com.rickeal.liquidharness.ui

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.R
import com.rickeal.liquidharness.core.design.GlassIconButton
import com.rickeal.liquidharness.core.design.LiquidBottomTabs
import com.rickeal.liquidharness.core.design.LiquidTabDockState
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.TabDockButtonBottomMargin
import com.rickeal.liquidharness.core.design.TabDockButtonSize
import com.rickeal.liquidharness.core.design.TabDockPhase
import com.rickeal.liquidharness.core.design.TabSpec
import com.rickeal.liquidharness.core.design.liquid.Backdrop
import com.rickeal.liquidharness.core.design.liquid.LocalBackdrop

/**
 * ④ 页签坞壳层浮层（W127 批2d / B 线）：替换竖屏 Bottom 常驻 `GlassNavBar`。
 * 日常 = 悬浮单按钮 [GlassIconButton]；按 = 双轴 blob 形变展开完整 [LiquidBottomTabs]
 * （同窗口 overlay，背景源 `panelBackdrop` 与旧条同源）。交互契约：两次点击切页、
 * 选完即收；展开后不自动收起；点外/滑动收起（[DockCaptureLayer]）；状态机见
 * [LiquidTabDockState]。
 */
@Composable
internal fun TabDockHost(
    state: LiquidTabDockState,
    tabs: List<TabSpec>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    panelBackdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // 点外 / 滑动捕获（仅非收起态；菜单式语义：一指下去先收面板，第二指才滚内容）。
        if (state.active) {
            DockCaptureLayer(onCollapse = { if (expanded) onExpandedChange(false) })
        }
        // 展开面板：LiquidBottomTabs 自带四层玻璃，blob 只包 graphicsLayer（不再叠玻璃）。
        if (state.active) {
            CompositionLocalProvider(LocalBackdrop provides panelBackdrop) {
                LiquidBottomTabs(
                    tabs = tabs,
                    selectedIndex = selectedIndex,
                    onSelected = { index ->
                        onSelect(index)
                        onExpandedChange(false) // 选完即收（两次点击切页契约）
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 1f) // 左下 = 按钮位
                            scaleY = state.axisY
                            scaleX = state.axisX
                            alpha = state.progress
                        },
                )
            }
        }
        // 收起态单按钮：面板完全展开（Expanded）时退场，淡出由 1 - progress 驱动。
        if (state.phase != TabDockPhase.Expanded) {
            val icon = tabs.getOrNull(selectedIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))
            if (icon != null) {
                // W131：显式绑定坞按钮直径（收口「常量 vs 组件默认值」双源），与输入胶囊等高；
                // iconSize 24dp 为用户裁决值；面板页签 22dp 为一致性备选，变形窗口有 2dp 尺度跳变。
                GlassIconButton(
                    icon = icon.icon,
                    contentDescription = stringResource(R.string.tab_dock_switch),
                    onClick = { onExpandedChange(!expanded) },
                    contentColor = LocalGlassColors.current.onGlassMuted,
                    size = TabDockButtonSize,
                    iconSize = 24.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .navigationBarsPadding()
                        .padding(start = 14.dp, bottom = TabDockButtonBottomMargin)
                        // 淡出提前到 progress 0.5 前完成（W131 P3）：双气泡残影窗口 ~180ms→~90ms。
                        .graphicsLayer { alpha = ((1f - state.progress) * 2f).coerceAtMost(1f) },
                )
            }
        }
    }
}

/** 点外捕获层（全屏透明）：tap 或任意拖拽 ⇒ 收起（z 序在面板之下）。 */
@Composable
private fun DockCaptureLayer(onCollapse: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onCollapse() })
            }
            .pointerInput(Unit) {
                detectDragGestures { _, _ -> onCollapse() }
            },
    )
}
