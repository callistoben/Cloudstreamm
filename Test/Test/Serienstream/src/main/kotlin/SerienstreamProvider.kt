package de.eigene.serienstream

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder

class SerienstreamProvider : MainAPI() {

    // ═════════════ 1. GRUNDDATEN ═════════════

    override var mainUrl = "https://serienstream.to" // ohne / am Ende
    override var name = "Serienstream"
    override var lang = "de"
    override val supportedTypes = setOf(TvType.Movie, TvType.TvSeries)
    override val hasMainPage = true

    // Reihen auf der Startseite: Pfad to Überschrift. {seite} wird zur Seitenzahl.
    override val mainPage = mainPageOf(
    "/genre/comedy?page={seite}" to "Komödien",
    )

    // {suche} wird zum Suchbegriff
    private val suchPfad = "/suche?term={suche}"

    // ═════════════ 2. CSS-SELEKTOREN ═════════════
    // Im PC-Browser: Rechtsklick auf das Element > Untersuchen

    private object Css {
        // Übersicht und Suche
        const val KARTE = "article"             // ein Treffer (Kachel)
        const val KARTE_TITEL = "h2, h3"
        const val KARTE_LINK = "a[href]"
        const val KARTE_BILD = "img"

        // Detailseite
        const val TITEL = "h1"
        const val POSTER = ".poster img"
        const val BESCHREIBUNG = ".description"
        const val JAHR = ".year"
        const val GENRES = ".genres a"

        // Folgen. Wird keine gefunden, gilt der Titel als Film.
        const val FOLGE = ".episodes a[href]"

        // Seite mit dem Player
        const val VIDEO = "video[src], video source[src]"
        const val IFRAME = "iframe[src], iframe[data-src]"
        const val UNTERTITEL = "track[src]"
    }

    // ═════════════ 3. LOGIK (passt oft unverändert) ═════════════

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val url = mainUrl + request.data.replace("{seite}", page.toString())
        return newHomePageResponse(request, app.get(url, headers = Login.header(url)).document.karten())
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val suche = URLEncoder.encode(query, "UTF-8")
        val adresse = mainUrl + suchPfad.replace("{suche}", suche)
        return app.get(adresse, headers = Login.header(adresse)).document.karten()
    }

    override suspend fun load(url: String): LoadResponse {
        val seite = app.get(url, headers = Login.header(url)).document
        val titel = seite.selectFirst(Css.TITEL)?.text()
            ?: throw ErrorLoadingException("Kein Titel gefunden, Css.TITEL prüfen")

        val poster = seite.selectFirst(Css.POSTER)?.bildUrl()
        val beschreibung = seite.selectFirst(Css.BESCHREIBUNG)?.text()
        val jahr = seite.selectFirst(Css.JAHR)?.text()
            ?.let { Regex("""\d{4}""").find(it)?.value?.toIntOrNull() }
        val genres = seite.select(Css.GENRES).map { it.text() }
        val folgen = seite.select(Css.FOLGE).mapIndexed { i, link -> link.alsFolge(i + 1) }

        // Der letzte Wert vor { } landet später als "data" in loadLinks
        return if (folgen.isEmpty()) {
            newMovieLoadResponse(titel, url, TvType.Movie, url) {
                this.posterUrl = poster
                this.plot = beschreibung
                this.year = jahr
                this.tags = genres
            }
        } else {
            newTvSeriesLoadResponse(titel, url, TvType.TvSeries, folgen) {
                this.posterUrl = poster
                this.plot = beschreibung
                this.year = jahr
                this.tags = genres
            }
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val seite = app.get(data).document
        var gefunden = false

        seite.select(Css.UNTERTITEL).forEach { track ->
            val sprache = track.attr("srclang").ifBlank { lang }
            subtitleCallback(newSubtitleFile(sprache, fixUrl(track.attr("src"))))
        }

        // Video liegt direkt auf der Seite (.mp4, .m3u8, .mpd)
        seite.select(Css.VIDEO).forEach { video ->
            callback(
                newExtractorLink(name, name, fixUrl(video.attr("src"))) {
                    this.referer = data
                    this.quality = getQualityFromName(video.attr("label"))
                }
            )
            gefunden = true
        }

        // Video liegt bei einem Hoster, den Cloudstream schon kennt
        seite.select(Css.IFRAME).forEach { iframe ->
            val src = iframe.attr("data-src").ifBlank { iframe.attr("src") }
            if (loadExtractor(fixUrl(src), data, subtitleCallback, callback)) gefunden = true
        }

        return gefunden
    }

    // ═════════════ 4. HELFER ═════════════

    private fun Document.karten(): List<SearchResponse> =
        select(Css.KARTE).mapNotNull { it.alsTreffer() }.distinctBy { it.url }

    private fun Element.alsTreffer(): SearchResponse? {
        val link = selectFirst(Css.KARTE_LINK)?.attr("href") ?: return null
        val titel = selectFirst(Css.KARTE_TITEL)?.text() ?: return null
        val bild = selectFirst(Css.KARTE_BILD)?.bildUrl()
        return newMovieSearchResponse(titel, link, TvType.Movie) {
            this.posterUrl = bild
        }
    }

    // Erkennt "S01E02", "1x02" und "Staffel 1 Folge 2", sonst wird durchgezählt
    private fun Element.alsFolge(nummer: Int): Episode {
        val treffer = Regex(
            """(?:s|staffel\s*)(\d+)\s*[,-]?\s*(?:e|folge\s*|episode\s*)(\d+)|(\d+)x(\d+)""",
            RegexOption.IGNORE_CASE
        ).find(text())
        val zahlen = treffer?.groupValues?.drop(1)?.mapNotNull { it.toIntOrNull() }
        val titel = text()
        return newEpisode(attr("href")) {
            this.name = titel
            this.season = zahlen?.getOrNull(0) ?: 1
            this.episode = zahlen?.getOrNull(1) ?: nummer
        }
    }

    // Viele Seiten laden Bilder erst beim Scrollen und nutzen dafür data-src
    private fun Element.bildUrl(): String? =
        fixUrlNull(attr("data-src").ifBlank { attr("src") })
}
