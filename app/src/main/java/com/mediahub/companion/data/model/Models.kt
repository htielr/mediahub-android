package com.mediahub.companion.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ServerProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val isDefault: Boolean = false,
    // Learned from GET /api/capabilities the first time we connect; defaulted
    // so existing saved profiles (from before this existed) keep working as
    // full-featured servers until re-tested.
    val downloadsEnabled: Boolean = true,
    val jellyfinRefreshEnabled: Boolean = false,
    val zurgTvShowsEnabled: Boolean = false
)

@Serializable
data class CapabilitiesResponse(
    val downloads: Boolean = true,
    @SerialName("jellyfin_refresh") val jellyfinRefresh: Boolean = false,
    @SerialName("zurg_tv_shows") val zurgTvShows: Boolean = false
)

@Serializable
data class ZurgTvShowsResponse(
    val shows: List<String> = emptyList()
)

@Serializable
data class ZurgAvailableShowItem(
    val raw: String,
    val title: String
)

@Serializable
data class ZurgAvailableShowsResponse(
    val shows: List<ZurgAvailableShowItem> = emptyList()
)

@Serializable
data class ZurgTvShowRequest(
    val name: String,
    val source: String = "rd"
)

@Serializable
data class ZurgTvShowMutationResponse(
    val ok: Boolean = true,
    val shows: List<String> = emptyList()
)

@Serializable
data class RdDeleteResponse(
    val ok: Boolean = true,
    @SerialName("deleted_id") val deletedId: String? = null
)

@Serializable
data class TbDeleteRequest(
    val kind: String = "torrents",
    @SerialName("item_id") val itemId: Long
)

@Serializable
data class JellyfinRefreshRequest(
    val source: String = "all", // rd, tb, all
    val type: String = "all"    // movies, shows, all
)

@Serializable
data class JellyfinRefreshResponse(
    val matched: List<String> = emptyList(),
    val missed: List<String> = emptyList(),
    @SerialName("mismatch_fallback") val mismatchFallback: Boolean = false,
    val warnings: List<String> = emptyList()
)

@Serializable
data class TransferItem(
    val id: String,
    val name: String = "",
    val source: String = "",
    val dest: String = "",
    val status: String = "pending", // pending, queued, downloading, completed, error, cancelled
    val progress: Int = 0,
    val size: Long = 0L,
    val downloaded: Long = 0L,
    val error: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null
)

@Serializable
data class RdBrowseResponse(
    val path: String = "",
    val items: List<RdItem> = emptyList()
)

@Serializable
data class RdItem(
    val name: String,
    val type: String, // dir, file
    val size: Long = 0L,
    val path: String
)

@Serializable
data class TbListResponse(
    val data: List<TbItem> = emptyList()
)

@Serializable
data class TbItem(
    val id: Long,
    val name: String? = null,
    val hash: String? = null,
    val size: Long = 0L,
    @SerialName("download_state") val downloadState: String? = null,
    val status: String? = null,
    val files: List<TbFile> = emptyList()
)

@Serializable
data class TbFile(
    val id: Long,
    val name: String? = null,
    @SerialName("short_name") val shortName: String? = null,
    val size: Long = 0L
) {
    val displayName: String get() = name ?: shortName ?: "file_$id"
}

@Serializable
data class MediaBrowseResponse(
    val path: String = "",
    val items: List<MediaItem> = emptyList()
)

@Serializable
data class MediaItem(
    val name: String,
    val type: String, // dir, file
    val size: Long = 0L,
    val mtime: Long = 0L,
    val path: String
)

@Serializable
data class DiskInfo(
    val total: Long = 0L,
    val used: Long = 0L,
    val free: Long = 0L
) {
    val usedPercent: Int
        get() = if (total > 0) ((used.toDouble() / total.toDouble()) * 100).toInt() else 0
}

@Serializable
data class RdDownloadRequest(
    @SerialName("src_path") val srcPath: String,
    @SerialName("dst_subdir") val dstSubdir: String = "",
    val filename: String? = null
)

@Serializable
data class TbDownloadRequest(
    val kind: String = "torrents",
    @SerialName("item_id") val itemId: Long,
    @SerialName("file_id") val fileId: Long,
    val filename: String,
    @SerialName("dst_subdir") val dstSubdir: String = ""
)

@Serializable
data class TbFileRef(
    val id: Long,
    val name: String
)

@Serializable
data class TbAllDownloadRequest(
    val kind: String = "torrents",
    @SerialName("item_id") val itemId: Long,
    @SerialName("item_name") val itemName: String,
    val files: List<TbFileRef>,
    @SerialName("dst_subdir") val dstSubdir: String = ""
)

@Serializable
data class TbAllDownloadResponse(
    val ids: List<String> = emptyList(),
    // Files already present on disk from an earlier download of this series
    // are skipped server-side rather than re-fetched; surfaced here so the
    // UI can tell the user why fewer downloads started than files selected.
    val skipped: List<String> = emptyList()
)

@Serializable
data class RenameRequest(
    val path: String,
    @SerialName("new_name") val newName: String
)

@Serializable
data class GenericResponse(
    val ok: Boolean = true,
    val detail: String? = null
)
