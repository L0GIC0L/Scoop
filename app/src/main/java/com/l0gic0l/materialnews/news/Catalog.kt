package com.l0gic0l.materialnews.news

import com.l0gic0l.materialnews.news.Topic.BUSINESS
import com.l0gic0l.materialnews.news.Topic.ENTERTAINMENT
import com.l0gic0l.materialnews.news.Topic.HEALTH
import com.l0gic0l.materialnews.news.Topic.LINUX
import com.l0gic0l.materialnews.news.Topic.SCIENCE
import com.l0gic0l.materialnews.news.Topic.SPORTS
import com.l0gic0l.materialnews.news.Topic.TECHNOLOGY
import com.l0gic0l.materialnews.news.Topic.TOP
import com.l0gic0l.materialnews.news.Topic.US
import com.l0gic0l.materialnews.news.Topic.WORLD
import kotlinx.serialization.Serializable

/** A publisher and its feeds, by section. */
@Serializable
data class Source(val id: String, val name: String, val site: String, val feeds: Map<Topic, String>, val about: String = "", /** In the headlines from the start. */ val usual: Boolean = true, /** Added by the person. */ val own: Boolean = false)

/** Publishers that offer feeds of their own to everyone. Their links lead straight to the articles. scripts/feeds.py checks that all of them answer. */
object Catalog {
    private fun of(id: String, name: String, site: String, about: String, usual: Boolean, vararg feeds: Pair<Topic, String>) = Source(id, name, site, mapOf(*feeds), about, usual)

    val sources: List<Source> = listOf(
        of("bbc", "BBC News", "bbc.com", "British public broadcaster", true,
            TOP to "https://feeds.bbci.co.uk/news/rss.xml", WORLD to "https://feeds.bbci.co.uk/news/world/rss.xml", US to "https://feeds.bbci.co.uk/news/world/us_and_canada/rss.xml", BUSINESS to "https://feeds.bbci.co.uk/news/business/rss.xml",
            TECHNOLOGY to "https://feeds.bbci.co.uk/news/technology/rss.xml", SCIENCE to "https://feeds.bbci.co.uk/news/science_and_environment/rss.xml", HEALTH to "https://feeds.bbci.co.uk/news/health/rss.xml",
            ENTERTAINMENT to "https://feeds.bbci.co.uk/news/entertainment_and_arts/rss.xml", SPORTS to "https://feeds.bbci.co.uk/sport/rss.xml"),
        of("npr", "NPR", "npr.org", "American public radio", true,
            TOP to "https://feeds.npr.org/1001/rss.xml", US to "https://feeds.npr.org/1003/rss.xml", WORLD to "https://feeds.npr.org/1004/rss.xml", BUSINESS to "https://feeds.npr.org/1006/rss.xml", SCIENCE to "https://feeds.npr.org/1007/rss.xml",
            TECHNOLOGY to "https://feeds.npr.org/1019/rss.xml", HEALTH to "https://feeds.npr.org/1128/rss.xml", ENTERTAINMENT to "https://feeds.npr.org/1008/rss.xml"),
        of("guardian", "The Guardian", "theguardian.com", "Daily paper from London", true,
            TOP to "https://www.theguardian.com/us/rss", WORLD to "https://www.theguardian.com/world/rss", US to "https://www.theguardian.com/us-news/rss", BUSINESS to "https://www.theguardian.com/business/rss", TECHNOLOGY to "https://www.theguardian.com/technology/rss",
            SCIENCE to "https://www.theguardian.com/science/rss", HEALTH to "https://www.theguardian.com/society/health/rss", SPORTS to "https://www.theguardian.com/sport/rss", ENTERTAINMENT to "https://www.theguardian.com/culture/rss"),
        of("cbs", "CBS News", "cbsnews.com", "American television", true,
            TOP to "https://www.cbsnews.com/latest/rss/main", US to "https://www.cbsnews.com/latest/rss/us", WORLD to "https://www.cbsnews.com/latest/rss/world", BUSINESS to "https://www.cbsnews.com/latest/rss/moneywatch", TECHNOLOGY to "https://www.cbsnews.com/latest/rss/technology",
            SCIENCE to "https://www.cbsnews.com/latest/rss/science", HEALTH to "https://www.cbsnews.com/latest/rss/health", ENTERTAINMENT to "https://www.cbsnews.com/latest/rss/entertainment"),
        of("abc", "ABC News", "abcnews.go.com", "American television", true,
            TOP to "https://abcnews.go.com/abcnews/topstories", US to "https://abcnews.go.com/abcnews/usheadlines", WORLD to "https://abcnews.go.com/abcnews/internationalheadlines", BUSINESS to "https://abcnews.go.com/abcnews/moneyheadlines",
            TECHNOLOGY to "https://abcnews.go.com/abcnews/technologyheadlines", HEALTH to "https://abcnews.go.com/abcnews/healthheadlines", ENTERTAINMENT to "https://abcnews.go.com/abcnews/entertainmentheadlines", SPORTS to "https://abcnews.go.com/abcnews/sportsheadlines"),
        of("pbs", "PBS News", "pbs.org", "American public television", true, TOP to "https://www.pbs.org/newshour/feeds/rss/headlines"),
        of("aljazeera", "Al Jazeera", "aljazeera.com", "World news from Doha", true, WORLD to "https://www.aljazeera.com/xml/rss/all.xml"),
        of("dw", "DW", "dw.com", "Germany's world broadcaster", true, WORLD to "https://rss.dw.com/rdf/rss-en-world", BUSINESS to "https://rss.dw.com/rdf/rss-en-bus", SCIENCE to "https://rss.dw.com/xml/rss_en_science"),
        of("france24", "France 24", "france24.com", "France's world broadcaster", true, WORLD to "https://www.france24.com/en/rss"),
        of("sky", "Sky News", "news.sky.com", "British television", false, TOP to "https://feeds.skynews.com/feeds/rss/home.xml", WORLD to "https://feeds.skynews.com/feeds/rss/world.xml", BUSINESS to "https://feeds.skynews.com/feeds/rss/business.xml", TECHNOLOGY to "https://feeds.skynews.com/feeds/rss/technology.xml"),
        of("fox", "Fox News", "foxnews.com", "American television", false,
            TOP to "https://moxie.foxnews.com/google-publisher/latest.xml", US to "https://moxie.foxnews.com/google-publisher/us.xml", WORLD to "https://moxie.foxnews.com/google-publisher/world.xml", TECHNOLOGY to "https://moxie.foxnews.com/google-publisher/tech.xml",
            SCIENCE to "https://moxie.foxnews.com/google-publisher/science.xml", HEALTH to "https://moxie.foxnews.com/google-publisher/health.xml", SPORTS to "https://moxie.foxnews.com/google-publisher/sports.xml"),
        of("nyt", "The New York Times", "nytimes.com", "Daily paper; most articles need a subscription", false,
            TOP to "https://rss.nytimes.com/services/xml/rss/nyt/HomePage.xml", US to "https://rss.nytimes.com/services/xml/rss/nyt/US.xml", WORLD to "https://rss.nytimes.com/services/xml/rss/nyt/World.xml", BUSINESS to "https://rss.nytimes.com/services/xml/rss/nyt/Business.xml",
            TECHNOLOGY to "https://rss.nytimes.com/services/xml/rss/nyt/Technology.xml", SCIENCE to "https://rss.nytimes.com/services/xml/rss/nyt/Science.xml", HEALTH to "https://rss.nytimes.com/services/xml/rss/nyt/Health.xml",
            SPORTS to "https://www.nytimes.com/athletic/rss/news/", ENTERTAINMENT to "https://rss.nytimes.com/services/xml/rss/nyt/Arts.xml"),
        of("thehill", "The Hill", "thehill.com", "American politics", true, US to "https://thehill.com/homenews/feed/"),
        of("politico", "Politico", "politico.com", "American politics", false, US to "https://rss.politico.com/politics-news.xml"),
        of("propublica", "ProPublica", "propublica.org", "Investigations, without profit", false, US to "https://www.propublica.org/feeds/propublica/main"),
        of("cnbc", "CNBC", "cnbc.com", "Business and markets", true, BUSINESS to "https://www.cnbc.com/id/10001147/device/rss/rss.html", TECHNOLOGY to "https://www.cnbc.com/id/19854910/device/rss/rss.html"),
        of("marketwatch", "MarketWatch", "marketwatch.com", "Business and markets", false, BUSINESS to "https://feeds.content.dowjones.io/public/rss/mw_topstories"),
        of("ars", "Ars Technica", "arstechnica.com", "Technology in depth", true, TECHNOLOGY to "https://feeds.arstechnica.com/arstechnica/index"),
        of("verge", "The Verge", "theverge.com", "Technology and how it changes life", true, TECHNOLOGY to "https://www.theverge.com/rss/index.xml"),
        of("techcrunch", "TechCrunch", "techcrunch.com", "Startups and technology", true, TECHNOLOGY to "https://techcrunch.com/feed/"),
        of("wired", "WIRED", "wired.com", "Technology and culture", true, TECHNOLOGY to "https://www.wired.com/feed/rss"),
        of("engadget", "Engadget", "engadget.com", "Gadgets", false, TECHNOLOGY to "https://www.engadget.com/rss.xml"),
        of("9to5google", "9to5Google", "9to5google.com", "Google and Android", false, TECHNOLOGY to "https://9to5google.com/feed/"),
        of("spectrum", "IEEE Spectrum", "spectrum.ieee.org", "Engineering", false, TECHNOLOGY to "https://spectrum.ieee.org/feeds/feed.rss"),
        of("hackaday", "Hackaday", "hackaday.com", "Things people build", false, TECHNOLOGY to "https://hackaday.com/blog/feed/"),
        of("hn", "Hacker News", "news.ycombinator.com", "What programmers read", false, TECHNOLOGY to "https://hnrss.org/frontpage"),
        of("phoronix", "Phoronix", "phoronix.com", "Linux hardware, kernels and benchmarks", true, LINUX to "https://www.phoronix.com/rss.php"),
        of("omgubuntu", "OMG! Ubuntu", "omgubuntu.co.uk", "Ubuntu and the apps for it", true, LINUX to "https://www.omgubuntu.co.uk/feed"),
        of("9to5linux", "9to5Linux", "9to5linux.com", "Releases of distributions and apps", true, LINUX to "https://9to5linux.com/feed"),
        of("itsfoss", "It's FOSS", "itsfoss.com", "Linux for everyday use", true, LINUX to "https://itsfoss.com/rss/"),
        of("lwn", "LWN.net", "lwn.net", "The kernel and free software in depth; the newest articles need a subscription", true, LINUX to "https://lwn.net/headlines/rss"),
        of("gamingonlinux", "GamingOnLinux", "gamingonlinux.com", "Games on Linux and the Steam Deck", true, LINUX to "https://www.gamingonlinux.com/article_rss.php"),
        of("linuxiac", "Linuxiac", "linuxiac.com", "News of distributions and open source", false, LINUX to "https://linuxiac.com/feed/"),
        of("fedoramagazine", "Fedora Magazine", "fedoramagazine.org", "Guides and news from the Fedora project", false, LINUX to "https://fedoramagazine.org/feed/"),
        of("sciencedaily", "ScienceDaily", "sciencedaily.com", "Research as it is published", true, SCIENCE to "https://www.sciencedaily.com/rss/top/science.xml", HEALTH to "https://www.sciencedaily.com/rss/top/health.xml"),
        of("phys", "Phys.org", "phys.org", "Research as it is published", true, SCIENCE to "https://phys.org/rss-feed/"),
        of("nasa", "NASA", "nasa.gov", "Space, from those who go there", true, SCIENCE to "https://www.nasa.gov/feed/"),
        of("space", "Space.com", "space.com", "Space and astronomy", true, SCIENCE to "https://www.space.com/feeds/all"),
        of("quanta", "Quanta Magazine", "quantamagazine.org", "Mathematics and physics, explained", false, SCIENCE to "https://www.quantamagazine.org/feed/"),
        of("stat", "STAT", "statnews.com", "Medicine and biotech", true, HEALTH to "https://www.statnews.com/feed/"),
        of("kff", "KFF Health News", "kffhealthnews.org", "Health care in America", true, HEALTH to "https://kffhealthnews.org/feed/"),
        of("medicalxpress", "Medical Xpress", "medicalxpress.com", "Medical research", false, HEALTH to "https://medicalxpress.com/rss-feed/"),
        of("espn", "ESPN", "espn.com", "All American sports", true, SPORTS to "https://www.espn.com/espn/rss/news"),
        of("cbssports", "CBS Sports", "cbssports.com", "All American sports", true, SPORTS to "https://www.cbssports.com/rss/headlines/"),
        of("yahoosports", "Yahoo Sports", "sports.yahoo.com", "All American sports", false, SPORTS to "https://sports.yahoo.com/rss/"),
        of("variety", "Variety", "variety.com", "Film, television and music", true, ENTERTAINMENT to "https://variety.com/feed/"),
        of("thr", "The Hollywood Reporter", "hollywoodreporter.com", "Film and television", true, ENTERTAINMENT to "https://www.hollywoodreporter.com/feed/"),
        of("rollingstone", "Rolling Stone", "rollingstone.com", "Music and culture", false, ENTERTAINMENT to "https://www.rollingstone.com/feed/"),
        of("polygon", "Polygon", "polygon.com", "Games", false, ENTERTAINMENT to "https://www.polygon.com/feed/"),
    )

    private val byId = sources.associateBy { it.id }
    operator fun get(id: String): Source? = byId[id]

    /** Where to look for [words], in every publisher there is. The second is asked if the first does not answer. */
    fun searches(words: String): List<String> = listOf(
        "https://www.bing.com/news/search?q=${Links.encode(words)}&format=rss",
        "https://news.google.com/rss/search?q=${Links.encode(words)}&hl=en-US&gl=US&ceid=US:en",
    )
}
