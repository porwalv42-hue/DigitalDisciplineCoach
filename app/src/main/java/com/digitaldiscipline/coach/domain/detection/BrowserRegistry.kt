package com.digitaldiscipline.coach.domain.detection

/**
 * Extension point mapping Android browser package names to known URL address bar view IDs.
 */
interface BrowserRegistry {
    fun allProfiles(): List<BrowserProfile>
    fun isKnownBrowser(packageName: String?): Boolean
    fun findProfile(packageName: String?): BrowserProfile?
}

/**
 * Default registry covering major Android browsers (Chrome, Firefox, Edge, Brave,
 * Samsung Internet, Opera, DuckDuckGo, Vivaldi, Kiwi) with support for custom extensions.
 */
class KnownBrowserRegistry(
    extraProfiles: List<BrowserProfile> = emptyList(),
) : BrowserRegistry {

    private val profilesByPackage: Map<String, BrowserProfile> =
        (DEFAULT_PROFILES + extraProfiles).associateBy { it.packageName }

    override fun allProfiles(): List<BrowserProfile> = profilesByPackage.values.toList()

    override fun isKnownBrowser(packageName: String?): Boolean =
        !packageName.isNullOrBlank() && packageName in profilesByPackage

    override fun findProfile(packageName: String?): BrowserProfile? =
        if (packageName.isNullOrBlank()) null else profilesByPackage[packageName]

    companion object {
        val DEFAULT_PROFILES: List<BrowserProfile> = listOf(
            BrowserProfile(
                packageName = "com.android.chrome",
                displayName = "Google Chrome",
                urlBarViewIds = listOf("com.android.chrome:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "com.chrome.beta",
                displayName = "Chrome Beta",
                urlBarViewIds = listOf("com.chrome.beta:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "com.chrome.dev",
                displayName = "Chrome Dev",
                urlBarViewIds = listOf("com.chrome.dev:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "com.chrome.canary",
                displayName = "Chrome Canary",
                urlBarViewIds = listOf("com.chrome.canary:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "org.mozilla.firefox",
                displayName = "Mozilla Firefox",
                urlBarViewIds = listOf(
                    "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
                    "org.mozilla.firefox:id/url_bar_title",
                ),
            ),
            BrowserProfile(
                packageName = "org.mozilla.firefox_beta",
                displayName = "Firefox Beta",
                urlBarViewIds = listOf(
                    "org.mozilla.firefox_beta:id/mozac_browser_toolbar_url_view",
                ),
            ),
            BrowserProfile(
                packageName = "org.mozilla.focus",
                displayName = "Firefox Focus",
                urlBarViewIds = listOf(
                    "org.mozilla.focus:id/display_url",
                    "org.mozilla.focus:id/mozac_browser_toolbar_url_view",
                ),
            ),
            BrowserProfile(
                packageName = "com.microsoft.emmx",
                displayName = "Microsoft Edge",
                urlBarViewIds = listOf("com.microsoft.emmx:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "com.brave.browser",
                displayName = "Brave Browser",
                urlBarViewIds = listOf("com.brave.browser:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "com.sec.android.app.sbrowser",
                displayName = "Samsung Internet",
                urlBarViewIds = listOf("com.sec.android.app.sbrowser:id/location_bar_edit_text"),
            ),
            BrowserProfile(
                packageName = "com.opera.browser",
                displayName = "Opera",
                urlBarViewIds = listOf("com.opera.browser:id/url_field"),
            ),
            BrowserProfile(
                packageName = "com.opera.mini.native",
                displayName = "Opera Mini",
                urlBarViewIds = listOf("com.opera.mini.native:id/url_field"),
            ),
            BrowserProfile(
                packageName = "com.duckduckgo.mobile.android",
                displayName = "DuckDuckGo",
                urlBarViewIds = listOf("com.duckduckgo.mobile.android:id/omnibarTextInput"),
            ),
            BrowserProfile(
                packageName = "com.vivaldi.browser",
                displayName = "Vivaldi",
                urlBarViewIds = listOf("com.vivaldi.browser:id/url_bar"),
            ),
            BrowserProfile(
                packageName = "com.kiwibrowser.browser",
                displayName = "Kiwi Browser",
                urlBarViewIds = listOf("com.kiwibrowser.browser:id/url_bar"),
            ),
        )
    }
}
