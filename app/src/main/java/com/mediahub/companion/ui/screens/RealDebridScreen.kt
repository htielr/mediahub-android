package com.mediahub.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.model.RdDownloadRequest
import com.mediahub.companion.data.model.RdItem
import com.mediahub.companion.data.model.ServerProfile
import com.mediahub.companion.ui.components.JellyfinRefreshCard
import com.mediahub.companion.ui.components.formatBytes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun RealDebridScreen(
    activeServer: ServerProfile?,
    client: MediaHubClient
) {
    val scope = rememberCoroutineScope()
    var currentPath by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<RdItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pendingDownloadItem by remember { mutableStateOf<RdItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<RdItem?>(null) }
    var isDeleting by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val downloadsEnabled = activeServer?.downloadsEnabled != false

    fun loadPath(path: String) {
        if (activeServer == null) return
        currentPath = path
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val resp = client.getService(activeServer.baseUrl, activeServer.apiKey).browseRd(path)
                items = resp.items
                isLoading = false
            } catch (e: Exception) {
                isLoading = false
                errorMessage = e.message ?: "Failed to load directory"
            }
        }
    }

    LaunchedEffect(activeServer) {
        loadPath("")
    }

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Real-Debrid Explorer") },
                navigationIcon = {
                    if (currentPath.isNotEmpty()) {
                        IconButton(onClick = {
                            val parent = if (currentPath.contains("/")) {
                                currentPath.substringBeforeLast("/")
                            } else ""
                            loadPath(parent)
                        }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { loadPath(currentPath) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Breadcrumb path display
            if (currentPath.isNotEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                            Text(
                                text = "/$currentPath",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            // Search Bar (Sticky)
            stickyHeader {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter items in folder…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            if (isLoading && items.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filteredItems.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching items found" else "Empty directory",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredItems) { item ->
                    val isDir = item.type == "dir"
                    OutlinedCard(
                        onClick = {
                            if (isDir) {
                                loadPath(item.path)
                            } else if (downloadsEnabled) {
                                pendingDownloadItem = item
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = (if (isDir) Color(0xFFF59E0B) else Color(0xFF38BDF8)).copy(alpha = 0.1f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDir) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                        contentDescription = null,
                                        tint = if (isDir) Color(0xFFF59E0B) else Color(0xFF38BDF8),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isDir) "Directory" else formatBytes(item.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (downloadsEnabled && !isDir) {
                                    IconButton(
                                        onClick = { pendingDownloadItem = item },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Download to Server",
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                if (currentPath.isNotEmpty()) {
                                    IconButton(
                                        onClick = { pendingDeleteItem = item },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete from Real-Debrid",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Download Confirmation Dialog
    if (pendingDownloadItem != null && activeServer != null) {
        val item = pendingDownloadItem!!
        AlertDialog(
            onDismissRequest = { pendingDownloadItem = null },
            title = { Text("Download to Server") },
            text = {
                Text("Queue \"${item.name}\" for background download on ${activeServer.name}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                client.getService(activeServer.baseUrl, activeServer.apiKey).startRdDownload(
                                    RdDownloadRequest(
                                        srcPath = item.path,
                                        dstSubdir = "",
                                        filename = item.name
                                    )
                                )
                                pendingDownloadItem = null
                                // Stay on this screen instead of yanking the user to the
                                // Transfers tab -- disruptive when queuing several items
                                // back to back. A toast is enough to confirm it started.
                                snackbarHostState.showSnackbar("Download started: ${item.name}")
                            } catch (e: Exception) {
                                pendingDownloadItem = null
                                snackbarHostState.showSnackbar("Failed to start download: ${e.message}")
                            }
                        }
                    }
                ) {
                    Text("Start Download")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDownloadItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (pendingDeleteItem != null && activeServer != null) {
        val item = pendingDeleteItem!!
        AlertDialog(
            onDismissRequest = { if (!isDeleting) pendingDeleteItem = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete from Real-Debrid?") },
            text = {
                Text("Are you sure you want to delete \"${item.name}\"? This will remove the matching torrent from your Real-Debrid account.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isDeleting = true
                            try {
                                client.deleteRdItem(activeServer.baseUrl, activeServer.apiKey, item.path)
                                snackbarHostState.showSnackbar("Deleted \"${item.name}\" from Real-Debrid")
                                pendingDeleteItem = null
                                loadPath(currentPath)
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("Delete failed: ${e.message}")
                            } finally {
                                isDeleting = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    enabled = !isDeleting
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onError, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteItem = null },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
