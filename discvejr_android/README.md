# DiscVejr 3.1 – Vejr, Live Kompas og Din Taske

Native Android-app (Java 17, `minSdk=26`, `targetSdk=35`) med startskærmswidget og 3 bundfaner:

1. **VEJR** – Hurtig vurdering før runden: banevalg, skov/åben-dæmpning, bedste 2-timers spillevindue (næste 12 timer), vådt underlag (`past_hours=12`), sidste spilbare lys (+32 min efter solnedgang) og m/s som standard.
2. **PÅ BANEN** – Live-kompas uden ekstra tilladelser (`TYPE_ROTATION_VECTOR` med accelerometer/magnetometer-fallback), 1-tryks skift mellem Baghånd (RHBH) og Forhånd (RHFH), sidevindsanalyse, putt-råd og top 3 konkrete disc-forslag fra din egen taske.
3. **MIN TASKE** – Alle dine discs gemt lokalt i `SharedPreferences` som JSON, med hurtig dags-pakning, Glow-filter samt redigering/tilføjelse af discs.

Data: [Open-Meteo](https://open-meteo.com/en/docs). Prognoser er vejledende; forlad altid banen ved torden.
