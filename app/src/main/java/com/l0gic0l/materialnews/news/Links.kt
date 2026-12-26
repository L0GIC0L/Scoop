package com.l0gic0l.materialnews.news

import java.net.URLDecoder
import java.net.URLEncoder

/** What addresses are cleaned of, and how to get at the one inside another. */
object Links {
    private val FOLLOWERS = setOf(
        "fbclid", "gclid", "dclid", "msclkid", "yclid", "igshid", "mc_cid", "mc_eid", "cmpid", "ns_mchannel", "ns_source", "ns_campaign", "ns_linkname", "ns_fee", "at_medium", "at_campaign", "at_custom1", "at_custom2",
        "ftag", "partner", "emc", "smid", "ocid", "cvid", "ncid", "sr_share", "guccounter", "guce_referrer", "guce_referrer_sig", "traffic_source", "maca",
    )

    /** [url] without the parts that only tell where a reader came from, and without a place in the page. */
    fun clean(url: String): String {
        val whole = url.trim().substringBefore('#')
        val query = whole.substringAfter('?', "")
        if (query.isEmpty()) return whole.removeSuffix("?")
        val kept = query.split('&').filter { part ->
            val name = part.substringBefore('=').lowercase()
            part.isNotEmpty() && name !in FOLLOWERS && !name.startsWith("utm_")
        }
        return whole.substringBefore('?') + if (kept.isEmpty()) "" else kept.joinToString("&", "?")
    }

    fun host(url: String): String = url.substringAfter("://", "").substringBefore('/').substringBefore('?').substringAfterLast('@').substringBefore(':').lowercase().removePrefix("www.")

    fun isWeb(url: String): Boolean = (url.startsWith("https://", true) || url.startsWith("http://", true)) && host(url).isNotEmpty()

    fun parameter(url: String, name: String): String? =
        url.substringAfter('?', "").substringBefore('#').split('&').firstOrNull { it.startsWith("$name=") }?.let { runCatching { URLDecoder.decode(it.substringAfter('='), "UTF-8") }.getOrNull() }

    /** Bing's results go by way of Bing; this is where they lead. */
    fun unwrapped(url: String): String =
        if (host(url).endsWith("bing.com")) parameter(url, "url")?.takeIf(::isWeb) ?: url else url

    fun encode(text: String): String = URLEncoder.encode(text, "UTF-8")

    /** What someone typed, as an address, or null if it cannot be one. */
    fun typed(text: String): String? {
        val t = text.trim()
        if (t.isEmpty() || t.any { it.isWhitespace() }) return null
        val url = if ("://" in t) t else "https://$t"
        return url.takeIf { isWeb(it) && '.' in host(it) }
    }
}
