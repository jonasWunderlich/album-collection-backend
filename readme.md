# Album Collection Quarkus Backend

Dies ist ein Backend das Endpunkte bereitstellt um Inhalte aus einer Musiksammlung zurückzugeben.
Die vollständigen Daten werden aus einer JSON Datei beim Start der Applikation in den Memory geladen. Damit wird vollständig auf eine externe Datenbank verzichtet. Die JSON ist etwa 55 MB groß und enthält ca. 68'000 Einträge. Auch das Frontend wird statisch mit im Quarkus Backend ausgeliefert.

Diese Dateien werden in einer externen Build-Pipeline verarbeitet und an folgende Orte kopiert:

- Die Daten liegen unter src/main/resources/***library.json***

- Die Album-Artist-Details liegen unter src/main/resources/***albumArtists.json***

- Die Label-Details liegen unter src/main/resources/***publisher.json***

- Die Länder, Städte, Genres und Styles liegen unter src/main/resources/***countries.json, cities.json, genres.json, styles.json***

- Die Welt-Übersicht liegt unter src/main/resources/***world.json***

- Die Jahre und Jahrzehnte liegen unter src/main/resources/***year.json, decade.json***

- Das Frontend liegt unter src/main/resources/META-INF/***index.html, style.css, main.js ...***

Von albumArtists.json, publisher.json, countries.json, cities.json, genres.json, styles.json, year.json, decade.json und world.json behält das Backend beim Laden nur die Felder, die das Frontend liest. Alle anderen Felder werden verworfen. Die Liste pro Datei steht in `com.hss.common.FrontendFields`. Soll das Frontend ein neues Feld anzeigen, muss es dort ergänzt werden.

Die Bilder welche für das Frontend noch benötigt werden werden in der schon genannten Pipeline direkt mit dem Server synchronisisert.

## Endpunkte

Es gibt folgende Endpunkte um diese Einträge auszulesen

### GET albums

Gibt eine gefilterte Liste von Metadaten zu Alben zurück.

Der Rückgabewert hat folgende struktur.

    {
    "content": [
        {
        "albumArtist": [
            "string"
        ],
        "artist": "string",
        "title": "string",
        "releaseYear": 0,
        "releaseDate": "string",
        "addedDate": "string",
        "publisher": [
            "string"
        ],
        "genre": [
            "string"
        ],
        "style": [
            "string"
        ],
        "country": "string",
        "city": "string",
        "rating": 0,
        "reissue": true,
        "fan": true,
        "favorite": true,
        "owned": true,
        "tino": true,
        "wire": true,
        "wishlist": true,
        "hidden": true,
        "dateFirstRelease": "string",
        "urlAlbum": "string",
        "urlArtist": "string",
        "urlCover": "string",
        "urlVideo": "string",
        "urlWikipedia": "string"
        }
    ],
    "page": 0,
    "size": 0,
    "totalElements": 0,
    "totalPages": 0
    }

### GET yearsAndDecades

Gibt alle vorhandenen releaseYears und decades als Listen zurück

Der Rückgabewert hat folgende Struktur.

{
  "releaseYears": [
    "string"
  ],
  "decades": [
    "string"
  ]
}

### GET albumArtist

Gibt die Details eines Album Artists aus der albumArtists.json zurück.

Es muss entweder `name` (exakter Treffer, Groß-/Kleinschreibung egal) oder `discogsId` übergeben werden. Sind beide gesetzt, hat `discogsId` Vorrang.

    GET /albumArtist?name=Can
    GET /albumArtist?discogsId=22917

Die Datei ist ein Array von Artist-Objekten, gesucht wird über das Feld `name` bzw. `discogsId`. Zurückgegeben wird der Eintrag so, wie er in der JSON steht. Ohne Parameter kommt 400, ohne Treffer 404.

### GET publisher

Gibt die Details eines Publishers (Labels) aus der publisher.json zurück. Funktioniert genauso wie `GET albumArtist`.

Es muss entweder `name` (exakter Treffer, Groß-/Kleinschreibung egal) oder `discogsId` übergeben werden. Sind beide gesetzt, hat `discogsId` Vorrang.

    GET /publisher?name=Warp Records
    GET /publisher?discogsId=23528

Der Endpunkt ist auch im Swagger/OpenAPI-Export (`target/generated-docs/openapi.json`) enthalten, genau wie `GET albumArtist`.

Die Datei ist ein Array von Label-Objekten, gesucht wird über das Feld `name` bzw. `discogsId`. Zurückgegeben wird der Eintrag so, wie er in der JSON steht. Ohne Parameter kommt 400, ohne Treffer 404. Fehlt die publisher.json, startet die Anwendung trotzdem und der Endpunkt liefert immer 404.

### GET country, city, genre, style

Geben die Details eines Landes, einer Stadt, eines Genres oder eines Styles aus der jeweiligen JSON zurück. Funktionieren wie `GET publisher`, nur mit `name` und `key` statt `discogsId`.

    GET /city?name=Osaka
    GET /city?key=Osaka, Japan
    GET /country?name=Germany
    GET /country?iso=JP
    GET /genre?name=Rock
    GET /style?name=Experimental

- Gesucht wird exakt, Groß-/Kleinschreibung egal. `key` hat Vorrang vor `name`. Ein `name` ohne Treffer wird auch als `key` probiert, `GET /city?name=Osaka, Japan` geht also auch.
- Städtenamen können mehrdeutig sein. Mit `name` kommt der erste Treffer aus der Datei, mit `key` (z. B. `Portland, United Kingdom`) die konkrete Stadt.
- Länder: `name` sucht in `code` (z. B. `Germany`) und in allen Sprachen des Objekts `name` (`{"en": "Germany"}`). Zusätzlich gibt es `iso` (z. B. `JP`) für das Feld `iso`, Vorrang vor `key` und `name`. Leere `iso`-Werte werden ignoriert.
- Ohne Parameter kommt 400, ohne Treffer 404. Fehlt eine Datei, startet die Anwendung trotzdem und der Endpunkt liefert immer 404.
- Die Endpunkte sind im Swagger/OpenAPI-Export enthalten.

Die gemeinsame Logik liegt in `com.hss.common.JsonEntityCatalog`. Für einen weiteren Typ reicht eine kleine Service-Klasse (Dateiname, ggf. zusätzliche Suchfelder) und eine Resource.

### GET world

Gibt die world.json zurück, mit den Feldern, die das Frontend liest.

    GET /world

Die Datei wird beim Start einmal geladen und auf gültiges JSON geprüft. Fehlt sie, startet die Anwendung trotzdem und der Endpunkt liefert 404. Der Endpunkt ist im Swagger/OpenAPI-Export enthalten.

### GET year, decade

Geben den Eintrag aus year.json bzw. decade.json zurück, dessen Feld `year` bzw. `decade` passt.

    GET /year?year=2026
    GET /decade?decade=1980
    GET /decade?decade=1980s

- Der Wert darf in der Datei als Zahl (`"year": 2026`) oder als Text (`"year": "2026"`) stehen.
- Bei `decade` wird ein angehängtes `s` ignoriert, falls es ohne nichts findet.
- Ohne Parameter kommt 400, ohne Treffer 404. Fehlt eine Datei, startet die Anwendung trotzdem und der Endpunkt liefert immer 404.
- Die Endpunkte sind im Swagger/OpenAPI-Export enthalten.

## Swagger UI

Mehr Informationen zu Filtermöglichkeiten sind in der Swagger UI zu finden.

    http://localhost:8080/swagger-ui/


## Run

### Build

Der Build enthält auch bereits einen Angular Build für die Auslieferung des Frontends.
Damit bauen wir ein natives Executable für Linux, macOS und Windows ohne zusätzliche Systemabhängigkeiten. Wir brauchen kein Docker, keine Datenbank und keinen Webserver.

    ./mvnw clean package -Dnative -Dquarkus.analytics.disabled=true

### Start

    ./mvnw quarkus:dev -Dquarkus.analytics.disabled=true

### Stop

    ./mvnw quarkus:stop -Dquarkus.analytics.disabled=true

### Logs

    tail -f target/quarkus-app/quarkus.log
