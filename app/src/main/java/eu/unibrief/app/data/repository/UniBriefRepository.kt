package eu.unibrief.app.data.repository

import android.content.Context
import eu.unibrief.app.data.local.AppDatabase
import eu.unibrief.app.data.local.BookmarkEntity
import eu.unibrief.app.data.model.Article
import eu.unibrief.app.data.model.Country
import eu.unibrief.app.data.model.DepartmentFeed
import eu.unibrief.app.data.model.University
import eu.unibrief.app.data.remote.ApiClient
import eu.unibrief.app.data.remote.RssParser
import eu.unibrief.app.data.remote.UniBriefApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class UniBriefRepository(context: Context) {

    private val apiService: UniBriefApiService = ApiClient.getService(context)
    private val bookmarkDao = AppDatabase.getInstance(context).bookmarkDao()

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
        departmentName: String? = null
    ): Flow<Result<List<Article>>> = flow {
        try {
            val response = apiService.getRawFeed(rssUrl)
            if (response.isSuccessful && response.body() != null) {
                val inputStream = response.body()!!.byteStream()
                val rawArticles = RssParser.parse(inputStream, departmentName)

                // Attach university & department name metadata
                val bookmarks = bookmarkDao.getAllBookmarks().first().map { it.link }.toSet()
                val updatedArticles = rawArticles.map { article ->
                    article.copy(
                        universityName = universityName,
                        departmentName = departmentName,
                        isBookmarked = bookmarks.contains(article.link)
                    )
                }

                emit(Result.success(updatedArticles))
            } else {
                emit(Result.failure(Exception("Failed to fetch RSS feed (${response.code()})")))
            }
        } catch (e: Exception) {
            emit(Result.failure(e))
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
}
