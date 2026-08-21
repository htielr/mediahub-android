package com.mediahub.companion.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.model.ServerProfile
import kotlinx.coroutines.launch

private val sourceOptions = listOf("rd" to "Real-Debrid", "tb" to "TorBox", "all" to "Both")
private val scopeOptions = listOf("movies" to "Movies", "shows" to "Shows", "all" to "Both")

/**
 * Mirrors media-refresh-bot's Telegram /refresh command: restarts the TorBox
 * mount if needed, targeted-refreshes the matching Jellyfin libraries, and
 * falls back to a full scan if a mismatch is detected. Only shown for servers
 * that report jellyfin_refresh capability (gem today).
 */
@Composable
fun JellyfinRefreshCard(
    activeServer: ServerProfile,
    client: MediaHubClient,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    var source by remember { mutableStateOf("all") }
    var type by remember { mutableStateOf("all") }
    var isRefreshing by remember { mutableStateOf(false) }

    OutlinedCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Refresh Jellyfin on ${activeServer.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Text("SOURCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sourceOptions.forEach { (value, label) ->
                    FilterChip(selected = source == value, onClick = { source = value }, label = { Text(label) })
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("SCOPE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                scopeOptions.forEach { (value, label) ->
                    FilterChip(selected = type == value, onClick = { type = value }, label = { Text(label) })
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    isRefreshing = true
                    scope.launch {
                        try {
                            val result = client.refreshJellyfin(activeServer.baseUrl, activeServer.apiKey, source, type)
                            val parts = mutableListOf("Refreshed ${result.matched.size} librar${if (result.matched.size == 1) "y" else "ies"}")
                            if (result.missed.isNotEmpty()) parts += "no match: ${result.missed.joinToString()}"
                            if (result.mismatchFallback) parts += "ran full scan (mismatch detected)"
                            if (result.warnings.isNotEmpty()) parts += result.warnings
                            snackbarHostState.showSnackbar(parts.joinToString(" · "))
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar(e.message ?: "Refresh failed")
                        } finally {
                            isRefreshing = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                enabled = !isRefreshing
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refreshing…")
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refresh Now")
                }
            }
        }
    }
}
