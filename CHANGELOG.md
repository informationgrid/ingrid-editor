# Changelog

## 8.5.3 (10.12.2026)

### Features

* KI-Anbindung im Editor (#9063)
* Editor: Schlagwort IZG-relevant als Merkmal anlegen (#9364)
* [SECURITY ISSUE] Tomcat - CVE-2026-101356 - HTTP2 (#9671)

### Bugfixes

* Indizierung dauert lange (#9200)
* Fehler beim Upload von Dokumenten im Verfahrensschritt "Unterrichtung über den Untersuchungsrahmen" (#9750)
* Monitoring-Meldung unberechtigt, Synchronisationsproblem? (#9805)

## 8.5.2 (12.11.2026)

### Features

* Mailbenachrichtigung bei Fehler in Indizierung (#9625)

### Bugfixes

* Fehler beim Upload von Dokumenten im Verfahrensschritt "Unterrichtung über den Untersuchungsrahmen" (#9720)
* JSON-Schema Validierung: property 'isHvd' is not evaluated (#9676)
* Import mit Adressreferenzen schlägt fehl (#9654)
* Migrationen im Editor können zu OutOfMemory führen (#9633)
* Daten-Dienste-Kopplung bleibt nach Geodatensatz-Löschung als „???“ bestehen (#9624)
* Heilquellenschutzgebietszone nicht veröffentlichbar (#9623)
* NPE in OGC API bei PUT von existierendem Dokument (#9621)
* Export von Ordnern: Adressreferenzen werden nicht mit exportiert (#9590)
* Anchor-Elemente für INSPIRE-Themen (#9481)
* [iPLug SE] [WARN] No URLs generated for fetch process. All urls fetched? (#163)
    
## 8.5.1 (21.10.2026)


### Bugfixes

* Swagger-Seite nicht aufrufbar (#9613)
* Metadaten für Geodienst: Dargestellte Daten (#9588)
* Kurzes Auftauchen eines Fehlerdialogs beim Anmelden mit Firefox (#9579)
* OGC API setzt "type" von neuen Dokumenten nicht korrekt (#9530)
    
## 8.5.0 (06.10.2026)

### Features

* Fehlermeldung keycloak-Server bei Anmeldung im Editor (#9444)
* Erstellung von RPM Paketen für RHEL 10 für InGrid Komponenten (#9371)
* Löschen einer Verbindung vorher prüfen (#9299)
* Merkmal "AdV" und Schlagwort "AdV-Produktgruppe" (Auswahlliste) aus Objektklasse Geodatendienst entfernen (#9265)
* Anzahl (Summe) der ausgewählten Datensätze beim Export anzeigen (#9220)
* Portal LUBW: Sachattribute mit Übermittlungsstufen 0 und 1 sollen im Portal angezeigt werden. (#9003)
* Codelist: Feld "AdV-Produktgruppe" - Codelist-Wert "INSPIRE Boden" entfernen (#8935)
* Neuer Verfahrensschritt: „Unterrichtung über den Untersuchungsrahmen“ (#8934)
* Schlagwörter für die Abgabe von MD an die Mobilithek angeben können (#8906)
* Beschreibungselement "Herstellungsprozess" sollte in ein normales editierbares Textfeld geändert werden (#8890)
* ISO Erweiterung für BAW-spezifische Felder (#8814)
* Update Java 17 LTS auf Java 25 LTS (#8697)
*  Checkbox "Erst mit Beginn des Auslegungszeitraumes veröffentlichen" überarbeiten (#7890)
* Automatisierte Archivierung (#7712)
* Angaben der Geokoordinaten vereinheitlichen (#7223)
* Anbindung keycloak an Active Directory - Anpassungen Editor (MVP) (#6545)
* applicationProfile - Anzeige im Editor (#6393)
* Umstellung von docker-registry.wemove.com auf registry.opencode.de (#2419)

### Bugfixes

* Zabbix Trigger feuern zu früh (#9541)
* Hochgeladene Dateien werden gelöscht durch automatische Speicherung (Regression) (#9540)
* Aktions-Button in UVP Monitoring hat falschen Stil (#9535)
* Korrekturen Simulationsdatenfelder Bautechnik (#9527)
* ingrid-with-opendata: Bezeichnung des Editors korrigieren (#9517)
* Fehlende CodelistId Info in LUBW-spezifischen Feldern (#9503)
* Editor leitet nicht korrekt weiter, wenn nicht eingeloggt (#9494)
* Fragen und Korrekturwünsche zu Export- und CSW-Varianten (#9490)
* Passwort ändern leitet falsch weiter (#9467)
* Export "Datensatz" nach IGE enthält Periodicity obwohl nicht definiert (#9465)
* Neu angelegter Benutzer hat nicht alle vorgesehenen Rechte (#9463)
* Einlieferung von Datensätzen via CSW-T erlaubt keine DateTime-Angaben ohne Zeitzone (#9452)
* IGE: automatisches Ausloggen funktioniert nicht (#9448)
* CSW-T Update leakt interne SQL Query (#9430)
* CSW-T Validierung: Fehlermeldung wird unhilfreich getrimmt (#9429)
* Fehler beim User Erstellung Fehler Dialog (#9428)
* CSW-T Update leakt stacktrace (#9356)
* ISO-Schemenvalidierungsfehler in der GDI-DE Testsuite schlägt bei Datengrundlage/Herkunft fehl (#9351)
* Layout von Versionshistorie verbessern (#9281)
* IGE: Veröffentlichungsdatum von Literaturverweise fehlen im ISO und Portal (#9269)
* Timeouts beim Harvesten einer CSW-Datenquelle werden nicht geloggt/führen nicht zum Abbruch (#9225)
* Details-Header von Objekten und Adressen schließt sich beim Wechsel zwischen unterschiedlichen Objektklassen (#9151)
* Ausgabe des Identifikators des CRS84 in ISO-XML korrigieren (#9004)
* Code-Liste 2000 - Mapping für deutsche Verweis-Typen korrigieren (#8783)
* ISO-XML-Ausgabe extentTypeCode fehlt bei Regionalschlüssel (#8691)
* Validierung Verweise für Pflichtfelder (#8648)
* Refactoring des Zabbix-Aufräumjobs und Dokumentation (#8319)
* Adresse ersetzen einschränken für Literatur-Adresse (#8078)
    
## 8.4.0 (03.07.2026)

### Features

* Kommunaler MDK ST, Anpassung ingrid-with-opendata Profil (#9025)
* Editor: zu CFD-Simulationen "Weitere Simulationsdaten" eingeben können (#8975)
* Anzeige der Kontexthilfe Buttons auch ohne Hover (#8948)
* Editor: Einführen von optionalen Sektionen und Erweiterung der optionalen Felder (#8939)
* BKG-MIS: Portal und ISO-XML: Dienst-MD - Ausgabe der räumlichen Auflösung (Maßstab,...) korrigieren (#8897)
* Konzeption Kategorisierte Combobox (#8709)
* Zeitbezug: Markierung der Pflichtfelder und Hilfetexte (#8660)
* Defaulteinstellung für Beschreibungselement "Identifikator der Datenquelle*"  (#8633)
* Keycloak-Behandlung aus dem Frontend entfernen (Security) (#8538)
* Rollenspezifische Bearbeitbarkeit von Feldern definieren (#8136)
* CSW-Schnittstelle auf IGE-NG umstellen (#6656)

### Bugfixes

* RaceCondition beim Schreiben des Audit-Logs in die Datenbank (#9251)
* ingrid-with-opendata: Export: 2x "Open-Data Index" als Export Format in drop-down, nur einer Funktioniert (#9233)
* Editor: "Eintrag bearbeiten" bei Tabelle (#9204)
* Löschen Button Ausrichtung bei Select-Boxen Suche ist falsch (#9161)
* Unvollständiges Mapping für "Datensätze" führt zu fehlenden Ergebnissen im Portal (#9135)
* Zabbix Jobs werden nicht abgebaut (#9097)
* Raumbezugssuche im Portal funktioniert nicht mehr (#9086)
* Fehler bei Zabbix-Service während der Indizierung (#9083)
* Zurücksetzen einer einzelnen Codeliste im Profil InGrid mit OpenData schlägt fehl (#9071)
* Anpassung Lucene Mapping für "Aktualität des Datensatzes" (#9055)
* Einige Felder werden bei der Freitextsuche nicht berücksichtigt (#8995)
* Indexierungsfehler in Archiv- bzw. LFS-Links (#8960)
* Baumupdates beim Anlegen mehrerer Dokumente gelichzeitig durch Assistent (#8952)
* Auswahl von BWaStr-Locator Einträge in mehreren Linien darstellen (#150)
* YX Koordinaten für weitere Projektionen mit der WMS Version 1.3.0 (#149)
* MapFish Aktualisierung (#148)
* Anordnung der Layer durch Drag und Drop unter Aktive Dienste  falsch (#147)
* Gruppenselektierung unter Aktive Dienste ist nicht korrekt (#146)
    
## 8.3.0 (01.04.2026)

### Features

* Minimallösung JSON MERGE PATCHes in der OGC-API Records Schnittstelle (#8868)
* Health Check für InGrid Editor (#8846)
* IGE: Messdaten (Allgmein) Selectboxen in Comboboxen ändern (#8796)
* Verbesserung des Index-Mappings für die Suche (#8788)
* Editor: OpenData-Objektklasse ("Datensatz) flexibilisieren (#8753)
* Editor: Felder für Grundlegende Werkstoffparameter umgestalten (#8714)
* Bautechnik Formular: Toggle Switch für Berechnungskonzepte (#8708)
* Builds, die auf gradle basieren, sollen automatisch die Erzeugung dependency LOCK files prüfen (#8693)
* CSW-T Import, Anpassung/Optimierung (#8692)
* Indizierung abschalten für einen Katalog (#8686)
* IGE: Vorschaugrafik aus LFS-Dateien Wählen (#8663)
* ingrid-with-opendata - Einbindung in anderen Profilen/Katalogen (#8650)
* IGE: Adresstypen-Auswahlliste für Objektklasse "Software" ergänzen (#8644)
* Integration Bautechnik-Felder in Editor wieder herstellen (#8643)
* Open Data - Raumbezug setzen Geo-Thesaurus (#8636)
* Beschreibungselement "Herstellungsprozess" sollte in ein normales editierbares Textfeld geändert werden (#8632)
* Suche im Portal sollte auch die Erläuterungstexte von Verweisen, insb. Download und Basisdaten, mitnehmen (#8625)
* Ergänzende Informationen "Für die Fachredaktion zuständige Dienststelle" als neues Feld (#8614)
* IGE: Abgedeckte Zeitspanne und Zielparameter in der Objektklasse zu Pflichtfelder machen (#8602)
* IGE: Bild hochladen Button entfernen oder Funktion anpassen (#8594)
* "Übernahme freie Einträge" Funktionalität aus IGE Classic Teil 2 (#8580)
* Kontexthilfe um Informationen für Fachredaktionen ergänzen (#8562)
* opensearch Schnittstelle erweitern um Abgabe der neuen OpenData-Metadaten (#8314)
* Editor - Objektklasse für OpenData in Geometadaten-Katalog integrieren können (#8313)
* Auftragsnr./-titel Felder durch Selectbox ersetzen (#8227)
* Unit Tests erstellen (#8080)
* Monitoring: Verbesserung der Synchronisation gelöschter UVP Dokumente  (#7017)
* DOI Registrierung/Aktualisierung über die DataCite REST-API implementieren (#6695)
* Erstellung BKG-Basisprofil für Editor NG (#6640)
* Umgang mit hochgeladenen Dateien beim Kopieren von Datensätzen (#6555)
* IGE-NG: Umstrukturierung uvp-upload-check (#5011)

### Bugfixes

* IGE: Untergeordnete Objekte werden nicht im Portal angezeigt (#8878)
* Bezeichnung von nicht zu veröffentlichenden neg. Vorprüfungen unglücklich (#8851)
* JSON Merge / Patch im Importer schlägt fehl bei updates (#8831)
* Code-Liste 2000 - Mapping für deutsche Verweis-Typen korrigieren (#8783)
* Seite Titel wird nicht immer angezeigt (#8769)
* Druckvorschau - Es wird nur die erste Seite gedruckt (#8752)
* UVP: Fehlermeldung Datensatz inkonsistent (#8743)
* Fehlertext korrigieren (#8664)
* "mit Schreibzugriff"-Schieberegler resettet nach "Auswahl"-Checkbox Aktivierung (#8638)
* Open Data - Angabe Link Ressource einfügen (#8637)
* Open Data - Angabe Link in Ressource (#8635)
* IGE: Raumbezüge von BWaStr.-Strecken Löschen fehlerhaft (#8600)
* Formatierungen bei der Mail mit Betreff "InGrid-Editor: Dataset expired" nicht mehr vorhanden (#8532)
* Veröffentlichungssteuerung bei Negative Vorprüfungen lässt sich nicht mehr auf ' Veröffentlichen' setzen (#8305)
* Doppelte IDs im Formular (#6251)
* Problem Katalog/CSW-Output (#143)
    
## 8.2.0 (12.01.2026)

### Features

* Ergänzender Hinweis im Dialog bei Auswahl Merkmale "INSPIRE konform" bzw. "INSPIRE nicht konform" (#8565)
* Ersetzen der until-destroy Bibliothek (#8541)
* Import auch unterhalb von Metadatensätzen ermöglichen (#8475)
* IGE: BWaStr.-Strecke zusätzlich als BBOX hinzufügen (#8473)
* Validierungsregel aus dem BAW-Profil vom IGE-Classic löschen (#8448)
* Einschränkung für Fachredakteure: Verschieben von Elementen im Themenbaum unterbinden (#8422)
* Nur Ordner mit veröffentlichten MD ans Portal liefern (#8418)
* IGE: Whitelist für URLs ohne Codeänderungen konifigurierbar machen (#8366)
* Beschreibungsfeld bei Sachattributen und Geometrien bitte dynamisch skalierbar machen (#8310)
* Editor: Validierung Datenformat in Katalogeinstellungen abschalten können (#8115)
* Umsetzungsticket, Raumbezugssystem-Codeliste durch Anbindung externe Registry erweitern (#7705)
* Umsetzungsticket: Verbesserung der Eingabe und Darstellung von Zeitbezügen (#7527)
* UVP-Editor - Aktivitätsbericht um Archivierung erweitern (#7525)
* ISO-XML von Dienst-Metadaten bereinigen: Abschnitt srv:coupledResource entfernen (#7233)
* "Übernahme freie Einträge" Funktionalität aus IGE Classic (#7063)
* Anzeige von Projektnummer und Projekttitel im Portal (#6713)
* Zoneless Angular (#6408)
* "Amtsintern" als default Einstellung für neue Datensätze (#6352)
* IGE: neue Dienstart "OGC API-Feature" (#6189)
* Anzeige WKTs im Editor verbessern (#5731)

### Bugfixes

* INSPIRE nicht konform Verhalten mit nicht evaluierten Konformität (#8589)
* Fehler beim Wechseln eines Datensatzes (#8573)
* Bug bei der Indizierung von LFS Links  (#8557)
* HTML-Ausgabe der OGC-API verbessern (#8553)
* Direkte Elasticsearch-Indizierung verliert Aktivierungsstatus (#8547)
* Fehler beim Entfernen einer Operation (#8539)
* Favoriten in kataloginternen Codelisten werden überschrieben/zurückgesetzt (#8531)
* Fehlende Informationen zum Raster-/Gridformat (#8509)
* Unerwünschte Anzeige Identifikator im Portal auf TEST (#8488)
* Editor: Anzeige langer Namen von hochgeladenen Dateien anpassen (#8480)
* Vorschau stimmt nicht mit dem Datensatz  Inhalt (#8474)
* Zabbix-Aufräumjob erzeugt Fehler bei ungültiger Email (#8412)
* INSPIRE Datensätze markiert mit "nicht konform" in JSON Schema Validierung aufnehmen (#8407)
* Editor: dateStamp in der ISO-Ansicht korrigieren (#8405)
* IGE: Umbenennung eines Ordners wird beim Erstellen einer Adresse nicht berücksichtigt (#8385)
* Formular kann nicht seitlich gescrollt werden (#8348)
* UVP Nummer optionen werden weiter angezeigt nach verhalten deaktivieren (#8304)
* Automatisierte Rollenzuweisung im Keycloak funktioniert nicht (#8300)
* Dashboard - "Zuletzt Veröffentlicht im Katalog" fehlerhaft, schließt Daten mit Bearbeitungsversion aus (#8116)
* Kontexthilfe bei "Dateien" fehlt in manchen Objektklassen (#8031)
* ISO Import übernimmt gco:Date nicht im erwarteten ISO-Zeitformat (#7776)
    
## Features

* Ergänzender Hinweis im Dialog bei Auswahl Merkmale "INSPIRE konform" bzw. "INSPIRE nicht konform" (#8565)
* Ersetzen der until-destroy Bibliothek (#8541)
* Import auch unterhalb von Metadatensätzen ermöglichen (#8475)
* IGE: BWaStr.-Strecke zusätzlich als BBOX hinzufügen (#8473)
* Validierungsregel aus dem BAW-Profil vom IGE-Classic löschen (#8448)
* Einschränkung für Fachredakteure: Verschieben von Elementen im Themenbaum unterbinden (#8422)
* Nur Ordner mit veröffentlichten MD ans Portal liefern (#8418)
* IGE: Whitelist für URLs ohne Codeänderungen konifigurierbar machen (#8366)
* Beschreibungsfeld bei Sachattributen und Geometrien bitte dynamisch skalierbar machen (#8310)
* Editor: Validierung Datenformat in Katalogeinstellungen abschalten können (#8115)
* Umsetzungsticket, Raumbezugssystem-Codeliste durch Anbindung externe Registry erweitern (#7705)
* Umsetzungsticket: Verbesserung der Eingabe und Darstellung von Zeitbezügen (#7527)
* UVP-Editor - Aktivitätsbericht um Archivierung erweitern (#7525)
* ISO-XML von Dienst-Metadaten bereinigen: Abschnitt srv:coupledResource entfernen (#7233)
* "Übernahme freie Einträge" Funktionalität aus IGE Classic (#7063)
* Anzeige von Projektnummer und Projekttitel im Portal (#6713)
* Zoneless Angular (#6408)
* "Amtsintern" als default Einstellung für neue Datensätze (#6352)
* IGE: neue Dienstart "OGC API-Feature" (#6189)
* Anzeige WKTs im Editor verbessern (#5731)

### Bugfixes

* INSPIRE nicht konform Verhalten mit nicht evaluierten Konformität (#8589)
* Fehler beim Wechseln eines Datensatzes (#8573)
* Bug bei der Indizierung von LFS Links  (#8557)
* HTML-Ausgabe der OGC-API verbessern (#8553)
* Direkte Elasticsearch-Indizierung verliert Aktivierungsstatus (#8547)
* Fehler beim Entfernen einer Operation (#8539)
* Favoriten in kataloginternen Codelisten werden überschrieben/zurückgesetzt (#8531)
* Fehlende Informationen zum Raster-/Gridformat (#8509)
* Unerwünschte Anzeige Identifikator im Portal auf TEST (#8488)
* Editor: Anzeige langer Namen von hochgeladenen Dateien anpassen (#8480)
* Vorschau stimmt nicht mit dem Datensatz  Inhalt (#8474)
* Zabbix-Aufräumjob erzeugt Fehler bei ungültiger Email (#8412)
* INSPIRE Datensätze markiert mit "nicht konform" in JSON Schema Validierung aufnehmen (#8407)
* Editor: dateStamp in der ISO-Ansicht korrigieren (#8405)
* IGE: Umbenennung eines Ordners wird beim Erstellen einer Adresse nicht berücksichtigt (#8385)
* Formular kann nicht seitlich gescrollt werden (#8348)
* UVP Nummer optionen werden weiter angezeigt nach verhalten deaktivieren (#8304)
* Automatisierte Rollenzuweisung im Keycloak funktioniert nicht (#8300)
* Dashboard - "Zuletzt Veröffentlicht im Katalog" fehlerhaft, schließt Daten mit Bearbeitungsversion aus (#8116)
* Kontexthilfe bei "Dateien" fehlt in manchen Objektklassen (#8031)
* ISO Import übernimmt gco:Date nicht im erwarteten ISO-Zeitformat (#7776)
    
## 8.1.0 (10.10.2025)

### Features

* Anzeige von Datensätzen mit Schreibrechten (#8163)
* ISO-Import mit Codelist-IDs und Values (#8119)
* Migration, Fehlerbehebung und weitere Themen (#8111)
* Änderung Fehlertext für LUBW-Profil (#8110)
* Andere "Hilfe" für Redakteure verlinken (#8109)
* Umsetzung Zusammenführung Datenrepository / Datenfinder (#8073)
* "Funktion/Button “Meine Objektarten(en)” im Editor für die Rolle Redakteur (#8039)
* Capabilities-Assistent in Diensten, auf denen jemand nur Leserechte hat, ausblenden (#8038)
* Kryptische Fehlermeldung sollte leicht verständlicher Text werden (#8027)
* Einschränkung des Funktionsumfangs für Rolle "Redakteur" (#7966)
* OGC API für EIA Format ertüchtigen (#7832)
* Aufräum-Job für Zabbix für Verfahren (#7824)
* E-Mail über abgelaufene Metadaten anpassen (#7785)
* Passwortgeschützte Dienste über Capabilites-Assistent anlegen (#7750)
* Inhalte der Migrations-Tabellen (Objektart, Merkmal, Geometrie) (#7602)
* Filterung/Kennzeichnung von WWA-AB-Daten im LfU-Bayern Portal (#7548)
* Export von Metadaten aus dem IGE direkt in eine CSW Schnittstelle (#7531)
* Refactoring der IGE-NG Dashboard Statistik (#7440)
* SKDV-OK, Definition Felder für Redakteure (#7226)
* Serverseitige Validierung beim Einliefern über die OGC-API Records Schnittstelle (#7211)
* "Merkmale" - Dialoge und Hilfetexte überarbeiten (#7151)
* Editor: Datenformat - Pflichtangabe bei INSPIRE-relevanten Diensten (#7048)
* Erstellung Formular für Objektarten im Editor (#7018)
* Neugestaltung: Integration vom File Store (LFS) im IGE (#6971)
* Umsetzung Profil IGE-NG für die BAW (#6790)
* Verbesserung der Robustheit der Synchronisation mit UVP Monitoring (#6710)
* Person, die Import durchführt als "Verantwortlich" setzen (#6265)
* Stacktraces aus Fehlerresponses entfernen (#5773)

### Bugfixes

* Falsche Berechtigungsprüfung beim Import (#8318)
* CSW-T Insert verursacht NullPointerException (#8308)
* Kopieren mit Teilbaum führt zur Fehlfunktion bei hochgeladenen Dateien (#8293)
* Falscher Style im Hierarchiebaum für einen Baumknoten (#8283)
* JSON-Schema Fehler bei fehlender Service-URL Erklärung (#8267)
* Amtsinterne Adressen nicht als untergeordnete Adressen anzeigen (#8196)
* DOI Codelistenwerte nicht auswählbar (#8175)
* Aktualisierung der Bibliotheken (#8151)
* 'Zugang geschützt' Label fehlt in der Detailansicht (#8142)
* Button nicht richtig zentriert (#8104)
* Eintrag "WMS-URL"  bzw. "Dienste-URL" im Anwendungsprofil ist verloren gegangen (#8082)
* Report - Abgelaufene Metadaten - Veröffentlicht mit Bearbeitungsversion wird nicht berücksichtigt (#8081)
* Wiedervorlage E-Mail muss aus Profil genommen werden (#8072)
* IGE: Geodatendienste: Systemumgebung und Historie erscheinen nicht unter "Weitere Informationen" wie bei der Anwendung (#8066)
* ISO Import enthält unnötige Leerzeichen und Zeilenumbrüche - URI von Dateien können nicht gematch werden (#8063)
* Keyword wird nicht hinzugefügt "hmbtg" bei  "Veröffentlichung gemäß HmbTG" (#8051)
* Migration kann zu falschen Datensatzänderungen führen (#8050)
* Fehler beim Erstellen eines Benutzer (#8041)
* JSON-Schema-Validierung Fehler bei Literatur- MD mit Dateiupload (#8030)
* Langsames Drag'n'Drop Verhalten bei Vorschaugrafiken (#8025)
* Schlagworte konsolidieren funktioniert nicht für Autoren (#8016)
* Importer liest aus den Adressen kein Telefon/Fax? (#7991)
* Default Codeliste für UVP-Nummer führt zu Fehler (#7952)
* Aktualität der Metadaten bei Export/Import (#7872)
* JSON-Validierungsfehler Raster-/Gridformat (#7800)
* IGE-NG - Vergleichsansicht: OpenData / HVD wird nicht hervorgehoben (#7699)
* Thesauri laden sehr langsam (#7247)
* Anzeige von leeren Ordnern im Portal trotz Löschung der enthaltenen veröffentlichten Daten  (#6230)
* serviceType bei INSPIRE-relevanten Diensten (#5806)
* Mapclient: Für WMS-Dienste von MV werden die Attributinformationen (GetFeatureInfo-Attribute) nicht angezeigt (#5439)
* Verbesserung der Fehlermeldung im Upload Dialog (#5118)
    
## 8.0.0 (04.07.2025)

### Features

* Unterstützung von JSON Merge / Patch im Importer (#7856)
* Abhängigkeit zu Pebbles entfernen (#7720)
* Aktualisierung ehCache in iBus-Client (#7719)
* Bessere Index-Namen für den Katalognamen (#7711)
* Anpassung des Zoom-Feldes (#7537)
* Archivierung für Metadaten-Administratoren deaktivieren (#7520)
* Verbesserung der Berechtigungsansicht, Sprung in die Ordner (#7476)
* Überarbeitung des Textes bei der Bestätigung Archivierung (#7448)
* Testen des Exports für interne Datensätze (#7143)
* IGE: Verhalten für die Erfassung von DOIs portieren (#6693)
* Erweiterung des UVP Monitorings um die Verfahrensseiten (#6218)
* Ablegen der values im Datenmodell (#5838)
* Neue Icons TMN Daten (#4890)
* Vorbereitung Codelist-basierter Felder für die Synchronisation (#4512)

### Bugfixes

* METAVER Testsystem - Leserecht überträgt sich nicht auf untergeordnete Ordner (#7920)
* Fehler beim Erstellen eines Datensatzes (#7867)
* Dateiupload über Endpunkt OGC API Distributions funktioniert nicht (#7862)
* Baum aktualisiert sich nach Import nicht (#7838)
* Ordner kann nach Verschieben von Datensatz nicht gelöscht werden (#7836)
* Import: Personenadresse wird neu angelegt obwohl vorhanden (#7820)
* Monitoring für Dateien mit gleichem Namen (#7819)
* Import von größeren Dateien schlägt fehl (#7786)
* Falsche Validierung im Metadatenfeld (#7766)
* Abschnitt Datengrundlage/Herkunft in Geodatensatz - Beim ISO-Import werden interne Referenzierungen nicht aufgelöst (#7740)
* Importer liest keine HVD Kategorie (#7727)
* Deaktivierte Verhalten werden nicht vollständig entfernt (#7695)
* Thesaurus WFS_GNDE liefert keine Ergebnisse (#7656)
* Versionskonflikt: "Trotzdem Speichern..."-Option feuert immer wieder den Versionskonflikt-Dialog (#7653)
* Fehler bei Verknüpfung eines Geodatensatzes in Datengrundlage (#7560)
* Archivierung kann zu fehlerhaften Verfahren führen (#7541)
* Abbrechen des Dialogs für InVeKoS setzt alle Merkmale zurück (#7536)
* Archivierung - Katalogeinstellung (#7516)
* Archivierung von Verfahren (#7515)
* Fehler beim Zabbix-Job (#7513)
* IGE: Verhalten für Feld "Art des Dienstes" für AtomFeeds anpassen (#7510)
* Fehlende Anzeige des Veröffentlichungsrecht in der Suche (#7509)
* Beim Löschen eines Benutzers bleibt das Formular offen (#7505)
* Refactoring - Form redirect / Sidemenu (#7491)
* Übernehmen Button ist aktiv obwohl Pflichtfeld nicht ausgefüllt ist (#7485)
* Dateiupload IGE-NG  (#7469)
* Fenster "Suche Speichern" verschiebbar machen (#7149)
* SQL Suche - Fehlermeldung bei CSV für leere Ergebnisliste (#7139)
* Fehlende uuidref-Angabe im ISO (#7097)
* IGE-NG: Index für gekoppelte Daten ggf. falsch befüllt (#7039)
* Vermeidung von Leerzeichen in Formularfeldern und korrekte Behandlung bei der Validierung (#6872)
* ISO Vorschau wird nicht angezeigt (#6529)
* Fehlerhafte Dateiprüfung bei Unpublish (Veröffentlichung zurückziehen) (#6489)
* Keine einheitliche Anwendung von Tabellen (#6044)
* Index anpassen für die "URL des Zugangs" (#5936)
* Metadatendatum wird nach dem Zurückziehen der Veröffentlichung weiterhin angezeigt (#5891)
* Undefinierter Zustand im Zusammenhang mit nicht gespeicherten Daten und session timeout (#5615)
* "ARS" unklar (Geo-Thesaurus Raumbezug) (#5253)
    
## 7.5.0 (21.03.2025)

### Features

* Aktualisierung der Library für Lokalisierung (#7413)
* Automatische Aktualisierung des Index bei der Archivierung (#7378)
* Archivierung für Autoren ausblenden (#7377)
* Anforderungen: Hierarchische Darstellung von Metadaten-Objekten (#7349)
* Regression Fehler: Checkbox "Erst mit Beginn des Auslegungszeitraums veröffentlichen" nicht sichtbar (#7335)
* Möglichkeit alle Metadatensätze mittels OGC Records API aus InGrid abzurufen. (#7078)
* Datensatzverweise werden erst nach Indexierung sichtbar (#6963)
* Umsetzungsticket Archivierung von Verfahren (#6778)
* Erweiterung "Kartenansicht öffnen" - Zoomlevel und Center (#6221)
* "Weitere rechtliche Grundlagen" -> "Rechtliche Grundlagen" (#5392)
* Beschreibung von APIs durch Metadaten - Objektklasse "Anwendung" nutzen? (#5150)
* Checkbox Verkehr für das Profil METAVER anlegen (#5147)
* Funktionalität "Als ATOM-Download Dienst bereitstellen" testen (#5139)
* Matomo Integration (#4097)

### Bugfixes

* IGE: Nutzer mit ausschließlich allgemeinen Rechten erscheinen als Nutzer bei allen Administratoren (#7479)
* Unerwartete Anzeige in der Nutzerliste im IGE-NG (#7475)
* Falscher Baumknoten ausgewählt nach Abbrechen des Dialogs für Änderungen (#7444)
* Ansicht der abgelaufenen Dokumente im Dashboard enthalten nicht veröffentlichte Dokumente (#7439)
* Änderungen an manipuliertem XML-Dokument werden bei Import nicht übernommen (#7406)
* Geodatensatz mit Open Data: optionale Felder sind wieder Pflichtfelder (#7394)
* Merkmal für AdV kompatibel verbessern (#7375)
* Fehler bei der Veröffentlichung von Adressen (#7370)
* Import und Export von BoundingBox ungenau (#7368)
* Abnahme-Ergebnis BKG-Profil im IGE-NG: Einträge in transferOptions der migrierten Daten unvollständig (#7361)
* Entfernen von Inline-Styles (#7346)
* Capabilites-Assistent, Fehler und Fragen (#7305)
* Fehler bei der Aktualisierung der extern gekoppelten Daten mit layerNames (#7302)
* Fehler beim Wechsel zu Adressen für Autoren (#7301)
* Toolbar Buttons disabled nach dem man Auswahlmode schließt  (#7281)
* Fehlerhafter CSV-Export: capabilites_download_url korrekt befüllen (#7280)
* Indexfeld access_constraint mit "Y" statt "true" befüllen (#7275)
* Migrationstask für HVD fixen (#7274)
* Räumlicher Anwendungsbereich mit Defaultwert (#7269)
* Datendownloads unter Verweise können jetzt nicht mehr zum Bearbeiten geöffnet werden, wenn die eingetragenen links / und oder Erläuterungen zu lang sind (#7263)
* Codelisten nach Synchronisation nicht mehr sichtbar (#7260)
* Abnahme-Ergebnisse des #2601 (#7237)
* Validierungsfehler über die OGC API (POST & PUT Methode) (#7224)
* Anzeige "HVD" wird nicht an "Offene Lizenz" angepasst,  (#7217)
* Automatische Indizierung im IGE-NG funktioniert nicht (#7201)
* Die Sortierung der Vorschaugrafiken funktioniert nicht (#7193)
* UVP-Verfahren - Portal - Darstellungsfehler in der Adresse (#6021)
    
## 7.4.0 (10.01.2025)

### Features

* Laden von Styles nicht CSP-konform (#7153)
* Vermeidung von eval-Ausdrücken (#7148)
* Bearbeiten von Suchanfragen (#7105)
* Codeliste „INSPIRE - priority data set“ - Erklärung wg. ausgegrauter Einträge im Hilfetext hinzufügen (#7050)
* Nutzungsbedingungen als Pflichtfeld bei Applikationen (#7047)
* Katalog-interne Codelisten, UX verbessern (#7027)
* Datensatzverweis in CSW (#7026)
* AdV-MIS: Dopplung der HVD-Kategorie in Detailbeschreibung (#6988)
* IGE: separater Katalog für MD-Sprache Englisch (#6951)
* Migration NI zum UVP-Verbund (#6881)
* Umgestaltung "Merkmale"-Bereich (#6823)
* IGE-NG Feld "Alternativer Karten Client" zu "Kartenclient" umbenennen (#6813)
* Bessere Library für die Validierung eines JSON-Schemas (#6664)
* HVD Kategorien als Codeliste aufnehmen (#6494)
* Suche nach den Schlagworten von ISO-Themen­kategorien im Portal ermöglichen (#6471)
* distributorContact nur einmal ins ISO schreiben (#6378)
* OGC API - Verschieben von Ressourcen über PUT Methode (#6361)
* CSW Schnittstelle, OGC Darstellung: Erweiterung der Datensatzangabe um die Diensteprotokolle (#6325)
* Ersetzen der State Management Bibliothek "Akita" (#6290)
* Anlegen eines Dienstes mit dem GetCapabilitie Assistent - URL Prüfung (#6086)
* Beim Löschen von verantwortlichem User werden bei "Verantwortung übertragen"-Tabelle Users angezeigt ohne Berechtigungen auf die MD (#6045)
* Sortierung der Codeliste zum "Alternative Karten-Clients (10500)" (#5991)
* Verhalten für Feld "Art des Dienstes" ändern (#5833)
* Der CSV Export der Suchergebnisse der SQL Suche soll weitere Datenfelder ausgeben können. (#5830)
* Verweise: Objekt auswählen über Themenbaum, wie im IGE Classic (#5751)
* Monitoring der Verfahrensdokumente: Benachrichtigung der verfahrensführenden Behörden (#5693)
* IGE: Hilfetext für Regionalschlüssel (ARS) anpassen  (#5413)
* Konsolidierung von Schlagworten im Metadatensatz (#5376)
* Markierung von geschützten Metadatensätzen (#4522)
* Funktionalität zur Ermittlung der Befüllungsqualität (#4520)
* Portal: Feld "Konformität" verschieben in Rubrik "Datenqualität" (#4464)
* Anzeige und Auswahl aus Historie bei "Springe zum letzten Dokument" (#3991)
* Editor: Herkunft der Daten detaillierter erfassen (#2601)

### Bugfixes

* Fehler JSON-Schema-Validierung bei Datenbank (#7185)
* Symbolkatalog default wird nicht angezeigt (#7177)
* Button in der Vergleichsansicht  (#7122)
* Postfach kann nicht gelöscht werden (#7104)
* Dateigröße bei Uploads richtig darstellen (#7046)
* Fehler bei Auswahl mehrerer Datensätze zum Export (#7024)
* Validierungsfehler beim Veröffentlichen (#7022)
* Fehler beim Bearbeiten von gekoppelten Datensätzen (#7021)
* 138 Datensätze sind nicht schemavalide (#6996)
* OAC-Suche funktioniert nicht mehr (#6977)
* IGE-NG: extern gekoppelte Daten unter Querverweise (#6974)
* PORTAL: CSV-Download funktioniert nicht mehr (#6961)
* Defaultwerte aus Codelist-Repo werden in neuen MD nicht gesetzt (#6935)
* Schemavalidierung bei Testsuite GDI-DE schlägt fehl (#6922)
* Fehler im Verweise-Dialog, wenn Favoriten für "Typ" gesetzt sind (#6913)
* Weiterleitung zu "undefined" Katalog nach Login bei leerer Datenbank (#6902)
* Adressreferenzen werden als gelöscht angezeigt (#6901)
* Geodatensatz nicht schemakonform aufgrund von Polygon_ID, Fehlermeldung bei Harvesting (#6896)
* Sortierung ohne Suchbegriff bevorteilt die Ergebnisse aus Hamburg (#6888)
* JSON-Schema Fehler in einigen Profilen für neues Feld "Dateien" (#6885)
* HMDK: Gruppenordner sollen Rechte weiter vererben (#6856)
* Text-Korrekturen im Editor (#6353)
* Verhalten Spezifikation von Inspire konformen Datensätze  (#5441)
* Fehler in BKG-MIS-Release 5.14.0 (#4460)
* Upload von ZIP-Datei verschwindet (#4436)
    
## 7.3.0 (01.10.2024)

### Features

- Synchronisation mit UVP Monitoring nachdem eine Veröffentlichung zurückgezogen wurde (#6768)
- IGE-NG Einführung ktlint check (#6750)
- URL Prüfung bei "Identifikator der Datenquelle" (#6715)
- "Datenquelle" beim Export hinzufügen (#6620)

### Bugfixes

- Fehler bei der Suche nach speziellen Zeichen (#6855)
- Schlagwort wird visuell nicht hinzugefügt (#6827)
- 'Verweise' dialog does not update the submit state on data change (#6826)
- Adding a new document to 'Dokumente' section does not appear immediately (#6824)
- A referenced address with same responsible cannot be added more than one time to the document (#6816)
- Kopieren von Verfahren mit archivierten Dateien unvollständig (#6787)
- Aktualisierung des Status der Adressreferenzen (#6780)
- Anzeige von "amtsinternen" MD bei den "Datenbezügen" einer Adresse (#6774)
- Hochgeladene entpackte ZIP-Dateien beim Veröffentlichen gelöscht (#6767)
- Import und export page ist nicht erreichbar für users mit gruppen ohne Folders bei den berechtigten Daten oder Adressen (#6752)
- Falscher Tooltip bei Adressen-Icons (#6747)
- Drag and Drop mehrzeilig verbessern (#6728)
- Abbildung Adresshierarchie mit mehreren Ebenen im Portal korrigieren (#6727)
- Error on publishing data collection document (#6717)
- 'Verweise' section is not updated after adding an entry and has wrong title in the dialog (#6691)
- Anzeige-Fehler bei den Verweisen (#6683)
- Fehler bei ISO-Schema-Validierung mit GDI Testsuite (#6660)
- Identifikator der Datenquelle wird fälschlicherweise automatisch erzeugt (#6641)
- Search using spatial title gives error (#6635)
- Fehler wenn Favorit bei "INSPIRE - priority data set" (#6579)
- Raumbezüge vom WMS 1.1.1 getCapabilities (#6566)

## 7.2.0 (08.07.2024)

### Features

- Veröffentlichungsrecht bei Referenzen während Veröffentlichung prüfen (#6482)
- Veröffentlichungsrecht - Warnung bei Änderung bei Adressen (#6458)
- Open Data - Checkbox und Portaldarstellung (#6454)
- Export-Funktionalität mit Mehrfachauswahl (#6437)
- Fertigstellung "Interne Schlüsselwörter" und "Geologische Schlüsselliste" (#6394)
- Anpassungen bei Nutzungsbedingungen (#6383)
- Mehrfachauswahl bei Export (#6382)
- Export "Bestellinformationen" nur nach intern (#6350)
- Funktion GetCapabilities Aktualisieren für Dienste herausnehmen (#6343)
- ISO-Ansicht im Editor (#6342)
- Open-Data Datensätze: optionale Angaben (#6334)
- Anpassung Export, Adressen vom Typ "Fachliche Ansprechstelle" (#6333)

### Bugfixes

- Falsche SQL für die Ermittlung der eingehenden Referenzen (#6474)
- Import von Adressen mit nicht existierender Uuid (#6463)
- Import von Personen legt Duplikate an (#6456)
- Fehler Indexierung und ISO-Ansicht (#6432)
- Datensatz aus anderem Katalog fehlt nach Import (#6429)
- Nächtliche Indexierung auf PROD läuft nicht (#6422)
- Fehler bei Export und Import eines Ordners (#6419)
- Bessere Handhabung von Filtern nach Katalogen über die InGrid Query (war: Indexfeld "iPlugId" muss kleingeschrieben werden.) (#6412)
- JSON-Validierungsfehler Freier Raumbezug (#6401)
- "Kartenlinks" werden nicht im Portal angezeigt (#6399)
- Hochgeladene Dateien werden gelöscht durch automatische Speicherung (#6386)
- Fehlermeldung bei Validierung "Medienoption" (#6380)
- Suche nach Projektnummer funktioniert nicht (#6348

## 7.1.0 (28.03.2024)

### Features

- "Dateiformat" Pflichtfeld für Typ "Datendownload" (#6145)
- Überarbeitung Portal-Layout / Teil 2 (#6112)
- Anpassungen Editor (#6077)
- IGE-NG, Exporter für internes/externes Portal (#6002)
- Konfigurierbarkeit der Karte verbessern (#5964)

### Bugfixes

- Keycloak erlaubt keine Leerzeichen im Loginnamen (#6130)
- ISO-Export für "HmbTG-Informationsgegenstand" unterschiedlich Classic / NG (#6126)
- "Open Data Kategorien", zwei Korrekturen (#6115)
- "Informationsgegenstand" verschwindet bei Speichern (OpenData-MD) (#6108)
- User aus Keycloak werden nicht im IGE-NG angezeigt (#6088)
- Anführungszeichen escapen bei "Quelle" (#6071)
- Feldzuordnung bei Adressen korrigieren (#6067)
- "Nach Ort suchen" im Portal funktioniert nicht (#6036)
- Aktualisierung sicherheitskritischer Libraries (#6018)
- Verweistypen sollen wenn nicht aus der ISO Liste kommend, als Type "information" abgegeben werden. (#6017)
- Tooltip shows 'undefined' when analyzing keywords and adding them to 'INSPIRE-Themen' (#6016)
- Löschung Account, Login in Bestätigungs-E-Mail fehlt (#5997)
- Leere Eingabe in Feld 'url' in der iBus Verwaltung Seite (#5990)
- Verantwortlicher beim Report "Abgelaufene Metadaten" verbessern (#5986)
- The activity report of UVP catalog shows wrong user (#5983)
- Reihenfolge der Organisationen bei Anzeige der Adressen umdrehen (#5981)
- Sprung vom Geodatensatz zum gekoppelten Dienst - Abfrage bei ungespeicherten Änderungen hinzufügen (#5979)
- Fehlermeldung nach Hinzufügen einer Adresse und Speichern erst bei Sprung zu Adressbereich (#5974)
- ' Zurücksetzen ' and ' Hinzufügen' buttons should be disabled in Codelist page when the item comes from Codelist-Repository (#5968)
- Kontexthilfe nicht eingebunden im Adressbereich (#5942)

## 7.0.0 (05.01.2024)

### Features

- Status wird über die Importfunktion nicht importiert (#5827)
- unklare Fehlermeldung beim Import einer XML Datei (#5826)
- Feld "Datenformat" für Verweise wieder einführen (#5744)
- Anzeige der "Abgelaufenen Metadaten" im Report ausblenden (#5743)
- Katalog: "Berechtigungen anzeigen" auch für Metadaten-Admin (#5718)
- Report Änderungen von Verfahren / neg. Vorprüfungen (insbesondere Löschung) (#5676)

### Bugfixes

- Geodatensatz kann ohne Pflichtfeld Zugriffsbeschränkungen veröffentlicht werden (#5815)
- Import in Ordner möglich, an denen man nicht berechtigt ist (#5814)
- Unklare Fehlmeldung bei XML Import (#5801)
- Titel Symbolkatalog und Schlüsselkatalog werden nicht ins ISO geschrieben (#5799)
- Druckvorschau beeinflusst Hauptformular (#5792)
- ISO-Export Konformität, ist das so richtig? (#5786)
- Anzeige (Koordinaten) der Raumbezüge unterschiedlich, Nominatim vs. wfs_gnde (#5784)
- gmd:hierarchyLevel für Datenserien richtig setzen (#5779)
- Capabilites-Assistent: Fehler bei der Veröffentlichung eines Eintrags zum Demokatalog CSW (#5761)
- Metadaten der Gemeindegrenzen können nicht als XML runtergeladen werden. (#5752)
- MD-Admin kann keine Benutzer löschen (#5746)
- Fehler Portalansicht bei MD aus IGE-NG (#5729)
- URL-Pflege funktioniert nicht im Geodatenkatalog Niederrhein (#5727)
- Fehler JSON-Validierung (#5722)
- ARS wird in Nominatim-Suche nicht mehr angezeigt (#5711)
- Beim Selektieren mehrerer Datensätze werden die verfügbaren Aktionen nicht korrekt ausgeblendet (#5703)
- GDI-Testsuite, Fehler (#5694)
- Systemumgebung wird nicht korrekt ins ISO geschrieben (#5682)
- Ordner dürfen nicht indiziert werden (#5681)

## 1.7.3 (13.12.2023)

### Bugfixes

- ARS wird in Nominatim-Suche nicht mehr angezeigt (#5711)
- IGE-NG: Nächtlicher Virusscan wird nicht ausgeführt (#5031)

## 1.7.1 (14.11.2023)

### Bugfixes

- GDI-Testsuite, Fehler (#5694)
- Systemumgebung wird nicht korrekt ins ISO geschrieben (#5682)
- Ordner dürfen nicht indiziert werden (#5681)
- Fehler GDI-Testsuite (#5671)

## 1.7.0 (09.11.2023)

### Features

- Auto-Save Popup manuell weg klicken (#5670)
- Icons - Bearbeitungsversion im Tooltip anzeigen (#5651)
- Parallelisieren der URL-Prüfung (#5606)
- Funktionsweise der Suche im Baum? (#5534)

### Bugfixes

- Feldzuordnung bei Adressen falsch? (#5672)
- Fehler GDI-Testsuite (#5671)
- Fehler ISO-Ansicht und Indexierung (#5666)
- IGE-NG - XML - gmd:MD_DigitalTransferOptions (#5663)
- METAVER - kommunaler Metadatenkatalog ST - Ordnerstruktur in den Adressen ist fehlerhaft (#5661)
- Fehlende Rechte auf Adressen (#5654)
- Fehler GDI-Testsuite gmd:MD_FeatureCatalogueDescription (#5653)
- Kommunaler Metadatenkatalog Sachsen-Anhalt - Fehlermeldung bei Datensatzverweis mit ID (#5643)
- Kommunaler Metadatenkatalog Sachsen-Anhalt - Hilfetexte fehlen (#5642)
- METAVER Portalsuche findet OpenData oder Open Data in der Verschlagwortung nicht (#5638)
- Gruppen eines Benutzers bei der Suche nicht katalogspezifisch (#5636)
- Darstellender Dienst, Kopplung fehlt in ISO (#5617)
- Partner Bezeichnung im METAVER Profil falsch (#5614)
- Raumbezug > Freie Eingabe: Geodätisches Datum unklar (#5602)
- DB-Transaktionsfehler bei Veröffentlichung von Datensatz mit vielen Referenzen (#5593)
- 'Verweise' section accept an email in the URL field for documents imported using getCapabilities assistant (#5583)
- Fehler GDI-Testsuite (#5574)
- Rechte in Menü rechts oben stimmen nicht mit Horizontal Menü überein und hat Zugriff auf Seite (#5541)
- Text bei Import reflektiert die Importmöglichkeit von ISO Dateien nicht (#5533)

## 1.6.0 (17.10.2023)

### Features

- Profil Kommunaler Datenkatalog ST - Konzeption und Umsetzung (#5285)
- IGE-NG: Nutzerliste - Sortierung nach Nachnamen anstatt Vornamen (#4244)

### Bugfixes

- ATOM-Feed-Client von ST lädt nicht (#5565)
- Fehler GDI-Testsuite für INSPIRE-Konformität (#5563)
- Hilfetext Zeitbezug angleichen (#5560)
- Capabilites-Assistent: Auswahl Adressordner nicht möglich (#5526)
- Im IGE-NG wird das Metadaten-Datum angezeigt (UVP Profil) (#5514)
- Bei Ingrid kommunal St Katalog tritt ein Fehler auf beim veröffentlichen von Geodatensatz (#5460)
- Messwerte Inhalte pflegen WB und Lasche: Pegel, ODL (#4290)

## 1.5.0 (27.09.2023)

### Features

- Adressverweise in Metadatensatz - min. 2 sind Pflicht! (#5459)
- Tooltipp über Icon in Formular ist nicht einheitlich (#5448)
- Reset datasets tree after deleting some datasets using multiple select delete (#5447)
- App-Screenbsp. für Konferenz-Poster UmweltNAVI (#5418)
- Sortierung im Baum (#5406)
- Separate Keycloak-URL für Frontend und Backend (#5386)

### Bugfixes

- JSON-Validierung, Fehler (#5545)
- URL-Prüfung: URL kann nicht ersetzt werden (#5542)
- Tabellen-Header wird beim Auswählen markiert (#5530)
- Images disappear in 'Vorschaugrafik' section after editing (#5517)
- Checkbox zeigt Tastatur-Fokus bei Mausklick (#5499)
- Indizierung in mehrere iBusse schlägt fehl (#5490)
- Veröffentlichungsrecht - falsche Farbe bei Ordnern (#5483)
- Vorschaugrafik - Dateiname - Umbruch (#5480)
- Fix 'Vorschaugrafik' dialog design (#5445)
- AdV-Produktgruppe erscheint auch in Klassen, die nicht AdV relevant sind (#5443)
- Wiedervorlage + Report - Verbesserungen Wording, Profil Verhalten etc. (#5409)
- Falsche Baumansicht bei Sprung aus Adress-Dashboard (#5407)
- "Verwaltungsgebiet" falscher Eintrag nach Import (#5402)
- Änderung der OpenStreetMap Nominatim URL (#5390)
- Funktion des Verantwortlichen deaktivieren (#5388)
- SQL-Suche läuft trotz Fehlermeldung weiter (#5380)
- Verhalten bei Löschung Codelisten-Eintrag oder Änderung ID (#5365)
- Optimistic Locking funktioniert nicht, Benutzer überschreibt geänderten Datensatz (#5362)
- Fehler bei Erfassung von Dienste-MD (#5349)

## 1.4.1 (19.07.2023)

### Bugfixes

- Es werden nicht alle Datensätze indiziert (#5339)
- Uploads werden durch den Aufräum-Job gelöscht (#5337)
- Indizierung stoppt nicht (#5336)

## 1.4.0 (11.07.2023)

### Features

- Vervollständigung der Unit-Tests für Export aller Typen (#5283)
- Kennzeichnung Veröffentlichungsrecht im Baum (#5225)
- "Optionale Schlagworte" aufteilen (#5221)
- Vorschaugrafik - Verbesserungen (#5220)
- Hilfetexte GEMET und UMTHES ergänzen (#5218)
- Geo-Thesaurus: Suchbegriffe mit \*? (#5213)
- Verweise - Komponente austauschen (#5211)
- Eingaben in Datengrundlage/Herstellungsprozess werden nicht automatisch übernommen (#5194)
- ISO Vorschau soll kopierbar sein (#5187)

### Bugfixes

- URL als ungültig erkannt (#5303)
- Capabilites-Assistent: Koordinaten werden vertauscht (#5299)
- Ansprechpartner MD verpflichten (#5282)
- "Erläuterungen zum Zeitbezug" - falscher Hilfetext (#5272)
- Datensatz enthält Daten aus zuvor geladenen Datensatz (#5266)
- Verweis-Typ: "Basisdaten" taucht zweimal auf (#5260)
- Löschung einer Adresse die in Datensätzen referenziert wird (#5250)
- Manche Toolbar Icons erscheinen nicht bei einem Direkteinsprung (#5244)
- Tooltip bei Adresse mit Bearbeitungskopie fehlt (#5242)
- Vorschau - diverse Fehler beheben (#5237)
- "Zugang geschützt" - Verhalten bei Aktivierung? (#5236)
- PORTAL / Export, diverse Fehler beheben und Unit-Tests (#5235)
- Kopieren eines MD - Identifikator der Datenquelle löschen (#5234)
- ARS - Feld leeren bei Wechsel zwischen versch. Raumbezugstypen? (#5229)
- UX/UI: Verbesserungen, Behebung von Fehlern (#5219)
- Capabilities-Assistent: Berechtigung Adresse (#5212)

## [1.2.0] - 2023-01-18

### Added

- URL Check reporter (#3087)
- Autosave-Plugin (#2897)
- Add warning indicator on indexing page (#4128)
- Add reset option for facets on reserarch page
- Show catalog-ID in URL

### Changed

- Increase title column size in database
- Improved styles and layout
- Update libraries (Angular 15)

### Fixed

- Spatial dialog title (#4025)
- Indexing multiple catalogs at the same time
- Send correct iPlug/catalog configuration as plugdescription to iBus
- Allow login names with special characters
- Fix cancellation of indexing (#4501)
- Fix UVP report (#4384)

### Security

## [1.0.1] - 2022-07-22

### Changed

- Add more fields to index to be searched on.

### Fixed

- Partner and provider not added to PlugDescription
- Fix export of eia numbers
- Fix changing email and name on profile page
- Fix handling of eia numbers with no category

## [1.0.0] - 2022-07-22

### Added

- Profile for UVP
- UVP report
- Export of datasets to IDF
- Replace address functionality
- Organizations can contain persons
- Notifications for users on dashboard

### Changed

- Improve selection of spatial references

### Deprecated

### Removed

### Fixed

### Security

## [0.9.0] - 2021-11-10

### Added

- Introduce separate pages for data and addresses
- Info about version
- User menu
- Show session timeout
- mCLOUD Profile
- Form
  - Load / Save / Publish / Revert / Delete of a document / address
  - Copy / Cut tree nodes
  - Drag'n'Drop tree nodes to move documents / addresses
  - History to navigate between opened documents / addresses
- Dashboard
  - Quick search
  - Latest edited documents
  - Graphical statistic of documents
- Export
  - Internal format
  - mCLOUD

### Changed

### Deprecated

### Removed

### Fixed

### Security
