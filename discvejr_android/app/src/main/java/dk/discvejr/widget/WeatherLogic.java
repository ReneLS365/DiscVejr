package dk.discvejr.widget;

import java.util.Locale;

/** Disc-golf weather heuristics: course shelter, 2h play window, ground moisture, civil twilight. */
public final class WeatherLogic {
    private static final Locale DA = Locale.forLanguageTag("da-DK");

    private WeatherLogic() {}

    public static final class Assessment {
        public final int score, drive, approach, putting;
        public final String label, tip, safety;

        Assessment(int score, int drive, int approach, int putting,
                   String label, String tip, String safety) {
            this.score = score;
            this.drive = drive;
            this.approach = approach;
            this.putting = putting;
            this.label = label;
            this.tip = tip;
            this.safety = safety;
        }
    }

    public static final class PlayWindow {
        public final int startIndex;
        public final String startHour;
        public final String endHour;
        public final int avgScore;
        public final double avgWindKmh;
        public final double maxGustKmh;
        public final int maxRainPct;
        public final double totalRainMm;

        PlayWindow(int startIndex, String startHour, String endHour, int avgScore,
                   double avgWindKmh, double maxGustKmh, int maxRainPct, double totalRainMm) {
            this.startIndex = startIndex;
            this.startHour = startHour;
            this.endHour = endHour;
            this.avgScore = avgScore;
            this.avgWindKmh = avgWindKmh;
            this.maxGustKmh = maxGustKmh;
            this.maxRainPct = maxRainPct;
            this.totalRainMm = totalRainMm;
        }

        public String summary(boolean useMs) {
            String rainText = totalRainMm >= 0.4 || maxRainPct >= 45
                    ? String.format(DA, "regn %d%% (%.1f mm)", maxRainPct, totalRainMm)
                    : "tørt";
            return String.format(DA, "Kl. %s–%s · Score %d/100 · %s · %s",
                    startHour, endHour, avgScore,
                    CoursePreset.formatWind(avgWindKmh, useMs), rainText);
        }
    }

    private static int bounded(int x) {
        return Math.max(0, Math.min(100, x));
    }

    public static Assessment assess(double wind, double gust, int rainNext3h,
                                    double temp, int weatherCode, boolean dark) {
        int windPenalty = wind >= 40 ? 42 : wind >= 30 ? 26 : wind >= 20 ? 13 : wind >= 13 ? 5 : 0;
        int gustPenalty = gust >= 60 ? 30 : gust >= 45 ? 21 : gust >= 33 ? 12 : gust >= 24 ? 5 : 0;
        int rainPenalty = rainNext3h >= 75 ? 30 : rainNext3h >= 50 ? 18 : rainNext3h >= 30 ? 8 : 0;
        int tempPenalty = temp < 0 ? 20 : temp < 5 ? 10 : temp < 10 ? 4 : 0;
        int snowPenalty = weatherCode >= 71 && weatherCode <= 86 ? 22 : 0;
        int rainActualPenalty = weatherCode >= 61 && weatherCode <= 67 ? 8 : 0;
        boolean thunder = weatherCode >= 95;

        int drive = bounded(100 - windPenalty - gustPenalty - rainPenalty / 2 - tempPenalty
                - snowPenalty - rainActualPenalty);
        int approach = bounded(100 - windPenalty / 2 - gustPenalty - rainPenalty - tempPenalty
                - snowPenalty - rainActualPenalty);
        int putting = bounded(100 - windPenalty - gustPenalty * 2 - rainPenalty / 2 - tempPenalty
                - snowPenalty - rainActualPenalty);
        if (thunder) {
            drive = 0;
            approach = 0;
            putting = 0;
        }
        int score = (drive + approach + putting) / 3;
        String label = thunder ? "STOP · TORDEN" : score >= 78 ? "GODE FORHOLD" :
                score >= 53 ? "SPILBART" : score >= 33 ? "KRÆVENDE" : "DÅRLIGE FORHOLD";
        String safety = thunder ? "Torden: forlad banen og søg sikker bygning." :
                (gust >= 60 || wind >= 45 ? "Kraftig vind: pas på faldende grene i skoven." : "");
        String tip;
        if (thunder) tip = "Torden: spil ikke";
        else if (dark) tip = "Mørkt: brug glow-discs og UV-lygte";
        else if (gust >= 35) tip = "Kraftige vindstød: prioriter kontrol og stabil plast";
        else if (wind >= 18) tip = "Mærkbar vind: tilpas stabilitet og kastevinkel";
        else if (rainNext3h >= 50) tip = "Regn på vej: pak ekstra håndklæder";
        else if (temp < 4) tip = "Koldt: hold greb og fingre varme";
        else tip = "Rolige forhold til en god runde";
        return new Assessment(score, drive, approach, putting, label, tip, safety);
    }

    public static Assessment assess(WeatherData d) {
        return assess(d, CoursePreset.CourseType.OPEN);
    }

    public static Assessment assess(WeatherData d, CoursePreset.CourseType courseType) {
        double effWind = CoursePreset.effectiveWindKmh(d.wind, courseType);
        double effGust = CoursePreset.effectiveWindKmh(d.gust, courseType);
        Assessment base = assess(effWind, effGust, d.rainMax3h, d.temperature, d.weatherCode, d.dark);
        int grip = d.rainfallNext3h >= 2 ? 10 : (d.rainfallNext3h >= 0.5 || d.pastRain12h >= 3.0) ? 5 : 0;
        int sight = d.visibility > 0 && d.visibility < 1000 ? 25 : d.visibility > 0 && d.visibility < 3000 ? 10 : 0;
        int drive = bounded(base.drive - grip - sight);
        int approach = bounded(base.approach - grip - sight);
        int putting = bounded(base.putting - grip - sight);
        int score = (drive + approach + putting) / 3;
        if (d.weatherCode >= 95) score = drive = approach = putting = 0;
        String safety = d.weatherCode >= 95 ? "Torden: forlad banen og søg sikker bygning."
                : (d.gust >= 60 || d.wind >= 45 ? "Kraftig vind i trætoppene: pas på faldende grene." : base.safety);
        String label = d.weatherCode >= 95 ? "STOP · TORDEN" : score >= 78 ? "GODE FORHOLD" :
                score >= 53 ? "SPILBART" : score >= 33 ? "KRÆVENDE" : "DÅRLIGE FORHOLD";
        return new Assessment(score, drive, approach, putting, label, base.tip, safety);
    }

    public static int scoreHour(WeatherData d, int i, CoursePreset.CourseType courseType) {
        double w = CoursePreset.effectiveWindKmh(d.hourWind[i], courseType);
        double g = CoursePreset.effectiveWindKmh(d.hourGust[i], courseType);
        double t = d.hourTemp[i] == 0 && d.temperature != 0 ? d.temperature : d.hourTemp[i];
        int code = d.hourCode[i];
        Assessment a = assess(w, g, d.hourRain[i], t, code, false);
        int rainMmPen = d.hourRainMm[i] >= 1.5 ? 12 : d.hourRainMm[i] >= 0.3 ? 5 : 0;
        return code >= 95 ? 0 : bounded(a.score - rainMmPen);
    }

    public static PlayWindow findBestWindow(WeatherData d, CoursePreset.CourseType courseType) {
        int count = Math.max(2, Math.min(WeatherData.HOURS, d.hourCount));
        int bestIdx = 0;
        int bestScore = -1;
        for (int i = 0; i < count - 1; i++) {
            int s1 = scoreHour(d, i, courseType);
            int s2 = scoreHour(d, i + 1, courseType);
            int avg = (s1 + s2) / 2;
            if (avg > bestScore) {
                bestScore = avg;
                bestIdx = i;
            }
        }
        String startH = d.hourLabels[bestIdx];
        String endH = computeEndHour(d, bestIdx);
        double avgW = (CoursePreset.effectiveWindKmh(d.hourWind[bestIdx], courseType)
                + CoursePreset.effectiveWindKmh(d.hourWind[bestIdx + 1], courseType)) / 2.0;
        double maxG = Math.max(
                CoursePreset.effectiveWindKmh(d.hourGust[bestIdx], courseType),
                CoursePreset.effectiveWindKmh(d.hourGust[bestIdx + 1], courseType));
        int maxR = Math.max(d.hourRain[bestIdx], d.hourRain[bestIdx + 1]);
        double sumMm = d.hourRainMm[bestIdx] + d.hourRainMm[bestIdx + 1];
        return new PlayWindow(bestIdx, startH, endH, bestScore, avgW, maxG, maxR, sumMm);
    }

    private static String computeEndHour(WeatherData d, int startIdx) {
        if (startIdx + 2 < d.hourCount && d.hourLabels[startIdx + 2] != null
                && !"--".equals(d.hourLabels[startIdx + 2])) {
            return d.hourLabels[startIdx + 2];
        }
        try {
            int h = (Integer.parseInt(d.hourLabels[startIdx + 1]) + 1) % 24;
            return String.format(DA, "%02d", h);
        } catch (Exception ignored) {
            return d.hourLabels[startIdx + 1];
        }
    }

    public static boolean isWetConditions(WeatherData d) {
        return d.rainfallNext3h >= 0.4 || d.pastRain12h >= 1.5 || d.precipitation >= 0.2
                || (d.humidity >= 88 && (d.temperature - d.dewPoint) <= 2.5);
    }

    public static String groundAdvice(WeatherData d) {
        boolean dew = d.humidity >= 88 && (d.temperature - d.dewPoint) <= 2.5;
        if (d.rainfallNext3h >= 1.0 || d.precipitation >= 0.3) {
            return String.format(DA,
                    "VÅDT VEJR: %.1f mm ventet (%.1f mm sidste 12t). Pak 2+ håndklæder, vandtætte sko og grippy plast (K3/Hardy/Origio).",
                    d.rainfallNext3h, d.pastRain12h);
        }
        if (d.pastRain12h >= 3.0) {
            return String.format(DA,
                    "VÅDT UNDERLAG: %.1f mm regn sidste 12 timer. Forvent vådt græs, mudder og glatte teepads – tag ekstra håndklæde og vandtætte sko.",
                    d.pastRain12h);
        }
        if (d.pastRain12h >= 0.8 || dew) {
            return String.format(DA,
                    "FUGTIGT GRÆS: %.1f mm sidste 12t%s. Discs bliver hurtigt våde i græsset – tag håndklæde med.",
                    d.pastRain12h, dew ? " + dug risiko" : "");
        }
        if (d.temperature < 4) {
            return "TØRT MEN KOLDT: Fingre og stiv plast mister greb – brug K3/blød plast og håndvarmer.";
        }
        return "TØRT UNDERLAG: Gode grebsforhold og tørre teepads ifølge prognosen.";
    }

    public static boolean needsGlowSoon(WeatherData d, long nowMs) {
        if (d.dark) return true;
        if (d.lastLightEpochMs > 0) {
            long minLeft = (d.lastLightEpochMs - nowMs) / 60000L;
            return minLeft <= 95;
        }
        return false;
    }

    public static String lightAdvice(WeatherData d, long nowMs) {
        if (d.lastLightEpochMs > 0 && d.sunriseEpochMs > 0) {
            if (nowMs < d.sunriseEpochMs) {
                long toRise = Math.max(1, (d.sunriseEpochMs - nowMs) / 60000L);
                return String.format(DA, "Mørkt nu · Solopgang kl. %s (om %s) · Brug Glow + UV-lygte.",
                        d.sunrise, formatDuration(toRise));
            }
            long minLeft = (d.lastLightEpochMs - nowMs) / 60000L;
            if (minLeft <= 0) {
                return String.format(DA, "Mørkt nu (sidste lys var %s) · Pak Glow-discs og UV-lygte.", d.lastLight);
            }
            if (minLeft <= 45) {
                return String.format(DA, "Tusmørke snart · Kun %s spilbart lys tilbage (til kl. %s) · Pak Glow + UV.",
                        formatDuration(minLeft), d.lastLight);
            }
            if (minLeft <= 125) {
                return String.format(DA, "%s spilbart lys tilbage (til kl. %s · solnedgang %s) · Nok til 9 huller, pak evt. Glow til 18.",
                        formatDuration(minLeft), d.lastLight, d.sunset);
            }
            return String.format(DA, "%s spilbart lys tilbage (sidste lys kl. %s · solnedgang %s) · Rigeligt til 18 huller.",
                    formatDuration(minLeft), d.lastLight, d.sunset);
        }
        return (d.dark ? "Mørkt nu · Glow + UV" : "Dagslys nu")
                + " · solopgang " + d.sunrise + " · solnedgang " + d.sunset;
    }

    private static String formatDuration(long minutes) {
        long h = minutes / 60;
        long m = minutes % 60;
        if (h <= 0) return m + " min";
        return h + "t " + m + "m";
    }

    public static double airDensity(double celsius, double pressureHpa, double humidityPercent) {
        if (pressureHpa < 500 || pressureHpa > 1200 || celsius < -80 || celsius > 70) return Double.NaN;
        double kelvin = celsius + 273.15;
        double saturatedPa = 611.2 * Math.exp(17.67 * celsius / (celsius + 243.5));
        double vaporPa = Math.max(0, Math.min(100, humidityPercent)) / 100d * saturatedPa;
        double totalPa = pressureHpa * 100;
        return (totalPa - vaporPa) / (287.05 * kelvin) + vaporPa / (461.495 * kelvin);
    }

    public static String densityNote(double density) {
        if (!Double.isFinite(density)) return "Lufttæthed: ikke beregnet";
        String effect = density >= 1.27
                ? "tæt/kold luft → discs føles en anelse mere overstabile"
                : (density <= 1.17
                ? "let/varm luft → discs flyver en smule længere og blødere"
                : "normal lufttæthed");
        return String.format(DA, "Lufttæthed: %.3f kg/m³ (%s)", density, effect);
    }

    public static String windFrom(double degrees) {
        return WindAnalysis.direction(degrees);
    }
}
