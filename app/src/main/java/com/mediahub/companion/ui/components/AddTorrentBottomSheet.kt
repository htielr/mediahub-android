package com.mediahub.companion.ui.components

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediahub.companion.data.api.MediaHubClient
import com.mediahub.companion.data.model.ServerProfile
import kotlinx.coroutines.launch

/**
 * Deliberate in-app add: paste a magnet link OR pick a .torrent file, choose
 * the target server and provider. Complements MagnetBottomSheet (which only
 * fires from the OS intercepting a tapped magnet link, and can never supply
 * a .torrent file).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTorrentBottomSheet(
    servers: List<ServerProfile>,
    activeServer: ServerProfile?,
    client: MediaHubClient,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedServer by remember { mutableStateOf(activeServer ?: servers.firstOrNull()) }
    var selectedProvider by remember { mutableStateOf("rd") } // "rd" or "tb"
    var magnetText by remember { mutableStateOf("") }
    var fileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val resolver = context.contentResolver
        val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        } ?: uri.lastPathSegment ?: "upload.torrent"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes != null) {
            fileBytes = bytes
            fileName = name
            magnetText = ""
        } else {
            errorMessage = "Couldn't read that file"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Add Torrent",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = magnetText,
                onValueChange = {
                    magnetText = it
                    if (it.isNotBlank()) {
                        fileBytes = null
                        fileName = null
                    }
                },
                label = { Text("Magnet link") },
                placeholder = { Text("magnet:?xt=urn:btih:...") },
                singleLine = true,
                enabled = fileBytes == null,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "OR",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (fileName != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null)
                        Text(
                            text = fileName!!,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { fileBytes = null; fileName = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Clear, contentDescription = "Remove file", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/x-bittorrent")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick a .torrent file")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "TARGET MEDIAHUB SERVER",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (servers.isEmpty()) {
                Text(
                    text = "No servers configured. Please add a server in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    servers.take(3).forEach { server ->
                        val isSelected = selectedServer?.id == server.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedServer = server },
                            label = { Text(server.name, maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "DEBRID PROVIDER",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedCard(
                    onClick = { selectedProvider = "rd" },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (selectedProvider == "rd")
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else Color.Transparent
                    ),
                    border = if (selectedProvider == "rd")
                        CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary))
                    else CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = Color(0xFF38BDF8))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Real-Debrid", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedCard(
                    onClick = { selectedProvider = "tb" },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (selectedProvider == "tb")
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else Color.Transparent
                    ),
                    border = if (selectedProvider == "tb")
                        CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFA855F7)))
                    else CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Hub, contentDescription = null, tint = Color(0xFFA855F7))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("TorBox", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val server = selectedServer
                    if (server == null) {
                        errorMessage = "Please select or configure a target server first."
                        return@Button
                    }
                    val bytes = fileBytes
                    val name = fileName
                    val magnet = magnetText.trim()
                    if (bytes == null && magnet.isBlank()) {
                        errorMessage = "Paste a magnet link or pick a .torrent file."
                        return@Button
                    }
                    isSubmitting = true
                    errorMessage = null
                    scope.launch {
                        try {
                            if (bytes != null) {
                                client.addTorrentFile(server.baseUrl, server.apiKey, bytes, name ?: "upload.torrent", selectedProvider)
                            } else {
                                client.addMagnet(server.baseUrl, server.apiKey, magnet, selectedProvider)
                            }
                            isSubmitting = false
                            onSuccess()
                        } catch (e: Exception) {
                            isSubmitting = false
                            errorMessage = e.message ?: "Failed to send torrent to server"
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = !isSubmitting && selectedServer != null
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sending…")
                } else {
                    Text(
                        text = "Send to ${if (selectedProvider == "rd") "Real-Debrid" else "TorBox"}",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
