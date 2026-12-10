package eu.unibrief.app.data.remote

import eu.unibrief.app.data.model.Country
import eu.unibrief.app.data.model.DepartmentFeed
import eu.unibrief.app.data.model.University
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Url

interface UniBriefApiService {

    @GET("countries.json")
    suspend fun getCountries(): Response<List<Country>>

    @GET
    suspend fun getUniversities(@Url url: String): Response<List<University>>

    @GET
    suspend fun getDepartmentFeeds(@Url url: String): Response<List<DepartmentFeed>>

    @GET
    suspend fun getRawFeed(@Url url: String): Response<ResponseBody>
}
