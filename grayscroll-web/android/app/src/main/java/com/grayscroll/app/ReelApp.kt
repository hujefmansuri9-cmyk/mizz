package com.grayscroll.app

/**
 * Supported short-form video platforms tracked strictly on-device.
 * View-ID hints are isolated here so they are easy to update if an app ships a UI redesign.
 */
enum class ReelApp(
    val id: String,
    val displayName: String,
    val packages: Set<String>,
    val feedViewIdHints: Set<String>,
    val feedTextHints: Set<String>
) {
    INSTAGRAM(
        id = "instagram",
        displayName = "Instagram Reels",
        packages = setOf("com.instagram.android"),
        feedViewIdHints = setOf("clips_viewer", "reels_viewer", "clips_video", "reel_viewer", "clips_swipe"),
        feedTextHints = setOf("Reels", "Audio", "Remix")
    ),
    YOUTUBE(
        id = "youtube",
        displayName = "YouTube Shorts",
        packages = setOf("com.google.android.youtube"),
        feedViewIdHints = setOf("reel_watch", "reel_recycler", "shorts", "reel_player", "reel_progress"),
        feedTextHints = setOf("Shorts", "Remix", "Subscribe")
    ),
    FACEBOOK(
        id = "facebook",
        displayName = "Facebook Reels",
        packages = setOf("com.facebook.katana", "com.facebook.lite"),
        feedViewIdHints = setOf("reels", "fb_shorts", "short_form_video", "reel_player"),
        feedTextHints = setOf("Reels", "Follow")
    ),
    SNAPCHAT(
        id = "snapchat",
        displayName = "Snapchat Spotlight",
        packages = setOf("com.snapchat.android"),
        feedViewIdHints = setOf("spotlight", "opera_view", "spotlight_player", "story_player"),
        feedTextHints = setOf("Spotlight")
    );

    companion object {
        private val byPackage: Map<String, ReelApp> = buildMap {
            entries.forEach { app -> app.packages.forEach { put(it, app) } }
        }

        fun fromPackage(pkg: String?): ReelApp? = if (pkg == null) null else byPackage[pkg]
        fun fromId(id: String): ReelApp? = entries.find { it.id == id }
    }
}
