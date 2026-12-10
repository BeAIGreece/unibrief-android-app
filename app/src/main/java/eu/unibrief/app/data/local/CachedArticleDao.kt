package eu.unibrief.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedArticleDao {
    @Query(
        "SELECT a.* FROM cached_articles a " +
            "INNER JOIN followed_feeds f ON a.rssUrl = f.rssUrl " +
            "ORDER BY a.pubDate DESC"
    )
    fun getTimeline(): Flow<List<CachedArticleEntity>>

    @Query(
        "SELECT a.* FROM cached_articles a " +
            "INNER JOIN followed_feeds f ON a.rssUrl = f.rssUrl " +
            "ORDER BY a.pubDate DESC"
    )
    suspend fun getTimelineOnce(): List<CachedArticleEntity>

    @Query(
        "SELECT a.* FROM cached_articles a " +
            "INNER JOIN followed_feeds f ON a.rssUrl = f.rssUrl " +
            "ORDER BY a.pubDate DESC LIMIT :limit"
    )
    suspend fun getTimelineOnce(limit: Int): List<CachedArticleEntity>

    @Query("SELECT * FROM cached_articles WHERE rssUrl = :rssUrl ORDER BY pubDate DESC")
    fun getByRssUrl(rssUrl: String): Flow<List<CachedArticleEntity>>

    @Query("SELECT * FROM cached_articles WHERE rssUrl = :rssUrl ORDER BY pubDate DESC")
    suspend fun getByRssUrlOnce(rssUrl: String): List<CachedArticleEntity>

    @Query("SELECT * FROM cached_articles WHERE link = :link")
    suspend fun getByLink(link: String): CachedArticleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<CachedArticleEntity>)

    @Query(
        "SELECT COUNT(*) FROM cached_articles a " +
            "INNER JOIN followed_feeds f ON a.rssUrl = f.rssUrl " +
            "WHERE a.isRead = 0"
    )
    fun getUnreadCount(): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM cached_articles a " +
            "INNER JOIN followed_feeds f ON a.rssUrl = f.rssUrl " +
            "WHERE a.isRead = 0"
    )
    suspend fun getUnreadCountOnce(): Int

    @Query("UPDATE cached_articles SET isRead = :isRead WHERE link = :link")
    suspend fun setRead(link: String, isRead: Boolean)

    @Query("UPDATE cached_articles SET isRead = 1 WHERE rssUrl IN (SELECT rssUrl FROM followed_feeds)")
    suspend fun markAllFollowedRead()
}
