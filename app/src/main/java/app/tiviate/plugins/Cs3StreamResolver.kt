package app.tiviate.plugins

import android.net.Uri
import com.lagradost.cloudstream3.ExtractorLink
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.plugins.PluginStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ResolvedCs3Stream(
    val streamUrl: String,
    val headers: Map<String, String>,
    val isM3u8: Boolean
)

object Cs3StreamResolver {
    const val SCHEME = "cs3"

    fun buildUri(apiName: String, pageUrl: String): String {
        return "$SCHEME://${Uri.encode(apiName)}?url=${Uri.encode(pageUrl)}"
    }

    fun isCs3Uri(uri: String?): Boolean {
        return uri?.startsWith("$SCHEME://") == true
    }

    suspend fun resolve(cs3Uri: String): ResolvedCs3Stream? = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(cs3Uri)
        val apiName = Uri.decode(parsed.host.orEmpty())
        val pageUrl = parsed.getQueryParameter("url") ?: return@withContext null

        val api = PluginStore.apis.firstOrNull { it.name.equals(apiName, ignoreCase = true) }
            ?: return@withContext null

        val loadResponse = api.load(pageUrl) ?: return@withContext null
        val dataUrl = when (loadResponse) {
            is LiveStreamLoadResponse -> loadResponse.dataUrl
            is MovieLoadResponse -> loadResponse.dataUrl
            else -> pageUrl
        }

        val links = mutableListOf<ExtractorLink>()
        api.loadLinks(
            data = dataUrl,
            isCasting = false,
            subtitleCallback = {},
            callback = { link -> links.add(link) }
        )

        // Pick highest quality link first
        val best = links.maxByOrNull { it.quality } ?: return@withContext null
        val mergedHeaders = buildMap {
            putAll(best.headers)
            if (best.referer.isNotBlank() && !containsKey("Referer")) {
                put("Referer", best.referer)
            }
        }

        ResolvedCs3Stream(
            streamUrl = best.url,
            headers = mergedHeaders,
            isM3u8 = best.isM3u8 || best.url.contains(".m3u8", ignoreCase = true)
        )
    }
}
