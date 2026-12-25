package com.unpublished.app.share

import java.net.Inet4Address
import java.net.NetworkInterface

object LocalNetworkUtils {
    /**
     * Returns the best local IPv4 address for LAN / Wi-Fi / Hotspot sharing,
     * preferring Wi-Fi (wlan) interfaces over cellular/other interfaces.
     */
    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = mutableListOf<Pair<Int, String>>()

            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase()
                val priority = when {
                    name.startsWith("wlan") -> 0
                    name.startsWith("ap") || name.startsWith("swlan") -> 1
                    name.startsWith("eth") -> 2
                    else -> 3
                }
                for (addr in iface.inetAddresses.toList()) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address && addr.isSiteLocalAddress) {
                        addr.hostAddress?.let { ip ->
                            candidates.add(priority to ip)
                        }
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second
        }.getOrNull()
    }
}
