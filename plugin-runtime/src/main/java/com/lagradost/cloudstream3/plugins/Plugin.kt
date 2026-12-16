package com.lagradost.cloudstream3.plugins

import android.content.Context
import com.lagradost.cloudstream3.MainAPI

abstract class Plugin {
    open fun load(context: Context) {}
    open fun beforeUnload() {}

    fun registerMainAPI(api: MainAPI) {
        PluginStore.registerApi(api)
    }
}

object PluginStore {
    val apis = mutableListOf<MainAPI>()

    fun registerApi(api: MainAPI) {
        apis.removeAll { it.name == api.name }
        apis.add(api)
    }
}
