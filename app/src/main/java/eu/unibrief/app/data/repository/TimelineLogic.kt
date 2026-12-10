package eu.unibrief.app.data.repository

import eu.unibrief.app.data.local.CachedArticleEntity
import eu.unibrief.app.data.model.Article

/**
 * Pure cache/timeline logic, extracted from the repository so it can be
 * unit-tested on the JVM without Android or Room.
 */
object TimelineLogic {

    /** De-duplicates by article link (the cache primary key) and sorts newest first. */
    fun dedupeAndSort(articles: List<Article>): List<Article> {
        return articles.distinctBy { it.link }.sortedByDescending { it.pubDate }
    }

    /**
     * Merges freshly parsed articles with the existing cache rows for a feed.
     * Read state and first-seen timestamps of already-known articles are
     * preserved so a refresh never resurrects read articles as unread.
     */
    fun mergeFreshWithCache(
        fresh: List<Article>,
        existingByLink: Map<String, CachedArticleEntity>,
        rssUrl: String,
        universityName: String?,
        departmentName: String?,
        now: Long
    ): List<CachedArticleEntity> {
        return dedupeAndSort(fresh).map { article ->
            val existing = existingByLink[article.link]
            CachedArticleEntity(
                link = article.link,
                title = article.title,
                description = article.description,
                pubDate = article.pubDate,
                formattedDate = article.formattedDate,
                imageUrl = article.imageUrl,
                feedTitle = article.feedTitle,
                rssUrl = rssUrl,
                universityName = universityName ?: article.universityName ?: existing?.universityName,
                departmentName = departmentName ?: article.departmentName ?: existing?.departmentName,
                departmentNameEn = article.departmentNameEn ?: existing?.departmentNameEn,
                isRead = existing?.isRead ?: article.isRead,
                firstSeenAt = existing?.firstSeenAt ?: now,
                lastSeenAt = now
            )
        }
    }

    /** Keeps only articles that belong to a followed feed. */
    fun filterFollowed(articles: List<Article>, followedRssUrls: Set<String>): List<Article> {
        return articles.filter { article ->
            val rssUrl = article.rssUrl
            rssUrl != null && rssUrl in followedRssUrls
        }
    }

    fun matchesQuery(article: Article, query: String): Boolean {
        if (query.isBlank()) return true
        return article.title.contains(query, ignoreCase = true) ||
            article.description.contains(query, ignoreCase = true)
    }

    fun unreadCount(articles: List<Article>): Int = articles.count { !it.isRead }
}
