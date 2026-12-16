package com.lagradost.cloudstream3

enum class TvType {
    Movie, AnimeMovie, TvSeries, Cartoon, Anime, OVA, Torrent, Documentary, AsianDrama, Live, NSFW, Others, Music, CustomMedia, Podcast
}

interface SearchResponse {
    val name: String
    val url: String
    val apiName: String
    val type: TvType?
    val posterUrl: String?
    val posterHeaders: Map<String, String>?
    val id: Int?
}

data class LiveSearchResponse(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override val type: TvType? = TvType.Live,
    override val posterUrl: String? = null,
    override val posterHeaders: Map<String, String>? = null,
    override val id: Int? = null,
    val lang: String? = null
) : SearchResponse

data class MovieSearchResponse(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override val type: TvType? = TvType.Movie,
    override val posterUrl: String? = null,
    override val posterHeaders: Map<String, String>? = null,
    override val id: Int? = null,
    val year: Int? = null
) : SearchResponse

data class HomePageList(
    val name: String,
    val list: List<SearchResponse>,
    val isHorizontalImages: Boolean = false
)

data class HomePageResponse(
    val items: List<HomePageList>,
    val hasNext: Boolean = false
)

data class MainPageRequest(
    val name: String,
    val data: String,
    val horizontalImages: Boolean = false
)

interface LoadResponse {
    val name: String
    val url: String
    val apiName: String
    val type: TvType
    val posterUrl: String?
}

data class LiveStreamLoadResponse(
    override val name: String,
    override val url: String,
    override val apiName: String,
    val dataUrl: String,
    override val posterUrl: String? = null,
    val plot: String? = null,
    val tags: List<String>? = null
) : LoadResponse {
    override val type: TvType = TvType.Live
}

data class MovieLoadResponse(
    override val name: String,
    override val url: String,
    override val apiName: String,
    override val type: TvType = TvType.Movie,
    val dataUrl: String,
    override val posterUrl: String? = null,
    val plot: String? = null
) : LoadResponse

data class SubtitleFile(
    val lang: String,
    val url: String,
    val headers: Map<String, String>? = null
)

data class ExtractorLink(
    val source: String,
    val name: String,
    val url: String,
    val referer: String = "",
    val quality: Int = 0,
    val isM3u8: Boolean = false,
    val headers: Map<String, String> = emptyMap()
)
