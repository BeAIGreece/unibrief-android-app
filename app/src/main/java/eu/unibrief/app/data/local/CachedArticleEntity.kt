package eu.unibrief.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import eu.unibrief.app.data.model.Article

@Entity(tableName = "cached_articles")
data class CachedArticleEntity(
    @PrimaryKey val link: String,
    val title: String,
    val description: String,
    val pubDate: Long,
    val formattedDate: String,
    val imageUrl: String?,
    val feedTitle: String?,
    val rssUrl: String,
    val universityName: String?,
    val departmentName: String?,
    val departmentNameEn: String?,
    val isRead: Boolean = false,
    val firstSeenAt: Long = System.currentTimeMillis(),
    val lastSeenAt: Long = System.currentTimeMillis()
) {
    fun toArticle(isBookmarked: Boolean = false): Article = Article(
        link = link,
        title = title,
        description = description,
        pubDate = pubDate,
        formattedDate = formattedDate,
        imageUrl = imageUrl,
        feedTitle = feedTitle,
        universityName = universityName,
        departmentName = departmentName,
        isBookmarked = isBookmarked,
        isRead = isRead,
        rssUrl = rssUrl,
        departmentNameEn = departmentNameEn
    )

    companion object {
        fun fromArticle(
            article: Article,
            rssUrl: String,
            universityName: String? = null,
            departmentName: String? = null,
            now: Long = System.currentTimeMillis()
        ): CachedArticleEntity {
            return CachedArticleEntity(
                link = article.link,
                title = article.title,
                description = article.description,
                pubDate = article.pubDate,
                formattedDate = article.formattedDate,
                imageUrl = article.imageUrl,
                feedTitle = article.feedTitle,
                rssUrl = rssUrl,
                universityName = universityName ?: article.universityName,
                departmentName = departmentName ?: article.departmentName,
                departmentNameEn = article.departmentNameEn,
                isRead = article.isRead,
                firstSeenAt = now,
                lastSeenAt = now
            )
        }
    }
}
