/*
 * ==================================================
 * Copyright (C) 2026 wemove digital solutions GmbH
 * ==================================================
 * Licensed under the EUPL, Version 1.2 or – as soon they will be
 * approved by the European Commission - subsequent versions of the
 * EUPL (the "Licence");
 *
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy of the Licence at:
 *
 * https://joinup.ec.europa.eu/software/page/eupl
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Licence for the specific language governing permissions and
 * limitations under the Licence.
 */
package de.ingrid.igeserver.services.ai

import org.apache.hc.client5.http.DnsResolver
import org.apache.hc.client5.http.SystemDefaultDnsResolver
import org.springframework.security.web.util.matcher.IpAddressMatcher
import java.net.Inet4Address
import java.net.InetAddress
import java.net.UnknownHostException

/**
 * Only resolves hosts with public addresses to prevent access to internal systems (SSRF).
 *
 * The http client connects to exactly the addresses returned by this resolver. Therefore, the
 * address of a host cannot be changed between the check and the connection (DNS rebinding).
 */
object PublicAddressResolver : DnsResolver {
    // Special-purpose addresses, see the IANA registries.
    private val blockedIpv4 = listOf(
        "0.0.0.0/8",
        "10.0.0.0/8",
        "100.64.0.0/10",
        "127.0.0.0/8",
        "169.254.0.0/16", // includes the metadata services of cloud providers
        "172.16.0.0/12",
        "192.0.0.0/24",
        "192.0.2.0/24",
        "192.88.99.0/24",
        "192.168.0.0/16",
        "198.18.0.0/15",
        "198.51.100.0/24",
        "203.0.113.0/24",
        "224.0.0.0/4",
        "240.0.0.0/4",
        "168.63.129.16/32", // internal service of Azure with a public address
    ).map { IpAddressMatcher(it) }

    // Only these addresses are public. All others, e.g. local and private ones, are blocked.
    private val publicIpv6 = IpAddressMatcher("2000::/3")

    // Special-purpose addresses within the public ones, some of which contain an IPv4 address.
    private val blockedIpv6 = listOf(
        "2001::/23",
        "2001:db8::/32",
        "2002::/16",
        "3fff::/20",
    ).map { IpAddressMatcher(it) }

    override fun resolve(host: String): Array<InetAddress> {
        val addresses = SystemDefaultDnsResolver.INSTANCE.resolve(host)
        if (addresses.isEmpty() || !addresses.all { isPublic(it) }) {
            throw UnknownHostException("Host does not only have public addresses: $host")
        }
        return addresses
    }

    override fun resolveCanonicalHostname(host: String): String = host

    fun isPublic(address: InetAddress): Boolean {
        // Remove the scope of IPv6 addresses, which is not supported by the matcher.
        val ip = InetAddress.getByAddress(address.address)

        // IPv4 addresses mapped to IPv6 are always converted to IPv4 by Java.
        return if (ip is Inet4Address) {
            blockedIpv4.none { it.matches(ip.hostAddress) }
        } else {
            publicIpv6.matches(ip.hostAddress) && blockedIpv6.none { it.matches(ip.hostAddress) }
        }
    }
}
