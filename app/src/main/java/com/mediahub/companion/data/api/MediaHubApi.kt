package com.mediahub.companion.data.api

import com.mediahub.companion.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.*
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

interface MediaHubService {

    @GET("api/capabilities")
    suspend fun getCapabilities(): CapabilitiesResponse

    // RD Explorer
    @GET("api/rd/browse")
    suspend fun browseRd(@Query("path") path: String): RdBrowseResponse

    @DELETE("api/rd/delete")
    suspend fun deleteRd(@Query("path") path: String): RdDeleteResponse

    @POST("api/downloads/rd")
    suspend fun startRdDownload(@Body req: RdDownloadRequest): Map<String, String>

    // TorBox Explorer
    @GET("api/tb/list")
    suspend fun listTb(@Query("kind") kind: String): TbListResponse

    @POST("api/tb/delete")
    suspend fun deleteTb(@Body req: TbDeleteRequest): GenericResponse

    @POST("api/downloads/tb")
    suspend fun startTbDownload(@Body req: TbDownloadRequest): Map<String, String>

    @POST("api/downloads/tb/all")
    suspend fun startTbAllDownload(@Body req: TbAllDownloadRequest): TbAllDownloadResponse

    // Add Torrent / Magnet
    @Multipart
    @POST("api/rd/add")
    suspend fun addRdMagnet(@Part("magnet") magnet: okhttp3.RequestBody): Map<String, String?>

    @Multipart
    @POST("api/tb/add")
    suspend fun addTbMagnet(@Part("magnet") magnet: okhttp3.RequestBody): Map<String, String?>

    @Multipart
    @POST("api/rd/add")
    suspend fun addRdTorrentFile(@Part file: MultipartBody.Part): Map<String, String?>

    @Multipart
    @POST("api/tb/add")
    suspend fun addTbTorrentFile(@Part file: MultipartBody.Part): Map<String, String?>

    // Jellyfin refresh-on-demand
    @POST("api/jellyfin/refresh")
    suspend fun refreshJellyfin(@Body req: JellyfinRefreshRequest): JellyfinRefreshResponse

    // Zurg TV Shows Allowlist
    @GET("api/zurg/tv-shows")
    suspend fun getZurgTvShows(@Query("source") source: String): ZurgTvShowsResponse

    @GET("api/zurg/available-shows")
    suspend fun getZurgAvailableShows(@Query("source") source: String): ZurgAvailableShowsResponse

    @POST("api/zurg/tv-shows")
    suspend fun addZurgTvShow(@Body req: ZurgTvShowRequest): ZurgTvShowMutationResponse

    @DELETE("api/zurg/tv-shows/{name}")
    suspend fun removeZurgTvShow(
        @Path("name") name: String,
        @Query("source") source: String
    ): ZurgTvShowMutationResponse

    // Downloads
    @GET("api/downloads")
    suspend fun getDownloads(): List<TransferItem>

    @DELETE("api/downloads/{id}")
    suspend fun deleteDownload(@Path("id") id: String): GenericResponse

    // Only valid while a download is active (downloading/pending/queued);
    // moves it to "cancelled" instead of removing it, so it can be restarted.
    @POST("api/downloads/{id}/cancel")
    suspend fun cancelDownload(@Path("id") id: String): GenericResponse

    // Only valid for a download that previously errored or was cancelled;
    // re-enqueues it with the exact same source/destination.
    @POST("api/downloads/{id}/restart")
    suspend fun restartDownload(@Path("id") id: String): GenericResponse

    @GET("api/subdirs")
    suspend fun getSubdirs(): List<String>

    // Media Library & Storage
    @GET("api/media/browse")
    suspend fun browseMedia(@Query("path") path: String): MediaBrowseResponse

    @DELETE("api/media/delete")
    suspend fun deleteMedia(@Query("path") path: String): GenericResponse

    @PATCH("api/media/rename")
    suspend fun renameMedia(@Body req: RenameRequest): GenericResponse

    @GET("api/media/diskinfo")
    suspend fun getDiskInfo(): DiskInfo
}

class MediaHubClient(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }
) {
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun getService(rawBaseUrl: String, apiKey: String): MediaHubService {
        val sanitized = sanitizeUrl(rawBaseUrl)
        
        val client = okHttpClient.newBuilder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("X-Api-Key", apiKey)
                    .build()
                chain.proceed(request)
            }
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(sanitized)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        return retrofit.create(MediaHubService::class.java)
    }

    suspend fun testConnection(rawBaseUrl: String, apiKey: String): Long {
        val start = System.currentTimeMillis()
        val service = getService(rawBaseUrl, apiKey)
        try {
            // First attempt with capabilities
            service.getCapabilities()
        } catch (e: Exception) {
            try {
                // Fallback for older servers
                service.getDiskInfo()
            } catch (inner: Exception) {
                // Re-throw the original or a more descriptive error if both fail
                throw inner
            }
        }
        return System.currentTimeMillis() - start
    }

    suspend fun addMagnet(baseUrl: String, apiKey: String, magnet: String, target: String): Boolean {
        val service = getService(baseUrl, apiKey)
        val body = magnet.toRequestBody("text/plain".toMediaType())
        if (target.lowercase() == "tb" || target.lowercase().contains("torbox")) {
            service.addTbMagnet(body)
        } else {
            service.addRdMagnet(body)
        }
        return true
    }

    suspend fun addTorrentFile(
        baseUrl: String, apiKey: String, fileBytes: ByteArray, filename: String, target: String
    ): Boolean {
        val service = getService(baseUrl, apiKey)
        val body = fileBytes.toRequestBody("application/x-bittorrent".toMediaType())
        val part = MultipartBody.Part.createFormData("file", filename, body)
        if (target.lowercase() == "tb" || target.lowercase().contains("torbox")) {
            service.addTbTorrentFile(part)
        } else {
            service.addRdTorrentFile(part)
        }
        return true
    }

    suspend fun getCapabilities(baseUrl: String, apiKey: String): CapabilitiesResponse {
        return getService(baseUrl, apiKey).getCapabilities()
    }

    suspend fun refreshJellyfin(baseUrl: String, apiKey: String, source: String, type: String): JellyfinRefreshResponse {
        return getService(baseUrl, apiKey).refreshJellyfin(JellyfinRefreshRequest(source, type))
    }

    suspend fun deleteRdItem(baseUrl: String, apiKey: String, path: String): RdDeleteResponse {
        return getService(baseUrl, apiKey).deleteRd(path)
    }

    suspend fun deleteTbItem(baseUrl: String, apiKey: String, kind: String, itemId: Long): GenericResponse {
        return getService(baseUrl, apiKey).deleteTb(TbDeleteRequest(kind = kind, itemId = itemId))
    }

    suspend fun getZurgTvShows(baseUrl: String, apiKey: String, source: String): List<String> {
        return getService(baseUrl, apiKey).getZurgTvShows(source).shows
    }

    suspend fun getZurgAvailableShows(baseUrl: String, apiKey: String, source: String): List<ZurgAvailableShowItem> {
        return getService(baseUrl, apiKey).getZurgAvailableShows(source).shows
    }

    suspend fun addZurgTvShow(baseUrl: String, apiKey: String, name: String, source: String): List<String> {
        return getService(baseUrl, apiKey).addZurgTvShow(ZurgTvShowRequest(name, source)).shows
    }

    suspend fun removeZurgTvShow(baseUrl: String, apiKey: String, name: String, source: String): List<String> {
        return getService(baseUrl, apiKey).removeZurgTvShow(name, source).shows
    }

    fun streamDownloads(rawBaseUrl: String, apiKey: String): Flow<List<TransferItem>> = flow {
        val sanitized = sanitizeUrl(rawBaseUrl)
        val request = Request.Builder()
            .url("${sanitized}api/downloads/events")
            .addHeader("X-Api-Key", apiKey)
            .build()

        while (coroutineContext.isActive) {
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        kotlinx.coroutines.delay(3000)
                        return@use
                    }
                    val reader = BufferedReader(InputStreamReader(response.body?.byteStream()))
                    var line: String? = null
                    while (coroutineContext.isActive && reader.readLine().also { line = it } != null) {
                        line?.let { l ->
                            if (l.startsWith("data:")) {
                                val jsonStr = l.removePrefix("data:").trim()
                                if (jsonStr.isNotEmpty()) {
                                    val list = json.decodeFromString<List<TransferItem>>(jsonStr)
                                    emit(list)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                kotlinx.coroutines.delay(3000)
            }
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        fun sanitizeUrl(url: String): String {
            var trimmed = url.trim()
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "http://$trimmed"
            }
            if (!trimmed.endsWith("/")) {
                trimmed = "$trimmed/"
            }
            return trimmed
        }
    }
}
