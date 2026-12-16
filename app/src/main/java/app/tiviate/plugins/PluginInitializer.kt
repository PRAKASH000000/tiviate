package app.tiviate.plugins

import android.content.Context
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PluginInitializer {
    lateinit var manager: Cs3PluginManager
        private set

    fun init(context: Context) {
        if (!::manager.isInitialized) {
            manager = Cs3PluginManager(context.applicationContext)
            manager.loadAllInstalledPlugins()
        }
    }

    /** Fetch all channels/items across every loaded .cs3 plugin */
    suspend fun fetchAllPluginChannels(): List<Pair<String, SearchResponse>> = withContext(Dispatchers.IO) {
        val results = mutableListOf<Pair<String, SearchResponse>>()
        for (api in manager.getLoadedApis()) {
            if (api.hasMainPage && api.mainPage.isNotEmpty()) {
                for (page in api.mainPage) {
                    runCatching {
                        val home = api.getMainPage(1, MainPageRequest(page.name, page.data, page.horizontalImages))
                        home?.items?.forEach { group ->
                            group.list.forEach { item ->
                                results.add("${api.name} - ${group.name}" to item)
                            }
                        }
                    }
                }
            } else {
                // Fallback for live plugins that return channels on empty search
                runCatching {
                    api.search("")?.forEach { item ->
                        results.add(api.name to item)
                    }
                }
            }
        }
        results
    }
}
