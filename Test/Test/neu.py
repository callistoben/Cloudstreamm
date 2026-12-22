#!/usr/bin/env python3
"""Legt aus _vorlage eine neue Cloudstream-Extension an.

Mit Fragen:   python neu.py
In einem Rutsch:
    python neu.py MeineSeite https://meineseite.de --sprache de --typen Movie,TvSeries
"""
import argparse
import re
import sys
from pathlib import Path
from urllib.parse import urlparse

ROOT = Path(__file__).resolve().parent
VORLAGE = ROOT / "_vorlage"

TYPEN = [
    "Movie", "AnimeMovie", "TvSeries", "Cartoon", "Anime", "OVA", "Torrent",
    "Documentary", "AsianDrama", "Live", "NSFW", "Others", "Music", "AudioBook",
    "CustomMedia", "Audio", "Podcast", "Video",
]

# Der Name steckt kleingeschrieben im Paketnamen, dort sind diese Wörter verboten
RESERVIERT = set("""
abstract as assert boolean break byte case catch char class const continue default do
double else enum extends false final finally float for fun goto if implements import in
instanceof int interface is long native new null object package private protected public
return short static strictfp super switch synchronized this throw throws transient true
try typealias typeof val var void volatile when while
""".split())


def abbruch(text):
    sys.exit(f"Fehler: {text}")


def kotlin_text(text):
    """Macht Text sicher für einen Kotlin-String in Anführungszeichen."""
    text = " ".join(text.split())
    return text.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$")


def main():
    p = argparse.ArgumentParser(description="Neue Cloudstream-Extension anlegen")
    p.add_argument("name", nargs="?", help="Name ohne Leerzeichen, z. B. MeineSeite")
    p.add_argument("url", nargs="?", help="Adresse, z. B. https://meineseite.de")
    p.add_argument("--anzeigename", help="Name in der App (Standard: wie name)")
    p.add_argument("--sprache", default="de")
    p.add_argument("--typen", default="Movie,TvSeries", help="Mit Komma: " + ", ".join(TYPEN))
    p.add_argument("--beschreibung")
    a = p.parse_args()

    name = (a.name or input("Name (z. B. MeineSeite): ")).strip()
    url = (a.url or input("Adresse (z. B. https://meineseite.de): ")).strip()

    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9]*", name):
        abbruch("Der Name darf nur Buchstaben (ohne Umlaute) und Zahlen haben und muss mit einem Buchstaben anfangen.")
    name = name[0].upper() + name[1:]
    if name.lower() in RESERVIERT:
        abbruch(f"'{name}' ist ein reserviertes Wort, nimm einen anderen Namen.")
    if any(o.name.lower() == name.lower() for o in ROOT.iterdir()):
        abbruch(f"Den Ordner '{name}' gibt es schon.")

    if "://" not in url:
        url = "https://" + url
    url = url.rstrip("/")
    teile = urlparse(url)
    if teile.scheme not in ("http", "https") or not re.fullmatch(r"[A-Za-z0-9./:_~%-]+", url) \
            or not teile.hostname:
        abbruch("Das ist keine gültige Adresse. Beispiel: https://meineseite.de")

    if not re.fullmatch(r"[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})*", a.sprache):
        abbruch("Die Sprache muss ein Kürzel sein, z. B. de oder en.")

    nach_klein = {t.lower(): t for t in TYPEN}
    typen = []
    for t in filter(None, (t.strip() for t in a.typen.split(","))):
        if t.lower() not in nach_klein:
            abbruch(f"Typ '{t}' gibt es nicht. Möglich: {', '.join(TYPEN)}")
        typen.append(nach_klein[t.lower()])
    if not typen:
        abbruch("Mindestens ein Typ muss angegeben sein.")

    anzeigename = a.anzeigename or name
    werte = {
        "NAME": name,
        "PAKET": name.lower(),
        "ANZEIGENAME": kotlin_text(anzeigename),
        "BESCHREIBUNG": kotlin_text(a.beschreibung or f"Extension für {anzeigename}"),
        "URL": url,
        "DOMAIN": teile.hostname,
        "SPRACHE": a.sprache,
        "TYPEN_CODE": ", ".join(f"TvType.{t}" for t in typen),
        "TYPEN_TEXT": ", ".join(f'"{t}"' for t in typen),
    }

    ziel = ROOT / name
    for quelle in sorted(VORLAGE.rglob("*")):
        if not quelle.is_file():
            continue
        relativ = quelle.relative_to(VORLAGE)
        # Plugin.kt wird zu MeineSeitePlugin.kt
        datei = ziel / relativ
        if quelle.suffix == ".kt":
            datei = datei.with_name(name + quelle.name)
        text = re.sub(r"\{\{(\w+)\}\}", lambda m: werte[m[1]], quelle.read_text(encoding="utf-8"))
        datei.parent.mkdir(parents=True, exist_ok=True)
        datei.write_text(text, encoding="utf-8", newline="\n")

    print(f"Fertig: Ordner '{name}' angelegt.")
    print(f"Als Nächstes anpassen: {name}/src/main/kotlin/{name}Provider.kt")


if __name__ == "__main__":
    main()
