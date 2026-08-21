package com.mediahub.companion.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.mediahub.companion.data.model.ServerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class ServerRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("mediahub_servers", Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val _servers = MutableStateFlow<List<ServerProfile>>(emptyList())
    val servers: StateFlow<List<ServerProfile>> = _servers.asStateFlow()

    private val _activeServer = MutableStateFlow<ServerProfile?>(null)
    val activeServer: StateFlow<ServerProfile?> = _activeServer.asStateFlow()

    init {
        loadServers()
    }

    private fun loadServers() {
        val raw = prefs.getString("server_profiles", null)
        val list: List<ServerProfile> = if (!raw.isNullOrBlank()) {
            try {
                json.decodeFromString(raw)
            } catch (e: Exception) {
                defaultProfiles()
            }
        } else {
            defaultProfiles()
        }
        _servers.value = list

        val activeId = prefs.getString("active_server_id", null)
        _activeServer.value = list.find { it.id == activeId } ?: list.find { it.isDefault } ?: list.firstOrNull()
    }

    private fun defaultProfiles(): List<ServerProfile> {
        return listOf(
            ServerProfile(
                id = UUID.randomUUID().toString(),
                name = "Home Media Server",
                baseUrl = "https://mediahub.hp.346092.xyz",
                apiKey = "mh_d5f9e2b1c8a490e6372d1f50a9b8c7d6",
                isDefault = true
            )
        )
    }

    fun saveServer(name: String, url: String, apiKey: String, id: String? = null): ServerProfile {
        val current = _servers.value.toMutableList()
        val targetId = id ?: UUID.randomUUID().toString()
        val isFirst = current.isEmpty()

        val existingIndex = current.indexOfFirst { it.id == targetId }
        val newProfile = ServerProfile(
            id = targetId,
            name = name.trim().ifBlank { "MediaHub Server" },
            baseUrl = url.trim(),
            apiKey = apiKey.trim(),
            isDefault = if (existingIndex >= 0) current[existingIndex].isDefault else isFirst
        )

        if (existingIndex >= 0) {
            current[existingIndex] = newProfile
        } else {
            current.add(newProfile)
        }

        persistList(current)
        if (_activeServer.value?.id == targetId || _activeServer.value == null) {
            setActiveServer(newProfile)
        }
        return newProfile
    }

    fun deleteServer(id: String) {
        val current = _servers.value.filterNot { it.id == id }
        persistList(current)
        if (_activeServer.value?.id == id) {
            val next = current.find { it.isDefault } ?: current.firstOrNull()
            setActiveServer(next)
        }
    }

    fun setActiveServer(server: ServerProfile?) {
        _activeServer.value = server
        prefs.edit().putString("active_server_id", server?.id).apply()
    }

    private fun persistList(list: List<ServerProfile>) {
        _servers.value = list
        val encoded = json.encodeToString(list)
        prefs.edit().putString("server_profiles", encoded).apply()
    }
}
