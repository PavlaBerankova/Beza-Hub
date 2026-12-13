# Google Play: podklady pro obchod

Všechno, co Play Console chce v části **Hlavní záznam v obchodě** (Main store listing), plus poznámky k formulářům v části **Obsah aplikace**.

## Grafika

| Soubor | Kam v Play Console | Požadavek Google |
|---|---|---|
| [`icon-512.png`](icon-512.png) | Ikona aplikace | 512 × 512 px, 32bitové PNG; rohy zaobluje Google sám |
| [`feature-graphic-1024x500.png`](feature-graphic-1024x500.png) | Hlavní obrázek (Feature graphic) | 1024 × 500 px, PNG bez průhlednosti |
| [`screenshots/01.png`](screenshots/01.png) … [`08.png`](screenshots/08.png) | Snímky obrazovky telefonu | 2 až 8 snímků, 9:16; tyhle mají 1080 × 1920 px |

Snímky obrazovky jsou z aplikace s **vymyšlenými ukázkovými podcasty, kanály a články** a s vlastními obálkami. Na snímcích nejsou cizí loga, obálky ani obličeje, protože kvůli nim Google zápisy v obchodě zamítá.

Pořadí snímků:
1. Podcasty, YouTube a články v jedné aplikaci (odběry)
2. Fronta k poslechu
3. Nové epizody (detail podcastu)
4. Kapitoly a stahování (detail epizody)
5. Nová videa z kanálů
6. Články z blogů a webů
7. Čtečka bez rušení
8. Světlý i tmavý režim

## Texty (čeština)

**Název aplikace** (max. 30 znaků)

> BEZA Hub: podcasty a RSS

**Krátký popis** (max. 80 znaků)

> Podcasty, YouTube kanály a články z webů na jednom místě. Bez účtu a reklam.

**Úplný popis** (max. 4000 znaků)

> BEZA Hub spojuje podcasty, nová videa z YouTube kanálů a články z blogů do jedné přehledné aplikace. Nemusíte přepínat mezi třemi aplikacemi ani si zakládat účet: všechno běží přes RSS a data zůstávají ve vašem telefonu.
>
> PODCASTY
> • Přidání podcastu adresou RSS, webu nebo odkazem z Apple Podcasts
> • Přechod z jiné aplikace: import i export odběrů v souboru OPML
> • Odznak s počtem nových epizod přímo na obálce
> • Vlastní štítky a filtry, fronta řazená přetažením
> • Kapitoly z popisu epizody: klepnutím skočíte na dané místo
> • Stahování pro poslech offline, i automaticky po přidání do fronty
> • Přehrávání na pozadí, ovládání z oznámení i ze sluchátek
> • Časovač spánku, rychlost přehrávání, skok o 15 s zpět a 30 s vpřed
>
> YOUTUBE KANÁLY
> • Kanály přidáte přes @handle nebo odkaz, bez přihlášení a API klíče
> • Přehled nových videí z oblíbených kanálů a vlastní fronta
> • Videa otevřete v aplikaci YouTube nebo v prohlížeči
>
> ČLÁNKY
> • Odběr RSS blogů a webů
> • Filtr podle data (dnes, týden, měsíc) a podle kategorií
> • Čtečka s čistým textem a nastavitelnou velikostí písma
>
> SOUKROMÍ
> • Žádný účet, žádné reklamy, žádné sledování
> • Odběry, fronta a historie poslechu jsou uložené jen v telefonu
>
> VZHLED
> • Světlý a tmavý režim
> • Každá sekce má vlastní barvu
>
> BEZA Hub je osobní projekt, který se dál vyvíjí. Nápady a chyby uvítám na GitHubu.
>
> BEZA Hub není spojen se společnostmi YouTube, Google ani Apple. Názvy služeb slouží jen k popisu toho, odkud aplikace umí načíst obsah.

## Texty (angličtina, volitelné)

Hodí se jako druhý jazyk zápisu (en-US), aby aplikaci našli i lidé s telefonem v angličtině. Aplikace sama je zatím jen česky, a proto to popis říká hned v první větě.

**App name:** BEZA Hub: podcasts and RSS

**Short description:** Podcasts, YouTube channels and web articles in one place. No account, no ads.

**Full description:**

> BEZA Hub brings podcasts, new videos from YouTube channels and articles from blogs together in one app. The app is currently in Czech. No account needed: everything works over RSS and your data stays on your phone.
>
> PODCASTS
> • Add a podcast by its RSS feed, website or Apple Podcasts link
> • Move from another app with OPML import and export
> • New-episode badges right on the cover art
> • Your own tags and filters, drag-to-reorder queue
> • Chapters from the episode notes: tap to jump
> • Downloads for offline listening, automatic when you queue an episode
> • Background playback with notification and headset controls
> • Sleep timer, playback speed, 15 s back and 30 s forward
>
> YOUTUBE CHANNELS
> • Add channels by @handle or link, no sign-in or API key
> • See new videos from channels you follow and keep your own queue
> • Open videos in the YouTube app or in your browser
>
> ARTICLES
> • Follow blogs and websites via RSS
> • Filter by date (today, week, month) and by category
> • Clean reader with adjustable text size
>
> PRIVACY
> • No account, no ads, no tracking
> • Subscriptions, queue and listening history are stored only on your phone
>
> BEZA Hub is not affiliated with YouTube, Google or Apple. Service names only describe where the app can load content from.

## Nastavení zápisu

| Pole | Návrh |
|---|---|
| Kategorie | Hudba a zvuk (Music & Audio) |
| Štítky | Podcasty, RSS čtečka, Přehrávač |
| Obsahuje reklamy | Ne |
| Nákupy v aplikaci | Ne |
| E-mail pro uživatele | vyplníš sama (Play ho zobrazí veřejně) |
| Web | volitelné, např. stránka projektu na GitHubu |
| Zásady ochrany osobních údajů | URL doplníš, až budeš mít schválený účet |

## Poznámky k formulářům „Obsah aplikace“

- **Bezpečnost údajů (Data safety):** aplikace nesbírá ani neposílá žádné osobní údaje. Nemá analytiku, reklamy ani účet. Stahuje jen feedy, obrázky a audio z adres, které si uživatel sám přidá. Všechno ukládá jen v telefonu. Data se nesdílejí s třetími stranami a přenos jde přes HTTPS (nešifrovaný HTTP aplikace odmítá).
- **Oprávnění na popředí (Foreground service):** aplikace deklaruje `mediaPlayback` pro přehrávání podcastů na pozadí a `dataSync` pro stahování epizod. Google k tomu chce krátký popis a odkaz na video, které funkci ukazuje (stačí záznam obrazovky: spustit epizodu a zamknout telefon, potom stáhnout epizodu).
- **Hodnocení obsahu (IARC):** aplikace sama obsah nevytváří. Zobrazuje ale obsah z feedů, které si uživatel vybere, takže na otázku, jestli aplikace umožňuje přístup k obsahu z internetu, je odpověď ano.
- **Cílová skupina:** aplikace není určená dětem; doporučuji zvolit věk 13+ (nebo 18+), aby se na ni nevztahovala pravidla pro rodinné aplikace.
- **Přístup do aplikace:** žádné přihlášení, takže stačí zaškrtnout, že je aplikace dostupná bez omezení.
- **Oprávnění k oznámením:** `POST_NOTIFICATIONS` slouží k ovládání přehrávání a k průběhu stahování.
