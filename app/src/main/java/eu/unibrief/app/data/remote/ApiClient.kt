package eu.unibrief.app.data.remote

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

object ApiClient {
    const val BASE_URL = "https://api-rss-feeds.unibrief.eu/"

    @Volatile
    private var apiService: UniBriefApiService? = null

    fun getService(context: Context): UniBriefApiService {
        return apiService ?: synchronized(this) {
            apiService ?: createService(context).also { apiService = it }
        }
    }

    private fun createService(context: Context): UniBriefApiService {
        val cacheDir = File(context.cacheDir, "http_cache")
        val cache = Cache(cacheDir, 50 * 1024 * 1024) // 50MB HTTP cache

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        }

        val okHttpClient = OkHttpClient.Builder()
            .cache(cache)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "UniBrief-Android-App/1.0 (European University RSS Reader)")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(UniBriefApiService::class.java)
    }

    /**
     * Resolves a relative file path against the BASE_URL.
     * e.g. "gr.json" -> "https://api-rss-feeds.unibrief.eu/gr.json"
     * e.g. "gr/DUTH.json" -> "https://api-rss-feeds.unibrief.eu/gr/DUTH.json"
     */
    fun resolveUrl(relativeFile: String): String {
        return if (relativeFile.startsWith("http://") || relativeFile.startsWith("https://")) {
            relativeFile
        } else {
            val baseUri = URI.create(BASE_URL)
            baseUri.resolve(relativeFile).toString()
        }
    }
}
