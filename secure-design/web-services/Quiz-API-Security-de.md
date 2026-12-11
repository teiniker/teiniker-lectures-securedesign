# Quiz: Grundlagen der API-Sicherheit

Die folgenden Fragen beziehen sich auf die Beispiele in diesem Verzeichnis.
Jede Frage hat vier Antwortmöglichkeiten, und **1 bis 4 Antworten sind richtig**.
Wählen Sie **alle** richtigen Antworten aus.


## Fragen

### Frage 1: TLS und Basic Authentication

Ein Client greift auf `SpringBoot-ArticleService-BasicAuth` zu mit:

```
$ curl -v -k -u homer:homer https://localhost:8443/articles

GET /articles HTTP/1.1
Host: localhost:8443
Authorization: Basic aG9tZXI6aG9tZXI=
```

Welche Aussagen sind richtig?

- [ ] A) Die Option `-k` deaktiviert die Verschlüsselung der Verbindung,
  sodass der `Authorization`-Header im Klartext gesendet wird.
- [ ] B) Die Option `-k` deaktiviert die Überprüfung des
  Serverzertifikats, wodurch ein Man-in-the-Middle-Angriff möglich wird.
- [ ] C) Da die Zugangsdaten Base64-kodiert sind, kann Basic
  Authentication sicher über unverschlüsseltes HTTP verwendet werden.
- [ ] D) Jeder, der den Header lesen kann, kann
  `aG9tZXI6aG9tZXI=` zu `homer:homer` dekodieren.


### Frage 2: Keystore und Truststore

Die Java-Clients in `api-clients` verbinden sich mit einem Server, der ein
selbstsigniertes Zertifikat verwendet, das in `server.jks` gespeichert ist.

Welche Aussagen sind richtig?

- [ ] A) `server.jks` auf den Client zu kopieren und als Truststore zu
  verwenden ist keine gute Idee, da dadurch der private Schlüssel des
  Servers verteilt wird.
- [ ] B) Der Truststore des Clients muss den privaten Schlüssel des
  Servers enthalten, um das Zertifikat des Servers zu überprüfen.
- [ ] C) Bevor man `Trust this certificate?` mit `yes` beantwortet, sollte
  der Fingerprint des Zertifikats mit einer vertrauenswürdigen Quelle
  verglichen werden.
- [ ] D) Das Passwort eines Truststores schützt keine geheimen Schlüssel,
  sondern die Integrität der Datei.


### Frage 3: Speicherung von Passwörtern

In `SpringBoot-ArticleService-BasicAuth-DB` ist das Passwort von `burns`
gespeichert als:

```
$2a$10$VklAal7VhCAQckGzQbM0B.qtXg/JUfLDOahUbpiFeBfkXGnqAIcNK
```

Welche Aussagen sind richtig?

- [ ] A) `10` ist der Kostenfaktor, d.h. BCrypt verwendet 2^10
  Iterationen seines Key-Setups.
- [ ] B) Der Salt wird zusammen mit dem Hash im selben String gespeichert.
- [ ] C) Zwei Benutzer mit demselben Passwort erhalten unterschiedliche
  BCrypt-Werte.
- [ ] D) Verglichen mit einem einfachen SHA-256-Hash kann ein
  Passwort-Cracker wie John the Ripper weit weniger Versuche pro Sekunde
  testen.


### Frage 4: Passwortrichtlinie

Ein Service verwendet Passwörter als **einzigen** Authentifizierungsfaktor.
Welche Regeln sind konform mit NIST SP 800-63B-4?

- [ ] A) Passwörter müssen mindestens 15 Zeichen lang sein.
- [ ] B) Neue Passwörter werden mit einer Blocklist häufig verwendeter
  und kompromittierter Passwörter verglichen.
- [ ] C) Passwörter müssen alle 90 Tage geändert werden.
- [ ] D) Benutzer dürfen Passwörter aus einem Passwortmanager einfügen.


### Frage 5: Autorisierung auf Funktionsebene

In `SpringBoot-ArticleService-Authorization-Method` enthält die
`SecurityFilterChain`:

```Java
.requestMatchers("/articles/**").permitAll()
```

Die Controller-Methoden sind annotiert, z.B.:

```Java
@PreAuthorize("hasRole('ROLE_ADMIN')")
@GetMapping
ResponseEntity<?> findAll() { ... }

@PreAuthorize("hasRole('ROLE_USER')")
@GetMapping("/{id}")
ResponseEntity<Article> findById(@PathVariable Long id) { ... }
```

Benutzer: `burns` (Rollen `ADMIN`, `USER`), `homer` (Rolle `USER`).

Welche Aussagen sind richtig?

- [ ] A) `GET /articles` ohne Zugangsdaten liefert `200 OK`, da die
  Filter Chain `permitAll()` verwendet.
- [ ] B) `GET /articles` als `homer` liefert `403 Forbidden`.
- [ ] C) `GET /articles/1` als `homer` liefert `200 OK`.
- [ ] D) Wird die Klasse `MethodSecurityConfig` gelöscht, werden die
  `@PreAuthorize`-Annotationen ignoriert, und anonyme Clients können
  Artikel löschen.


### Frage 6: Autorisierung auf Objektebene

`SpringBoot-BookService-UUID` verwendet zufällige UUIDs als Buch-IDs:

```
GET /books/da42b451-11e1-4ac9-be5e-dd3b767be1ba
```

Welche Aussagen sind richtig?

- [ ] A) UUIDs machen das Durchzählen von Objekt-IDs (`/books/1`,
  `/books/2`, ...) praktisch unmöglich.
- [ ] B) UUIDs implementieren Autorisierung auf Objektebene, daher sind
  keine weiteren Zugriffsprüfungen nötig.
- [ ] C) Fortlaufende IDs wären genauso sicher, solange
  `GET /books` eine Authentifizierung erfordert.
- [ ] D) Eine korrekte Autorisierung auf Objektebene prüft bei jedem
  Zugriff, ob der authentifizierte Benutzer auf genau dieses Objekt
  zugreifen darf.


### Frage 7: JSON Web Tokens

In `SpringBoot-Book-Authorization-jwt` erhält der Benutzer `student` ein
signiertes Token (HS256) mit dem Payload:

```json
{
  "iss": "https://localhost:8443",
  "sub": "student",
  "exp": 1796738563,
  "scope": "books:read"
}
```

Welche Aussagen sind richtig?

- [ ] A) Der Payload ist mit HS256 verschlüsselt, daher können darin
  bedenkenlos Geheimnisse abgelegt werden.
- [ ] B) Ändert `student` den Scope auf `books:read books:write`, wird das
  Token mit `401 Unauthorized` abgelehnt, da die Signatur nicht mehr
  übereinstimmt.
- [ ] C) Jeder, der das Token besitzt, kann dessen Claims lesen, ohne den
  geheimen Schlüssel zu kennen.
- [ ] D) Da der Server zustandslos ist, kann er ein gestohlenes Token
  sofort widerrufen.


### Frage 8: JWT-Konfiguration

Die `SecurityConfig` des JWT-Beispiels enthält:

```Java
if(key.length < 32)
    throw new IllegalStateException("JWT secret must have at least 256 bits!");
...
NimbusJwtDecoder.withSecretKey(key)
        .macAlgorithm(MacAlgorithm.HS256)
        .build();
...
.requestMatchers(GET, "/books/**").hasAuthority("SCOPE_books:read")
.requestMatchers(DELETE, "/books/**").hasAuthority("SCOPE_books:write")
.anyRequest().denyAll()
```

Welche Aussagen sind richtig?

- [ ] A) Die Mindestschlüssellänge macht einen Offline-Brute-Force-Angriff
  auf den geheimen Schlüssel mithilfe eines abgefangenen Tokens
  undurchführbar.
- [ ] B) Die Festlegung des Algorithmus auf `HS256` verhindert
  Algorithm-Confusion-Angriffe, z.B. ein Token mit `"alg": "none"`.
- [ ] C) `anyRequest().denyAll()` blockiert alle Endpunkte, die nicht
  explizit aufgeführt sind, auch für Clients mit einem gültigen Token.
- [ ] D) Ein gültiges Token mit dem Scope `books:read`, das an
  `DELETE /books/{id}` gesendet wird, führt zu `403 Forbidden`, während
  ein abgelaufenes Token zu `401 Unauthorized` führt.


### Frage 9: Eingabevalidierung

In `SpringBoot-BeanValidation-Book` wird die ISBN validiert mit:

```Java
@Pattern(regexp="^[0-9]{3}-[0-9]{10}$", message="Invalid ISBN format!")
private String isbn;
```

Welche Aussagen sind richtig?

- [ ] A) Ist der Parameter der Controller-Methode nicht mit `@Valid`
  annotiert, wertet Spring die Constraints trotzdem automatisch aus.
- [ ] B) Eine ungültige ISBN wird trotzdem gespeichert, und es wird eine
  Warnung in die Logdatei geschrieben.
- [ ] C) Das Pattern beschreibt, was erlaubt ist, und lehnt alles andere
  ab (Allowlist-Ansatz).
- [ ] D) Bean Validation ersetzt die Notwendigkeit parametrisierter
  SQL-Abfragen in der Persistenzschicht.


### Frage 10: API-Monitoring

`SpringBoot-Actuator` ist konfiguriert mit:

```
management.endpoints.web.exposure.include=*
management.endpoint.env.show-values=ALWAYS
```

Ein Angreifer führt `gobuster` gegen den Service aus und findet
`/actuator/env` und `/actuator/heapdump` mit Status `200`.

Welche Aussagen sind richtig?

- [ ] A) Ein Heap Dump enthält nur Klassennamen und Statistiken, daher
  gibt er keine sensiblen Daten preis.
- [ ] B) Es sollten nur die benötigten Endpunkte freigegeben werden (z.B.
  `include=health,info`), und Management-Endpunkte sollten
  Authentifizierung und Autorisierung erfordern.
- [ ] C) Meldet `gobuster` `401` oder `403` für einen Pfad, existiert der
  Endpunkt nicht.
- [ ] D) `/actuator/env` ist harmlos, da es nur die Namen von
  Umgebungsvariablen anzeigt, niemals deren Werte.


## Antworten

### Antwort 1: B, D

* A) Falsch. `-k` (`--insecure`) deaktiviert nicht die Verschlüsselung.
    Die Verbindung ist verschlüsselt, aber der Client prüft nicht,
    **mit wem** er kommuniziert.
* B) Richtig. Ein Angreifer kann sein eigenes Zertifikat vorlegen und
    den gesamten Datenverkehr lesen oder verändern, einschließlich der
    Zugangsdaten.
* C) Falsch. Base64 ist eine **Kodierung, keine Verschlüsselung**. Basic
    Authentication muss immer mit TLS kombiniert werden.
* D) Richtig. `echo 'aG9tZXI6aG9tZXI=' | base64 --decode` gibt
    `homer:homer` aus. Die Zugangsdaten werden mit **jedem** Request
    gesendet.


### Antwort 2: A, C, D

* A) Richtig. Es sollte nur das Zertifikat exportiert
    (`keytool -exportcert`) und in einen neuen Truststore importiert
    werden. Wer den privaten Schlüssel besitzt, kann sich als der
    Server ausgeben.
* B) Falsch. Ein Truststore enthält **nur Zertifikate**
    (`trustedCertEntry`). Der private Schlüssel verlässt niemals den
    Server.
* C) Richtig. Das ist der Moment, in dem Vertrauen hergestellt wird.
    Wird das Zertifikat eines Angreifers importiert, vertraut der Client
    dem Angreifer.
* D) Richtig. Niemand sollte unbemerkt sein eigenes Zertifikat
    hinzufügen können.


### Antwort 3: A, B, C, D

* A) Richtig. `$2a$` kennzeichnet die BCrypt-Version, `10` ist der
    Kostenfaktor. Er kann erhöht werden, wenn die Hardware schneller wird.
* B) Richtig. Die 22 Zeichen nach `$10$` sind der Salt, gefolgt vom Hash.
* C) Richtig. Jedes Passwort erhält einen zufälligen Salt, daher
    funktionieren vorberechnete Tabellen (Rainbow Tables) nicht, und
    jeder Hash muss einzeln angegriffen werden.
* D) Richtig. SHA-256 ist darauf ausgelegt, schnell zu sein, BCrypt ist
    absichtlich langsam. Dadurch werden Offline-Brute-Force-Angriffe
    deutlich aufwändiger.


### Antwort 4: A, B, D

* A) Richtig. Für Ein-Faktor-Authentifizierung verlangt NIST mindestens
    15 Zeichen (nur 8, wenn das Passwort Teil einer MFA ist).
* B) Richtig. Blocklists ersetzen Kompositionsregeln, die zu
    vorhersehbaren Passwörtern wie `Password1!` führen.
* C) Falsch. NIST empfiehlt **keine periodischen Änderungen**. Eine
    Änderung wird nur bei Hinweisen auf eine Kompromittierung erzwungen.
* D) Richtig. Passwortmanager, Autofill und Einfügen sollten erlaubt
    sein.


### Antwort 5: B, C, D

* A) Falsch. Die Filter Chain lässt den Request passieren, aber
    `@PreAuthorize` verweigert dem anonymen Benutzer den Zugriff. Spring
    Security fordert eine Authentifizierung an und liefert
    `401 Unauthorized`.
* B) Richtig. `homer` ist authentifiziert, hat aber nicht `ROLE_ADMIN`.
* C) Richtig. `homer` hat `ROLE_USER`.
* D) Richtig. `@EnableGlobalMethodSecurity(prePostEnabled = true)`
    aktiviert `@PreAuthorize`. Ohne diese Annotation werden die
    Annotationen stillschweigend ignoriert, und wegen `permitAll()` ist
    die API für jeden offen. Die Anwendung startet trotzdem ohne Fehler.
    Defense in Depth: Schränken Sie auch die URLs in der Filter Chain ein,
    und testen Sie die erwarteten `401`- und `403`-Antworten.


### Antwort 6: A, D

* A) Richtig. Eine zufällige UUID enthält 122 Zufallsbits und kann in
    der Praxis nicht erraten werden.
* B) Falsch. UUIDs machen IDs nur schwer zu erraten (Security through
    Obscurity). In diesem Beispiel liefert `GET /books` sogar alle IDs,
    und jeder Client kann jedes Buch per `PUT` oder `DELETE` bearbeiten.
    Das ist Broken Object Level Authorization (OWASP API1:2023).
* C) Falsch. Authentifizierung beantwortet nicht die Frage, ob ein
    Benutzer auf ein **bestimmtes** Objekt zugreifen darf. Jeder
    authentifizierte Benutzer könnte trotzdem alle Bücher durchzählen und
    darauf zugreifen.
* D) Richtig. Z.B. wird der Besitzer mit jedem Buch gespeichert und bei
    jedem Zugriff mit dem authentifizierten Principal verglichen.


### Antwort 7: B, C

* A) Falsch. HS256 ist eine **Signatur** (HMAC), keine Verschlüsselung.
    Header und Payload sind nur Base64URL-kodiert.
* B) Richtig. Der `JwtDecoder` berechnet den HMAC mit dem geheimen
    Schlüssel neu. Ohne den Schlüssel kann `student` keine gültige
    Signatur erzeugen. Die Signatur garantiert **Integrität und
    Authentizität**.
* C) Richtig. Die Claims können z.B. mit jwt.io dekodiert werden. Legen
    Sie niemals Geheimnisse oder sensible personenbezogene Daten in einem
    JWT ab.
* D) Falsch. Da der Server keine Tokens speichert, kann er sie **nicht**
    widerrufen. Ein gestohlenes Token ist gültig, bis es abläuft. Das
    Beispiel begrenzt den Schaden durch eine kurze Lebensdauer
    (10 Minuten) und Scopes.


### Antwort 8: A, B, C, D

* A) Richtig. Bei HS256 hängen alle Tokens vom geheimen Schlüssel ab.
    Ein kurzer Schlüssel könnte per Brute Force anhand eines abgefangenen
    Tokens gefunden werden, wonach ein Angreifer beliebige Tokens fälschen
    kann. RFC 7518 verlangt mindestens 256 Bit.
* B) Richtig. Der `alg`-Header wird vom Client kontrolliert. Der Server
    muss entscheiden, welcher Algorithmus gültig ist.
* C) Richtig. Das ist **Default Deny**: Ein später hinzugefügter Endpunkt
    (z.B. `POST /books`) ist blockiert, bis eine Regel definiert wird.
    Mit `anyRequest().authenticated()` würde jedes gültige Token Zugriff
    erhalten, unabhängig von seinem Scope.
* D) Richtig. Ein gültiges Token bedeutet erfolgreiche Authentifizierung,
    aber der fehlende Scope `books:write` führt zu einem
    Autorisierungsfehler (`403`). Ein abgelaufenes Token scheitert an der
    Authentifizierung (`401`).


### Antwort 9: C

* A) Falsch. Ohne `@Valid` werden die Constraints **nicht ausgewertet**,
    und jeder Wert wird akzeptiert.
* B) Falsch. Spring wirft eine `MethodArgumentNotValidException`, und der
    Client erhält `400 Bad Request`. Das Buch wird nicht gespeichert.
* C) Richtig. Festzulegen, was erlaubt ist, ist robuster als der Versuch,
    alle gefährlichen Eingaben aufzuzählen (Blocklist).
* D) Falsch. Eingabevalidierung ist eine zusätzliche Schicht (Defense in
    Depth). Sie ersetzt weder Output Encoding noch parametrisierte
    Abfragen, da nicht jedes Feld so streng eingeschränkt werden kann.


### Antwort 10: B

* A) Falsch. Ein Heap Dump enthält den **Speicherinhalt** der JVM,
    einschließlich Zugangsdaten, Tokens, Session-Daten und Schlüssel.
* B) Richtig. Zusätzlich: Sensible Endpunkte deaktivieren, niemals Werte
    anzeigen, TLS verwenden und die Management-Endpunkte auf einem
    separaten Port betreiben, der aus dem Internet nicht erreichbar ist.
* C) Falsch. `401` und `403` bedeuten, dass der Endpunkt **existiert**,
    aber geschützt ist. Nur `404` bedeutet, dass er nicht existiert.
* D) Falsch. Mit `show-values=ALWAYS` werden die Werte angezeigt, z.B.
    Datenbank-URLs, Passwörter und API-Keys.


*Egon Teiniker, 2017-2026, GPL v3.0*
