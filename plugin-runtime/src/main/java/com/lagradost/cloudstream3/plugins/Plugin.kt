package com.lagradost.cloudstream3.plugins

import android.content.Context
import com.lagradost.cloudstream3.MainAPI

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class CloudstreamPlugin

abstract class Plugin {
    open fun load(context: Context) {}
    open fun beforeUnload() {}

    fun registerMainAPI(api: MainAPI) {
        PluginStore.registerApi(api)
    }

    fun registerExtractorAPI(extractor: Any) {
        // Accepted safely so plugins registering custom extractors do not crash on load
    }
}

object PluginStore {
    val apis = mutableListOf<MainAPI>()

    fun registerApi(api: MainAPI) {
        apis.removeAll { it.name == api.name }
        apis.add(api)
    }
}
