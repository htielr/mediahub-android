package com.mediahub.companion.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.model.ServerProfile
import com.mediahub.companion.data.model.TransferItem
import com.mediahub.companion.ui.components.TRANSFER_STATUS_ORDER
import com.mediahub.companion.ui.components.TransferCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    activeServer: ServerProfile?,
    client: MediaHubClient
) {
    val scope = rememberCoroutineScope()
    var transfers by remember { mutableStateOf<List<TransferItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun refreshTransfers() {
        if (activeServer == null) return
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val list = client.getService(activeServer.baseUrl, activeServer.apiKey).getDownloads()
                transfers = list.sortedBy { TRANSFER_STATUS_ORDER[it.status] ?: 9 }
                isLoading = false
            } catch (e: Exception) {
                isLoading = false
                errorMessage = e.message ?: "Failed to load transfers"
            }
        }
    }

    LaunchedEffect(activeServer) {
        if (activeServer != null) {
            client.streamDownloads(activeServer.baseUrl, activeServer.apiKey)
                .collect { list ->
                    transfers = list.sortedBy { TRANSFER_STATUS_ORDER[it.status] ?: 9 }
                }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transfer Queue") },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val toDelete = transfers.filter { it.status == "completed" || it.status == "error" }
                            if (activeServer != null) {
                                toDelete.forEach { item ->
                                    try {
                                        client.getService(activeServer.baseUrl, activeServer.apiKey).deleteDownload(item.id)
                                    } catch (_: Exception) {}
                                }
                                refreshTransfers()
                            }
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = "Clear Finished"
                        )
                    }
                    IconButton(onClick = { refreshTransfers() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeServer == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No server selected. Please configure a server in the Servers tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (isLoading && transfers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (transfers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DownloadDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No Active Transfers",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Queue is currently clear on ${activeServer.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(transfers, key = { it.id }) { item ->
                        TransferCard(
                            item = item,
                            onDelete = {
                                scope.launch {
                                    try {
                                        client.getService(activeServer.baseUrl, activeServer.apiKey).deleteDownload(item.id)
                                        refreshTransfers()
                                    } catch (_: Exception) {}
                                }
                            },
                            onCancel = {
                                scope.launch {
                                    // No manual refresh needed -- the SSE stream above
                                    // pushes the resulting status change within ~1s.
                                    try {
                                        client.getService(activeServer.baseUrl, activeServer.apiKey).cancelDownload(item.id)
                                    } catch (_: Exception) {}
                                }
                            },
                            onRestart = {
                                scope.launch {
                                    try {
                                        client.getService(activeServer.baseUrl, activeServer.apiKey).restartDownload(item.id)
                                    } catch (_: Exception) {}
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
