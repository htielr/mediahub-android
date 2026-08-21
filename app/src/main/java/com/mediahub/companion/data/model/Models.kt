package com.mediahub.companion.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ServerProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val apiKey: String = "",
    val isDefault: Boolean = false
)

@Serializable
data class TransferItem(
    val id: String,
    val name: String = "",
    val source: String = "",
    val dest: String = "",
    val status: String = "pending", // pending, downloading, completed, error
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
data class RenameRequest(
    val path: String,
    @SerialName("new_name") val newName: String
)

@Serializable
data class GenericResponse(
    val ok: Boolean = true,
    val detail: String? = null
)
