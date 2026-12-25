package com.zeronet.mobile.ui.v2rayng

import com.zeronet.mobile.model.Server
import java.util.Locale

enum class V2RayNgSort { Default, DelayAsc, NameAsc }

sealed interface V2RayNgGroup {
    data object All : V2RayNgGroup
    data object Fastest : V2RayNgGroup
    data object Mine : V2RayNgGroup
    data class Sub(val id: String, val name: String) : V2RayNgGroup
}

enum class DelayTier { Good, Fair, Slow, Bad, Untested }

object V2RayNgModel {
    fun filterAndSort(
        servers: List<Server>,
        group: V2RayNgGroup,
        query: String,
        sort: V2RayNgSort,
        locale: Locale = Locale.ROOT,
    ): List<Server> {
        val needle = query.trim().lowercase(locale)
        val filtered = servers.asSequence()
            .filter { server ->
                when (group) {
                    V2RayNgGroup.All -> true
                    V2RayNgGroup.Fastest -> server.delayMs >= 0 && !server.excluded
                    V2RayNgGroup.Mine -> server.isUser
                    is V2RayNgGroup.Sub -> server.source == Server.SOURCE_SUB_PREFIX + group.id
                }
            }
            .filter { server ->
                needle.isEmpty() ||
                    server.name.lowercase(locale).contains(needle) ||
                    server.host.lowercase(Locale.ROOT).contains(needle) ||
                    server.protocol.lowercase(Locale.ROOT).contains(needle) ||
                    server.country.lowercase(Locale.ROOT) == needle
            }

        return when (sort) {
            V2RayNgSort.Default -> {
                if (group == V2RayNgGroup.Fastest) {
                    filtered.sortedBy { it.delayMs }.toList()
                } else {
                    filtered.toList()
                }
            }
            V2RayNgSort.DelayAsc -> filtered.sortedWith(
                compareBy<Server> { if (it.delayMs < 0) 1 else 0 }
                    .thenBy { if (it.delayMs < 0) Int.MAX_VALUE else it.delayMs }
                    .thenBy { it.name.lowercase(locale) },
            ).toList()
            V2RayNgSort.NameAsc -> filtered.sortedWith(
                compareBy<Server> { it.name.lowercase(locale) }
                    .thenBy { it.host.lowercase(Locale.ROOT) },
            ).toList()
        }
    }

    fun delayTier(server: Server): DelayTier = when {
        server.delayMs < 0 && server.lastTestedAt > 0L -> DelayTier.Bad
        server.delayMs < 0 -> DelayTier.Untested
        server.delayMs <= 250 -> DelayTier.Good
        server.delayMs <= 650 -> DelayTier.Fair
        else -> DelayTier.Slow
    }

    fun protocolTag(server: Server): String = when (server.protocol.lowercase(Locale.ROOT)) {
        "vless" -> "VLESS"
        "vmess" -> "VMESS"
        "trojan" -> "TROJAN"
        "ss", "shadowsocks" -> "SS"
        "hysteria2", "hy2" -> "HY2"
        "tuic" -> "TUIC"
        "juicity" -> "JUICITY"
        "anytls" -> "ANYTLS"
        "wireguard", "wg" -> "WG"
        "amnezia-wg" -> "AWG"
        "warp" -> "WARP"
        "psiphon" -> "PSIPHON"
        "aether" -> "AETHER"
        "socks", "socks5" -> "SOCKS"
        "freedom" -> "DIRECT"
        else -> server.protocol.uppercase(Locale.ROOT).ifBlank { "PROXY" }
    }

    fun transportSummary(server: Server): String {
        val parts = buildList {
            if (server.transport.isNotBlank()) add(server.transport.lowercase(Locale.ROOT))
            if (server.security.isNotBlank() && server.security != "none") add(server.security.lowercase(Locale.ROOT))
        }
        return parts.joinToString("+")
    }
}
