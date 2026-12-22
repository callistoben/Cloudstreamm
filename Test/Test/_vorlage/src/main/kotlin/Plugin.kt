package de.eigene.{{PAKET}}

import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class {{NAME}}Plugin : BasePlugin() {
    override fun load() {
        registerMainAPI({{NAME}}Provider())
        // Eigene Hoster kommen hier dazu:
        // registerExtractorAPI(MeinHoster())
    }
}
