package eu.unibrief.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowedFeedDao {
    @Query("SELECT * FROM followed_feeds ORDER BY universityName ASC, departmentName ASC")
    fun getAll(): Flow<List<FollowedFeedEntity>>

    @Query("SELECT * FROM followed_feeds ORDER BY universityName ASC, departmentName ASC")
    suspend fun getAllOnce(): List<FollowedFeedEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM followed_feeds WHERE rssUrl = :rssUrl)")
    fun isFollowed(rssUrl: String): Flow<Boolean>

    @Query("SELECT * FROM followed_feeds WHERE rssUrl = :rssUrl")
    suspend fun getByRssUrl(rssUrl: String): FollowedFeedEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFeed(feed: FollowedFeedEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFeeds(feeds: List<FollowedFeedEntity>)

    @Query("DELETE FROM followed_feeds WHERE rssUrl = :rssUrl")
    suspend fun deleteByRssUrl(rssUrl: String)

    @Query("UPDATE followed_feeds SET lastFetchedAt = :timestamp, lastFetchError = :error WHERE rssUrl = :rssUrl")
    suspend fun updateFetchState(rssUrl: String, timestamp: Long, error: String?)
}
