package de.eigene.beispielarchiv

import com.fasterxml.jackson.annotation.JsonProperty
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import java.net.URLEncoder

/** Beispiel für Seiten mit JSON-API. Für normale HTML-Seiten ist _vorlage gedacht. */
class BeispielArchivProvider : MainAPI() {
    override var mainUrl = "https://archive.org"
    override var name = "Beispiel: Internet Archive"
    override var lang = "en"
    override val supportedTypes = setOf(TvType.Movie)
    override val hasMainPage = true

    override val mainPage = mainPageOf(
        "collection:silent_films" to "Stummfilme",
        "collection:Film_Noir" to "Film Noir",
        "collection:prelinger" to "Prelinger Archives",
    )

    // Nur die Felder angeben, die man braucht. Der Rest vom JSON wird ignoriert.
    data class SuchAntwort(@JsonProperty("response") val response: Treffer? = null)
    data class Treffer(@JsonProperty("docs") val docs: List<Eintrag> = emptyList())
    data class Eintrag(
        @JsonProperty("identifier") val identifier: String,
        @JsonProperty("title") val title: String? = null,
    )

    data class Details(
        @JsonProperty("metadata") val metadata: Metadaten? = null,
        @JsonProperty("files") val files: List<Datei> = emptyList(),
    )
    data class Metadaten(
        @JsonProperty("title") val title: String? = null,
        // Ist mal Text, mal Liste, deshalb Any
        @JsonProperty("description") val description: Any? = null,
        @JsonProperty("year") val year: String? = null,
    )
    data class Datei(
        @JsonProperty("name") val name: String,
        @JsonProperty("height") val height: String? = null,
    )

    private suspend fun abfrage(q: String, seite: Int): List<SearchResponse> {
        val suche = URLEncoder.encode("$q AND mediatype:movies", "UTF-8")
        val url = "$mainUrl/advancedsearch.php?q=$suche&fl%5B%5D=identifier%2Ctitle" +
            "&sort%5B%5D=downloads+desc&rows=30&page=$seite&output=json"
        return app.get(url).parsedSafe<SuchAntwort>()?.response?.docs.orEmpty().map {
            newMovieSearchResponse(it.title ?: it.identifier, "$mainUrl/details/${it.identifier}") {
                this.posterUrl = "$mainUrl/services/img/${it.identifier}"
            }
        }
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse =
        newHomePageResponse(request, abfrage(request.data, page))

    override suspend fun search(query: String): List<SearchResponse> = abfrage("($query)", 1)

    override suspend fun load(url: String): LoadResponse {
        val id = url.substringAfterLast("/")
        val info = app.get("$mainUrl/metadata/$id").parsedSafe<Details>()?.metadata
            ?: throw ErrorLoadingException("Keine Infos zu $id gefunden")
        return newMovieLoadResponse(info.title ?: id, url, TvType.Movie, id) {
            this.posterUrl = "$mainUrl/services/img/$id"
            this.plot = (info.description as? List<*>)?.joinToString("\n")
                ?: info.description?.toString()
            this.year = info.year?.toIntOrNull()
        }
    }

    // data ist hier die ID, die load() oben übergeben hat
    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val videos = app.get("$mainUrl/metadata/$data").parsedSafe<Details>()?.files.orEmpty()
            .filter { it.name.endsWith(".mp4", ignoreCase = true) }

        videos.forEach { datei ->
            // Leerzeichen und Sonderzeichen im Dateinamen kodieren, "/" behalten
            val pfad = datei.name.split("/")
                .joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
            callback(
                newExtractorLink(name, datei.name.substringAfterLast("/"), "$mainUrl/download/$data/$pfad") {
                    this.quality = datei.height?.toIntOrNull() ?: Qualities.Unknown.value
                }
            )
        }
        return videos.isNotEmpty()
    }
}
