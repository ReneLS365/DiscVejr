# DiscVejr 3.2

Selvstændig Android-app med **startskærmswidget** og **live discgolf-caddie** til Esbjerg-området og resten af Danmark.

## Stabil installation og fremtidige opdateringer

**Den nye stabile version 3.2.0 skal signeres med den samme permanente private nøgle hver gang.** Gamle GitHub-debug-APK'er kan ikke opdatere hinanden, fordi de blev signeret med skiftende debug-certifikater.

For at aktivere opdaterbare release-APK'er, følg [Signering og opdatering](SIGNERING_OG_OPDATERING.md). Den private nøgle skal ligge i GitHub Actions **Secrets**, aldrig i kildekoden.

**DiscVejr Stabil installeres ved siden af den gamle debug-app** og bevarer dermed dine eksisterende discs i den gamle app. Data flyttes ikke automatisk. Fremtidige stabile builds opdaterer den nye stabile app med samme signeringsnøgle. Android og Google Play Protect kan stadig afvise installation uden for appbutikken.

## Download og installation

**[Hent APK-bygninger på GitHub Actions](https://github.com/ReneLS365/DiscVejr/actions/workflows/android-apk.yml)**

1. Åbn seneste gennemførte bygning med grønt flueben.
2. Når signeringsnøglen er konfigureret, download **`DiscVejr-STABIL-APK`** under **Artifacts**.
3. Pak ZIP-arkivet ud på mobilen og åbn **`app-release.apk`**. Brug ikke debug-APK'en til opdateringer.
4. Åbn DiscVejr, vælg **Opdater vejret nu**, og placer widgetten (4 × 3) på startskærmen.

## Funktioner i 3.2

- **Vejr (før runden):** Vind i **m/s** (med km/t-skift), lokale bane-presets (*Kvaglund, Nørreskoven, Bramming, Næsbjerg, Min GPS*), banetype (*Åben / Blandet / Skov*), bedste 2-timers spillevindue ud af de næste 12 timer, vådt underlag via sidste 12 timers nedbør og nedtælling til sidste spilbare lys (borgerligt tusmørke).
- **På banen (live caddie):** Live-kompas (*Peg mod kurven -> Lås*), 1-tryks skift mellem **Baghånd (RHBH)** og **Forhånd (RHFH)** med sidevinds- og putt-råd samt top 3 live disc-anbefalinger fra din egen taske.
- **Min taske:** Komplet disc-samling med Glow- og kategori-filtre, smart *Pak til i dag*-knap samt redigering og tilføjelse af nye discs direkte i appen.

Vejrdata leveres af [Open-Meteo](https://open-meteo.com/). Ingen API-nøgle, reklamer eller brugertracking.

## Kildekode og build

Krav: **Java 17, Gradle 8.9, Android SDK 35**.

    cd discvejr_android
    gradle assembleDebug

## Datakilde og prognosekvalitet (v3.1)

- Vejret kommer fra **Open-Meteos API**, ikke en direkte satellit eller lokal vindmåler.
- For danske koordinater bruges `models=dmi_seamless`: DMI HARMONIE AROME med ECMWF-fortsættelse efter ca. 2,5 døgn. Andre koordinater bruger `models=best_match`.
- API'en anmodes eksplicit om `wind_speed_unit=ms`. Vind og vindstød omregnes kun én gang til km/t internt, da de eksisterende score- og kasterutiner arbejder i km/t. Skift mellem m/s og km/t i brugerfladen ændrer kun visningen.
- Vindretning, middelvind og vindstød hentes både aktuelt og timevis. Modelvinden gælder **10 meter over jorden**.
- Skøn for banetyper: åben (middelvind ×1,00 / vindstød ×1,00), blandet (×0,80 / ×0,92), skov (×0,58 / ×0,80). Faktorerne er **heuristikker, ikke lokale målinger**. Kast mellem træer, hullets retning og åbninger i læ kan afvige markant.
- Lokal cache pr. koordinat i **20 minutter**, også ved app-/widget-skift. Ved netfejl kan en ældre prognose for **samme position** blive vist med aldersadvarsel; der vises aldrig vejr fra en anden valgt bane.
- Open-Meteo kræver **ingen API-nøgle** til ikke-kommercielt brug. Kilde: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0). De gældende grænser er under 10.000 kald/dag, 5.000/time og 600/minut. Ved kommerciel anvendelse kræves et betalt API-abonnement.
