# DiscVejr 3.0

Selvstændig Android-app med **startskærmswidget** og **live discgolf-caddie** til Esbjerg-området og resten af Danmark.

## Download og installation

**[Hent APK-bygninger på GitHub Actions](https://github.com/ReneLS365/DiscVejr/actions/workflows/android-apk.yml)**

1. Åbn seneste gennemførte bygning med grønt flueben.
2. Download `DiscVejr-Android-APK` under **Artifacts**.
3. Pak ZIP-arkivet ud på mobilen og åbn `app-debug.apk`.
4. Åbn DiscVejr, vælg **Opdater vejret nu**, og placer widgetten (4 × 3) på startskærmen.

## Funktioner i 3.0

- **Vejr (før runden):** Vind i **m/s** (med km/t-skift), lokale bane-presets (*Kvaglund, Nørreskoven, Bramming, Næsbjerg, Min GPS*), banetype (*Åben / Blandet / Skov*), bedste 2-timers spillevindue ud af de næste 12 timer, vådt underlag via sidste 12 timers nedbør og nedtælling til sidste spilbare lys (borgerligt tusmørke).
- **På banen (live caddie):** Live-kompas (*Peg mod kurven -> Lås*), 1-tryks skift mellem **Baghånd (RHBH)** og **Forhånd (RHFH)** med sidevinds- og putt-råd samt top 3 live disc-anbefalinger fra din egen taske.
- **Min taske:** Komplet disc-samling med Glow- og kategori-filtre, smart *Pak til i dag*-knap samt redigering og tilføjelse af nye discs direkte i appen.

Vejrdata leveres af [Open-Meteo](https://open-meteo.com/). Ingen API-nøgle, reklamer eller brugertracking.

## Kildekode og build

Krav: **Java 17, Gradle 8.9, Android SDK 35**.

    cd discvejr_android
    gradle assembleDebug
