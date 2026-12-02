# Tanen Android (Deutsch)

> Übersicht in allen Sprachen: [../README.md](../README.md) · English: [../README.md#english](../README.md#english) · العربية: [README.ar.md](README.ar.md)

**Tanen** ist eine schnelle, native Android-App, die speziell für Imkerinnen und Imker entwickelt wurde, um Bienenvölker vor Ort am Bienenstand in kürzester Zeit zu kontrollieren.

Im Vergleich zur umfassenden Web-Oberfläche bietet die App bewusst nur die wichtigsten Feldfunktionen: Sie ist leichtgewichtig, übersichtlich, ermöglicht **Offline-Durchsichten** und sorgt dank minimalistischer Bedienung und hohem Kontrast für die bestmögliche Praxiserfahrung im Freien.

## Funktionen & Kompatibilität

- **Offline-Durchsichten & Schnellerfassung:** Aktuelles Gewicht, Brut- und Außentemperatur, Luftfeuchte, Batteriespannung sowie schnelle Bewertung und Checklisten lassen sich ohne Internetverbindung lokal speichern und später synchronisieren.
- **Drei Sprachen:** **Deutsch**, **Englisch** und **Arabisch (`العربية` inkl. RTL)** direkt in der App umschaltbar.
- **Original BEEP & Tanen-Fork:** Funktioniert sowohl mit der Original-Plattform **[beep.nl](https://beep.nl)** (`https://api.beep.nl`) als auch mit **[tanen.eu](https://tanen.eu)** (`https://api.tanen.eu`) sowie kompatiblen selbstgehosteten HTTPS-Servern.
- **TLS 1.3 auf allen Geräten:** Alle drei App-Varianten bündeln **Google Conscrypt** und aktuelle Root-Zertifikate (`cacerts_2026.pem`), damit die Kommunikation zwischen Gerät und Server immer per **TLS 1.3** verschlüsselt ist—selbst wenn eine ältere Android-Version von Haus aus kein TLS 1.3 unterstützt.

## Wichtige Einschränkung des Funktionsumfangs

In der mobilen App können Sie ausschließlich auf **bestehende** Völker zugreifen und Durchsichten erfassen:
- **Nicht möglich in der App:** Registrierung eines neuen Benutzerkontos, Hinzufügen neuer Völker/Stände oder Löschen von Völkern/Konten.
- **Für vollständige Funktionen** (Konto erstellen, Völker anlegen/verwalten, Einstellungen) besuchen Sie bitte die Web-Anwendung **[https://app.tanen.eu](https://app.tanen.eu)** (bzw. **[https://app.beep.nl](https://app.beep.nl)**).

## Varianten

1. **`../universal` (`eu.tanen.app`):** Moderne Smartphones & Tablets (`Android 5.0–17+`, `API 21–36`, `arm64-v8a` / `armeabi-v7a` / `x86` / `x86_64`, 16-KB-Ausrichtung, `AES-256-GCM` Keystore-Verschlüsselung, APK + Play Store `.aab`). **Getestet auf Samsung Galaxy S24.**
2. **`../amazon-fire-hd8` (`eu.tanen.firehd8`):** Optimiert für **Amazon Fire HD 8** (`API 22–28`, `1280×800`).
3. **`../motorola-et1` (`eu.tanen.et1`):** Schlanke Spezialversion für **Motorola / Zebra ET1** (`Android 4.1.1` / `API 16`).

## Bauen

```bash
cd ../universal && ./build_universal.sh
cd ../amazon-fire-hd8 && ./build_apk.sh
cd ../motorola-et1 && ./build_apk.sh
```

## Lizenz

Sowohl dieses Repository als auch die mobilen Anwendungen stehen unter der **[Apache License, Version 2.0](../LICENSE)**.
