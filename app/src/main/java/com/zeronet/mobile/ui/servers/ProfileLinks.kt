package com.zeronet.mobile.ui.servers

import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

// One Android Binder buffer is shared by all in-flight IPC. Bundle strings
// are UTF-16, so keep composed profile imports well below the 1 MiB limit.
internal const val MAX_COMPOSED_PROFILE_CHARS = 192 * 1024

internal enum class PsiphonScheme(val wire: String) {
    Psiphon("psiphon"),
    Aether("aether"),
}

internal fun psiphonProfileLink(
    scheme: PsiphonScheme,
    name: String,
    serverEntries: String,
    serverListUrl: String,
    signaturePublicKey: String,
    upstreamProxyUrl: String,
    egressRegion: String,
): String {
    val settings = JSONObject()
    if (serverEntries.isNotBlank()) settings.put("serverEntries", serverEntries.trim())
    if (serverListUrl.isNotBlank()) {
        settings.put("remoteServerListUrls", JSONArray().put(serverListUrl.trim()))
    }
    if (signaturePublicKey.isNotBlank()) {
        settings.put("serverEntrySignaturePublicKey", signaturePublicKey.trim())
    }
    if (upstreamProxyUrl.isNotBlank()) {
        settings.put("upstreamProxyUrl", upstreamProxyUrl.trim())
    }
    if (egressRegion.isNotBlank()) settings.put("egressRegion", egressRegion.trim())

    val payload = Base64.encodeToString(
        settings.toString().toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
    )
    val remark = Uri.encode(name.trim().ifBlank { scheme.wire.uppercase() })
    return "${scheme.wire}://profile/$payload#$remark"
}

internal fun chainProfileLink(name: String, primaryLink: String, carrierLink: String): String {
    val payload = JSONObject()
        .put("primaryLink", primaryLink.trim())
        .put("carrierLink", carrierLink.trim())
        .toString()
    val encoded = Base64.encodeToString(
        payload.toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
    )
    val remark = Uri.encode(name.trim().ifBlank { "Chained profile" })
    return "chain://profile/$encoded#$remark"
}
