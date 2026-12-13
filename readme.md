<div align="center">

# 💿 Album Collection Backend

**Ein schnelles REST-Backend für eine private Musiksammlung mit rund 53.000 Alben, gelesen aus einer SQLite-Datei.**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Quarkus](https://img.shields.io/badge/Quarkus-4.0-4695EB?logo=quarkus&logoColor=white)](https://quarkus.io)
[![GraalVM Native](https://img.shields.io/badge/GraalVM-Native%20Image-F29111?logo=oracle&logoColor=white)](https://www.graalvm.org/)
[![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D?logo=swagger&logoColor=black)](#-api-dokumentation)
[![SQLite](https://img.shields.io/badge/Daten-SQLite%20(nur%20lesen)-003B57?logo=sqlite&logoColor=white)](#-datenquellen)

[Was ist das Besondere?](#-was-ist-das-besondere) ·
[Endpunkte](#-endpunkte) ·
[Album-Suche](#-get-albums) ·
[Daten](#-datenquellen) ·
[Bauen & Starten](#-bauen--starten)

</div>

---

## 🎧 Worum geht es?

Dieses Backend liefert alles, was das Frontend einer großen Plattensammlung braucht: Alben mit Filtern, Sortierung und Volltextsuche, dazu Detailseiten zu Album-Artists, Labels, Ländern, Städten, Genres, Styles, Jahren und Jahrzehnten sowie eine Weltkarten-Übersicht.

Die Daten erzeugt der Crawler als eine SQLite-Datei `music.db`. Das Backend liest sie nur: die Albumliste beim Start in den Arbeitsspeicher (damit Filter, Sortierung und Suche schnell bleiben), alles andere (Album-Details, Künstler, Labels, Länder, Städte, Genres, Styles, Weltübersicht, KI-Texte) bei Bedarf direkt aus der Datei. Die Datei liegt neben dem Programm und wird unabhängig davon ausgetauscht: neue Datei, Neustart, fertig. Das Frontend wird statisch aus demselben Prozess ausgeliefert, es ist also **ein einziges Programm** für die ganze Anwendung.

```mermaid
flowchart LR
    P[Crawler] -->|music.db| D[(SQLite-Datei)]
    D --> B
    subgraph B[Quarkus Backend · ein Prozess]
        direction TB
        M[Albumliste im<br/>Arbeitsspeicher]
        R[REST-API]
        F[Statisches Frontend]
        M --> R
    end
    B --> U[Browser]
    P -->|Cover-Bilder| S[Server]
```

## ✨ Was ist das Besondere?

| | |
|---|---|
| 🗄️ **Kein Datenbankserver** | Die Daten liegen in einer einzigen SQLite-Datei (`music.db`), die nur gelesen wird. Kein Server, keine Migrationen; Daten und Programm werden unabhängig ausgetauscht. |
| ⚡ **Schnell** | Beim Start wird alles vorbereitet: Suchtexte in Kleinschreibung, geparste Datumswerte, Indizes für Artist, Land, Stadt, Genre, Style und Label, einmal vorsortierte Listen pro Sortierfeld. Eine Anfrage vergleicht nur noch fertige Werte. Wiederkehrende Strings werden geteilt, damit der Speicherbedarf klein bleibt. |
| 📦 **Ein natives Executable** | Mit GraalVM entsteht ein natives Programm für Linux, macOS oder Windows. Kein Docker, kein Webserver, keine JVM auf dem Zielsystem nötig. |
| 🎯 **Exakte Filter** | Filter wie `genre=Rock` treffen genau `Rock`, nicht `Hard Rock` oder `Rock & Roll`. Groß-/Kleinschreibung ist egal, bei Listenfeldern zählt jedes einzelne Element. |
| 🌍 **Klare Fehler beim Start** | Fehlt `music.db` oder passt ihre `schemaVersion` nicht, bricht der Start mit einer klaren Meldung ab. Einzelne Werte in einer Zeile, die nicht zum Modell passen, bleiben leer und werden einmal pro Feld geloggt, statt die Anfrage scheitern zu lassen. |
| 🗜️ **Schlanke Übertragung** | Antworten werden je nach `Accept-Encoding` komprimiert. `/world` liegt bereits beim Start gzip-komprimiert vor und unterstützt `ETag` / `304 Not Modified`. |
| 📖 **Typisiert & selbstdokumentierend** | Jede Antwort hat ein Java-Modell. Alle Endpunkte stehen mit Parametern, Antwortcodes und Modellen in der OpenAPI-Spezifikation, daraus generiert das Frontend seine Typen. |

## 🔌 Endpunkte

| Methode | Pfad | Beschreibung | Parameter |
|---|---|---|---|
| `GET` | [`/albums`](#-get-albums) | Alben filtern, sortieren, durchsuchen, seitenweise | [viele](#filter) |
| `GET` | [`/albums/{year}/{stem}`](#get-albumsyearstem) | Ein Album mit allen Details | Album-`key`, z. B. `1979/germs--gi` |
| `GET` | [`/yearsAndDecades`](#get-yearsanddecades) | Alle vorhandenen Erscheinungsjahre und Jahrzehnte | – |
| `GET` | [`/albumArtist`](#get-albumartist--publisher) | Details zu einem Album-Artist | `name` oder `discogsId` |
| `GET` | [`/publisher`](#get-albumartist--publisher) | Details zu einem Label | `name` oder `discogsId` |
| `GET` | [`/country`](#get-country--city--genre--style) | Details zu einem Land | `name`, `key` oder `iso` |
| `GET` | [`/city`](#get-country--city--genre--style) | Details zu einer Stadt | `name` oder `key` |
| `GET` | [`/genre`](#get-country--city--genre--style) | Details zu einem Genre | `name` oder `key` |
| `GET` | [`/style`](#get-country--city--genre--style) | Details zu einem Style | `name` oder `key` |
| `GET` | [`/year`](#get-year--decade) | Details zu einem Jahr | `year` |
| `GET` | [`/decade`](#get-year--decade) | Details zu einem Jahrzehnt | `decade` |
| `GET` | [`/world`](#get-world) | Die komplette Weltübersicht | – |
| `GET` | `/sqlite/version` | SQLite-Version (Treiber-Test im Native Image) | – |

Alle Detail-Endpunkte antworten mit `400`, wenn kein Parameter übergeben wird, und mit `404`, wenn nichts gefunden wird.

---

### 📀 GET /albums

Das Herzstück: eine gefilterte, sortierte und seitenweise Liste von Alben. Jedes Album enthält nur die Listenfelder; alle Details liefert [`GET /albums/{year}/{stem}`](#get-albumsyearstem) über den `key`.

```http
GET /albums?genre=Krautrock&decade=1970&sortBy=rating&sortDir=desc&size=10
GET /albums?search=warp&owned=true
GET /albums?country=Japan&releaseDateFrom=1980-01-01&releaseDateTo=1989-12-31
GET /albums?albumArtist=Can&sortBy=releaseYear
```

#### Filter

Alle Filter sind optional und lassen sich beliebig kombinieren.

| Art | Parameter | Verhalten |
|---|---|---|
| 🔎 Volltext | `search` | Enthält-Suche über Artist, Album-Artist, Titel, Genre, Style, Stadt, Land und Label |
| 🏷️ Text | `artist`, `title`, `country`, `city` | Exakter Treffer, Groß-/Kleinschreibung egal |
| 🏷️ Listen | `albumArtist`, `genre`, `style`, `publisher` | Exakter Treffer auf ein Element der Liste, Groß-/Kleinschreibung egal |
| ✅ Flags | `owned`, `favorite`, `fan`, `wishlist`, `reissue`, `tino`, `wire`, `hasVideo` | `true` oder `false` |
| 📅 Jahr | `releaseYear`, `decade` | z. B. `releaseYear=1994`, `decade=1990` |
| 🗓️ Zeiträume | `releaseDateFrom` / `To`, `addedDateFrom` / `To`, `lastPlayedDateFrom` / `To` | ISO-Datum `yyyy-MM-dd`, jeweils inklusive |
| ⭐ Bewertung | `rating`, `ratingMin`, `ratingMax` | `rating` ist exakt und hat Vorrang vor Min/Max |

#### Sortierung & Seiten

| Parameter | Werte | Standard |
|---|---|---|
| `sortBy` | `artist`, `albumArtist`, `title`, `releaseYear`, `releaseDate`, `addedDate`, `lastPlayedDate`, `country`, `city`, `rating`, `popularity` | Reihenfolge der Datei |
| `sortDir` | `asc`, `desc` | `asc` |
| `page` | Seite, beginnend bei `0` | `0` |
| `size` | Einträge pro Seite, höchstens `1000` (größere Werte werden gekürzt) | `20` |

Ungültige Werte wie eine negative Seite oder ein falsches Datumsformat ergeben `400 Bad Request`.

<details>
<summary><b>Beispielantwort</b></summary>

```json
{
  "content": [
    {
      "key": "1971/can--tago-mago",
      "albumArtist": ["Can"],
      "artist": "Can",
      "title": "Tago Mago",
      "releaseYear": 1971,
      "releaseDate": "1971-02-01",
      "addedDate": "2019-04-12",
      "lastPlayedDate": "2026-11-28",
      "publisher": ["United Artists Records"],
      "genre": ["Rock"],
      "style": ["Krautrock", "Experimental"],
      "country": "Germany",
      "city": "Cologne",
      "rating": 5.0,
      "popularity": 87,
      "reissue": false,
      "fan": true,
      "favorite": true,
      "owned": true,
      "tino": false,
      "wire": true,
      "wishlist": false,
      "firstReleaseDate": "1971-02-01",
      "urlAlbum": "…",
      "urlArtist": "…",
      "urlCover": "…",
      "urlVideo": "…",
      "urlWikipedia": "…",
      "thumbHash": "…"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 42,
  "totalPages": 5
}
```

Die Werte sind ein erfundenes Beispiel, die Felder entsprechen dem Modell `com.hss.album.Album`.

</details>

---

### GET /albums/{year}/{stem}

Ein Album mit allen Details (Modell `AlbumDetail`): die Felder der Liste plus z. B. `type`, `releaseCountry`, `tracks`, `credits`, `bandcampCredits`, `notes`, `videos`, `links`, `wikipedia`, `reviews`, `bandcamp`. Die Adresse ist der `key` des Albums aus der Liste (`<releaseYear>/<Cover-Stamm>`, wie der Cover-Pfad). Jedes Detail ist optional, leere Felder fehlen in der Antwort.

```http
GET /albums/1979/germs--gi
```

### GET /yearsAndDecades

Alle vorhandenen Erscheinungsjahre und Jahrzehnte, neueste zuerst, z. B. für Filter-Auswahlen im Frontend. Wird aus der Albumliste berechnet.

```json
{
  "releaseYears": ["2026", "2025", "…"],
  "decades": ["2020", "2010", "…"]
}
```

### GET /albumArtist · /publisher

Details zu einem Album-Artist (Tabelle `artist`, Modell `AlbumArtist`) oder einem Label (Tabelle `label`, Modell `Publisher`). Beim Start werden nur Namen und Discogs-IDs eingelesen, der Eintrag selbst kommt pro Anfrage aus `music.db`.

```http
GET /albumArtist?name=Can
GET /albumArtist?discogsId=22917
GET /publisher?name=Warp Records
GET /publisher?discogsId=23528
```

- `name` sucht exakt, Groß-/Kleinschreibung egal.
- Sind beide Parameter gesetzt, hat `discogsId` Vorrang.

### GET /country · /city · /genre · /style

Details zu Ländern, Städten, Genres und Styles (Tabellen `country`, `city`, `genre`, `style`, gleichnamige Modelle). Funktioniert wie `/publisher`, nur mit `name` und `key` statt `discogsId`.

```http
GET /city?name=Osaka
GET /city?key=Osaka, Japan
GET /country?name=Germany
GET /country?iso=JP
GET /genre?name=Rock
GET /style?name=Experimental
```

- Gesucht wird exakt, Groß-/Kleinschreibung egal. `key` hat Vorrang vor `name`.
- Ein `name` ohne Treffer wird zusätzlich als `key` probiert, `/city?name=Osaka, Japan` funktioniert also auch.
- Städtenamen können mehrdeutig sein: `name` liefert den ersten Treffer, `key` (z. B. `Manchester, UK`) die konkrete Stadt.
- Länder: `name` sucht im Feld `code` (z. B. `Germany`) und in allen Sprachen des Objekts `name` (`{"en": "Germany"}`). `iso` (z. B. `JP`) hat Vorrang vor `key` und `name`, leere `iso`-Werte werden ignoriert.

### GET /year · /decade

Zusammenfassung eines Erscheinungsjahres bzw. Jahrzehnts (Modell `PeriodSummary`): Anzahl und Anteil der Alben, Ø Bewertung und Popularität, Genres, Styles, typische Styles, Länder, Städte, Labels, Album-Artists, Highlights, beim Jahrzehnt zusätzlich Alben pro Jahr. Das Backend berechnet das beim ersten Aufruf aus der Albumliste (gleiche Regeln wie früher der Crawler) und merkt es sich. Nur der KI-Text (`text`, `textSource`) kommt aus der Tabelle `periodText`.

```http
GET /year?year=2026
GET /decade?decade=1980
GET /decade?decade=1980s
```

- Bei `decade` wird ein angehängtes `s` ignoriert.
- Kein Zahlenwert: `400`; keine Alben in dem Zeitraum: `404`.

### GET /world

Liefert die Weltübersicht (`overview.content` mit `name = 'world'`, früher `world.json`) unverändert. Sie wird beim ersten Aufruf gelesen und einmal gzip-komprimiert. Der Endpunkt setzt ein `ETag`, bei unverändertem Inhalt antwortet er mit `304 Not Modified`.

```http
GET /world
```

## 📖 API-Dokumentation

Die Swagger UI zeigt alle Endpunkte mit Parametern und lässt sich direkt zum Ausprobieren nutzen:

```
http://localhost:8080/swagger-ui/
```

Beim Build wird die Spezifikation zusätzlich als Datei exportiert: `target/generated-docs/openapi.json`.

## 🗂️ Datenquellen

Alle Musikdaten stehen in **einer SQLite-Datei `music.db`**, die der Crawler bei jedem Export komplett neu baut. Aufbau, Typen und Regeln beschreibt der Vertrag [`docs/SQLITE-SCHNITTSTELLE.md`](docs/SQLITE-SCHNITTSTELLE.md) (Schema-Version 1). Die Datei ist nicht im Repository und nicht im Programm eingebaut:

| Umgebung | Ort | Einstellung |
|---|---|---|
| Entwicklung (`quarkus:dev`) | `src/main/data/music.db` | `%dev.music.db.path` |
| Tests | wird aus Testdaten erzeugt: `target/test-music.db` | – |
| Produktiv (Pi) | beliebig, z. B. neben dem Programm | `MUSIC_DB_PATH=/pfad/music.db` oder `-Dmusic.db.path=/pfad/music.db` (Standard: `music.db` im Arbeitsverzeichnis) |

Neue Musikdaten: Datei ersetzen, Backend neu starten. Ein Neubau ist nicht nötig. Die Datei wird nur lesend geöffnet.

| Tabelle | Endpunkt | Wann gelesen |
|---|---|---|
| `album` (Listenspalten) | `/albums`, `/yearsAndDecades`, `/year`, `/decade` | beim Start, in den Arbeitsspeicher |
| `album` (ganze Zeile) | `/albums/{year}/{stem}` | pro Anfrage |
| `artist`, `label`, `genre`, `style`, `country`, `city` | `/albumArtist`, `/publisher`, `/genre`, `/style`, `/country`, `/city` | Suchschlüssel beim Start, Eintrag pro Anfrage |
| `periodText` | `/year`, `/decade` | pro Anfrage |
| `overview` | `/world` | beim ersten Aufruf |

**Frontend:** Ist `frontend.dir` gesetzt (bzw. `FRONTEND_DIR`), liefert Quarkus das Frontend aus diesem Ordner aus. Austauschen heißt dann nur: neuen Frontend-Build in den Ordner kopieren und die Seite neu laden, ohne Neubau und ohne Neustart. `index.html` geht mit `Cache-Control: no-cache` raus, Angular-Routen ohne passende Datei (z. B. `/album/1979/germs--gi`) bekommen `index.html`, die REST-Endpunkte bleiben unberührt. Ohne `frontend.dir` gilt wie bisher das eingebaute Frontend aus `src/main/resources/META-INF/resources/` (lokal, nicht im Repository).

```bash
MUSIC_DB_PATH=/home/pi/albums/music.db FRONTEND_DIR=/home/pi/albums/frontend ./albums-backend-1.0.0-SNAPSHOT-runner
```

Die Datei `music.db` und der Frontend-Ordner sind damit beide unabhängig vom Programm austauschbar. Die Cover-Bilder liefert das Backend unter `/cover/…` aus dem Ordner `cover.dir` aus (Standard `/var/www/mymusic/cover`, änderbar mit `COVER_DIR`).

## 🚀 Bauen & Starten

**Voraussetzungen:** Java 21 oder neuer (empfohlen 25) und Maven (oder `./mvnw`). Für das native Executable zusätzlich GraalVM bzw. Mandrel ab Version 25.

### Entwicklungsmodus

Mit Live-Reload und Swagger UI unter `http://localhost:8080/swagger-ui/`:

```bash
./mvnw quarkus:dev -Dquarkus.analytics.disabled=true
```

### Natives Executable

```bash
./mvnw clean package -Dnative -Dquarkus.analytics.disabled=true
```

Das Ergebnis ist ein einzelnes Programm, das ohne zusätzliche Systemabhängigkeiten läuft. Das Frontend aus `src/main/resources/META-INF/resources/` wird mit eingebaut, `music.db` nicht. Die SQLite-Bibliothek wird für die Plattform eingebettet, für die gebaut wird; für den Raspberry Pi also auf dem Pi selbst oder für `linux/arm64` bauen.

```bash
MUSIC_DB_PATH=/home/pi/albums/music.db ./albums-backend-1.0.0-SNAPSHOT-runner
```

### Stoppen & Logs

```bash
./mvnw quarkus:stop -Dquarkus.analytics.disabled=true
tail -f target/quarkus-app/quarkus.log
```

### Tests

```bash
./mvnw test
```

> Ohne Maven Wrapper geht jeder Befehl auch mit `mvn` statt `./mvnw`.

GitHub Actions (`.github/workflows/build.yml`) baut bei jedem Push auf `main` und jedem PR, führt die Tests aus und prüft, dass `docs/openapi.json` zum Code passt. Ändert sich der Vertrag absichtlich, `target/generated-docs/openapi.json` nach `docs/` kopieren und `docs/API-VERTRAG.md` anpassen.

## 🧱 Projektstruktur

```
src/main/java/com/hss/
├── db/           music.db: Öffnen, Schema-Prüfung, Zeilen → typisierte Modelle (MusicDatabase, DbMapper)
├── album/        GET /albums (Liste im Speicher, Filter, Sortierung) und GET /albums/{year}/{stem}
├── period/       GET /year, GET /decade (Zusammenfassungen aus der Albumliste + KI-Texte), GET /yearsAndDecades
├── artist/       GET /albumArtist
├── publisher/    GET /publisher
├── country/      GET /country
├── city/         GET /city
├── genre/        GET /genre
├── style/        GET /style
├── world/        GET /world
├── sqlite/       GET /sqlite/version
└── common/       Gemeinsame Bausteine (DbRecord, LookupService, StaticRoutes, PagedResponse, …)
```

Ein neuer Detail-Typ: Modell (erbt von `DbRecord`), Service (erbt von `LookupService`: Suchschlüssel beim Start in `index`, Zeile per `read(…)`) und Resource. Spalten, die das Modell noch nicht kennt, werden unverändert mit ausgeliefert.

## ⚙️ Konfiguration

Die wichtigsten Einstellungen aus `application.properties`:

| Einstellung | Wert |
|---|---|
| Port | `8080` (alle Interfaces) |
| Komprimierung | aktiv (gzip/deflate je nach `Accept-Encoding`) |
| CORS | aktiv, alle Origins erlaubt (öffentliche, nur lesende API), Methoden `GET` und `HEAD` |
| Swagger UI | eingebunden unter `/swagger-ui`, im Betrieb abschaltbar mit `QUARKUS_SWAGGER_UI_ENABLED=false` |
| Health | `/q/health/ready` prüft, ob `music.db` lesbar ist (mit `exportedAt`) |
| Frontend-Ordner | `frontend.dir` / `FRONTEND_DIR` (optional, sonst eingebautes Frontend) |
| Cover-Ordner | `cover.dir` / `COVER_DIR` (Standard `/var/www/mymusic/cover`) |
| Musikdaten | `music.db.path` (Standard `music.db` im Arbeitsverzeichnis, im Dev-Modus `src/main/data/music.db`), überschreibbar mit `-Dmusic.db.path=…` oder `MUSIC_DB_PATH=…`; nur lesend geöffnet |

## 🧪 SQLite-Treiber im Native Image prüfen

Der Endpunkt `GET /sqlite/version` liefert das Ergebnis von `SELECT sqlite_version()`, z. B. `3.46.1`. Damit lässt sich prüfen, ob der xerial-Treiber samt nativer Bibliothek im nativen Executable auf dem Zielsystem läuft. Seit Quarkus 4 ist der Treiber `org.xerial:sqlite-jdbc` direkt eingebunden (`db-kind=other`), ohne die Quarkiverse-Extension, die mit Quarkus 4 nicht läuft; seine Native-Image-Konfiguration und die native Bibliothek für Linux/aarch64 bringt er selbst mit. Bei `UnsatisfiedLinkError` bzw. „No native library found for os.arch=aarch64“ wäre der Ausweg der reine Java-Treiber sqlite4j (kopiert die ganze DB beim Öffnen in den RAM).

```bash
MUSIC_DB_PATH=/pfad/music.db ./albums-backend-1.0.0-SNAPSHOT-runner
curl http://localhost:8080/sqlite/version
```
