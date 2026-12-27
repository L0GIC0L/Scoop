package com.l0gic0l.materialnews.block

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

/** The scripts that hide what is left of ads in a page, and the notices about cookies. */
object PageStyle {
    /** The banners of the services that most sites leave this to, and what they do to the page behind them. */
    private val COOKIES = listOf(
        "#onetrust-consent-sdk", "#onetrust-banner-sdk", ".onetrust-pc-dark-filter", "#CybotCookiebotDialog", "#CybotCookiebotDialogBodyUnderlay", ".qc-cmp2-container", "#qc-cmp2-container",
        "#didomi-host", ".didomi-popup-open .didomi-popup-backdrop", "#usercentrics-root", "#usercentrics-cmp-ui", "[id^=\"sp_message_container_\"]", ".truste_overlay", ".truste_box_overlay", "#truste-consent-track",
        "#consent_blackbar", "#cookie-law-info-bar", ".cky-consent-container", ".cky-overlay", "#cmpbox", "#cmpbox2", ".cmpboxBG", ".fc-consent-root", "#iubenda-cs-banner", ".osano-cm-window", ".cc-window.cc-banner",
        "#cookie-notice", "#moove_gdpr_cookie_info_bar", "#gdpr-cookie-message", ".evidon-banner", "#_evidon_banner", "#cookieConsent", "#cookie-banner", ".cookie-banner", ".cookie-consent", "#ccc", "#tarteaucitronRoot",
        "#termly-code-snippet-support", ".ketch-banner", "#transcend-consent-manager", "tp-yt-iron-overlay-backdrop", "#gdpr-banner", "#gdpr-consent-tool-wrapper", "#appconsent", "#axeptio_overlay",
    )
    private const val UNLOCK = "html.sp-message-open,body.sp-message-open,html.sp-message-open body,body.didomi-popup-open,body.qc-cmp-ui-showing,body.fc-consent-root,body.ot-overflow-hidden,.onetrust-lock,body.cookie-modal-open{overflow:auto!important;position:static!important;height:auto!important}"

    private fun rule(selectors: List<String>): List<String> = selectors.map { "$it{display:none!important}" }

    /**
     * Runs in every page before anything of its own. A rule for each selector, as one that the browser does not know would take the others with it.
     * [off] are the sites with ads left on.
     */
    fun everywhere(filters: Filters?, ads: Boolean, cookies: Boolean): String {
        val css = buildList {
            if (ads && filters != null) addAll(rule(filters.everywhere))
            if (cookies) { addAll(rule(COOKIES)); add(UNLOCK) }
        }.joinToString("\n")
        return hiding(css, "all")
    }

    /** For the page on [host] alone. */
    fun site(filters: Filters, host: String): String {
        val shown = filters.shownOn(host)
        val css = rule(filters.hiddenOn(host)).joinToString("\n")
        // What must be seen here is taken out again, or all of it where a site breaks with it.
        val undo = if (!filters.hidesEverywhereOn(host)) "var a=window.__mnStyles&&window.__mnStyles.all;if(a){a.replaceSync('')}"
        else if (shown.isEmpty()) ""
        else "var a=window.__mnStyles&&window.__mnStyles.all;if(a){var s=new Set(${JsonArray(shown.map(::JsonPrimitive))});for(var i=a.cssRules.length-1;i>=0;i--){if(s.has(a.cssRules[i].selectorText))a.deleteRule(i)}}"
        return "(function(){$undo})();" + hiding(css, "site")
    }

    /** Puts [css] into the page as a sheet that no policy of the page keeps out. */
    private fun hiding(css: String, name: String): String {
        if (css.isEmpty()) return ""
        val text = JsonPrimitive(css).toString().replace("\u2028", "\\u2028").replace("\u2029", "\\u2029")
        return "(function(){try{var m=window.__mnStyles||(window.__mnStyles={});if(m['$name'])return;var s=new CSSStyleSheet();s.replaceSync($text);m['$name']=s;" +
            "document.adoptedStyleSheets=document.adoptedStyleSheets.concat([s])}catch(e){}})();"
    }
}
