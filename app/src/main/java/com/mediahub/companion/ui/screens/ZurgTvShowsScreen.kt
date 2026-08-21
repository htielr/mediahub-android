package com.mediahub.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.unit.sp
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.model.ServerProfile
import com.mediahub.companion.data.model.ZurgAvailableShowItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZurgTvShowsScreen(
    activeServer: ServerProfile?,
    client: MediaHubClient
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var shows by remember { mutableStateOf<List<String>>(emptyList()) }
    var availableShows by remember { mutableStateOf<List<ZurgAvailableShowItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isAdding by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    var newShowInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteShow by remember { mutableStateOf<String?>(null) }
    var showSuggestions by remember { mutableStateOf(false) }

    fun loadData() {
        if (activeServer == null) return
        isLoading = true
        scope.launch {
            try {
                val showsList = client.getZurgTvShows(activeServer.baseUrl, activeServer.apiKey)
                shows = showsList
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Failed to load TV shows: ${e.message}")
            } finally {
                isLoading = false
            }

            try {
                val avail = client.getZurgAvailableShows(activeServer.baseUrl, activeServer.apiKey)
                availableShows = avail
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(activeServer) {
        loadData()
    }

    val filteredShows = remember(shows, searchQuery) {
        if (searchQuery.isBlank()) shows
        else shows.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    val matchingAvailableShows = remember(availableShows, newShowInput, shows) {
        if (newShowInput.isBlank()) emptyList()
        else {
            val lowerInput = newShowInput.lowercase().trim()
            val existingSet = shows.map { it.lowercase() }.toSet()
            availableShows.filter {
                !existingSet.contains(it.title.lowercase()) &&
                (it.title.lowercase().contains(lowerInput) || it.raw.lowercase().contains(lowerInput))
            }.take(6)
        }
    }

    fun addShow(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank() || activeServer == null) return
        isAdding = true
        scope.launch {
            try {
                val updated = client.addZurgTvShow(activeServer.baseUrl, activeServer.apiKey, trimmed)
                shows = updated
                newShowInput = ""
                showSuggestions = false
                snackbarHostState.showSnackbar("\"$trimmed\" added to Zurg allowlist")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Failed to add show: ${e.message}")
            } finally {
                isAdding = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TV Show Allowlist", style = MaterialTheme.typography.titleMedium)
                        if (activeServer != null) {
                            Text(
                                text = activeServer.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { loadData() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header Info Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Zurg TV Allowlist",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Shows listed here route into Jellyfin's RD Shows library. Adding a show automatically triggers Jellyfin to scan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Add Show Section
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newShowInput,
                            onValueChange = {
                                newShowInput = it
                                showSuggestions = it.isNotBlank()
                            },
                            placeholder = { Text("Add show title…") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            trailingIcon = if (newShowInput.isNotEmpty()) {
                                {
                                    IconButton(onClick = { newShowInput = ""; showSuggestions = false }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else null
                        )

                        Button(
                            onClick = { addShow(newShowInput) },
                            enabled = newShowInput.isNotBlank() && !isAdding,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (isAdding) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                    }

                    // Suggestions from detected available torrents
                    AnimatedVisibility(visible = showSuggestions && matchingAvailableShows.isNotEmpty()) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Text(
                                text = "SUGGESTIONS FROM RD SHOWS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(matchingAvailableShows) { item ->
                                    SuggestionChip(
                                        onClick = {
                                            newShowInput = item.title
                                            showSuggestions = false
                                        },
                                        label = {
                                            Text(
                                                text = item.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        icon = {
                                            Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search / Filter in allowlist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter allowlist…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "${shows.size} shows",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (filteredShows.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching shows found" else "No shows in allowlist yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredShows, key = { it }) { show ->
                            OutlinedCard(
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tv,
                                        contentDescription = null,
                                        tint = Color(0xFF6366F1),
                                        modifier = Modifier.size(22.dp)
                                    )

                                    Text(
                                        text = show,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    IconButton(
                                        onClick = { pendingDeleteShow = show }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove show",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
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

    // Delete confirmation dialog
    if (pendingDeleteShow != null && activeServer != null) {
        val show = pendingDeleteShow!!
        AlertDialog(
            onDismissRequest = { if (!isDeleting) pendingDeleteShow = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Remove from Allowlist?") },
            text = {
                Text("Remove \"$show\" from Zurg's TV show allowlist?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isDeleting = true
                            try {
                                val updated = client.removeZurgTvShow(activeServer.baseUrl, activeServer.apiKey, show)
                                shows = updated
                                snackbarHostState.showSnackbar("Removed \"$show\" from allowlist")
                                pendingDeleteShow = null
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("Failed to remove: ${e.message}")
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
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteShow = null },
                    enabled = !isDeleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
