package com.rickeal.liquidharness.core.overlay

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rickeal.liquidharness.core.design.GlassButton
import com.rickeal.liquidharness.core.design.GlassMaterial
import com.rickeal.liquidharness.core.design.GlassTint
import com.rickeal.liquidharness.core.design.LiquidGlassSurface
import com.rickeal.liquidharness.core.design.LocalGlassColors
import com.rickeal.liquidharness.core.design.LocalGlassConfig
import com.rickeal.liquidharness.core.design.asOverlayColors

/**
 * 抽屉宽度（300dp，与 M3 默认 360dp 同量级）。`public` 供 AppScaffold 同源换算背景模糊进度；
 * ⚠️ 不要改成 fillMaxWidth()（抽屉会占满整屏）。
 */
val DRAWER_WIDTH: Dp = 300.dp

/**
 * 抽屉「新建对话」信号（W196 接线）：抽屉与 ChatViewModel 分属外壳 / NavHost 两棵子树，
 * 由外壳（AppScaffold）以 Int 计数下发、对话页对计数变化触发 `newConversation()`
 * （仿 core-design 的 `LocalDrawerRevealProgress` 下发通道惯例；0 = 从未触发）。
 */
val LocalDrawerNewConversationTick = compositionLocalOf { 0 }

/** 抽屉里的会话条目（W3 待接线：当前为明确标注的内存列表，不伪造历史记录）。 */
private data class DrawerEntry(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
)

/** 内存数据源（W3 待接线；空态分支保留）。 */
private val inMemoryEntries = listOf(
    DrawerEntry(
        titleRes = R.string.drawer_current_conversation,
        subtitleRes = R.string.drawer_current_subtitle,
    ),
)

/**
 * 左侧会话抽屉（数据源按本仓现状降级）：header / 「新建会话」独立胶囊（header 下方，
 * 拆开 v2）/ 列表三段，内容全部由调用方回调驱动。
 */
@Composable
fun ConversationDrawer(
    onNewConversation: () -> Unit,
    onOpenCurrentConversation: () -> Unit,
) {
    // 覆盖层根取 overlay 白族（嵌套组件经 provider 继承）。
    val colors = LocalGlassColors.current.asOverlayColors()

    // 拆开 v2：header / 新建胶囊 / 列表三段，各留 8dp。
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(DRAWER_WIDTH)
            // 吃掉抽屉内**空白区**的点击：玻璃面没传 onClick ⇒ 没有 pointerInput 节点，
            // 点击会穿透到壳层遮罩上，而遮罩的 onClick 就是「关抽屉」⇒ 空白处点一下
            // 会误关。空 onClick 只为占住这个节点；子项（会话行 / 按钮）先命中，不受影响。
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = {},
            )
            // W128：三段之间 8dp 缝隙的底（否则绕过 scrim 露出亮壁纸横带）。
            .background(colors.glassShadow.copy(alpha = 0.5f)),
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            material = GlassMaterial.THICK,
            // 贴左缘、通顶的抽屉：直角，不做胶囊（两段同形态）。
            cornerRadius = 0.dp,
            contentPadding = PaddingValues(0.dp),
            // 覆盖层面板：柔化白描边与高光，消除深色面板上的"白框"隔开感。
            overlayPanel = true,
        ) {
            // 覆盖层 scrim：alpha 由 GlassConfig.overlayOpacity 驱动（每段各一份）。
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        colors.glassShadow.copy(alpha = LocalGlassConfig.current.overlayOpacity),
                    ),
            )
            DrawerHeader(colors = colors)
        }
        Spacer(Modifier.height(8.dp))
        DrawerNewConversationButton(onNewConversation = onNewConversation, colors = colors)
        Spacer(Modifier.height(8.dp))
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            material = GlassMaterial.THICK,
            cornerRadius = 0.dp,
            contentPadding = PaddingValues(0.dp),
            overlayPanel = true,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        colors.glassShadow.copy(alpha = LocalGlassConfig.current.overlayOpacity),
                    ),
            )
            CompositionLocalProvider(LocalGlassColors provides colors.asOverlayColors()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = stringResource(R.string.drawer_section_conversations),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onGlassMuted,
                        modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
                    )
                    if (inMemoryEntries.isEmpty()) {
                        Text(
                            text = stringResource(R.string.drawer_empty_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onGlassSubtle,
                            modifier = Modifier.padding(start = 20.dp, top = 8.dp),
                        )
                        Spacer(Modifier.weight(1f))
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(inMemoryEntries) { entry ->
                                DrawerEntryRow(
                                    entry = entry,
                                    onClick = onOpenCurrentConversation,
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.drawer_persistence_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onGlassSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

/** 「新建会话」独立胶囊（header 下方，各留 8dp）；补 overlay 白族 provider（GlassButton 自读主窗口色族）。 */
@Composable
private fun DrawerNewConversationButton(
    onNewConversation: () -> Unit,
    colors: com.rickeal.liquidharness.core.design.GlassColorScheme,
) {
    CompositionLocalProvider(LocalGlassColors provides colors.asOverlayColors()) {
        GlassButton(
            text = stringResource(R.string.drawer_new_conversation),
            tint = GlassTint.Accent,
            onClick = onNewConversation,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = colors.onGlass,
                    modifier = Modifier.size(18.dp),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun DrawerHeader(colors: com.rickeal.liquidharness.core.design.GlassColorScheme) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.drawer_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onGlass,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.drawer_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onGlassSubtle,
        )
    }
}

/** 单个会话行：标题 + 副标题，无 ripple（Downloader 本身是玻璃面）。 */
@Composable
private fun DrawerEntryRow(
    entry: DrawerEntry,
    onClick: () -> Unit,
) {
    val colors = LocalGlassColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(entry.titleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onGlass,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(entry.subtitleRes),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onGlassSubtle,
            )
        }
    }
}
