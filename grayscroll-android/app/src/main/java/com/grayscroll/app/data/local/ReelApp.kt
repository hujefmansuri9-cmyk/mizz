package com.grayscroll.app.data.local

/**
 * Supported short-form video platforms tracked strictly on-device.
 */
enum class ReelApp(
    val id: String,
    val displayName: String,
    val packages: Set<String>,
    val accentHex: Long,
    val feedViewIdHints: Set<String>,
    val feedTextHints: Set<String>
) {
    INSTAGRAM(
        id = "instagram",
        displayName = "Instagram Reels",
        packages = setOf("com.instagram.android"),
        accentHex = 0xFFE1306C,
        feedViewIdHints = setOf(
            "clips_viewer",
            "reels_viewer",
            "clips_video",
            "reel_viewer",
            "clips_swipe"
        ),
        feedTextHints = setOf("Reels", "Audio", "Remix")
    ),
    YOUTUBE(
        id = "youtube",
        displayName = "YouTube Shorts",
        packages = setOf("com.google.android.youtube"),
        accentHex = 0xFFFF0033,
        feedViewIdHints = setOf(
            "reel_watch",
            "reel_recycler",
            "shorts",
            "reel_player",
            "reel_progress"
        ),
        feedTextHints = setOf("Shorts", "Remix", "Subscribe")
    ),
    FACEBOOK(
        id = "facebook",
        displayName = "Facebook Reels",
        packages = setOf("com.facebook.katana", "com.facebook.lite"),
        accentHex = 0xFF1877F2,
        feedViewIdHints = setOf(
            "reels",
            "fb_shorts",
            "short_form_video",
            "reel_player"
        ),
        feedTextHints = setOf("Reels", "Follow")
    ),
    SNAPCHAT(
        id = "snapchat",
        displayName = "Snapchat Spotlight",
        packages = setOf("com.snapchat.android"),
        accentHex = 0xFFFFFC00,
        feedViewIdHints = setOf(
            "spotlight",
            "opera_view",
            "spotlight_player",
            "story_player"
        ),
        feedTextHints = setOf("Spotlight")
    );

    companion object {
        private val packageLookup: Map<String, ReelApp> = buildMap {
            entries.forEach { app ->
                app.packages.forEach { pkg -> put(pkg, app) }
            }
        }

        fun fromPackage(packageName: String?): ReelApp? =
            if (packageName == null) null else packageLookup[packageName]

        fun fromId(id: String): ReelApp? = entries.find { it.id == id }

        val allSupportedPackages: Set<String> = packageLookup.keys
    }
}
