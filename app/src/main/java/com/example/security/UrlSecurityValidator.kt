package com.example.security

import android.net.Uri
import java.net.URI
import java.util.Locale

object UrlSecurityValidator {

  private const val MAX_URL_LENGTH = 2000

  fun isSafeHttpsUrl(rawUrl: String): Boolean = normalizeSafeHttpsString(rawUrl) != null

  fun parseSafeHttpsUri(rawUrl: String): Uri? {
    val normalized = normalizeSafeHttpsString(rawUrl) ?: return null
    val androidUri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return null
    if (!androidUri.scheme.equals("https", ignoreCase = true)) return null
    if (androidUri.host.isNullOrBlank()) return null
    return androidUri
  }

  private fun normalizeSafeHttpsString(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null
    if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) return null

    val parsedUri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = parsedUri.scheme?.lowercase(Locale.US) ?: return null
    if (scheme != "https") return null

    // Reject embedded credentials (user:pass@host) used in phishing/open-redirect attacks.
    if (!parsedUri.rawUserInfo.isNullOrEmpty()) return null

    val host = parsedUri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return null
    if (host.isEmpty() || !host.contains('.')) return null
    if (isBlockedInternalHost(host)) return null

    return trimmed
  }

  private fun isBlockedInternalHost(host: String): Boolean {
    if (
      host == "localhost" ||
        host.endsWith(".localhost") ||
        host.endsWith(".local") ||
        host.endsWith(".internal")
    ) {
      return true
    }

    val cleanHost = host.removePrefix("[").removeSuffix("]")
    if (
      cleanHost == "::1" ||
        cleanHost == "::" ||
        cleanHost.startsWith("fe80:") ||
        cleanHost.startsWith("fc") ||
        cleanHost.startsWith("fd") ||
        cleanHost.startsWith("::ffff:127.") ||
        cleanHost.startsWith("::ffff:10.") ||
        cleanHost.startsWith("::ffff:192.168.") ||
        cleanHost.startsWith("::ffff:169.254.")
    ) {
      return true
    }

    val ipv4Parts = cleanHost.split('.')
    if (ipv4Parts.size == 4 && ipv4Parts.all { part -> part.toIntOrNull() in 0..255 }) {
      val a = ipv4Parts[0].toInt()
      val b = ipv4Parts[1].toInt()
      if (a == 0 || a == 10 || a == 127) return true
      if (a == 169 && b == 254) return true
      if (a == 172 && b in 16..31) return true
      if (a == 192 && b == 168) return true
      if (a == 100 && b in 64..127) return true
    }

    return false
  }
}
