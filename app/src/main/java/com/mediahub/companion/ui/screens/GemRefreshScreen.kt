package com.mediahub.companion.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.model.ServerProfile
import com.mediahub.companion.ui.components.JellyfinRefreshCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GemRefreshScreen(
    activeServer: ServerProfile?,
    client: MediaHubClient
) {
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gem Media Refresh") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeServer != null) {
                JellyfinRefreshCard(
                    activeServer = activeServer,
                    client = client,
                    snackbarHostState = snackbarHostState
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text("No active server selected")
                }
            }
        }
    }
}
