package com.mediahub.companion.ui.screens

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
import com.mediahub.companion.data.model.ServerProfile
import com.mediahub.companion.data.repository.ServerRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(
    repository: ServerRepository,
    client: MediaHubClient
) {
    val scope = rememberCoroutineScope()
    val servers by repository.servers.collectAsState()
    val activeServer by repository.activeServer.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<ServerProfile?>(null) }
    var latencyMap by remember { mutableStateOf<Map<String, Long?>>(emptyMap()) }
    var errorMap by remember { mutableStateOf<Map<String, String?>>(emptyMap()) }
    var testingMap by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }

    var inputName by remember { mutableStateOf("") }
    var inputUrl by remember { mutableStateOf("") }
    var inputApiKey by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MediaHub Servers") },
                actions = {
                    IconButton(onClick = {
                        inputName = ""
                        inputUrl = ""
                        inputApiKey = ""
                        editingServer = null
                        showAddDialog = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Server")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    inputName = ""
                    inputUrl = ""
                    inputApiKey = ""
                    editingServer = null
                    showAddDialog = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Server")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(servers, key = { it.id }) { server ->
                val isActive = server.id == activeServer?.id
                val latency = latencyMap[server.id]
                val pingError = errorMap[server.id]
                val isTesting = testingMap[server.id] == true

                OutlinedCard(
                    onClick = { repository.setActiveServer(server) },
                    shape = RoundedCornerShape(18.dp),
                    border = if (isActive)
                        CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary))
                    else CardDefaults.outlinedCardBorder(),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (isActive)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = server.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        editingServer = server
                                        inputName = server.name
                                        inputUrl = server.baseUrl
                                        inputApiKey = server.apiKey
                                        showAddDialog = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                if (servers.size > 1) {
                                    IconButton(
                                        onClick = { repository.deleteServer(server.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = server.baseUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Capabilities badges
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (server.downloadsEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = "Downloads",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (server.jellyfinRefreshEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = "Jellyfin Refresh",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (server.zurgTvShowsEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        text = "TV Allowlist",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Test latency row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            when {
                                latency != null && latency >= 0 -> {
                                    Text(
                                        text = "⚡ Latency: ${latency}ms (Online)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                latency != null && latency < 0 -> {
                                    Column {
                                        Text(
                                            text = "❌ Offline / Error",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (pingError != null) {
                                            val readableError = when {
                                                pingError.contains("SSL", ignoreCase = true) -> "SSL Error (Check HTTPS)"
                                                pingError.contains("timeout", ignoreCase = true) -> "Connection Timeout"
                                                pingError.contains("401") || pingError.contains("403") -> "Invalid API Key"
                                                pingError.contains("Unable to resolve host") -> "Host Not Found"
                                                pingError.contains("Failed to connect") -> "Server Unreachable"
                                                else -> pingError
                                            }
                                            Text(
                                                text = readableError,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 200.dp)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Text(
                                        text = "Ready to connect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    testingMap = testingMap + (server.id to true)
                                    scope.launch {
                                        try {
                                            val ping = client.testConnection(server.baseUrl, server.apiKey)
                                            latencyMap = latencyMap + (server.id to ping)
                                            errorMap = errorMap + (server.id to null)
                                            try {
                                                val caps = client.getCapabilities(server.baseUrl, server.apiKey)
                                                repository.updateCapabilities(
                                                    server.id,
                                                    caps.downloads,
                                                    caps.jellyfinRefresh,
                                                    caps.zurgTvShows
                                                )
                                            } catch (_: Exception) {
                                                // Older/unreachable server without /api/capabilities - leave as-is
                                            }
                                        } catch (e: Exception) {
                                            latencyMap = latencyMap + (server.id to -1L)
                                            errorMap = errorMap + (server.id to (e.message ?: "Unknown Error"))
                                        } finally {
                                            testingMap = testingMap + (server.id to false)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                enabled = !isTesting
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Test Ping", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Server Dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingServer != null) "Edit Server" else "Add MediaHub Server") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Server Nickname") },
                        placeholder = { Text("e.g. Home NAS / Remote VPS") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = inputUrl,
                        onValueChange = { inputUrl = it },
                        label = { Text("Base URL / IP & Port") },
                        placeholder = { Text("e.g. http://192.168.1.100:8088") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = inputApiKey,
                        onValueChange = { inputApiKey = it },
                        label = { Text("API Key (X-Api-Key)") },
                        placeholder = { Text("Enter your server API key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputUrl.isNotBlank()) {
                            val saved = repository.saveServer(
                                name = inputName,
                                url = inputUrl,
                                apiKey = inputApiKey,
                                id = editingServer?.id
                            )
                            showAddDialog = false
                            scope.launch {
                                try {
                                    val caps = client.getCapabilities(saved.baseUrl, saved.apiKey)
                                    repository.updateCapabilities(
                                        saved.id,
                                        caps.downloads,
                                        caps.jellyfinRefresh,
                                        caps.zurgTvShows
                                    )
                                } catch (_: Exception) {
                                    // Can't reach it yet - "Test Ping" will pick capabilities up later
                                }
                            }
                        }
                    }
                ) {
                    Text("Save Server")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
