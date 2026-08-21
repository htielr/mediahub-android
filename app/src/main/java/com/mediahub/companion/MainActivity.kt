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
import com.mediahub.companion.ui.components.MagnetBottomSheet
import com.mediahub.companion.ui.components.ServerSwitchDialog
import com.mediahub.companion.ui.screens.*
import com.mediahub.companion.ui.theme.MediaHubTheme

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Transfers : Screen("transfers", "Transfers", Icons.Default.Download)
    object RealDebrid : Screen("rd", "Real-Debrid", Icons.Default.CloudDownload)
    object TorBox : Screen("tb", "TorBox", Icons.Default.Hub)
    object Library : Screen("lib", "Library", Icons.Default.VideoLibrary)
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

                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val items = listOf(
                    Screen.Transfers,
                    Screen.RealDebrid,
                    Screen.TorBox,
                    Screen.Library,
                    Screen.Servers
                )

                Scaffold(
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
                            .padding(innerPadding)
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
