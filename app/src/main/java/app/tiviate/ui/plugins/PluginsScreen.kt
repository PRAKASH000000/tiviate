package app.tiviate.ui.plugins

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.tiviate.plugins.PluginInitializer
import app.tiviate.plugins.RepoPluginInfo
import app.tiviate.ui.LocalGraph
import app.tiviate.ui.LocalNavigator
import app.tiviate.ui.Screen
import app.tiviate.ui.components.ActionButton
import app.tiviate.ui.components.TvTextField
import app.tiviate.ui.theme.Tokens
import kotlinx.coroutines.launch

@Composable
fun PluginsScreen(
    onPlayResolvedStream: (title: String, streamUrl: String, headers: Map<String, String>) -> Unit
) {
    val graph = LocalGraph.current
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var repoUrl by remember { mutableStateOf("") }
    var availablePlugins by remember { mutableStateOf<List<RepoPluginInfo>>(emptyList()) }
    var statusText by remember { mutableStateOf("Loaded plugins: ${PluginInitializer.manager.getLoadedApis().size}") }
    var isLoading by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CloudStream (.cs3) Plugins", style = MaterialTheme.typography.headlineMedium, color = Tokens.Text)
            if (PluginInitializer.manager.getLoadedApis().isNotEmpty()) {
                ActionButton(
                    "Sync & Open TV Guide",
                    {
                        scope.launch {
                            statusText = "Syncing plugin channels to TV Guide..."
                            val existing = graph.db.playlists().all().firstOrNull { it.url == "cs3://plugins" }
                            val id = existing?.id ?: graph.playlists.addM3uUrl(
                                name = "CloudStream Plugins",
                                url = "cs3://plugins",
                                epgUrl = null,
                                userAgent = null
                            )
                            graph.settings.update { it.copy(activePlaylistId = id) }
                            nav.push(Screen.Syncing(id))
                        }
                    },
                    primary = true
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                TvTextField(
                    "Paste repo.json URL",
                    repoUrl,
                    { repoUrl = it },
                    hint = "https://.../repo.json"
                )
            }
            ActionButton(
                if (isLoading) "Loading..." else "Load Repo",
                {
                    if (isLoading || repoUrl.isBlank()) return@ActionButton
                    scope.launch {
                        isLoading = true
                        statusText = "Fetching repo..."
                        runCatching { PluginInitializer.manager.fetchRepoPlugins(repoUrl.trim()) }
                            .onSuccess {
                                availablePlugins = it
                                statusText = "Found ${it.size} plugins"
                            }
                            .onFailure { statusText = "Repo error: ${it.message}" }
                        isLoading = false
                    }
                },
                primary = true
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(statusText, style = MaterialTheme.typography.bodyMedium, color = Tokens.TextSecondary)
        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availablePlugins) { plugin ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Tokens.Surface, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plugin.name, style = MaterialTheme.typography.titleMedium, color = Tokens.Text)
                        Text(
                            "v${plugin.version} • ${plugin.tvTypes.joinToString()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Tokens.TextSecondary
                        )
                    }
                    ActionButton(
                        "Install",
                        {
                            scope.launch {
                                statusText = "Installing ${plugin.name}..."
                                PluginInitializer.manager.installAndLoadPlugin(plugin)
                                    .onSuccess {
                                        statusText = "Installed ${plugin.name}! Tap 'Sync & Open TV Guide' above."
                                    }
                                    .onFailure { err ->
                                        statusText = "Error: ${err.javaClass.simpleName}: ${err.message}"
                                    }
                            }
                        }
                    )
                }
            }
        }
    }
}
