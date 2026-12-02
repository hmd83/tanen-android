# Tanen Android

[English](#english) · [Deutsch](#deutsch) · [العربية](#العربية)

> **License / Lizenz / الترخيص:** [Apache License, Version 2.0](LICENSE) (both source repository and all Android app builds)

---

<a id="english"></a>

## English

**Tanen** is a fast, native Android field companion designed to help beekeepers inspect and monitor their beehives quickly at the apiary.

Unlike the full web platform, the mobile app intentionally focuses on essential daily field tasks: it is lightweight, clutter-free, works offline during apiary visits, and gives beekeepers an effortless, responsive experience outdoors—even with gloves on or weak mobile coverage.

### Key Highlights

- **Built for Field Speed & Offline Work:** View apiaries, hives, live/cached weight gauges, brood and outside temperature, humidity, and battery voltage at a glance. Record quick colony assessments and full checklist inspections offline in the local queue and sync automatically once online.
- **Minimal, High-Contrast Interface:** Clean `tanen.eu` outdoor color palette, crisp typography, single-screen weight and inspection views, and zero background services.
- **Three Languages with Native RTL:** Instant switching between **English**, **German (`Deutsch`)**, and **Arabic (`العربية`)** with proper right-to-left (RTL) layout and directional sensor formatting.
- **Works with BEEP & Tanen Backends:** Compatible with both the original **[BEEP](https://beep.nl)** platform (`https://api.beep.nl`) and its **[Tanen](https://tanen.eu)** fork (`https://api.tanen.eu`), as well as any custom BEEP/Tanen-compatible HTTPS server.
- **TLS 1.3 Encryption on Every Android Generation:** All three editions bundle **Google Conscrypt** alongside an up-to-date CA certificate bundle (`cacerts_2026.pem`) to enforce modern **TLS 1.3** encryption between the device and server—even on legacy Android devices whose operating system does not natively support TLS 1.3.

### Important Scope Limitation (Read First)

The Tanen Android app is intentionally scoped for **field access and inspections only**:
- You **can** sign in to an existing account (or open a read-only public share code), view your apiaries/hives and sensor telemetry, and record/edit/review hive inspections (online or offline).
- You **cannot** register a new account, add new hives/apiaries/devices, or delete hives or accounts from inside the mobile app.

For account registration, hive and sensor management, public dashboard configuration, and full administrative features, please visit the web application:
- **[https://app.tanen.eu](https://app.tanen.eu)** (Tanen Web) or **[https://app.beep.nl](https://app.beep.nl)** (BEEP Web)

### Three Editions in This Repository

| Edition | Folder | Package ID | Target Devices | Key Technical Specs |
| --- | --- | --- | --- | --- |
| **Universal** | [`universal/`](universal/) | `eu.tanen.app` | Modern phones & tablets (`Android 5.0–17+`) | `minSdk 21`, `targetSdk 36`, 4 ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), 16 KB page alignment, `AndroidKeyStore AES-256-GCM`, HTTPS-only policy, Conscrypt `2.10.0` TLS 1.3, Universal APK + Play Store `.aab`. **Tested live on Samsung Galaxy S24.** |
| **Amazon Fire Tablet** | [`amazon-fire-hd8/`](amazon-fire-hd8/) | `eu.tanen.firehd8` | **Amazon Fire HD 8** tablets | `minSdk 22`, `targetSdk 28`, tuned for `1280×800` Portrait & Landscape, `armeabi-v7a` + `arm64-v8a`, Conscrypt `2.5.2` TLS 1.3. |
| **Motorola / Zebra ET1** | [`motorola-et1/`](motorola-et1/) | `eu.tanen.et1` | **Motorola / Zebra ET1** rugged field tablets | `minSdk 16` (`Android 4.1.1`), `armeabi-v7a`, Dalvik `035` DEX, ultra-lightweight UI, Conscrypt `2.5.2` TLS 1.3 on Jelly Bean. |

### Building from Source (Dockerized Reproducible SDK)

Each edition builds self-contained inside its own Docker Android SDK container—no manual Android Studio setup required:

```bash
# 1. Universal (APK + Play Store AAB)
cd universal && ./build_universal.sh

# 2. Amazon Fire Tablet
cd amazon-fire-hd8 && ./build_apk.sh

# 3. Motorola / Zebra ET1
cd motorola-et1 && ./build_apk.sh
```

> Keystores (`keystore/`) and credentials (`keystore.properties`) are gitignored and auto-generated locally on first build; never commit production signing keys.

### License

Both this repository and all mobile application editions are licensed under the **[Apache License, Version 2.0](LICENSE)**. See [NOTICE](NOTICE) for bundled library attributions.

---

<a id="deutsch"></a>

## Deutsch

> Standalone-Dokumentation: [docs/README.de.md](docs/README.de.md)

**Tanen** ist eine schnelle, native Android-App für den direkten Einsatz am Bienenstand.

Im Vergleich zur vollständigen Web-Plattform konzentriert sich die App bewusst auf die wichtigsten Aufgaben im Feld: Sie ist extrem leichtgewichtig, übersichtlich, unterstützt **Offline-Durchsichten** ohne Mobilfunknetz und bietet Imkerinnen und Imkern eine besonders einfache Bedienung vor Ort.

### Hauptmerkmale

- **Schnell & Offline-fähig am Bienenstand:** Völker, Waagen, aktuelles Gewicht, Brut- und Außentemperatur, Luftfeuchte sowie Batteriespannung auf einen Blick. Durchsichten lassen sich jederzeit offline erfassen, lokal puffern und später automatisch synchronisieren.
- **Minimalistische, kontrastreiche Oberfläche:** Klare `tanen.eu`-Farben für gute Lesbarkeit im Freien, große Tippflächen, Ein-Bildschirm-Ansicht für Waage/Diagramm und null Hintergrunddienste.
- **Drei Sprachen mit nativem RTL:** Sofortiges Umschalten zwischen **Deutsch**, **Englisch** und **Arabisch (`العربية`)** mit vollständiger Rechts-nach-Links-Darstellung.
- **Kompatibel mit BEEP & Tanen:** Funktioniert sowohl mit der ursprünglichen Plattform **[BEEP](https://beep.nl)** (`https://api.beep.nl`) als auch mit dem Fork **[Tanen](https://tanen.eu)** (`https://api.tanen.eu`) sowie eigenen HTTPS-kompatiblen Servern.
- **TLS 1.3 Verschlüsselung auf jedem Gerät:** Alle drei Varianten integrieren **Google Conscrypt** inklusive aktueller Root-Zertifikate (`cacerts_2026.pem`), um durchgängige **TLS 1.3**-Verschlüsselung zwischen Gerät und Server zu erzwingen—selbst auf älteren Android-Versionen ohne native TLS-1.3-Unterstützung.

### Wichtiger Funktionshinweis (Umfang der App)

Die mobile App ist bewusst auf den **schnellen Zugriff und die Kontrolle bestehender Völker** ausgelegt:
- Sie **können** sich mit einem bestehenden Konto anmelden (oder einen öffentlichen Lese-Code öffnen), Völker und Sensordaten einsehen sowie Durchsichten erfassen und bearbeiten.
- Sie **können** in der App **keine** neuen Konten registrieren, **keine** neuen Völker/Stände hinzufügen und **keine** Völker oder Konten löschen.

Für Kontoregistrierung, Völker- und Geräteverwaltung sowie alle weiteren Funktionen besuchen Sie bitte die Web-Anwendung:
- **[https://app.tanen.eu](https://app.tanen.eu)** (Tanen Web) oder **[https://app.beep.nl](https://app.beep.nl)** (BEEP Web)

### Drei Varianten in diesem Repository

| Variante | Ordner | Paket-ID | Zielgeräte | Technische Details |
| --- | --- | --- | --- | --- |
| **Universal** | [`universal/`](universal/) | `eu.tanen.app` | Moderne Smartphones & Tablets (`Android 5.0–17+`) | `minSdk 21`, `targetSdk 36`, 4 ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), 16-KB-Speicherausrichtung, `AndroidKeyStore AES-256-GCM`, reines HTTPS, Conscrypt `2.10.0` TLS 1.3, Universal-APK + Play-Store-`.aab`. **Live getestet auf Samsung Galaxy S24.** |
| **Amazon Fire Tablet** | [`amazon-fire-hd8/`](amazon-fire-hd8/) | `eu.tanen.firehd8` | **Amazon Fire HD 8** Tablets | `minSdk 22`, `targetSdk 28`, optimiert für `1280×800` Hoch- & Querformat, `armeabi-v7a` + `arm64-v8a`, Conscrypt `2.5.2` TLS 1.3. |
| **Motorola / Zebra ET1** | [`motorola-et1/`](motorola-et1/) | `eu.tanen.et1` | **Motorola / Zebra ET1** Industrie-Tablets | `minSdk 16` (`Android 4.1.1`), `armeabi-v7a`, Dalvik `035` DEX, extrem speichersparend, Conscrypt `2.5.2` TLS 1.3 unter Jelly Bean. |

### Bau aus dem Quellcode

```bash
# 1. Universal (APK + Play Store AAB)
cd universal && ./build_universal.sh

# 2. Amazon Fire Tablet
cd amazon-fire-hd8 && ./build_apk.sh

# 3. Motorola / Zebra ET1
cd motorola-et1 && ./build_apk.sh
```

### Lizenz

Dieses Repository und alle enthaltenen Android-Apps stehen unter der **[Apache License, Version 2.0](LICENSE)** (siehe auch [NOTICE](NOTICE)).

---

<a id="العربية"></a>

## العربية

> النسخة العربية المستقلة: [docs/README.ar.md](docs/README.ar.md)

تطبيق **طنين (Tanen)** هو تطبيق أندرويد أصلي وسريع مصمّم خصيصاً لمساعدة النحّالين على فحص خلايا النحل ومراقبة قياساتها بسرعة وسهولة أثناء العمل في المنحل.

بخلاف تطبيق الويب الكامل، يركّز التطبيق عمداً على المهام الميدانية الأساسية فقط؛ ليقدّم أداءً خفيفاً وسريعاً، مع دعم **الفحص دون اتصال بالإنترنت (Offline)** وواجهة بسيطة وعالية التباين تضمن أفضل وأسهل تجربة استخدام للنحّال في الميدان.

### المزايا الرئيسية

- **مصمّم للسرعة الميدانية والعمل دون إنترنت:** عرض المناحل والخلايا والوزن الفوري وحرارة الحضنة والخارج والرطوبة والبطارية في شاشة واحدة واضحة، مع إمكانية تسجيل الفحوصات وحفظها محلياً دون إنترنت ومزامنتها لاحقاً عند عودة الاتصال.
- **واجهة بسيطة وعالية التباين:** ألوان `tanen.eu` المريحة تحت ضوء الشمس، وخطوط واضحة وأزرار كبيرة دون خدمات خلفية تستهلك البطارية.
- **دعم كامل لثلاث لغات:** التبديل الفوري بين **العربية** (مع دعم كامل للاتجاه من اليمين إلى اليسار RTL)، **الألمانية (`Deutsch`)**، و**الإنجليزية (`English`)**.
- **متوافق مع BEEP و Tanen:** يعمل مباشرةً مع المنصة الأصلية **[BEEP](https://beep.nl)** (`https://api.beep.nl`) ومع النسخة المطوّرة **[Tanen](https://tanen.eu)** (`https://api.tanen.eu`) أو أي خادم متوافق عبر HTTPS.
- **تشفير TLS 1.3 على جميع الإصدارات:** تدمج جميع النسخ الثلاث مكتبة **Google Conscrypt** مع حزمة شهادات جذر محدّثة (`cacerts_2026.pem`) لضمان تشفير **TLS 1.3** بين الجهاز والخادم، **حتى على أجهزة أندرويد القديمة التي لا يدعم نظامها TLS 1.3 أصلاً**.

### حدود الاستخدام الميداني وتطبيق الويب

صُمّم التطبيق عمداً للوصول السريع إلى الخلايا الحالية وإجراء الفحوصات الميدانية فقط:
- **يمكنك** تسجيل الدخول بحسابك الحالي (أو فتح لوحة عامة عبر الرمز)، استعراض الخلايا وقياسات الموازين، وتسجيل الفحوصات أو تعديلها.
- **لا يمكنك** إنشاء حساب جديد، أو إضافة خلايا/مناحل جديدة، أو حذف الخلايا أو الحساب من داخل تطبيق الهاتف.

لتسجيل حساب جديد، أو إضافة الخلايا وإدارة المناحل، أو الوصول إلى كافة المزايا المتقدمة، يُرجى زيارة تطبيق الويب:
- **[https://app.tanen.eu](https://app.tanen.eu)** (منصة طنين ويب) أو **[https://app.beep.nl](https://app.beep.nl)** (منصة BEEP)

### الإصدارات الثلاثة في هذا المستودع

| الإصدار | المجلد | معرّف الحزمة | الأجهزة المستهدفة | المواصفات التقنية |
| --- | --- | --- | --- | --- |
| **النسخة الشاملة (Universal)** | [`universal/`](universal/) | `eu.tanen.app` | الهواتف والتابلت الحديثة (`Android 5.0–17+`) | `minSdk 21`، `targetSdk 36`، أربع معماريات (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`)، محاذاة صفحات 16 KB، تشفير محلي `AndroidKeyStore AES-256-GCM`، سياسة HTTPS فقط، Conscrypt `2.10.0` TLS 1.3، حزمة APK شاملة + حزمة متجر Play `.aab`. **تم اختباره عملياً على Samsung Galaxy S24.** |
| **تابلت Amazon Fire** | [`amazon-fire-hd8/`](amazon-fire-hd8/) | `eu.tanen.firehd8` | أجهزة **Amazon Fire HD 8** | `minSdk 22`، `targetSdk 28`، مهيّأ لدقة `1280×800` بالوضعين العمودي والأفقي، معماريات `armeabi-v7a` و `arm64-v8a`، Conscrypt `2.5.2` TLS 1.3. |
| **تابلت Motorola / Zebra ET1** | [`motorola-et1/`](motorola-et1/) | `eu.tanen.et1` | أجهزة **Motorola / Zebra ET1** الصناعية | `minSdk 16` (`Android 4.1.1`)، معمارية `armeabi-v7a`، حزمة DEX متوافقة مع Jelly Bean، Conscrypt `2.5.2` TLS 1.3. |

### خطوات البناء من الشيفرة المصدرية

```bash
# 1. النسخة الشاملة (APK + Play Store AAB)
cd universal && ./build_universal.sh

# 2. نسخة Amazon Fire HD 8
cd amazon-fire-hd8 && ./build_apk.sh

# 3. نسخة Motorola / Zebra ET1
cd motorola-et1 && ./build_apk.sh
```

### الترخيص

هذا المستودع وجميع نسخ تطبيق الأندرويد مرخّصة بالكامل بموجب رخصة **[Apache License 2.0](LICENSE)** (انظر ملف [NOTICE](NOTICE)).
