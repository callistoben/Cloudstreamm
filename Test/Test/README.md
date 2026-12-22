# Cloudstream-Rohling

Aus `_vorlage` entstehen beliebig viele eigene Extensions. GitHub baut sie automatisch, und du installierst sie über eine feste Adresse in der App.

## Einmal einrichten

1. Auf https://github.com/new ein leeres, **öffentliches** Repo anlegen.
2. Optional: In der großen `build.gradle.kts` bei `autor` deinen Namen ändern (steht auf „Ben“).
3. Im entpackten Ordner ein Terminal öffnen (Git gibt es hier: https://git-scm.com/downloads):

   ```
   git init -b main
   git add .
   git commit -m "Start"
   git remote add origin https://github.com/DEINNAME/DEINREPO.git
   git push -u origin main
   ```

4. Auf GitHub unter **Actions** warten, bis „Bauen“ grün ist.
5. In Cloudstream unter **Einstellungen > Erweiterungen > Repository hinzufügen** eintragen:

   ```
   https://raw.githubusercontent.com/DEINNAME/DEINREPO/builds/repo.json
   ```

`BeispielArchiv` ist schon dabei. Wenn das in der App läuft, stimmt die Einrichtung.

## Neue Extension anlegen

**Am Handy oder im Browser:** GitHub > Actions > „Neue Extension anlegen“ > Run workflow. Name und Adresse eingeben, der Rest läuft allein.

**Am PC:**

```
python neu.py
```

oder direkt:

```
python neu.py MeineSeite https://meineseite.de --sprache de --typen Movie,TvSeries
```

Danach `MeineSeite/src/main/kotlin/MeineSeiteProvider.kt` anpassen. Die Extension erscheint zwar sofort in der App, findet aber erst etwas, wenn die Selektoren zur Seite passen.

## Was du anpasst

| Stelle | Was rein muss |
|---|---|
| `mainPage` | Pfade der Übersichtsseiten und ihre Überschriften |
| `suchPfad` | Adresse der Suche, `{suche}` ist der Suchbegriff |
| `Css` | CSS-Selektoren für Kacheln, Titel, Bild, Folgen und Player |
| `load` | nur wenn die Detailseite ungewöhnlich aufgebaut ist |
| `loadLinks` | nur wenn das Video nicht direkt oder per iframe eingebunden ist |

Liefert eine Seite JSON statt HTML, nimm `BeispielArchiv` als Muster.

**Nach jeder Änderung `version` in der `build.gradle.kts` der Extension um 1 erhöhen**, sonst bekommt die App das Update nicht mit.

## Lokal bauen und testen (optional)

Dafür brauchst du JDK 17 und das Android SDK, beides kommt mit Android Studio: https://developer.android.com/studio

```
gradlew.bat MeineSeite:make            Windows, baut MeineSeite/build/MeineSeite.cs3
gradlew.bat MeineSeite:deployWithAdb   baut und schiebt aufs angeschlossene Handy
```

Unter Linux und Mac `./gradlew` statt `gradlew.bat`. Für `deployWithAdb` braucht Cloudstream am Handy den Zugriff auf alle Dateien.

## Wenn etwas nicht klappt

| Problem | Ursache |
|---|---|
| Startseite oder Suche leer | `Css.KARTE`, `KARTE_TITEL` oder `KARTE_LINK` passt nicht |
| „Kein Titel gefunden“ | `Css.TITEL` passt nicht |
| Serie wird als Film angezeigt | `Css.FOLGE` passt nicht |
| Keine Links | Player wird per JavaScript geladen oder der Hoster ist unbekannt |
| Im Browser ist alles da, in der App nichts | Seite baut sich per JavaScript auf, dann im Browser unter Netzwerk nach einer JSON-Adresse suchen |
| Build rot bei „In den Branch builds laden“ | Repo > Settings > Actions > General > „Read and write permissions“ |
| Build rot mit „Cannot access class“ oder „metadata version“ | Cloudstream hat ein neueres Kotlin, dann die Versionen in der großen `build.gradle.kts` anheben |

## Eine Extension abschalten

Ordner löschen oder den Namen in `settings.gradle.kts` bei `deaktiviert` eintragen.

Die Vorlage ist für Quellen gedacht, die du auch nutzen darfst: eigene Server, freie Archive, Mediatheken.

Aufbau angelehnt an die offizielle Vorlage: https://github.com/recloudstream/TestPlugins
