<div align="center">

# 💿 Album Collection Backend

**Ein schnelles, datenbankfreies REST-Backend für eine private Musiksammlung mit rund 68.000 Alben.**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Quarkus](https://img.shields.io/badge/Quarkus-3.33-4695EB?logo=quarkus&logoColor=white)](https://quarkus.io)
[![GraalVM Native](https://img.shields.io/badge/GraalVM-Native%20Image-F29111?logo=oracle&logoColor=white)](https://www.graalvm.org/)
[![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger%20UI-85EA2D?logo=swagger&logoColor=black)](#-api-dokumentation)
[![Keine Datenbank](https://img.shields.io/badge/Datenbank-keine-lightgrey)](#-was-ist-das-besondere)

[Was ist das Besondere?](#-was-ist-das-besondere) ·
[Endpunkte](#-endpunkte) ·
[Album-Suche](#-get-albums) ·
[Daten](#-datenquellen) ·
[Bauen & Starten](#-bauen--starten)

</div>

---

## 🎧 Worum geht es?

Dieses Backend liefert alles, was das Frontend einer großen Plattensammlung braucht: Alben mit Filtern, Sortierung und Volltextsuche, dazu Detailseiten zu Album-Artists, Labels, Ländern, Städten, Genres, Styles, Jahren und Jahrzehnten sowie eine Weltkarten-Übersicht.

Die Daten entstehen in einer externen Build-Pipeline als JSON-Dateien. Das Backend lädt sie beim Start komplett in den Arbeitsspeicher und beantwortet jede Anfrage direkt daraus. Das Frontend wird statisch aus demselben Prozess ausgeliefert, es ist also **ein einziges Programm** für die ganze Anwendung.

```mermaid
flowchart LR
    P[Build-Pipeline] -->|JSON-Dateien| B
    subgraph B[Quarkus Backend · ein Prozess]
        direction TB
        M[(Alles im<br/>Arbeitsspeicher)]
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
| 🗄️ **Keine Datenbank** | Die komplette Sammlung (`library.json`, ca. 55 MB, ~68.000 Einträge) liegt im Speicher. Kein Datenbankserver, kein Schema, keine Migrationen. |
| ⚡ **Schnell** | Beim Start wird alles vorbereitet: Suchtexte in Kleinschreibung, geparste Datumswerte, Indizes für Artist, Land, Stadt, Genre, Style und Label, einmal vorsortierte Listen pro Sortierfeld. Eine Anfrage vergleicht nur noch fertige Werte. Wiederkehrende Strings werden geteilt, damit der Speicherbedarf klein bleibt. |
| 📦 **Ein natives Executable** | Mit GraalVM entsteht ein natives Programm für Linux, macOS oder Windows. Kein Docker, kein Webserver, keine JVM auf dem Zielsystem nötig. |
| 🎯 **Exakte Filter** | Filter wie `genre=Rock` treffen genau `Rock`, nicht `Hard Rock` oder `Rock & Roll`. Groß-/Kleinschreibung ist egal, bei Listenfeldern zählt jedes einzelne Element. |
| 🌍 **Robust beim Start** | Nur `library.json` ist Pflicht. Fehlt eine der Detail-Dateien, startet die Anwendung trotzdem mit einer Warnung und der betroffene Endpunkt liefert `404`. |
| 🗜️ **Schlanke Übertragung** | Antworten werden je nach `Accept-Encoding` komprimiert. `/world` liegt bereits beim Start gzip-komprimiert vor und unterstützt `ETag` / `304 Not Modified`. |
| 📖 **Selbstdokumentierend** | Alle Endpunkte stehen mit Parametern und Antwortcodes in der OpenAPI-Spezifikation und in der Swagger UI. |

## 🔌 Endpunkte

| Methode | Pfad | Beschreibung | Parameter |
|---|---|---|---|
| `GET` | [`/albums`](#-get-albums) | Alben filtern, sortieren, durchsuchen, seitenweise | [viele](#filter) |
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

Alle Detail-Endpunkte antworten mit `400`, wenn kein Parameter übergeben wird, und mit `404`, wenn nichts gefunden wird.

---

### 📀 GET /albums

Das Herzstück: eine gefilterte, sortierte und seitenweise Liste von Alben. Versteckte Alben (`hidden: true`) werden nie ausgeliefert.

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
      "popularity": 0.87,
      "reissue": false,
      "fan": true,
      "favorite": true,
      "owned": true,
      "tino": false,
      "wire": true,
      "wishlist": false,
      "hidden": false,
      "dateFirstRelease": "1971-02-01",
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

### GET /yearsAndDecades

Alle vorhandenen Erscheinungsjahre und Jahrzehnte als Listen, z. B. für Filter-Auswahlen im Frontend. Quelle ist `releaseYears.json`.

```json
{
  "releaseYears": ["1967", "1968", "…"],
  "decades": ["1960", "1970", "…"]
}
```

### GET /albumArtist · /publisher

Details zu einem Album-Artist (`albumArtists.json`) oder einem Label (`publisher.json`). Der Eintrag wird so zurückgegeben, wie er in der Datei steht.

```http
GET /albumArtist?name=Can
GET /albumArtist?discogsId=22917
GET /publisher?name=Warp Records
GET /publisher?discogsId=23528
```

- `name` sucht exakt, Groß-/Kleinschreibung egal.
- Sind beide Parameter gesetzt, hat `discogsId` Vorrang.

### GET /country · /city · /genre · /style

Details zu Ländern, Städten, Genres und Styles. Funktioniert wie `/publisher`, nur mit `name` und `key` statt `discogsId`.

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
- Städtenamen können mehrdeutig sein: `name` liefert den ersten Treffer, `key` (z. B. `Portland, United Kingdom`) die konkrete Stadt.
- Länder: `name` sucht im Feld `code` (z. B. `Germany`) und in allen Sprachen des Objekts `name` (`{"en": "Germany"}`). `iso` (z. B. `JP`) hat Vorrang vor `key` und `name`, leere `iso`-Werte werden ignoriert.

### GET /year · /decade

Der passende Eintrag aus `year.json` bzw. `decade.json`.

```http
GET /year?year=2026
GET /decade?decade=1980
GET /decade?decade=1980s
```

- Der Wert darf in der Datei als Zahl (`2026`) oder als Text (`"2026"`) stehen.
- Bei `decade` wird ein angehängtes `s` ignoriert, falls ohne nichts gefunden wird.

### GET /world

Liefert die komplette `world.json` unverändert. Die Datei wird beim Start geladen, auf gültiges JSON geprüft und einmal gzip-komprimiert. Der Endpunkt setzt ein `ETag`, bei unverändertem Inhalt antwortet er mit `304 Not Modified`.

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

Die Dateien kommen aus einer externen Build-Pipeline und sind nicht Teil des Repositorys (`src/main/resources/` ist in `.gitignore`). Die Pipeline kopiert sie an folgende Orte:

| Datei | Inhalt | Endpunkt | Pflicht |
|---|---|---|:-:|
| `library.json` | Alle Alben | `/albums` | ✅ |
| `releaseYears.json` | Erscheinungsjahre | `/yearsAndDecades` | – |
| `albumArtists.json` | Album-Artists | `/albumArtist` | – |
| `publisher.json` | Labels | `/publisher` | – |
| `countries.json`, `cities.json` | Länder und Städte | `/country`, `/city` | – |
| `genres.json`, `styles.json` | Genres und Styles | `/genre`, `/style` | – |
| `year.json`, `decade.json` | Jahre und Jahrzehnte | `/year`, `/decade` | – |
| `world.json` | Weltübersicht | `/world` | – |
| `META-INF/resources/…` | Frontend (`index.html`, `style.css`, `main.js`, …) | `/` | – |

Alle Dateien liegen unter `src/main/resources/`. Alternativ lässt sich jede JSON-Datei über einen absoluten Pfad in `application.properties` einbinden, z. B.:

```properties
library.json.path=/data/library.json
publisher.json.path=/data/publisher.json
```

Die Cover-Bilder für das Frontend synchronisiert die Pipeline direkt mit dem Server.

## 🚀 Bauen & Starten

**Voraussetzungen:** Java 21 und Maven. Für das native Executable zusätzlich GraalVM bzw. Mandrel.

### Entwicklungsmodus

Mit Live-Reload und Swagger UI unter `http://localhost:8080/swagger-ui/`:

```bash
./mvnw quarkus:dev -Dquarkus.analytics.disabled=true
```

### Natives Executable

```bash
./mvnw clean package -Dnative -Dquarkus.analytics.disabled=true
```

Das Ergebnis ist ein einzelnes Programm, das ohne zusätzliche Systemabhängigkeiten läuft. Die JSON-Dateien aus `src/main/resources/` werden mit eingebaut.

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

## 🧱 Projektstruktur

```
src/main/java/com/hss/
├── album/        GET /albums – Laden, Indizes, Filter, Sortierung
├── years/        GET /yearsAndDecades
├── artist/       GET /albumArtist
├── publisher/    GET /publisher
├── country/      GET /country
├── city/         GET /city
├── genre/        GET /genre
├── style/        GET /style
├── year/         GET /year
├── decade/       GET /decade
├── world/        GET /world
└── common/       Gemeinsame Bausteine (JsonEntityCatalog, PagedResponse, …)
```

Ein neuer Detail-Typ ist schnell ergänzt: Die gemeinsame Logik steckt in `com.hss.common.JsonEntityCatalog`. Es reichen eine kleine Service-Klasse (Dateiname, ggf. zusätzliche Suchfelder) und eine Resource-Klasse.

## ⚙️ Konfiguration

Die wichtigsten Einstellungen aus `application.properties`:

| Einstellung | Wert |
|---|---|
| Port | `8080` (alle Interfaces) |
| Komprimierung | aktiv (gzip/deflate/brotli je nach `Accept-Encoding`) |
| CORS | aktiv, alle Origins erlaubt, Methoden `GET` und `POST` |
| Swagger UI | immer eingebunden, unter `/swagger-ui` |
| SQLite-Datei | `sqlite.path` (Standard `test.db` im Arbeitsverzeichnis), überschreibbar mit `-Dsqlite.path=…` oder `SQLITE_PATH=…` |

## 🧪 SQLite-Test (Umstellung in Arbeit)

Als Vorbereitung für die Umstellung von JSON-Dateien auf eine SQLite-Datei ist die Extension `quarkus-jdbc-sqlite` (xerial `sqlite-jdbc`, Zugriff per JDBC über Agroal, ohne Hibernate) eingebunden. Der Endpunkt `GET /sqlite/version` liefert das Ergebnis von `SELECT sqlite_version()`, z. B. `3.46.1`. Damit lässt sich prüfen, ob der Treiber samt nativer Bibliothek im nativen Executable auf dem Zielsystem läuft.

```bash
./albums-backend-1.0.0-SNAPSHOT-runner -Dsqlite.path=/pfad/test.db
curl http://localhost:8080/sqlite/version
```

Das native Executable bettet die SQLite-Bibliothek für die Plattform ein, für die gebaut wird. Für den Raspberry Pi also auf dem Pi selbst oder für `linux/arm64` bauen.
