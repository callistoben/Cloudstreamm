package de.eigene.beispielarchiv

import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class BeispielArchivPlugin : BasePlugin() {
    override fun load() {
        registerMainAPI(BeispielArchivProvider())
    }
}
