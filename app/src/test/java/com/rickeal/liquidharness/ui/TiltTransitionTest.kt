package com.rickeal.liquidharness.ui

import androidx.compose.animation.EnterExitState
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * W129/D2 3D 透视转场的 JVM 判据（参数族 + 三分支映射）。
 *
 * `TiltedPage` 本体是 @Composable + graphicsLayer，JVM 造不出 ⇒ 与仓内惯例
 * （`LiquidPopupTest` 抽 progress 纯函数）同构，把可判定的部分收敛到 [TiltSpec] 纯函数：
 * 三分支角度映射、reduceMotion 归零、参数区间。真正的 rotationX 观感由真机录屏角度估计
 * （新会话主批行使，本波不做真机）。
 *
 * 变异自证：
 * - 把 `angleFor` 的 Visible 分支改成 22f ⇒ `visibleStateIsFlat` 红；
 * - 把 reduceMotion 真分支改成非 0 ⇒ `reduceMotionForcesFlatAndInstant` 红；
 * - 把 TILT_MAX_DEG 改成 40f ⇒ `tiltMagnitudeWithinAgreedRange` 红。
 */
class TiltTransitionTest {

    @Test
    fun enteringPageStartsTilted() {
        assertEquals(
            "进入页起手倾斜（PreEnter → TILT_MAX_DEG）",
            TiltSpec.TILT_MAX_DEG,
            TiltSpec.angleFor(EnterExitState.PreEnter, reduceMotion = false),
            0f,
        )
    }

    @Test
    fun visibleStateIsFlat() {
        assertEquals(
            "可见页必须归零（Visible → 0f）——改非 0 变异必红",
            0f,
            TiltSpec.angleFor(EnterExitState.Visible, reduceMotion = false),
            0f,
        )
    }

    @Test
    fun exitingPageEndsTilted() {
        assertEquals(
            "退出页收尾倾斜（PostExit → TILT_MAX_DEG）",
            TiltSpec.TILT_MAX_DEG,
            TiltSpec.angleFor(EnterExitState.PostExit, reduceMotion = false),
            0f,
        )
    }

    @Test
    fun reduceMotionForcesFlatAndInstant() {
        for (state in EnterExitState.entries) {
            assertEquals(
                "reduceMotion 下 $state 必须 0f",
                0f,
                TiltSpec.angleFor(state, reduceMotion = true),
                0f,
            )
        }
        assertEquals("reduceMotion 下时长必须 0", 0, TiltSpec.durationMs(reduceMotion = true))
        assertEquals("常规时长 300ms", 300, TiltSpec.durationMs(reduceMotion = false))
    }

    @Test
    fun tiltMagnitudeStartsAtMiddleValue() {
        // 用户字面接受 18°~26° 区间，起步取中值 22°；区间本身是文档不是判据
        // （`in 18..26` 对常量恒真，删去避免装饰句；判别力由下面 assertEquals 钉死具体值）。
        // 变异：把 TILT_MAX_DEG 改成 40f ⇒ 本条必红。
        assertEquals("起步取中值 22°", 22f, TiltSpec.TILT_MAX_DEG, 0f)
    }

    @Test
    fun transformOriginIsUpperQuarter() {
        assertEquals("transformOrigin x = 0.5", 0.5f, TiltSpec.ORIGIN.pivotFractionX, 0f)
        assertEquals("transformOrigin y = 0.25（上 1/4 锚点）", 0.25f, TiltSpec.ORIGIN.pivotFractionY, 0f)
    }

    @Test
    fun cameraDistanceUsesCustomMultiplier() {
        // 8f × density = Compose DefaultCameraDistance（CyberJoystickSwitch 同值）。
        assertEquals("cameraDistance 倍率 = 8f", 8f, TiltSpec.CAMERA_MULTIPLIER, 0f)
    }
}
