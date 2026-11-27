package com.grayscroll.app.data.local

import androidx.room.Entity

/**
 * Daily aggregate reel count per app. No screen content, video IDs, or personal text is stored.
 */
@Entity(
    tableName = "daily_reel_counts",
    primaryKeys = ["date", "appId"]
)
data class DailyReelCountEntity(
    val date: String, // ISO-8601 YYYY-MM-DD
    val appId: String,
    val count: Int,
    val lastUpdatedMs: Long
)

data class DailyTotalRow(
    val date: String,
    val totalCount: Int
)
