// Bei jeder Änderung um 1 erhöhen, sonst zeigt die App kein Update an
version = 1

cloudstream {
    description = "{{BESCHREIBUNG}}"
    language = "{{SPRACHE}}"
    tvTypes = listOf({{TYPEN_TEXT}})
    iconUrl = "https://www.google.com/s2/favicons?domain={{DOMAIN}}&sz=%size%"

    // 0 = kaputt, 1 = ok, 2 = langsam, 3 = Beta
    status = 3
}
