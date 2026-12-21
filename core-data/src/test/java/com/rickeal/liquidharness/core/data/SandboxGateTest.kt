package com.rickeal.liquidharness.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

/**
 * W119 冷启门闩判据（外审 P1-1 收口）：由「测试内纯函数替身」改为**生产符号**。
 *
 * 生产接线：`AppContainer.toolRegistryWhenReady` / `activeSandboxRootWhenReady` 内部
 * 都走 [ActiveSessionRegistry.readWhenSettled]（先 `awaitSettled()`，再读一次值）；
 * `AppNavHost` 把它绑成 `sandboxRoot = container::activeSandboxRootWhenReady`。
 * 本测直接行使该生产方法 —— 删掉 `readWhenSettled` 里的 `awaitSettled()` ⇒
 * 未开闸时 `read` 回调会立即进入（次数变 1）⇒ 本测必红。
 *
 *  - 门闩未开（无 activate / settle）⇒ `read` 回调 **0 次**（区分「没读到」与
 *    「读了 default」—— 前者是修复目标行为，后者是旧缺陷）；
 *  - `activate("sid")` 开闸 ⇒ `read` 回调恰 **1 次**，返回值 == `read` 的值；
 *  - `settle()` 兜底开闸 ⇒ 立即读、恰 **1 次**（bootstrap 失败路径，不拨指针）。
 *
 * 本测必须在 `:core-data`（[ActiveSessionRegistry] 是 `internal`，跨模块不可见）；
 * 接线层（`AppNavHost` 绑定 `container::activeSandboxRootWhenReady`）由 arch-guard
 * G24 静态锚抓。
 */
class SandboxGateTest {

    /** 判别性负控：门闩未开时不得触碰 `read` 回调（0 次、无值）。 */
    @Test
    fun readIsNotInvokedBeforeTheGateOpens() = runBlocking {
        val registry = ActiveSessionRegistry<String>(resolve = { "sandbox-root@" + it })
        var calls = 0
        var read: String? = null

        val waiter = launch {
            read = registry.readWhenSettled {
                calls++
                "sandbox-gated-read"
            }
        }
        repeat(4) { yield() }
        assertEquals(0, calls, "门闩未开时 read 回调必须 0 次（不得读 default 根）")
        assertNull(read, "门闩未开时不得产出任何值")

        registry.activate("sid")
        waiter.join()
    }

    /** 正控：`activate` 开闸 ⇒ `read` 恰 1 次、返回值 == read 回调的值。 */
    @Test
    fun activateOpensTheGateForExactlyOneRead() = runBlocking {
        val registry = ActiveSessionRegistry<String>(resolve = { "sandbox-root@" + it })
        var calls = 0
        var read: String? = null

        val waiter = launch {
            read = registry.readWhenSettled {
                calls++
                "sandbox-activated-read"
            }
        }
        repeat(4) { yield() }
        assertEquals(0, calls, "activate 前 read 回调必须仍为 0 次")

        registry.activate("sid")
        waiter.join()
        assertEquals(1, calls, "activate 开闸后 read 回调必须恰 1 次")
        assertEquals("sandbox-activated-read", read, "必须返回 read 回调的值")
    }

    /** 正控迁移：`settle()`（bootstrap 失败兜底）先开闸 ⇒ 立即读、恰 1 次。 */
    @Test
    fun readHappensOnceImmediatelyWhenSettleAlreadyOpenedTheGate() = runBlocking {
        val registry = ActiveSessionRegistry<String>(resolve = { "default-root" })
        registry.settle()
        var calls = 0

        val value = registry.readWhenSettled {
            calls++
            "sandbox-fallback-read"
        }

        assertEquals(1, calls, "settle 开闸后 read 回调必须恰 1 次")
        assertEquals("sandbox-fallback-read", value, "必须返回 read 回调的值")
    }
}
