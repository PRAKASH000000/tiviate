package app.tiviate.plugins

import android.content.Context
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.plugins.PluginStore
import dalvik.system.DexClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

data class RepoPluginInfo(
    val name: String,
    val internalName: String,
    val url: String,
    val version: Int = 1,
    val tvTypes: List<String> = emptyList()
)

class Cs3PluginManager(private val context: Context) {
    private val http = OkHttpClient()
    private val pluginsDir = File(context.filesDir, "cs3_plugins").apply { mkdirs() }
    private val optDir = File(context.codeCacheDir, "cs3_opt").apply { mkdirs() }

    /** Load all previously saved .cs3 files when Tiviate starts */
    fun loadAllInstalledPlugins() {
        pluginsDir.listFiles { file -> file.extension == "cs3" }?.forEach { file ->
            runCatching { loadCs3File(file) }
        }
    }

    /** Download a repo.json (and any nested pluginLists) to list available plugins */
    suspend fun fetchRepoPlugins(repoUrl: String): List<RepoPluginInfo> = withContext(Dispatchers.IO) {
        val result = mutableListOf<RepoPluginInfo>()
        val repoJson = JSONObject(downloadText(repoUrl))

        val pluginLists = repoJson.optJSONArray("pluginLists")
        if (pluginLists != null) {
            for (i in 0 until pluginLists.length()) {
                val listUrl = pluginLists.getString(i)
                val arr = JSONArray(downloadText(listUrl))
                for (j in 0 until arr.length()) {
                    result.add(parsePluginJson(arr.getJSONObject(j)))
                }
            }
        } else if (repoJson.has("plugins")) {
            val arr = repoJson.getJSONArray("plugins")
            for (j in 0 until arr.length()) {
                result.add(parsePluginJson(arr.getJSONObject(j)))
            }
        }
        result
    }

  /** Download a .cs3 file from a repository and load it immediately */
    suspend fun installAndLoadPlugin(info: RepoPluginInfo): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetFile = File(pluginsDir, "${info.internalName}.cs3")
            if (targetFile.exists()) {
                targetFile.setWritable(true)
                targetFile.delete()
            }

            val request = Request.Builder().url(info.url).build()
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code} downloading ${info.url}")
                val bytes = resp.body?.bytes() ?: error("Empty .cs3 download")
                targetFile.writeBytes(bytes)
            }

            loadCs3File(targetFile).getOrThrow()
        }
    }

    /** Load a local .cs3 archive via DexClassLoader */
    @Suppress("DEPRECATION")
    fun loadCs3File(cs3File: File): Result<String> = runCatching {
        // Android 14+ blocks loading writable DEX/JAR files
        cs3File.setReadOnly()

        val classLoader = DexClassLoader(
            cs3File.absolutePath,
            optDir.absolutePath,
            null,
            context.classLoader
        )

        val entryClass = readPluginClassName(cs3File)
            ?: findPluginClassInDex(cs3File, classLoader)
            ?: error("No Plugin entry class found inside ${cs3File.name}")

        val clazz = classLoader.loadClass(entryClass)
        val instance = clazz.getDeclaredConstructor().newInstance() as Plugin
        instance.load(context)
        entryClass
    }

    private fun readPluginClassName(cs3File: File): String? {
        ZipFile(cs3File).use { zip ->
            val entry = zip.getEntry("plugin.json") ?: return null
            val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
            return JSONObject(text).optString("pluginClassName").takeIf { it.isNotBlank() }
        }
    }

    @Suppress("DEPRECATION")
    private fun findPluginClassInDex(cs3File: File, classLoader: ClassLoader): String? {
        val tempDex = File(optDir, "${cs3File.nameWithoutExtension}.dex")
        try {
            ZipFile(cs3File).use { zip ->
                val dexEntry = zip.getEntry("classes.dex") ?: return null
                zip.getInputStream(dexEntry).use { input ->
                    tempDex.outputStream().use { output -> input.copyTo(output) }
                }
            }
            val dexFile = dalvik.system.DexFile(tempDex)
            val entries = dexFile.entries()
            while (entries.hasMoreElements()) {
                val className = entries.nextElement()
                // Skip Android/Kotlin stdlib classes
                if (className.startsWith("kotlin.") || className.startsWith("androidx.")) continue
                val loaded = runCatching { classLoader.loadClass(className) }.getOrNull() ?: continue
                if (Plugin::class.java.isAssignableFrom(loaded) && loaded != Plugin::class.java) {
                    dexFile.close()
                    return className
                }
            }
            dexFile.close()
        } finally {
            tempDex.delete()
        }
        return null
    }



    private fun parsePluginJson(obj: JSONObject): RepoPluginInfo {
        val types = mutableListOf<String>()
        val arr = obj.optJSONArray("tvTypes")
        if (arr != null) {
            for (i in 0 until arr.length()) types.add(arr.getString(i))
        }
        return RepoPluginInfo(
            name = obj.optString("name", "Unknown"),
            internalName = obj.optString("internalName", obj.optString("name", "plugin")),
            url = obj.getString("url"),
            version = obj.optInt("version", 1),
            tvTypes = types
        )
    }

    private fun downloadText(url: String): String {
        val req = Request.Builder().url(url).build()
        return http.newCall(req).execute().use { it.body?.string().orEmpty() }
    }
}
