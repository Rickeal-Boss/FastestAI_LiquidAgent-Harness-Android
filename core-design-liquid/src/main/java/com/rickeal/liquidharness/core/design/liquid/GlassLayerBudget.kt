package com.rickeal.liquidharness.core.design.liquid

/**
 * 玻璃节点的**图层预算**：当前尺寸是否还允许创建离屏 / 带效果的 GraphicsLayer。
 *
 * 真机黑块根因（W62）：每个玻璃节点一次绘制建最多 5 个 GraphicsLayer（外阴影 / 内阴影 /
 * 高光 / 背景录制 / 内容 Offscreen），尺寸都按**节点自身**取。控件尺度没问题，但聊天气泡
 * 是单个 LazyColumn item，长回答正文可达数万 px（W62 实测 `984×48754`）—— record 按全高
 * 申请纹理超过 GL/显存预算时分配失败，真机表现**整块纯黑**（W24-01 双层玻璃零尺寸进 AGSL
 * 是另一条成因）。
 *
 * 阈值：单边 4096 px（API 33+ 实测 GL_MAX_TEXTURE_SIZE ≥ 8192 取半，留 RenderEffect 外扩
 * 与厂商差异余量）；面积 4_000_000 px²（ARGB8888 ≈ 16 MB/层，拦横竖都大的卡片）。
 *
 * 降级表现：超预算**不申请图层**——阴影/高光不画、背景不录制、内容改无 Offscreen 普通图层
 * （保留圆角裁剪）= 半透明实底。与用户关掉「背景模糊」语义一致：**降级，不是崩溃**。
 */
internal object GlassLayerBudget {

    /** 单边上限（px）。 */
    const val MAX_DIMENSION_PX = 4096

    /** 单层面积上限（px²）。 */
    const val MAX_AREA_PX = 4_000_000L

    /**
     * W144-F1：effectOutput（效果合成缓存层）单层面积上限。打字/流式高频重绘集中在
     * 小节点（输入框/chip/短气泡）——只对它们多缓存一层贴图换 GPU pass 归零；
     * 大节点显存守恒（W62 预算语义）。
     */
    const val EFFECT_CACHE_MAX_AREA_PX = 1_000_000L

    /** 零/负尺寸返回 true：展开首帧 Size(0,0) 由 lensCanvasIsSafe 守卫，不重复拦。 */
    fun allows(widthPx: Float, heightPx: Float): Boolean {
        if (!widthPx.isFinite() || !heightPx.isFinite()) return false
        if (widthPx <= 0f || heightPx <= 0f) return true
        if (widthPx > MAX_DIMENSION_PX || heightPx > MAX_DIMENSION_PX) return false
        return widthPx * heightPx <= MAX_AREA_PX
    }

    /** W144-F1：effectOutput 缓存层启用判据 = 预算内且 ≤ 缓存层上限（零尺寸由调用点拦）。 */
    fun allowsEffectCache(widthPx: Float, heightPx: Float): Boolean =
        allows(widthPx, heightPx) && widthPx * heightPx <= EFFECT_CACHE_MAX_AREA_PX
}
