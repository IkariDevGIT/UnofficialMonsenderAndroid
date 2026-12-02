package io.github.ikaridevgit.unofficialmonsender.data.settings

enum class AppFilterMode { ANY, ONLY_SELECTED, EXCEPT_SELECTED }

/** Which copied links get a prompt before the user's own site rules are applied. */
enum class SiteMode { SUPPORTED, ALL, NONE }

data class AppSettings(
    val serverUrl: String = "",
    val token: String = "",
    val pairedName: String = "",
    val siteMode: SiteMode = SiteMode.SUPPORTED,
    val allowImages: Boolean = true,
    val appFilterMode: AppFilterMode = AppFilterMode.ANY,
    val appFilterPackages: Set<String> = emptySet(),
    val allowedHosts: Set<String> = emptySet(),
    val blockedHosts: Set<String> = emptySet(),
    val autoDismissSeconds: Int = 10,
    val haptics: Boolean = true,
    /** How fast the send and pause animations play; 2 is twice as fast, 0.5 half as fast. */
    val animationSpeed: Float = 1f,
    /** Whether the prompt shows where the link will go, with a tap to pick another folder. */
    val folderRow: Boolean = true,
    val favoriteFolders: List<Destination> = emptyList(),
    /** Folder per app (package name), for links copied or shared from it. */
    val appFolders: Map<String, Destination> = emptyMap(),
    /** Folder per site (host rule, subdomains included); wins over an app's. */
    val siteFolders: Map<String, Destination> = emptyMap(),
    val welcomeSeen: Boolean = false,
    /** Off is the "Don't log, just send" mode: links are sent but never kept. */
    val keepLog: Boolean = true,
    val pause: Pause? = null,
) {
    val isConfigured: Boolean get() = serverUrl.isNotEmpty()
    val isPaired: Boolean get() = token.isNotEmpty()

    fun activePause(now: Long = System.currentTimeMillis()): Pause? = pause?.takeIf { it.isActive(now) }

    /** The user's own folder for a link: the most specific site rule, else the app's, else none. */
    fun folderRule(host: String, sourcePackage: String?): DestinationRule? {
        siteFolders.keys
            .filter { host.isNotEmpty() && (host == it || host.endsWith(".$it")) }
            .maxByOrNull { it.length }
            ?.let { return DestinationRule(siteFolders.getValue(it), DestinationRule.Kind.SITE, it) }
        sourcePackage?.let { pkg -> appFolders[pkg]?.let { return DestinationRule(it, DestinationRule.Kind.APP, pkg) } }
        return null
    }

    companion object {
        val AUTO_DISMISS_CHOICES = listOf(0, 5, 10, 20)
        const val MIN_ANIMATION_SPEED = 0.5f
        const val MAX_ANIMATION_SPEED = 2f
    }
}
