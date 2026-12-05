# BEZA Hub

**Podcasty, videa a články** na jednom místě. Android aplikace, kterou jsem si postavila pro sebe a svoje potřeby - abych už nemusela přecházet mezi třemi různými aplikacemi.

**[⬇ Stáhnout nejnovější verzi (APK)](https://github.com/PavlaBerankova/Beza-Hub/releases/latest)**: návod je v části [Instalace](#instalace).

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Vibe coded](https://img.shields.io/badge/vibe-coded-C2185B)

## O projektu

Tohle je kompletně vibe-codovaná aplikace: ani jediný řádek kódu nevznikl ručním psaním. Celá codebase vznikla v konverzaci s Claude Code. Moje role byla v roli architekta a designéra – zadávala jsem požadavky, testovala výsledek na vlastním telefonu a posílala iterativní připomínky, zatímco AI psala kód, řešila logiku a opravovala chyby.

Design a logika jsou ale plně moje. Vzhled, rozložení obrazovek, barvy, chování gest i drobnosti typu UX (umístění ikonek, filtry) jsem navrhovala já. AI fungovala jako extrémně rychlé „ruce“.

**Projekt ještě není plně dokončený a vyladěný, stále ho testuju v praxi a postupně opravuju bugy, plynulost aplikace či přidávám nová vylepšení.**

## Co aplikace umí

### Podcasty
- **Přechod z jiné aplikace**: import podcastů ze souboru **OPML** (exportují ho Pocket Casts, Podcast Addict, AntennaPod, Overcast, Castro a další). Soubor jde vybrat v Nastavení, nebo ho z původní aplikace rovnou sdílet do BEZA Hub. Před importem je vidět seznam s možností vybrat jen některé podcasty, ty, které už v aplikaci jsou, se přeskočí, a u těch, které se nepodařilo načíst, je důvod a tlačítko *Zkusit znovu*. Export do OPML funguje i opačně, jako záloha.
- **Odběry**: přidání podcastu adresou RSS, webu nebo **odkazem z Apple Podcasts**, mřížka obálek, **odznak s počtem nových epizod** na každé obálce, řazení *nově přidané / od A do Z* a filtr **Nové**, který ukáže jen podcasty s novými epizodami.
- **Placené předplatné**: podcast jde označit jako placený, v mřížce pak má rámeček; k podcastu jde přidat **vlastní odkaz**, třeba na správu předplatného.
- **Štítky**: podcasty se dají třídit do vlastních kategorií a podle nich filtrovat.
- **Fronta**: přetahováním řazená fronta k poslechu, přepínání nejnovější/nejstarší, filtr podle štítku.
- **Řádek epizody**: malá obálka, datum, název, tlačítko přehrát s časem, který zbývá, a vpravo menu **⋯** se vším, co se s epizodou dá dělat: stáhnout, přidat do fronty nebo odebrat z fronty, označit jako přehranou nebo nepřehranou, otevřít detail epizody nebo podcastu.
- **Nové epizody**: zvlášť záložka není, nové epizody poznáte podle odznaku s počtem na obálce podcastu a podle štítku *NOVÁ* u epizody v detailu podcastu. Při přidání podcastu se jeho starší epizody za nové nepočítají. Epizodu lze z nových odebrat (menu ⋯ → *Odebrat z nových*), aniž by se označila jako přehraná.
- **Detail podcastu**: tmavá hlavička s obálkou, počtem epizod a tím, jak často podcast vychází; **hledání v epizodách** (bez ohledu na diakritiku), přepínání filtru *vše / nepřehrané / přehrané* a řazení jedním klepnutím; v menu hromadné označení epizod jako přehrané nebo nepřehrané, úprava adresy RSS, smazání podcastu a vlastní odkaz.
- **Detail epizody**: popis, **kapitoly** z popisku (klepnutím se skočí na místo v epizodě), sdílení.
- **Přehrávač**: minipřehrávač (v záložce Podcasty) i celá obrazovka, přehrávání na pozadí a z notifikace, posun o 15 s zpět a o 30 s vpřed, rychlost, **časovač spánku**, po spuštění aplikace se hned obnoví naposledy puštěná epizoda tam, kde jsem skončila.
- **Stahování pro offline poslech**: tlačítkem v detailu epizody, v menu ⋯ u epizody nebo swipem doleva ve frontě; stahuje se na pozadí a umí pokračovat po přerušení. Epizoda se **stáhne sama i při přidání do fronty**. Výchozí je stahovat jen přes Wi-Fi a po dohrání epizodu automaticky smazat (všechno jde v nastavení vypnout).
- **Gesta**: swipe doprava označí epizodu jako přehranou, swipe doleva ve frontě ji stáhne.

### YouTube
- **Kanály** se přidávají přes `@handle`, odkaz na kanál nebo RSS, takže není potřeba žádný účet ani API klíč. V mřížce mají svůj skutečný obrázek a odznak s počtem nových videí.
- **Stránka kanálu** s tmavou hlavičkou jako u podcastu: obrázek, kategorie, počet videí a jak často kanál vydává, filtr *všechna / nezhlédnutá / zhlédnutá* a řazení.
- **Nové a Fronta**: videa jako karty s náhledem přes celou šířku, datem, kanálem a názvem a tlačítky **V YouTube** a **V prohlížeči**. Videa se v aplikaci nepřehrávají, otevírají se v aplikaci YouTube nebo v prohlížeči.
- **Kategorie** kanálů a filtr podle nich, swipe doprava označí video jako zhlédnuté.

### Články
Odběr RSS zdrojů blogů a webů, seznam článků, **filtr podle data** (dnes / týden / měsíc, jedním klepnutím, kombinuje se se štítky) a čtečka s upraveným zobrazením.

### Nastavení a vzhled
- Světlý a tmavý režim (dokud ho nepřepnu, řídí se telefonem).
- Každá záložka má vlastní barvu zvýraznění (podcasty malinová, YouTube červená, články zelená); barvy jsou ověřené testem na čitelnost.
- Vlastní ikona a úvodní obrazovka s tečkovým prstencem a ekvalizérem jako ve velkém přehrávači.

## Screenshoty

| Odběry | Fronta | Přehrávač |
|:--:|:--:|:--:|
| <img src="docs/screenshots/01-podcasts.png" width="230"> | <img src="docs/screenshots/02-queue.png" width="230"> | <img src="docs/screenshots/03-player.png" width="230"> |

| Detail podcastu | Detail epizody | Nastavení |
|:--:|:--:|:--:|
| <img src="docs/screenshots/05-podcast-detail.png" width="230"> | <img src="docs/screenshots/06-episode-detail.png" width="230"> | <img src="docs/screenshots/09-settings.png" width="230"> |

| YouTube: kanály | YouTube: fronta | Stránka kanálu |
|:--:|:--:|:--:|
| <img src="docs/screenshots/07-youtube.png" width="230"> | <img src="docs/screenshots/10-youtube-queue.png" width="230"> | <img src="docs/screenshots/12-youtube-channel.png" width="230"> |

| Články | Čtečka článku |
|:--:|:--:|
| <img src="docs/screenshots/08-articles.png" width="230"> | <img src="docs/screenshots/11-article-reader.png" width="230"> |

Snímky jsou z emulátoru s testovacími daty.

## Technologie

| Oblast | Použito |
|---|---|
| Jazyk, UI | Kotlin, Jetpack Compose, Material 3 |
| Databáze | Room (aktuálně schéma verze 17, s migracemi) |
| Přehrávání | Media3 (ExoPlayer + MediaSession), přehrávání na pozadí |
| Stahování | WorkManager, OkHttp (s navázáním přerušeného stahování) |
| Navigace | Navigation Compose |
| Obrázky | Coil |
| RSS | rssparser |
| YouTube | RSS kanálů; obrázek kanálu ze stránky kanálu (`og:image`); vestavěný přehrávač android-youtube-player je v kódu, ale vypnutý |
| Řazení tažením | Reorderable |
| Úvodní obrazovka | AndroidX Core SplashScreen |
| Testy | JUnit, kotlinx-coroutines-test |

Minimální verze Androidu je 8.0 (API 26).

### Architektura
Jednoduchá vrstvená architektura bez frameworku na DI:

- `data/local` – Room entity, DAO a migrace
- `data/remote` – načítání a parsování RSS
- `data/repository` – repozitáře a logika přehrávání, front a stahování
- `download` – stahování epizod na pozadí
- `playback` – hudební služba s MediaSession
- `ui/...` – obrazovky v Compose a jejich ViewModely (po funkcích: `podcasts`, `queue`, `player`, `youtube`, `articles`, `settings`…)
- `di/AppContainer` – ruční sestavení závislostí

Logika (řazení, filtry, výpočty počtů, pravidla stahování…) je vytažená do čistých funkcí, které pokrývá přes 220 jednotkových testů. Při každém pull requestu je na GitHubu automaticky sestaví a spustí GitHub Actions a Dependabot hlídá nové verze knihoven.

## Jak to vzniklo

Větší funkce vznikaly postupně: nejdřív nápad a upřesňující otázky, pak návrh, plán a teprve potom kód. Návrhy a plány z prvních fází jsou uložené ve složce [`docs/superpowers`](docs/superpowers), takže je vidět, jak se aplikace postupně skládala (redesign, štítky, přetahování fronty, ovládání přehrávače…).

## Instalace

Aplikace není na Google Play, instaluje se ze souboru APK:

1. Na telefonu s Androidem 8.0 nebo novějším otevřete [poslední verzi](https://github.com/PavlaBerankova/Beza-Hub/releases/latest) a v části *Assets* stáhněte `beza-hub-X.Y.Z.apk`.
2. Otevřete stažený soubor. Android se zeptá, jestli smí prohlížeč (nebo aplikace Soubory) instalovat aplikace z neznámých zdrojů – povolte to.
3. Potvrďte instalaci. Google Play Protect může upozornit, že aplikaci nezná; zvolte *Přesto nainstalovat*.

**Aktualizace:** stáhněte novější APK a nainstalujte ho stejně; podcasty, fronta i nastavení zůstanou. Aplikace se zatím neaktualizuje sama.

**Přechod z jiné aplikace:** v původní aplikaci vyexportujte podcasty do OPML a v BEZA Hub je naimportujte v *Nastavení → Přechod z jiné aplikace*. Apple Podcasts ani Spotify export nenabízejí: podcast z Apple Podcasts přidáte vložením jeho odkazu přes **+**, pořady ze Spotify jen tehdy, když mají RSS i jinde.

U každé verze je i soubor `.sha256`, kterým jde ověřit, že se APK při stahování nepoškodilo.

## Vydání nové verze

APK sestavuje a vydává GitHub Actions ([`release.yml`](.github/workflows/release.yml)), když do repozitáře přijde tag s verzí:

```bash
git tag v0.2.0
git push origin v0.2.0
```

Workflow spustí testy, sestaví podepsané APK `beza-hub-0.2.0.apk` a založí release s návodem k instalaci. Číslo verze se bere z tagu a musí s každou verzí růst (Android jinak aktualizaci odmítne).

**Podpisový klíč**: všechny verze musí být podepsané stejným klíčem, jinak je telefon nepřijme jako aktualizaci. Klíč (`beza-hub-release.jks`) a jeho hesla (`keystore.properties`) jsou mimo repozitář; pro GitHub Actions jsou uložené jako tajemství repozitáře `BEZA_KEYSTORE_BASE64` (soubor .jks zakódovaný do base64), `BEZA_KEYSTORE_PASSWORD`, `BEZA_KEY_ALIAS` a `BEZA_KEY_PASSWORD`. Ztráta klíče znamená, že už nepůjde vydat aktualizaci, kterou si lidé nainstalují přes stávající verzi.

Vývojová verze (`installDebug`) a vydaná verze mají stejné ID aplikace, ale jiný podpis, takže na jednom telefonu může být jen jedna z nich: telefon s vývojovou verzí se dál aktualizuje přes kabel, vydané APK je pro ostatní.

Podepsané APK jde sestavit i lokálně, když je v kořeni projektu `keystore.properties`:

```bash
./gradlew :app:assembleRelease -PappVersion=0.2.0
```

## Vývoj

Potřebujete Android Studio (nebo JDK 17 a Android SDK).

```bash
git clone https://github.com/PavlaBerankova/Beza-Hub.git
cd Beza-Hub

# sestavení a instalace na připojený telefon / emulátor
./gradlew :app:installDebug

# jednotkové testy
./gradlew :app:testDebugUnitTest
```

Aplikace nepotřebuje žádné API klíče ani účty.

## Stav projektu

Osobní projekt, který používám denně a postupně vylepšuji. Není na Google Play (APK je v [Releases](https://github.com/PavlaBerankova/Beza-Hub/releases)) a nemá synchronizaci mezi zařízeními; seznam podcastů jde zálohovat exportem do OPML.

## Licence

Kód je pod licencí [MIT](LICENSE). Fonty (Rubik a Oxanium, SIL OFL 1.1) a ikony (Material Symbols, Apache 2.0) mají
vlastní licence, viz [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Obálky podcastů, náhledy videí a titulky na
screenshotech patří jejich autorům.
