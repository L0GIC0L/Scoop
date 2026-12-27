package com.l0gic0l.materialnews.block

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltersTest {
    private fun of(vararg rules: String) = Filters(rules.asSequence())

    @Test fun wholeDomains() {
        val f = of("||doubleclick.net^", "||ads.example.com^\$third-party")
        assertTrue(f.blocks("https://ad.doubleclick.net/x.js", "news.com"))
        assertFalse("another domain that ends alike", f.blocks("https://notdoubleclick.net/x.js", "news.com"))
        assertTrue(f.blocks("https://ads.example.com/a", "news.com"))
        assertFalse("not on its own site", f.blocks("https://ads.example.com/a", "example.com"))
    }

    @Test fun partsOfAddresses() {
        val f = of("/banner/ads/*\$image", "&ad_box_", "|https://track.", "||cdn.com/*/ads.js|", "-ad-300x250.")
        assertTrue(f.blocks("https://a.com/banner/ads/1.png", "a.com", Kind.IMAGE))
        assertFalse(f.blocks("https://a.com/banner/ads/1.png", "a.com", Kind.SCRIPT))
        assertTrue(f.blocks("https://a.com/?x=1&ad_box_=2", "a.com"))
        assertTrue(f.blocks("https://track.b.com/p", "a.com"))
        assertFalse(f.blocks("https://a.com/?u=https://track.b.com", "a.com"))
        assertTrue(f.blocks("https://cdn.com/v1/ads.js", "a.com"))
        assertFalse(f.blocks("https://cdn.com/v1/ads.js?x", "a.com"))
        assertTrue(f.blocks("https://a.com/img-ad-300x250.png", "a.com"))
    }

    @Test fun exceptionsAndSites() {
        val f = of("||tracker.com^", "@@||tracker.com/player.js\$domain=video.com", "/promo.\$domain=a.com|~b.a.com")
        assertFalse(f.blocks("https://tracker.com/player.js", "www.video.com"))
        assertTrue(f.blocks("https://tracker.com/player.js", "news.com"))
        assertTrue(f.blocks("https://x.com/promo.js", "a.com"))
        assertFalse(f.blocks("https://x.com/promo.js", "b.a.com"))
        assertFalse(f.blocks("https://x.com/promo.js", "c.com"))
    }

    @Test fun hiding() {
        val f = of("##.ad-banner", "news.com,~m.news.com##.promo", "news.com#@#.ad-banner", "@@||broken.com^\$generichide", "a.com#?#div:-abp-has(.x)")
        assertEquals(listOf(".ad-banner"), f.everywhere)
        assertEquals(listOf(".promo"), f.hiddenOn("www.news.com"))
        assertEquals(emptyList<String>(), f.hiddenOn("m.news.com"))
        assertEquals(setOf(".ad-banner"), f.shownOn("news.com"))
        assertFalse(f.hidesEverywhereOn("broken.com"))
        assertTrue(f.hidesEverywhereOn("news.com"))
        assertEquals(emptyList<String>(), f.hiddenOn("a.com"))
    }

    @Test fun thePackedListsStopAdsAndLetNewsThrough() {
        val began = System.nanoTime()
        val f = Filters(File("src/main/assets/filters.txt").readLines().asSequence())
        val read = (System.nanoTime() - began) / 1e6
        assertTrue("${f.size}", f.size > 80_000)
        val ads = listOf(
            "https://securepubads.g.doubleclick.net/tag/js/gpt.js" to Kind.SCRIPT, "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js" to Kind.SCRIPT, "https://www.google-analytics.com/analytics.js" to Kind.SCRIPT,
            "https://cdn.taboola.com/libtrc/cnbc/loader.js" to Kind.SCRIPT, "https://widgets.outbrain.com/outbrain.js" to Kind.SCRIPT, "https://c.amazon-adsystem.com/aax2/apstag.js" to Kind.SCRIPT, "https://sb.scorecardresearch.com/beacon.js" to Kind.SCRIPT,
            "https://static.chartbeat.com/js/chartbeat.js" to Kind.SCRIPT, "https://www.googletagmanager.com/gtm.js?id=GTM-1" to Kind.SCRIPT,
        )
        assertEquals("ads that got through", emptyList<String>(), ads.filter { (u, k) -> !f.blocks(u, "cnbc.com", k) }.map { it.first })
        val news = listOf(
            "https://static.files.bbci.co.uk/core/bundle.js" to Kind.SCRIPT, "https://ichef.bbci.co.uk/ace/standard/800/1.jpg" to Kind.IMAGE, "https://www.cnbc.com/id/1/article.css" to Kind.STYLE,
            "https://image.cnbcfm.com/api/v1/image/1.jpeg?w=740&h=416" to Kind.IMAGE, "https://fonts.gstatic.com/s/a.woff2" to Kind.FONT, "https://i.guim.co.uk/img/media/1.jpg?width=700" to Kind.IMAGE, "https://npr.brightspotcdn.com/dims4/default/1.jpg" to Kind.IMAGE,
        )
        assertEquals("news that was stopped", emptyList<String>(), news.filter { (u, k) -> f.blocks(u, "cnbc.com", k) }.map { it.first })
        val from = System.nanoTime()
        repeat(200) { for ((u, k) in ads + news) f.blocks("$u?n=$it", "cnbc.com", k) }
        val each = (System.nanoTime() - from) / 1e3 / (200 * (ads.size + news.size))
        println("lists read in $read ms, $each us for each request")
        assertTrue("$each us", each < 2000)
    }
}
