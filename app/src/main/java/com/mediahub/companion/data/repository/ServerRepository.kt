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
                emptyList()
            }
        } else {
            emptyList()
        }
        _servers.value = list

        val activeId = prefs.getString("active_server_id", null)
        _activeServer.value = list.find { it.id == activeId } ?: list.find { it.isDefault } ?: list.firstOrNull()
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

    fun updateCapabilities(
        id: String,
        downloadsEnabled: Boolean = true,
        jellyfinRefreshEnabled: Boolean = false,
        zurgTvShowsEnabled: Boolean = false
    ) {
        val current = _servers.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index < 0) return
        val updated = current[index].copy(
            downloadsEnabled = downloadsEnabled,
            jellyfinRefreshEnabled = jellyfinRefreshEnabled,
            zurgTvShowsEnabled = zurgTvShowsEnabled
        )
        current[index] = updated
        persistList(current)
        if (_activeServer.value?.id == id) {
            _activeServer.value = updated
        }
    }

    private fun persistList(list: List<ServerProfile>) {
        _servers.value = list
        val encoded = json.encodeToString(list)
        prefs.edit().putString("server_profiles", encoded).apply()
    }
}
