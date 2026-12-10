package eu.unibrief.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import eu.unibrief.app.data.model.Article

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val link: String,
    val title: String,
    val description: String,
    val pubDate: Long,
    val formattedDate: String,
    val imageUrl: String?,
    val feedTitle: String?,
    val universityName: String?,
    val departmentName: String?,
    val bookmarkedAt: Long = System.currentTimeMillis()
) {
    fun toArticle(): Article = Article(
        link = link,
        title = title,
        description = description,
        pubDate = pubDate,
        formattedDate = formattedDate,
        imageUrl = imageUrl,
        feedTitle = feedTitle,
        universityName = universityName,
        departmentName = departmentName,
        isBookmarked = true
    )

    companion object {
        fun fromArticle(article: Article, universityName: String? = null, departmentName: String? = null): BookmarkEntity {
            return BookmarkEntity(
                link = article.link,
                title = article.title,
                description = article.description,
                pubDate = article.pubDate,
                formattedDate = article.formattedDate,
                imageUrl = article.imageUrl,
                feedTitle = article.feedTitle,
                universityName = universityName ?: article.universityName,
                departmentName = departmentName ?: article.departmentName
            )
        }
    }
}
