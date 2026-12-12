# Návrh obrazovek v Excalidraw

`beza-hub.excalidraw` je **výchozí stav**: wireframe všech 16 obrazovek aplikace převedených z emulátoru na upravitelné
prvky ve stylu ručního náčrtu, jen černobíle (texty, obdélníky, čáry, přepínače; obrázky jsou přeškrtnuté obdélníky,
ikony malé rámečky, černě vyplněné je zvýrazněné nebo vybrané). Co je která ikona, je v jejích datech (customData).
Rozměry jsou v **dp** (1 px v Excalidraw = 1 dp v Compose), takže každý posun nebo změna velikosti jde rovnou do kódu.

Pracovní kopie, do které se kreslí, je v Obsidianu: `<Code>/Excalidraw/beza-hub-navrh-obrazovek.excalidraw`.
Tenhle soubor v repozitáři se neupravuje, slouží k porovnání.

## Postup

1. V Obsidianu upravit obrazovky (posunout, přebarvit, změnit text nebo velikost, přidat či smazat prvek, připsat poznámku).
2. Říct Claudovi, ať se podívá na změny. Ten spustí:

   ```bash
   python3 docs/design/tools/excalidraw_diff.py docs/design/beza-hub.excalidraw \
     ~/"Obsidian Vault/<Code>/Excalidraw/beza-hub-navrh-obrazovek.excalidraw"
   ```

   a podle výpisu (po obrazovkách, v dp) upraví Compose kód.
3. Po zapracování se výchozí stav znovu vygeneruje z aktuální aplikace, aby další porovnání začínalo od nové podoby.

## Nové vygenerování

Snímky a struktura obrazovek se berou z emulátoru (`adb shell screencap` a `adb shell uiautomator dump`,
pro každou obrazovku `NAZEV.png` + `NAZEV.xml`, názvy viz `SCREENS` ve skriptu):

```bash
python3 -m venv /tmp/venv && /tmp/venv/bin/pip install pillow numpy
/tmp/venv/bin/python docs/design/tools/generate_excalidraw.py CESTA_KE_SNIMKUM docs/design/beza-hub.excalidraw
```

Písma jsou jen přibližná (Excalidraw nemá Oxanium ani Rubik); velikost písma odpovídá aplikaci.
