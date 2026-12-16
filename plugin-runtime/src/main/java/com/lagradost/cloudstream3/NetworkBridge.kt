package com.lagradost.cloudstream3

import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.util.concurrent.TimeUnit

val app = SimpleHttpClient()

class SimpleHttpClient {
    val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
        referer: String? = null
    ): SimpleResponse {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.addHeader(k, v) }
        if (!referer.isNullOrBlank()) builder.addHeader("Referer", referer)
        val response = baseClient.newCall(builder.build()).execute()
        return SimpleResponse(response.body?.string().orEmpty(), response.code, response.request.url.toString())
    }

    fun post(
        url: String,
        headers: Map<String, String> = emptyMap(),
        data: Map<String, String> = emptyMap(),
        referer: String? = null
    ): SimpleResponse {
        val formBody = FormBody.Builder().apply {
            data.forEach { (k, v) -> add(k, v) }
        }.build()
        val builder = Request.Builder().url(url).post(formBody)
        headers.forEach { (k, v) -> builder.addHeader(k, v) }
        if (!referer.isNullOrBlank()) builder.addHeader("Referer", referer)
        val response = baseClient.newCall(builder.build()).execute()
        return SimpleResponse(response.body?.string().orEmpty(), response.code, response.request.url.toString())
    }
}

data class SimpleResponse(
    val text: String,
    val code: Int,
    val url: String
) {
    val document: Document by lazy { Jsoup.parse(text, url) }
}
