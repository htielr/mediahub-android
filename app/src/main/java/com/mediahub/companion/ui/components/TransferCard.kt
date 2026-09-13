package com.mediahub.companion.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediahub.companion.data.model.TransferItem

// Mirrors the sort order used by the web dashboard so both surfaces agree on
// what "top of the queue" means: active/needs-attention items first, quiet
// terminal states last.
val TRANSFER_STATUS_ORDER = mapOf(
    "downloading" to 0, "pending" to 1, "queued" to 2,
    "error" to 3, "cancelled" to 4, "completed" to 5
)

@Composable
fun TransferCard(
    item: TransferItem,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    onRestart: () -> Unit
) {
    val isDownloading = item.status == "downloading"
    val isCompleted = item.status == "completed"
    val isError = item.status == "error"
    val isQueued = item.status == "queued"
    val isCancelled = item.status == "cancelled"
    val isActive = isDownloading || item.status == "pending" || isQueued
    val isRestartable = isError || isCancelled
    // Only downloading/completed items have a meaningful byte progress to
    // show; pending/queued haven't started and error/cancelled progress is
    // stale, so the bar is hidden for those (same rule as the web UI).
    val showProgress = isDownloading || isCompleted

    val statusColor = when {
        isDownloading -> Color(0xFF38BDF8)
        isCompleted -> Color(0xFF10B981)
        isError -> Color(0xFFF43F5E)
        isQueued || isCancelled -> Color(0xFF94A3B8)
        else -> Color(0xFFF59E0B)
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Source, Status & Delete button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = item.source.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.15f),
                        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(statusColor.copy(alpha = 0.4f)))
                    ) {
                        Text(
                            text = item.status.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (isActive) {
                        IconButton(onClick = onCancel, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = if (isQueued) "Remove from queue" else "Cancel download",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (isRestartable) {
                        IconButton(onClick = onRestart, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Restart download",
                                tint = statusColor.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp),
                        enabled = !isActive
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isActive) "Cancel it first" else "Remove",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isActive) 0.3f else 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // File Name & Path
            Text(
                text = item.name.ifBlank { "Unnamed transfer" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (item.dest.isNotBlank()) {
                Text(
                    text = "↳ ${item.dest}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress Bar & Size Info
            if (isError) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.error ?: "Unknown server error",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else if (showProgress) {
                LinearProgressIndicator(
                    progress = { item.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatBytes(item.downloaded)} / ${formatBytes(item.size)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${item.progress}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            } else {
                Text(
                    text = when {
                        isQueued -> "Waiting for a download slot to free up"
                        isCancelled -> "Cancelled"
                        else -> "Waiting to start"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var idx = 0
    while (value >= 1024 && idx < units.size - 1) {
        value /= 1024
        idx++
    }
    return String.format("%.1f %s", value, units[idx])
}
