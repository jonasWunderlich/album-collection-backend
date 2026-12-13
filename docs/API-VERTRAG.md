# REST-API – Vertrag Backend → Frontend

> Version **4** (2026-12-13, Aufräumen; Version 3 vom 2026-12-12: Bandcamp-IDs; Version 2 vom 2026-12-11: Umstellung auf SQLite). Maßgeblich für Felder und Typen ist die OpenAPI-Spezifikation
> [`docs/openapi.json`](openapi.json); sie entsteht beim Build unter `target/generated-docs/openapi.json` und wird bei
> jeder Vertragsänderung hierher kopiert. Das Frontend generiert daraus seine Typen (`npm run api:generate`).

## Endpunkte

| Methode | Pfad | Antwort (Modell) | Parameter |
|---|---|---|---|
| GET | `/albums` | `PagedResponseAlbum` (Liste von `Album`) | Filter, Sortierung, Seiten wie bisher |
| GET | `/albums/{year}/{stem}` | `AlbumDetail` | Album-`key` = `{year}/{stem}`, z. B. `1979/germs--gi` |
| GET | `/yearsAndDecades` | `YearsAndDecadesResponse` | – |
| GET | `/albumArtist` | `AlbumArtist` | `name` oder `discogsId` |
| GET | `/publisher` | `Publisher` | `name` oder `discogsId` |
| GET | `/genre` | `Genre` | `name` oder `key` |
| GET | `/style` | `Style` | `name` oder `key` |
| GET | `/country` | `Country` | `name`, `key` oder `iso` |
| GET | `/city` | `City` | `name` oder `key` |
| GET | `/year` | `PeriodSummary` | `year` |
| GET | `/decade` | `PeriodSummary` | `decade` (`1980` oder `1980s`) |
| GET | `/world` | `World` | – (ETag / `304`) |

Allgemein: `400` bei fehlendem/ungültigem Parameter, `404` wenn nichts gefunden wird. Bei den Detail-Modellen fehlen
leere Felder in der Antwort (kein `null`), alle Felder sind optional. Die Albumliste liefert weiterhin jedes Feld,
auch wenn es `null` ist.

## Änderungen in Version 4

Nur Wegfall, nichts Neues, nichts umbenannt. Das Frontend nutzt keins der Felder.

- `GET /sqlite/version` entfällt (Test-Endpunkt der SQLite-Umstellung). Die SQLite-Version steht jetzt beim Start
  im Log des Backends.
- `AlbumDetail` liefert die internen Spalten `releaseDateSource`, `video`, `discogs_artist_id`,
  `discogs_release_id` nicht mehr aus (Video: `urlVideo`/`videos`; Discogs: `links`).
- Aus dem OpenAPI-Schema von `AlbumDetail` entfallen die Felder, die der Crawler-Export abgeschaltet hat:
  `secondaryTypes`, `labels`, `format`, `bandcampTags`, `companies`, `musicbrainzGenres`, `annotation`, dazu die
  Schemas `LabelRelease` und `NamedCount`. Schaltet der Crawler eins davon wieder ein, kommt es weiter mit, aber
  ohne festen Typ (siehe „Freie Felder“), bis es wieder ins Modell aufgenommen wird.

## Änderungen in Version 3

- `AlbumDetail.bandcamp` (Schema `Bandcamp`) hat zusätzlich `albumId` und `trackId` (beide optional, ganze Zahl
  int64). Sie kommen 1:1 aus dem SQLite-Feld `bandcamp` und sind die numerischen Bandcamp-IDs für den offiziellen
  Player: `https://bandcamp.com/EmbeddedPlayer/album={albumId}/…` bzw. `…/track={trackId}/…` (Einzeltitel).
  Fehlen beide, gibt es keinen Player.

## Statische Dateien: Cover

Ergänzt 2026-12-12 (kein neues Feld, kein Code im Backend): `/cover/*` liefert den Ordner
`cover.dir` aus (Standard `/var/www/mymusic/cover`, `StaticRoutes`).

| Pfad | Inhalt | Verwendung |
|---|---|---|
| `/cover/{year}/{stem}.webp` | kleines Cover (400 px, WebP) = `Album.urlCover` | Kacheln, Listen |
| `/cover/hd/{year}/{stem}.avif` | hochaufgelöstes Cover (bis 1400 px, AVIF) | Detailansicht |

Das hochaufgelöste Cover hat dieselbe Adresse wie `urlCover`, nur mit `hd/` vor dem Jahr und der Endung `.avif`
(`{year}/{stem}` = `Album.key`). Es kann fehlen (`404`); dann bleibt das kleine Cover. Erzeugt vom Crawler
(`export_cover_hd.py` → `export/cover-hd/`), hochgeladen von `pipeline_server.py --covers-hd`.

## Änderungen gegenüber Version 1 (JSON-Dateien)

**Neu**

- `GET /albums/{year}/{stem}`: ein Album mit allen Details (`type`, `releaseCountry`, `tracks`, `credits`,
  `bandcampCredits`, `notes`, `videos`, `links`, `wikipedia`, `reviews`, `bandcamp`, …).
- `Album.key` (Adresse für die Detailseite, wie der Cover-Pfad) und `Album.state` (z. B. `CA`).
- `PeriodSummary.highlights[].key` (Link zur Album-Detailseite).
- Alle Detail-Endpunkte haben jetzt typisierte Modelle in OpenAPI statt `object`.

**Geändert**

- `Album.dateFirstRelease` heißt jetzt `firstReleaseDate`.
- `Album.popularity` ist eine ganze Zahl (0–100) statt Kommazahl.
- `Album.hidden` entfällt (versteckte Alben sind gar nicht in der Datenbank).
- `/year` und `/decade` berechnet das Backend: `text` ist immer ein Objekt pro Sprache (`{"de": "…"}`),
  `textSource` hat `type`, `model`, `generatedAt`. `year`/`decade` sind Zahlen. Ungültige Zahl → `400`.
- `/yearsAndDecades`: Jahre und Jahrzehnte als Text wie bisher, neueste zuerst.
- `AlbumArtist.members`/`memberOf` und `Publisher.sublabels`: immer Listen von Namen (Text), keine Objekte mehr.
- `AlbumArtist.discogsId`, `Publisher.discogsId`: Zahl.
- `firstYear`/`lastYear` bei Genre, Style, Land, Stadt, Label: Text.

**Unverändert**: Pfade und Parameter aller bisherigen Endpunkte, Filter/Sortierung/Suche von `/albums`,
`/world` (Inhalt wie früher `world.json`).

## Freie Felder

Diese Felder haben je nach Quelle unterschiedliche Formen und sind in OpenAPI ohne festen Typ:
`description` (Text oder `{sprache: text}`), `Country.name` (`{sprache: text}`), `City.region`, `City.raw`,
`Country.outline`/`City.outline`. Spalten, die der Crawler neu liefert und die das Backend noch nicht kennt, werden
unverändert mit ausgeliefert, stehen aber erst nach einer Modell-Erweiterung in OpenAPI.
