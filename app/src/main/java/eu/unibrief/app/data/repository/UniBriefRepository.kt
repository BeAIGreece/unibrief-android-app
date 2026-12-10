package eu.unibrief.app.data.repository

import android.content.Context
import eu.unibrief.app.data.local.AppDatabase
import eu.unibrief.app.data.local.BookmarkEntity
import eu.unibrief.app.data.local.CachedArticleEntity
import eu.unibrief.app.data.local.FollowedFeedEntity
import eu.unibrief.app.data.model.Article
import eu.unibrief.app.data.model.Country
import eu.unibrief.app.data.model.DepartmentFeed
import eu.unibrief.app.data.model.University
import eu.unibrief.app.data.remote.ApiClient
import eu.unibrief.app.data.remote.RssParser
import eu.unibrief.app.data.remote.UniBriefApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Outcome of refreshing one followed feed. A failure never aborts other feeds. */
data class FeedRefreshResult(
    val feed: FollowedFeedEntity,
    val success: Boolean,
    val newArticleCount: Int = 0,
    val errorMessage: String? = null
)

class UniBriefRepository(context: Context) {

    private val apiService: UniBriefApiService = ApiClient.getService(context)
    private val database = AppDatabase.getInstance(context)
    private val bookmarkDao = database.bookmarkDao()
    private val followedFeedDao = database.followedFeedDao()
    private val cachedArticleDao = database.cachedArticleDao()

    // In-memory cache for API JSON files to speed up back-navigation
    private val countriesCache = mutableListOf<Country>()
    private val universitiesCache = mutableMapOf<String, List<University>>()
    private val departmentsCache = mutableMapOf<String, List<DepartmentFeed>>()

    fun getCountries(forceRefresh: Boolean = false): Flow<Result<List<Country>>> = flow {
        if (!forceRefresh && countriesCache.isNotEmpty()) {
            emit(Result.success(countriesCache))
            return@flow
        }
        try {
            val response = apiService.getCountries()
            if (response.isSuccessful && response.body() != null) {
                val countries = response.body()!!
                countriesCache.clear()
                countriesCache.addAll(countries)
                emit(Result.success(countries))
            } else {
                emit(Result.failure(Exception("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getUniversities(relativeFile: String, forceRefresh: Boolean = false): Flow<Result<List<University>>> = flow {
        val resolvedUrl = ApiClient.resolveUrl(relativeFile)
        if (!forceRefresh && universitiesCache.containsKey(resolvedUrl)) {
            emit(Result.success(universitiesCache[resolvedUrl]!!))
            return@flow
        }
        try {
            val response = apiService.getUniversities(resolvedUrl)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!
                universitiesCache[resolvedUrl] = list
                emit(Result.success(list))
            } else {
                emit(Result.failure(Exception("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getDepartmentFeeds(relativeFile: String, forceRefresh: Boolean = false): Flow<Result<List<DepartmentFeed>>> = flow {
        val resolvedUrl = ApiClient.resolveUrl(relativeFile)
        if (!forceRefresh && departmentsCache.containsKey(resolvedUrl)) {
            emit(Result.success(departmentsCache[resolvedUrl]!!))
            return@flow
        }
        try {
            val response = apiService.getDepartmentFeeds(resolvedUrl)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!
                departmentsCache[resolvedUrl] = list
                emit(Result.success(list))
            } else {
                emit(Result.failure(Exception("HTTP Error: ${response.code()}")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    fun getArticles(
        rssUrl: String,
        universityName: String? = null,
        departmentName: String? = null,
        departmentNameEn: String? = null
    ): Flow<Result<List<Article>>> = flow {
        try {
            val refreshed = fetchAndCacheFeed(
                rssUrl = rssUrl,
                universityName = universityName,
                departmentName = departmentName,
                departmentNameEn = departmentNameEn
            )
            emit(Result.success(refreshed.toArticles()))
        } catch (e: Exception) {
            // Offline / unreachable feed: fall back to whatever is cached for this feed.
            val cached = cachedArticleDao.getByRssUrlOnce(rssUrl)
            if (cached.isNotEmpty()) {
                emit(Result.success(cached.toArticles()))
            } else {
                emit(Result.failure(e))
            }
        }
    }.flowOn(Dispatchers.IO)

    fun getBookmarks(): Flow<List<Article>> {
        return bookmarkDao.getAllBookmarks().map { entities ->
            entities.map { it.toArticle() }
        }.flowOn(Dispatchers.IO)
    }

    fun isBookmarked(link: String): Flow<Boolean> {
        return bookmarkDao.isBookmarked(link).flowOn(Dispatchers.IO)
    }

    suspend fun toggleBookmark(article: Article, universityName: String? = null, departmentName: String? = null) {
        val isCurrentlyBookmarked = bookmarkDao.isBookmarked(article.link).first()
        if (isCurrentlyBookmarked) {
            bookmarkDao.deleteBookmark(article.link)
        } else {
            val entity = BookmarkEntity.fromArticle(article, universityName, departmentName)
            bookmarkDao.insertBookmark(entity)
        }
    }

    // ---------------------------------------------------------------------
    // Followed feeds + article cache + Home timeline (Phase 1)
    // ---------------------------------------------------------------------

    fun getFollowedFeeds(): Flow<List<FollowedFeedEntity>> {
        return followedFeedDao.getAll().flowOn(Dispatchers.IO)
    }

    fun isFollowed(rssUrl: String): Flow<Boolean> {
        return followedFeedDao.isFollowed(rssUrl).flowOn(Dispatchers.IO)
    }

    suspend fun followFeed(feed: DepartmentFeed, universityName: String) {
        val entity = FollowedFeedEntity.fromFeed(feed, universityName)
        followedFeedDao.insertFeed(entity)
        // If this feed was never fetched, populate the cache so Home has content (and works offline).
        if (followedFeedDao.getByRssUrl(feed.rssUrl)?.lastFetchedAt == 0L) {
            refreshFeed(feed.rssUrl)
        }
    }

    suspend fun followFeed(entity: FollowedFeedEntity) {
        followedFeedDao.insertFeed(entity)
        if (entity.lastFetchedAt == 0L) {
            refreshFeed(entity.rssUrl)
        }
    }

    suspend fun unfollowFeed(rssUrl: String) {
        followedFeedDao.deleteByRssUrl(rssUrl)
    }

    suspend fun toggleFollow(feed: DepartmentFeed, universityName: String) {
        if (followedFeedDao.getByRssUrl(feed.rssUrl) != null) {
            unfollowFeed(feed.rssUrl)
        } else {
            followFeed(feed, universityName)
        }
    }

    suspend fun getBookmarkEntitiesOnce(): List<BookmarkEntity> {
        return bookmarkDao.getAllBookmarksOnce()
    }

    suspend fun getFollowedFeedsOnce(): List<FollowedFeedEntity> {
        return followedFeedDao.getAllOnce()
    }

    /** Merges imported bookmarks/feeds (existing rows win on conflict) and primes the article cache. */
    suspend fun importData(bookmarks: List<BookmarkEntity>, feeds: List<FollowedFeedEntity>) {
        if (bookmarks.isNotEmpty()) {
            bookmarkDao.insertBookmarks(bookmarks)
        }
        if (feeds.isNotEmpty()) {
            followedFeedDao.insertFeeds(feeds)
        }
        feeds.forEach { feed ->
            if (followedFeedDao.getByRssUrl(feed.rssUrl)?.lastFetchedAt == 0L) {
                refreshFeed(feed.rssUrl)
            }
        }
    }

    /** Merged reverse-chronological timeline of cached articles from followed feeds. */
    fun getTimeline(): Flow<List<Article>> {
        return combine(
            cachedArticleDao.getTimeline(),
            bookmarkDao.getAllBookmarks()
        ) { cached, bookmarks ->
            val bookmarkLinks = bookmarks.map { it.link }.toSet()
            cached.map { it.toArticle(isBookmarked = it.link in bookmarkLinks) }
        }.flowOn(Dispatchers.IO)
    }

    fun getUnreadCount(): Flow<Int> {
        return cachedArticleDao.getUnreadCount().flowOn(Dispatchers.IO)
    }

    /** Search cached article titles/descriptions across followed feeds. */
    fun searchCachedArticles(query: String): Flow<List<Article>> {
        return getTimeline().map { articles ->
            articles.filter { TimelineLogic.matchesQuery(it, query) }
        }
    }

    suspend fun getArticleByLink(link: String): Article? {
        val cached = cachedArticleDao.getByLink(link) ?: return null
        val bookmarked = bookmarkDao.isBookmarked(link).first()
        return cached.toArticle(isBookmarked = bookmarked)
    }

    suspend fun setArticleRead(link: String, isRead: Boolean) {
        cachedArticleDao.setRead(link, isRead)
    }

    suspend fun markAllRead() {
        cachedArticleDao.markAllFollowedRead()
    }

    /**
     * Refreshes every followed feed. Individual failures are recorded on the
     * feed row (per-feed error card) and never abort the remaining feeds.
     */
    suspend fun refreshFollowedFeeds(): List<FeedRefreshResult> {
        return followedFeedDao.getAllOnce().map { feed ->
            refreshFeed(feed)
        }
    }

    suspend fun refreshFeed(rssUrl: String): FeedRefreshResult? {
        val feed = followedFeedDao.getByRssUrl(rssUrl) ?: return null
        return refreshFeed(feed)
    }

    suspend fun refreshFeed(feed: FollowedFeedEntity): FeedRefreshResult {
        return try {
            val existingLinks = cachedArticleDao.getByRssUrlOnce(feed.rssUrl).map { it.link }.toSet()
            val articles = fetchAndCacheFeed(
                rssUrl = feed.rssUrl,
                universityName = feed.universityName,
                departmentName = feed.departmentName,
                departmentNameEn = feed.nameEn
            )
            val newCount = articles.count { it.link !in existingLinks }
            FeedRefreshResult(feed = feed, success = true, newArticleCount = newCount)
        } catch (e: Exception) {
            followedFeedDao.updateFetchState(
                rssUrl = feed.rssUrl,
                timestamp = feed.lastFetchedAt,
                error = e.localizedMessage ?: e.javaClass.simpleName
            )
            FeedRefreshResult(
                feed = feed,
                success = false,
                errorMessage = e.localizedMessage ?: e.javaClass.simpleName
            )
        }
    }

    /**
     * Fetches and parses one feed, merging into the article cache while
     * preserving read state. Returns the merged cache rows for the feed.
     * Throws on network/HTTP failure so callers can fall back to cache.
     */
    private suspend fun fetchAndCacheFeed(
        rssUrl: String,
        universityName: String?,
        departmentName: String?,
        departmentNameEn: String?
    ): List<CachedArticleEntity> {
        val response = apiService.getRawFeed(rssUrl)
        if (!response.isSuccessful || response.body() == null) {
            throw Exception("Failed to fetch RSS feed (${response.code()})")
        }

        val inputStream = response.body()!!.byteStream()
        val rawArticles = RssParser.parse(inputStream, departmentName)
        val now = System.currentTimeMillis()

        val existingByLink = cachedArticleDao.getByRssUrlOnce(rssUrl).associateBy { it.link }
        val merged = TimelineLogic.mergeFreshWithCache(
            fresh = rawArticles,
            existingByLink = existingByLink,
            rssUrl = rssUrl,
            universityName = universityName,
            departmentName = departmentName,
            now = now
        ).map { entity ->
            entity.copy(
                departmentNameEn = departmentNameEn ?: entity.departmentNameEn,
                // Preserve metadata already known from a followed-feed row.
                universityName = entity.universityName,
                departmentName = entity.departmentName
            )
        }

        if (merged.isNotEmpty()) {
            cachedArticleDao.insertArticles(merged)
        }
        // Only followed feeds have a row to stamp; browsing an unfollowed feed still caches articles.
        if (followedFeedDao.getByRssUrl(rssUrl) != null) {
            followedFeedDao.updateFetchState(rssUrl, now, null)
        }
        return merged
    }

    private suspend fun List<CachedArticleEntity>.toArticles(): List<Article> {
        return newsArticleList(this)
    }

    private suspend fun newsArticleList(entities: List<CachedArticleEntity>): List<Article> {
        val bookmarkLinks = try {
            bookmarkDao.getAllBookmarksOnce().map { it.link }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
        return entities.map { it.toArticle(isBookmarked = it.link in bookmarkLinks) }
    }
}
