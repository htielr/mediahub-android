package com.mediahub.companion

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.repository.ServerRepository
import com.mediahub.companion.ui.components.AddTorrentBottomSheet
import com.mediahub.companion.ui.components.MagnetBottomSheet
import com.mediahub.companion.ui.components.ServerSwitchDialog
import com.mediahub.companion.ui.screens.*
import com.mediahub.companion.ui.theme.MediaHubTheme

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Transfers : Screen("transfers", "Transfers", Icons.Default.Download)
    object RealDebrid : Screen("rd", "Real-Debrid", Icons.Default.CloudDownload)
    object TorBox : Screen("tb", "TorBox", Icons.Default.Hub)
    object Library : Screen("lib", "Library", Icons.Default.VideoLibrary)
    object GemRefresh : Screen("gem", "Gem Refresh", Icons.Default.AutoFixHigh)
    object ZurgShows : Screen("zurg_shows", "TV Shows", Icons.Default.LiveTv)
    object Servers : Screen("servers", "Servers", Icons.Default.Dns)
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: ServerRepository
    private val client = MediaHubClient()
    private var pendingMagnetState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = ServerRepository(applicationContext)

        handleIntent(intent)

        setContent {
            MediaHubTheme {
                val servers by repository.servers.collectAsState()
                val activeServer by repository.activeServer.collectAsState()
                val pendingMagnet by pendingMagnetState

                var showServerSwitchDialog by remember { mutableStateOf(false) }
                var showAddTorrentSheet by remember { mutableStateOf(false) }

                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                // A server we haven't connected to yet defaults to full-featured
                // (downloadsEnabled = true) until its real capabilities are known.
                val downloadsEnabled = activeServer?.downloadsEnabled != false
                val jellyfinRefreshEnabled = activeServer?.jellyfinRefreshEnabled == true
                val zurgTvShowsEnabled = activeServer?.zurgTvShowsEnabled == true

                val items = buildList {
                    if (downloadsEnabled) add(Screen.Transfers)
                    add(Screen.RealDebrid)
                    add(Screen.TorBox)
                    if (downloadsEnabled) add(Screen.Library)
                    if (jellyfinRefreshEnabled) add(Screen.GemRefresh)
                    if (zurgTvShowsEnabled) add(Screen.ZurgShows)
                    add(Screen.Servers)
                }

                // Learn/refresh this server's capabilities as soon as it becomes active,
                // rather than only when the user happens to visit the Servers screen.
                LaunchedEffect(activeServer?.id) {
                    val server = activeServer ?: return@LaunchedEffect
                    try {
                        val caps = client.getCapabilities(server.baseUrl, server.apiKey)
                        repository.updateCapabilities(server.id, caps.downloads, caps.jellyfinRefresh, caps.zurgTvShows)
                    } catch (_: Exception) {
                        // Server unreachable right now - keep whatever was last known
                    }
                }

                // If the active server no longer has local downloads, bounce off a
                // tab that just disappeared from the bottom bar.
                LaunchedEffect(downloadsEnabled, currentRoute) {
                    if (!downloadsEnabled && (currentRoute == Screen.Transfers.route || currentRoute == Screen.Library.route)) {
                        navController.navigate(Screen.RealDebrid.route) {
                            popUpTo(Screen.RealDebrid.route) { inclusive = true }
                        }
                    }
                }

                Scaffold(
                    floatingActionButton = {
                        // ServersScreen has its own "Add Server" FAB in this same corner -
                        // adding a torrent doesn't apply there anyway, so stay out of its way.
                        if (servers.isNotEmpty() && currentRoute != Screen.Servers.route) {
                            FloatingActionButton(onClick = { showAddTorrentSheet = true }) {
                                Icon(Icons.Default.Add, contentDescription = "Add Torrent")
                            }
                        }
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            items.forEach { screen ->
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.title) },
                                    selected = currentRoute == screen.route,
                                    onClick = {
                                        if (currentRoute != screen.route) {
                                            navController.navigate(screen.route) {
                                                popUpTo(Screen.Transfers.route) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Transfers.route,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(Screen.Transfers.route) {
                                DownloadsScreen(activeServer = activeServer, client = client)
                            }
                            composable(Screen.RealDebrid.route) {
                                RealDebridScreen(
                                    activeServer = activeServer,
                                    client = client,
                                    onNavigateToTransfers = { navController.navigate(Screen.Transfers.route) }
                                )
                            }
                            composable(Screen.TorBox.route) {
                                TorBoxScreen(
                                    activeServer = activeServer,
                                    client = client,
                                    onNavigateToTransfers = { navController.navigate(Screen.Transfers.route) }
                                )
                            }
                            composable(Screen.Library.route) {
                                LibraryScreen(activeServer = activeServer, client = client)
                            }
                            composable(Screen.GemRefresh.route) {
                                GemRefreshScreen(activeServer = activeServer, client = client)
                            }
                            composable(Screen.ZurgShows.route) {
                                ZurgTvShowsScreen(activeServer = activeServer, client = client)
                            }
                            composable(Screen.Servers.route) {
                                ServersScreen(repository = repository, client = client)
                            }
                        }

                        // Magnet Bottom Sheet if opened via magnet link intent
                        if (pendingMagnet != null) {
                            MagnetBottomSheet(
                                magnetUri = pendingMagnet!!,
                                servers = servers,
                                activeServer = activeServer,
                                client = client,
                                onDismiss = { pendingMagnetState.value = null },
                                onSuccess = {
                                    pendingMagnetState.value = null
                                    Toast.makeText(this@MainActivity, "Uploaded successfully to server!", Toast.LENGTH_LONG).show()
                                    navController.navigate(Screen.Transfers.route)
                                }
                            )
                        }

                        // Deliberate in-app add (magnet paste or .torrent file)
                        if (showAddTorrentSheet) {
                            AddTorrentBottomSheet(
                                servers = servers,
                                activeServer = activeServer,
                                client = client,
                                onDismiss = { showAddTorrentSheet = false },
                                onSuccess = {
                                    showAddTorrentSheet = false
                                    Toast.makeText(this@MainActivity, "Sent to server!", Toast.LENGTH_LONG).show()
                                    if (downloadsEnabled) navController.navigate(Screen.Transfers.route)
                                }
                            )
                        }

                        // Server Switcher Dialog
                        if (showServerSwitchDialog) {
                            ServerSwitchDialog(
                                servers = servers,
                                activeServer = activeServer,
                                onSelect = { repository.setActiveServer(it) },
                                onAddNew = { navController.navigate(Screen.Servers.route) },
                                onDismiss = { showServerSwitchDialog = false }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val data: Uri? = intent.data

        if (Intent.ACTION_VIEW == action && data != null && data.scheme == "magnet") {
            pendingMagnetState.value = data.toString()
        } else if (Intent.ACTION_SEND == action && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank() && text.trim().startsWith("magnet:?")) {
                pendingMagnetState.value = text.trim()
            }
        }
    }
}
