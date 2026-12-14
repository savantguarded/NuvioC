package com.nuvio.tv.data.remote.api

import com.nuvio.tv.data.remote.dto.trakt.TraktIdsDto
import com.nuvio.tv.data.remote.dto.trakt.TraktLastActivitiesResponseDto
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// [fork] Nuvio C round 84 ACTIVITY: the Trakt and TMDB calls the Activity page needs, in their own interfaces on the
// app's "trakt" and "tmdb" Retrofits, so official's TraktApi.kt / TmdbApi.kt stay untouched.

interface NuvioCActivityTraktApi {
    /** Every play (movies and episodes) with its exact time, newest first; one month per call via start_at / end_at. */
    @GET("sync/history")
    suspend fun history(
        @Header("Authorization") authorization: String,
        @Query("start_at") startAt: String? = null,
        @Query("end_at") endAt: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<NuvioCTraktPlayDto>>

    /** One show's or film's plays ("shows" / "movies" + its Trakt id), for the One show filter. */
    @GET("sync/history/{type}/{id}")
    suspend fun historyOf(
        @Header("Authorization") authorization: String,
        @Path("type") type: String,
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<List<NuvioCTraktPlayDto>>

    @GET("sync/last_activities")
    suspend fun lastActivities(@Header("Authorization") authorization: String): Response<TraktLastActivitiesResponseDto>

    /** Removes single plays by their history ids (a rewatch keeps its other plays). */
    @POST("sync/history/remove")
    suspend fun removePlays(
        @Header("Authorization") authorization: String,
        @Body body: NuvioCTraktRemovePlaysDto
    ): Response<Unit>
}

@JsonClass(generateAdapter = true)
data class NuvioCTraktPlayDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "watched_at") val watchedAt: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "movie") val movie: NuvioCTraktPlayMediaDto? = null,
    @Json(name = "show") val show: NuvioCTraktPlayMediaDto? = null,
    @Json(name = "episode") val episode: NuvioCTraktPlayEpisodeDto? = null
)

@JsonClass(generateAdapter = true)
data class NuvioCTraktPlayMediaDto(
    @Json(name = "title") val title: String? = null,
    @Json(name = "year") val year: Int? = null,
    @Json(name = "ids") val ids: TraktIdsDto? = null
)

@JsonClass(generateAdapter = true)
data class NuvioCTraktPlayEpisodeDto(
    @Json(name = "season") val season: Int? = null,
    @Json(name = "number") val number: Int? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "ids") val ids: TraktIdsDto? = null
)

@JsonClass(generateAdapter = true)
data class NuvioCTraktRemovePlaysDto(
    @Json(name = "ids") val ids: List<Long>
)

interface NuvioCActivityTmdbApi {
    /** A season: every episode's still, overview and runtime in one call. */
    @GET("tv/{tv_id}/season/{season_number}")
    suspend fun season(
        @Path("tv_id") tvId: Int,
        @Path("season_number") season: Int,
        @Query("api_key") apiKey: String
    ): Response<NuvioCTmdbActivitySeason>

    @GET("tv/{tv_id}")
    suspend fun show(@Path("tv_id") tvId: Int, @Query("api_key") apiKey: String): Response<NuvioCTmdbActivityShow>

    @GET("movie/{movie_id}")
    suspend fun movie(@Path("movie_id") movieId: Int, @Query("api_key") apiKey: String): Response<NuvioCTmdbActivityMovie>
}

@JsonClass(generateAdapter = true)
data class NuvioCTmdbActivitySeason(
    @Json(name = "episodes") val episodes: List<NuvioCTmdbActivityEpisode>? = null
)

@JsonClass(generateAdapter = true)
data class NuvioCTmdbActivityEpisode(
    @Json(name = "episode_number") val number: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "still_path") val still: String? = null,
    @Json(name = "runtime") val runtime: Int? = null
)

@JsonClass(generateAdapter = true)
data class NuvioCTmdbActivityShow(
    @Json(name = "name") val name: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "backdrop_path") val backdrop: String? = null,
    @Json(name = "number_of_seasons") val seasons: Int? = null,
    @Json(name = "episode_run_time") val runtimes: List<Int>? = null
)

@JsonClass(generateAdapter = true)
data class NuvioCTmdbActivityMovie(
    @Json(name = "title") val title: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "backdrop_path") val backdrop: String? = null,
    @Json(name = "runtime") val runtime: Int? = null,
    @Json(name = "release_date") val released: String? = null
)
