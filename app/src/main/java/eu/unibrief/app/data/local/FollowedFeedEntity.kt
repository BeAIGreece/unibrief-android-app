package eu.unibrief.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import eu.unibrief.app.data.model.DepartmentFeed

@Entity(tableName = "followed_feeds")
data class FollowedFeedEntity(
    @PrimaryKey val rssUrl: String,
    val universityName: String,
    val departmentName: String,
    val name: String,
    val nameEn: String?,
    val type: String,
    val followedAt: Long = System.currentTimeMillis(),
    val lastFetchedAt: Long = 0L,
    val lastFetchError: String? = null
) {
    fun displayName(preferEnglish: Boolean): String {
        return if (preferEnglish && !nameEn.isNullOrBlank()) nameEn else name
    }

    fun secondaryName(preferEnglish: Boolean): String? {
        val primary = displayName(preferEnglish)
        val secondary = if (preferEnglish) name else nameEn
        return secondary?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }
    }

    companion object {
        fun fromFeed(feed: DepartmentFeed, universityName: String): FollowedFeedEntity {
            return FollowedFeedEntity(
                rssUrl = feed.rssUrl,
                universityName = universityName,
                departmentName = feed.name,
                name = feed.name,
                nameEn = feed.nameEn,
                type = feed.type
            )
        }
    }
}
