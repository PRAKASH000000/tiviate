package app.tiviate.ui.plugins

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.tiviate.plugins.Cs3StreamResolver
import app.tiviate.plugins.PluginInitializer
import app.tiviate.plugins.RepoPluginInfo
import kotlinx.coroutines.launch

@Composable
fun PluginsScreen(
    onPlayResolvedStream: (title: String, streamUrl: String, headers: Map<String, String>) -> Unit
) {
    val scope = rememberCoroutineScope()
    var repoUrl by remember { mutableStateOf("") }
    var availablePlugins by remember { mutableStateOf<List<RepoPluginInfo>>(emptyList()) }
    var statusText by remember { mutableStateOf("Loaded plugins: ${PluginInitializer.manager.getLoadedApis().size}") }
    var isLoading by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text("CloudStream (.cs3) Plugins", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = repoUrl,
                onValueChange = { repoUrl = it },
                label = { Text("Paste repo.json URL") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                enabled = !isLoading && repoUrl.isNotBlank(),
                onClick = {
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
                }
            ) {
                Text("Load Repo")
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(statusText, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availablePlugins) { plugin ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plugin.name, style = MaterialTheme.typography.titleMedium)
                            Text("v${plugin.version} • ${plugin.tvTypes.joinToString()}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = {
                            scope.launch {
                                statusText = "Installing ${plugin.name}..."
                                val ok = PluginInitializer.manager.installAndLoadPlugin(plugin)
                                statusText = if (ok) {
                                    "Installed ${plugin.name} (Total active: ${PluginInitializer.manager.getLoadedApis().size})"
                                } else {
                                    "Failed to load ${plugin.name}"
                                }
                            }
                        }) {
                            Text("Install")
                        }
                    }
                }
            }
        }
    }
}
