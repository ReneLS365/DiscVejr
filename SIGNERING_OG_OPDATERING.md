# Permanent signering og opdatering af DiscVejr

## Hvorfor den gamle APK ikke kan opdateres
Den gamle `assembleDebug`-APK er signeret med en midlertidig nøgle fra GitHub Actions. Hver build-server laver sin egen debug-nøgle; Android afviser derfor opdateringen med en anden nøgle.

## Den rigtige løsning
- Den stabile udgave bruger package ID `dk.discvejr.stable`, så den gamle debug-app kan blive liggende, indtil dine discs er flyttet. Alle kommende stabile udgaver skal beholde dette app-id.
- Versionen starter på `3.2.0` / `versionCode 5`.
- Android-buildet har nu en rigtig `release`-signeringskonfiguration.
- GitHub Actions læser **kun** den krypterede private nøgle fra Secrets.
- Den vedvarende signeringsnøgle må **aldrig** uploades som almindelig GitHub-fil, commit eller issue.

### Nødvendige repository-secrets
| Navn | Værdi |
|---|---|
| `DISCV_KEYSTORE_BASE64` | Hele JKS/PKCS12-nøglen kodet med base64 på én linje |
| `DISCV_SIGNING_PASSWORD` | Adgangskoden til JKS-nøglen og alias `discvejr-update` |

På GitHub: **Settings → Secrets and variables → Actions → New repository secret**.

**Ingen GitHub-secrets => ingen release-APK**. En debug-APK bygges fortsat for at teste projektet, men den skal ikke bruges til fremtidige opdateringer.

## Termux (hurtigste konfiguration)
Download den private `DiscVejr-signering.jks` samt `DiscVejr-signering-adgangskode.txt` til telefonens Download-mappe. Download også `DiscVejr-Termux-signering.sh`. Åbn Termux:

```bash
termux-setup-storage
bash ~/storage/downloads/DiscVejr-Termux-signering.sh
```

Scriptet installerer GitHub CLI, beder om login og gemmer nøglen i GitHub Secrets. Det starter derefter `android-apk.yml`.

Når det grønne build er færdigt, hent artifact **DiscVejr-STABIL-APK**. Udpak og installer `app-release.apk`.

## Overgang fra tidligere debug-installation
Den gamle app har sin egen installation og bevarer sine discs og indstillinger. **Du behøver ikke at afinstallere den**, fordi den stabile app har et separat app-id. Hvis du senere ønsker at flytte disc-data, kan en rå sikkerhedskopi eventuelt tages via ADB og Termux, mens den gamle debug-app stadig er installeret:

```bash
adb shell run-as dk.discvejr.widget cat shared_prefs/disc_weather.xml > DiscVejr-disc-backup.xml
```

Kontrollér at filen ikke er tom og indeholder dine disc-data. Gem den privat. Backupfilerne indeholder eventuelt GPS-koordinater, hvis du har brugt Min position. Det er en rå XML-backup, og gendannelse er ikke automatisk.

Installér den nye **DiscVejr Stabil** ved siden af den gamle **DiscVejr**. Test den grundigt og flyt eventuelle personlige disc-ændringer, før du overhovedet overvejer at slette den gamle. Fremtidige stabile builds kan opdatere **DiscVejr Stabil** ovenpå, forudsat samme nøgle, app-id og højere `versionCode`.

## Appbeskyttelse
Google Play Protect / Samsung sikkerhedskontrol kan fortsat afvise APK-installationer uden for Play Butik. En korrekt signatur løser mismatch ved opdatering, men er ikke det samme som godkendelse af en ekstern APK. Slå ikke sikkerhedsindstillinger fra ukritisk.
