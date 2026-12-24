package com.rickeal.liquidharness.core.net

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 带 zone id 的 IPv6 link-local 永拒判据（W173 F3）。
 *
 * Android `InetAddress.hostAddress` 对带 scope 的 Inet6Address 返回 `fe80::1%wlan0`；
 * `%` 不在 `IPV6_LITERAL_CHARS` 内 ⇒ `classifyIpv6` 返回 null ⇒ `classifyHost` fail-closed
 * 成 `PRIVATE` ⇒ `allowPrivateNetwork = true` 时放行，破坏「link-local 永拒」规则 2。
 */
class Ipv6ZoneIdGuardTest {

    @Test
    fun zonedLinkLocalIsAlwaysRejectedWhileZonedPublicIpv6IsAllowed() {
        val zonedLinkLocal = UrlGuard.checkResolvedIp("fe80::1%wlan0", allowPrivateNetwork = true)
        assertEquals(UrlRejectReason.METADATA_ADDRESS, (zonedLinkLocal as UrlVerdict.Rejected).reason)
        assertEquals(
            UrlRejectReason.METADATA_ADDRESS,
            (UrlGuard.checkResolvedIp("fe80::1", allowPrivateNetwork = true) as UrlVerdict.Rejected).reason,
        )
        assertTrue(UrlGuard.isIpLiteral("fe80::1%wlan0"))

        assertTrue(UrlGuard.checkResolvedIp("2001:db8::1%wlan0", allowPrivateNetwork = true) is UrlVerdict.Allowed)
        assertTrue(UrlGuard.checkResolvedIp("2001:db8::1", allowPrivateNetwork = true) is UrlVerdict.Allowed)
    }
}
