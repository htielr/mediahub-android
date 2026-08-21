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
import com.mediahub.companion.data.model.*
import com.mediahub.companion.ui.components.formatBytes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TorBoxScreen(
    activeServer: ServerProfile?,
    client: MediaHubClient,
    onNavigateToTransfers: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedKind by remember { mutableStateOf("torrents") } // torrents, usenet, webdl
    var items by remember { mutableStateOf<List<TbItem>>(emptyList()) }
    var expandedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<TbItem?>(null) }
    var isDeleting by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val downloadsEnabled = activeServer?.downloadsEnabled != false

    fun loadKind(kind: String) {
        if (activeServer == null) return
        selectedKind = kind
        isLoading = true
        scope.launch {
            try {
                val resp = client.getService(activeServer.baseUrl, activeServer.apiKey).listTb(kind)
                items = resp.data
                isLoading = false
            } catch (e: Exception) {
                isLoading = false
            }
        }
    }

    LaunchedEffect(activeServer, selectedKind) {
        loadKind(selectedKind)
    }

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { (it.name ?: it.hash ?: "").contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TorBox Explorer") },
                actions = {
                    IconButton(onClick = { loadKind(selectedKind) }) {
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
            // Category Tabs
            item {
                PrimaryTabRow(
                    selectedTabIndex = when (selectedKind) {
                        "usenet" -> 1
                        "webdl" -> 2
                        else -> 0
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    divider = {}
                ) {
                    Tab(
                        selected = selectedKind == "torrents",
                        onClick = { loadKind("torrents") },
                        text = { Text("Torrents", style = MaterialTheme.typography.labelLarge) }
                    )
                    Tab(
                        selected = selectedKind == "usenet",
                        onClick = { loadKind("usenet") },
                        text = { Text("Usenet", style = MaterialTheme.typography.labelLarge) }
                    )
                    Tab(
                        selected = selectedKind == "webdl",
                        onClick = { loadKind("webdl") },
                        text = { Text("Web DL", style = MaterialTheme.typography.labelLarge) }
                    )
                }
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
                        placeholder = { Text("Filter TorBox items…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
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

            item { Spacer(modifier = Modifier.height(4.dp)) }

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
                            text = if (searchQuery.isNotEmpty()) "No matching items found" else "No items in this category",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val isExpanded = expandedIds.contains(item.id)
                    val files = item.files
                    val state = item.downloadState ?: item.status ?: "ready"

                    OutlinedCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            expandedIds = if (isExpanded) expandedIds - item.id else expandedIds + item.id
                                        }
                                ) {
                                    Text(
                                        text = item.name ?: item.hash ?: "Item ${item.id}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = formatBytes(item.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = state.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFA855F7),
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${files.size} files",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (files.isNotEmpty() && downloadsEnabled) {
                                        FilledTonalButton(
                                            onClick = {
                                                if (activeServer != null) {
                                                    scope.launch {
                                                        try {
                                                            client.getService(activeServer.baseUrl, activeServer.apiKey).startTbAllDownload(
                                                                TbAllDownloadRequest(
                                                                    kind = selectedKind,
                                                                    itemId = item.id,
                                                                    itemName = item.name ?: "item_${item.id}",
                                                                    files = files.map { TbFileRef(it.id, it.displayName) }
                                                                )
                                                            )
                                                            onNavigateToTransfers()
                                                        } catch (_: Exception) {}
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Get All", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    IconButton(
                                        onClick = { pendingDeleteItem = item },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete from TorBox",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (isExpanded && files.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                                Spacer(modifier = Modifier.height(10.dp))

                                files.forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatBytes(file.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        if (downloadsEnabled) {
                                            IconButton(
                                                onClick = {
                                                    if (activeServer != null) {
                                                        scope.launch {
                                                            try {
                                                                client.getService(activeServer.baseUrl, activeServer.apiKey).startTbDownload(
                                                                    TbDownloadRequest(
                                                                        kind = selectedKind,
                                                                        itemId = item.id,
                                                                        fileId = file.id,
                                                                        filename = file.displayName
                                                                    )
                                                                )
                                                                onNavigateToTransfers()
                                                            } catch (_: Exception) {}
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = "Download File",
                                                    tint = Color(0xFFA855F7).copy(alpha = 0.8f),
                                                    modifier = Modifier.size(20.dp)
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
        }
    }

    // Delete Confirmation Dialog
    if (pendingDeleteItem != null && activeServer != null) {
        val item = pendingDeleteItem!!
        val displayName = item.name ?: item.hash ?: "Item ${item.id}"
        AlertDialog(
            onDismissRequest = { if (!isDeleting) pendingDeleteItem = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete from TorBox?") },
            text = {
                Text("Are you sure you want to delete \"$displayName\" from TorBox?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isDeleting = true
                            try {
                                client.deleteTbItem(activeServer.baseUrl, activeServer.apiKey, selectedKind, item.id)
                                snackbarHostState.showSnackbar("Deleted \"$displayName\" from TorBox")
                                pendingDeleteItem = null
                                loadKind(selectedKind)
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
