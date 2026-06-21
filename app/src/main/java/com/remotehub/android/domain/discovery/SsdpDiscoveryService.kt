package com.remotehub.android.domain.discovery

import com.remotehub.android.domain.model.DeviceType
import com.remotehub.android.domain.model.DiscoveredDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.URI
import javax.inject.Inject

/**
 * SSDP discovery for Roku devices. Roku advertises over SSDP with search
 * target "roku:ecp" rather than mDNS — see Roku's ECP developer docs,
 * "Discovering a Roku device on the network" — which is why it needs its own
 * implementation alongside MdnsDiscoveryService rather than reusing NsdManager.
 * See ARCHITECTURE.md §4.
 *
 * Sends one M-SEARCH multicast and collects responses for a short window
 * rather than listening continuously, consistent with the no-background-
 * polling battery policy (ARCHITECTURE.md §8): this only runs while the
 * discovery screen is open and actively collecting the flow.
 */
class SsdpDiscoveryService @Inject constructor() : DeviceDiscoveryService {

    @Volatile private var socket: DatagramSocket? = null

    override fun startDiscovery(): Flow<List<DiscoveredDevice>> = flow {
        val found = mutableListOf<DiscoveredDevice>()
        val sock = DatagramSocket().apply { soTimeout = 1000 }
        socket = sock

        try {
            val searchRequest = listOf(
                "M-SEARCH * HTTP/1.1",
                "HOST: 239.255.255.250:1900",
                "MAN: \"ssdp:discover\"",
                "MX: 3",
                "ST: roku:ecp",
                "", "",
            ).joinToString("\r\n").toByteArray()

            val target = InetSocketAddress(InetAddress.getByName("239.255.255.250"), 1900)
            sock.send(DatagramPacket(searchRequest, searchRequest.size, target))

            val buffer = ByteArray(1024)
            val deadline = System.currentTimeMillis() + 3000
            while (System.currentTimeMillis() < deadline) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    sock.receive(packet)
                    val responseText = String(packet.data, 0, packet.length)
                    val host = parseLocationHost(responseText)
                    if (host != null && found.none { it.address == host }) {
                        found += DiscoveredDevice(
                            // TODO: fetch the real friendly name via GET {host}:8060/query/device-info
                            // (returns XML with a <friendly-device-name> element) instead of this placeholder.
                            name = "Roku ($host)",
                            type = DeviceType.ROKU,
                            address = host,
                            isReachable = true,
                        )
                        emit(found.toList())
                    }
                } catch (_: SocketTimeoutException) {
                    // Expected once the 1s per-receive timeout elapses with nothing pending;
                    // keep looping until the overall 3s discovery window closes.
                }
            }
        } finally {
            sock.close()
        }
    }.flowOn(Dispatchers.IO)

    private fun parseLocationHost(ssdpResponse: String): String? {
        val locationLine = ssdpResponse.lineSequence()
            .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
            ?: return null
        val url = locationLine.substringAfter(":").trim()
        return runCatching { URI(url).host }.getOrNull()
    }

    override fun stopDiscovery() {
        socket?.close()
    }
}
