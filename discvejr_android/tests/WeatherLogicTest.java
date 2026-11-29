package dk.discvejr.widget;

import java.util.List;

/** Offline tests for v3.0 weather, wind, shelter, bag, and disc recommendations. */
public final class WeatherLogicTest {
    private static int checks = 0;

    private static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }

    private static void approx(double actual, double expected, double epsilon, String message) {
        check(Math.abs(actual - expected) <= epsilon, message + ": " + actual + " != " + expected);
    }

    public static void main(String[] args) {
        // 1. Core weather scores
        WeatherLogic.Assessment calm = WeatherLogic.assess(10, 17, 5, 15, 3, false);
        WeatherLogic.Assessment cold = WeatherLogic.assess(10, 17, 5, 2, 3, false);
        WeatherLogic.Assessment windy = WeatherLogic.assess(32, 48, 5, 15, 3, false);
        WeatherLogic.Assessment storm = WeatherLogic.assess(30, 55, 80, 7, 95, false);
        WeatherLogic.Assessment glow = WeatherLogic.assess(10, 17, 5, 15, 3, true);
        check(calm.score > cold.score, "Cold lowers score");
        check(calm.score > windy.score, "Wind lowers score");
        check(storm.score == 0 && storm.putting == 0, "Thunder stops play");
        check(glow.score == calm.score && glow.tip.toLowerCase().contains("glow"), "Glow not falsely unsafe");

        // 2. Wind units & course shelter
        approx(CoursePreset.toMs(36.0), 10.0, 0.001, "36 km/h == 10 m/s");
        check(CoursePreset.formatWind(18.0, true).contains("m/s"), "Formats m/s");
        WeatherData sample = new WeatherData();
        sample.temperature = 14;
        sample.pressure = 1013;
        sample.humidity = 65;
        sample.dewPoint = 8;
        sample.wind = 32;
        sample.gust = 46;
        sample.windDirection = 270;
        sample.rainMax3h = 10;
        WeatherLogic.Assessment openScore = WeatherLogic.assess(sample, CoursePreset.CourseType.OPEN);
        WeatherLogic.Assessment woodScore = WeatherLogic.assess(sample, CoursePreset.CourseType.WOODED);
        check(woodScore.score > openScore.score, "Wooded shelter improves wind score");

        // 3. Wind direction & RHBH vs RHFH crosswind aerodynamics
        check(WeatherLogic.windFrom(0).equals("N"), "North");
        check(WeatherLogic.windFrom(225).equals("SV"), "Southwest");
        check(WindAnalysis.direction(-45).equals("NV"), "Negative angle");
        check(WindAnalysis.normalize(450) == 90, "Normalizes heading");

        WindAnalysis.Result head = WindAnalysis.analyze(90, 25.2, 90, WindAnalysis.ThrowStyle.RHBH);
        approx(head.headwindMs, 7.0, 0.01, "Headwind 7 m/s");
        approx(head.crossFromRightMs, 0.0, 0.01, "Headwind cross");
        check(head.puttAdvice.contains("modvind"), "Headwind putt advice");

        WindAnalysis.Result rightBh = WindAnalysis.analyze(90, 21.6, 0, WindAnalysis.ThrowStyle.RHBH);
        WindAnalysis.Result rightFh = WindAnalysis.analyze(90, 21.6, 0, WindAnalysis.ThrowStyle.RHFH);
        check(rightBh.exposesBottomOnHyzer, "RHBH exposes bottom to R->L wind");
        check(!rightFh.exposesBottomOnHyzer, "RHFH exposes top to R->L wind");
        check(rightBh.styleHint.contains("Forhånd"), "R->L hints RHFH control");

        WindAnalysis.Result leftBh = WindAnalysis.analyze(270, 21.6, 0, WindAnalysis.ThrowStyle.RHBH);
        WindAnalysis.Result leftFh = WindAnalysis.analyze(270, 21.6, 0, WindAnalysis.ThrowStyle.RHFH);
        check(!leftBh.exposesBottomOnHyzer, "RHBH exposes top to L->R wind");
        check(leftFh.exposesBottomOnHyzer, "RHFH exposes bottom to L->R wind");
        check(leftFh.styleHint.contains("Baghånd"), "L->R hints RHBH control");

        // 4. 12-hour best play window & wet ground detection
        sample.hourCount = 6;
        for (int i = 0; i < 6; i++) {
            sample.hourLabels[i] = String.format("%02d", 10 + i);
            sample.hourWind[i] = (i == 3 || i == 4) ? 10 : 35;
            sample.hourGust[i] = (i == 3 || i == 4) ? 16 : 52;
            sample.hourRain[i] = (i == 3 || i == 4) ? 5 : 65;
            sample.hourRainMm[i] = (i == 3 || i == 4) ? 0.0 : 1.8;
            sample.hourTemp[i] = 14;
            sample.hourCode[i] = 3;
        }
        WeatherLogic.PlayWindow best = WeatherLogic.findBestWindow(sample, CoursePreset.CourseType.OPEN);
        check(best.startIndex == 3, "Best 2h window picks calm dry hours");
        sample.pastRain12h = 5.4;
        check(WeatherLogic.isWetConditions(sample), "Detects wet ground from past 12h rain");
        check(WeatherLogic.groundAdvice(sample).contains("VÅDT UNDERLAG"), "Warns about wet teepads");

        // 5. Air density
        double density = WeatherLogic.airDensity(20, 1013.25, 50);
        check(density > 1.19 && density < 1.22, "Moist air density in kg/m3");
        check(Double.isNaN(WeatherLogic.airDensity(20, 0, 50)), "Invalid pressure");

        // 6. User's disc bag & DiscAdvisor
        List<DiscModel> bag = DiscBag.defaultDiscs();
        check(bag.size() >= 45, "All user discs loaded: " + bag.size());
        check(DiscBag.countGlow(bag) >= 15, "All user Glow discs marked");

        WindAnalysis.Result strongHead = WindAnalysis.analyze(0, 28.8, 0, WindAnalysis.ThrowStyle.RHBH);
        sample.wind = 28.8;
        sample.gust = 40;
        List<DiscAdvisor.Recommendation> headFairways = DiscAdvisor.recommend(
                bag, DiscModel.Category.FAIRWAY, strongHead, sample,
                CoursePreset.CourseType.OPEN, false, true, 3);
        check(headFairways.size() == 3, "Returns 3 fairway picks");
        check(headFairways.get(0).disc.stabilityIndex() >= 2.5,
                "Headwind top pick must be overstable, got: " + headFairways.get(0).disc.fullTitle());

        WindAnalysis.Result strongTail = WindAnalysis.analyze(180, 25.2, 0, WindAnalysis.ThrowStyle.RHBH);
        List<DiscAdvisor.Recommendation> tailDist = DiscAdvisor.recommend(
                bag, DiscModel.Category.DISTANCE, strongTail, sample,
                CoursePreset.CourseType.OPEN, false, true, 3);
        check(tailDist.get(0).disc.stabilityIndex() <= 0.0,
                "Tailwind top pick must be understable/neutral, got: " + tailDist.get(0).disc.fullTitle());

        List<DiscAdvisor.Recommendation> glowMids = DiscAdvisor.recommend(
                bag, DiscModel.Category.MID, strongHead, sample,
                CoursePreset.CourseType.OPEN, true, true, 3);
        check(!glowMids.isEmpty(), "Glow mids available");
        for (DiscAdvisor.Recommendation r : glowMids) {
            check(r.disc.glow, "Glow filter only returns glow discs");
        }

        int packed = DiscBag.packForWeather(bag, sample, CoursePreset.CourseType.OPEN, System.currentTimeMillis());
        check(packed >= 12 && packed <= 18, "Smart pack picks balanced ~16-disc bag, got " + packed);

        // 7. Explicit DMI/ECMWF model, m/s API units and per-location caching
        String dkUrl = ForecastRequest.url(55.49202, 8.49351);
        check(dkUrl.contains("wind_speed_unit=ms"), "Wind API explicitly requests m/s");
        check(dkUrl.contains("models=dmi_seamless"), "DMI seamless in Denmark");
        check(dkUrl.contains("wind_speed_10m,wind_direction_10m,wind_gusts_10m"),
                "Mean wind, direction and gusts in same request");
        check(dkUrl.contains("wind_direction_10m,temperature_2m"),
                "Hourly direction requested");
        check(ForecastRequest.url(48.85, 2.35).contains("models=best_match"),
                "Outside Denmark uses global best_match");
        approx(ForecastRequest.toLegacyKmh(10.0), 36.0, 0.00001,
                "API 10 m/s becomes 36 km/h only once inside legacy scoring");
        check(!ForecastRequest.fresh(1000L, 1000L + 20L * 60L * 1000L),
                "Cache expires at 20 minutes");
        check(ForecastRequest.fresh(1000L, 1000L + 19L * 60L * 1000L),
                "Cache hits before 20 minutes");
        check(!ForecastRequest.cacheKey(55.49, 8.49)
                .equals(ForecastRequest.cacheKey(55.49, 8.69)),
                "Different locations never share cache");
        approx(CoursePreset.effectiveWindKmh(36, CoursePreset.CourseType.WOODED),
                20.88, 0.01, "Shelter affects modeled mean wind");
        approx(CoursePreset.effectiveGustKmh(36, CoursePreset.CourseType.WOODED),
                28.8, 0.01, "Shelter preserves stronger gust exposure");
        check(CoursePreset.effectiveGustKmh(36, CoursePreset.CourseType.WOODED)
                > CoursePreset.effectiveWindKmh(36, CoursePreset.CourseType.WOODED),
                "Gusts must not be damped as strongly as average wind");

        System.out.println(checks + " checks OK; discs=" + bag.size() + "; packed=" + packed);
    }
}
