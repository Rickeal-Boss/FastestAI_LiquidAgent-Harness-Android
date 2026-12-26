package com.rickeal.liquidharness.core.data

import com.rickeal.liquidharness.core.net.HttpTransport
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W191：`NetMcpTransport` 协程取消必须打断阻塞中的 OkHttp `execute()`。
 *
 * 手法：本地 ServerSocket 收完请求头后**故意永不回响应**；客户端协程 cancel 后，
 * 服务端 socket 必须在短窗口内读到 EOF（-1）或 RST（SocketException），而不是挂到 60s 超时。
 * 去掉 `onCallCreated` / `invokeOnCompletion` 取消联动 ⇒ `closedOrReset` 超时保持 false ⇒ 必红。
 */
class NetMcpTransportCancelTest {

    @Test
    fun coroutineCancelClosesHangingMcpSocketPromptly() {
        runBlocking {
            withTimeout(12_000) {
                val server = ServerSocket(0, 50, java.net.InetAddress.getByName("127.0.0.1"))
                try {
                    val headersArrived = CountDownLatch(1)
                    val closedOrReset = AtomicBoolean(false)
                    val closeLatch = CountDownLatch(1)
                    val pool = Executors.newSingleThreadExecutor { r -> Thread(r, "w191-mcp-server") }
                    pool.submit {
                        try {
                            server.accept().use { socket ->
                                socket.soTimeout = 8_000
                                val input = socket.getInputStream()
                                val head = ByteArrayOutputStream()
                                while (!head.toString("ISO-8859-1").endsWith("\r\n\r\n")) {
                                    val b = input.read()
                                    if (b < 0) break
                                    head.write(b)
                                }
                                headersArrived.countDown()
                                try {
                                    while (input.read() != -1) {
                                        // 等客户端断开；不回任何响应字节。
                                    }
                                    closedOrReset.set(true)
                                } catch (_: SocketException) {
                                    // OkHttp call.cancel() 对已发出请求体的 socket 常触发 RST —— 同属连接被打断。
                                    closedOrReset.set(true)
                                } catch (_: SocketTimeoutException) {
                                    closedOrReset.set(false)
                                }
                                closeLatch.countDown()
                            }
                        } catch (_: Exception) {
                            closeLatch.countDown()
                        }
                    }
                    try {
                        val transport = NetMcpTransport(HttpTransport())
                        val port = server.localPort
                        val job = async(Dispatchers.IO) {
                            transport.post("http://127.0.0.1:$port/mcp", emptyMap(), "{}", null, true)
                        }
                        assertTrue("正控：假服务端确实收到了 MCP POST 请求头", headersArrived.await(4, TimeUnit.SECONDS))
                        withTimeout(3_000) { job.cancelAndJoin() }
                        assertTrue("取消后 job 必须处于 cancelled", job.isCancelled)
                        val closed = closeLatch.await(3, TimeUnit.SECONDS) && closedOrReset.get()
                        assertTrue("协程取消必须触发 OkHttp call.cancel() 关闭底层 socket（实测 closed=$closed）", closed)
                    } finally {
                        pool.shutdownNow()
                    }
                } finally {
                    server.close()
                }
            }
        }
    }
}
