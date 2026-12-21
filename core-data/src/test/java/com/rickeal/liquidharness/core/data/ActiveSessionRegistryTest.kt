package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.agent.tool.ToolRegistry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

/**
 * B8 判据：工具页读到的注册表必须严格等于「当前会话」的，旧会话的不泄漏。
 *
 * 生产接线：`AppContainer.activeSession`（resolve = `SessionRegistry::forSession`）+
 * `SessionIdentityState` 在身份切换的同一单线程时刻 `container.activateSession(sid)`。
 * 接线侧在 JVM 上不可构造（`AppContainer` 要 Android `Context`），故本测直接钉
 * [ActiveSessionRegistry] 的契约 —— 接线修复行的语义就是下面的 `gate.activate(newSid)`：
 * 删掉它（或删掉 [ActiveSessionRegistry.activate] 里的赋值）⇒ 本测红。
 *
 * W117：另钉冷启门闩契约 —— [ActiveSessionRegistry.awaitSettled] 在 activate / settle
 * 二者之一发生前必须挂起，发生后立即放行（工具页取表前的等待语义）。
 */
class ActiveSessionRegistryTest {

    /** 替身解析表：同 sid 恒同一实例（模拟 `SessionRegistry.forSession` 的缓存语义）。 */
    private class FakeRegistries {
        var counter = 0
        val served = mutableMapOf<String, Any>()
        val gate = ActiveSessionRegistry<Any>(resolve = { sid ->
            served.getOrPut(sid) { "registry-" + (++counter) + "@" + sid }
        })
    }

    /** 核心判据：切会话后工具页必须取到新会话的 registry，旧会话的不泄漏。 */
    @Test
    fun afterASessionSwitchTheToolsPageReadsTheNewSessionRegistry() {
        val f = FakeRegistries()
        f.gate.activate("s1")
        val oldRegistry = f.gate.current()
        assertSame(f.served["s1"], oldRegistry)

        // 会话切换：生产对应 SessionIdentityState.rotate / branch 里新增的
        // container.activateSession(identity.sandboxId) 那一行。
        f.gate.activate("s2")
        val newRegistry = f.gate.current()

        assertSame(f.served["s2"], newRegistry, "工具页必须取到新会话的 registry")
        assertNotSame(oldRegistry, newRegistry, "旧会话的 registry 不得泄漏到工具页")
        assertEquals("s2", f.gate.activeSandboxId)
    }

    /**
     * 带 sid 取用（run / MCP 同步路径）**只解析、不拨指针**（W115 语义，外审 EXT-A P2-1 /
     * EXT-C P1-1）：指针唯一写口是 [ActiveSessionRegistry.activate]。旧 sid 在途回调不得把
     * 无参读口污染回旧会话。
     */
    @Test
    fun forSessionDoesNotMoveTheActivePointer() {
        val f = FakeRegistries()
        f.gate.activate("s-current")
        val currentRegistry = f.gate.current()   // 先解析当前会话（FakeRegistries 是懒建表）
        // 在途 run 带旧 sid 解析（挂起恢复后仍操作发起时沙箱——期望），指针不得被拨回旧 sid
        val staleSandboxRegistry = f.gate.forSession("s-stale")
        assertSame(f.served["s-stale"], staleSandboxRegistry)
        assertEquals("s-current", f.gate.activeSandboxId, "带旧 sid 取用不得拨动指针（严格 per-session 的残余窗口已关闭）")
        assertSame(currentRegistry, f.gate.current(), "工具页无参读口仍读当前会话")
    }

    /** 读口必须**现取**：解析结果变化立即可见（不得缓存解析结果）。 */
    @Test
    fun currentResolvesFreshOnEveryRead() {
        val f = FakeRegistries()
        f.gate.activate("sa")
        val first = f.gate.current()
        assertSame(f.served["sa"], first)
        assertSame(f.served["sa"], f.gate.current())
        f.served["sa"] = "replacement"
        assertSame("replacement", f.gate.current(), "读口现取：解析表变化必须立即可见")
    }

    /** 会话层首次拨指针前必须落在 `default`（与旧 `activeSandboxId` 初值一致，行为不回退）。 */
    @Test
    fun defaultsToTheDefaultSandboxBeforeAnyActivation() {
        val resolved = mutableListOf<String>()
        val gate = ActiveSessionRegistry<String>(resolve = { resolved += it; "r" })
        gate.current()
        assertEquals(listOf("default"), resolved)
    }

    /** 解析侧组合真 [SessionRegistry]：sid 白名单在读时 fail-closed（写指针不校验、读必校验）。 */
    @Test
    fun theReadPathStaysFailClosedAgainstInvalidSandboxIds() {
        val registry = SessionRegistry(builder = { ToolRegistry() })
        val gate = ActiveSessionRegistry(registry::forSession)
        gate.activate("../evil")
        assertFailsWith<IllegalArgumentException> { gate.current() }
        gate.activate("valid-sid")
        assertNotNull(gate.current(), "合法 sid 仍正常解析")
        assertEquals(1, registry.size)
    }

    /**
     * W117 冷启窗口判据：闸门未开（无 activate / settle）时 [ActiveSessionRegistry.awaitSettled]
     * 必须挂起；首次 [ActiveSessionRegistry.activate] 即开闸 —— 工具页取表前的等待语义。
     */
    @Test
    fun awaitSettledSuspendsUntilTheSessionGateOpens() = runBlocking {
        val f = FakeRegistries()
        var released = false
        val waiter = launch {
            f.gate.awaitSettled()
            released = true
        }
        yield()
        assertFalse(released, "闸门未开时 awaitSettled 必须挂起")
        f.gate.activate("s1")
        waiter.join()
        assertTrue(released, "activate 后闸门必须放行")
        // 先取读口（FakeRegistries 懒建表），再比对 served 登记项 —— 与本文件既有用例同序。
        val registry = f.gate.current()
        assertSame(f.served["s1"], registry, "放行后读口取到已拨定会话的表")
    }

    /**
     * W117 失败兜底：不经 activate 直接 [ActiveSessionRegistry.settle]（bootstrap 的 finally
     * 兜底路径）也必须立即放行 —— 引导失败时工具页不得永久挂起，退化为读 `default` 表 =
     * 旧行为（settle 不拨指针）。
     */
    @Test
    fun settleOpensTheGateWithoutActivation() = runBlocking {
        val f = FakeRegistries()
        f.gate.settle()
        f.gate.awaitSettled()
        assertEquals("default", f.gate.activeSandboxId, "settle 不得拨指针")
        val registry = f.gate.current()
        assertSame(f.served["default"], registry, "兜底路径退化为读 default 表（旧行为）")
    }
}
