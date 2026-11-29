package dk.discvejr.widget;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Recommends concrete discs from the player's own bag given headwind/tailwind,
 * crosswind, gusts, wet grip, cold air density, RHBH/RHFH style, and Glow mode.
 */
public final class DiscAdvisor {
    private DiscAdvisor() {}

    public static final class Recommendation {
        public final DiscModel disc;
        public final double matchScore;
        public final String reason;

        Recommendation(DiscModel disc, double matchScore, String reason) {
            this.disc = disc;
            this.matchScore = matchScore;
            this.reason = reason;
        }
    }

    public static List<Recommendation> recommend(
            List<DiscModel> bag,
            DiscModel.Category category,
            WindAnalysis.Result windResult,
            WeatherData weather,
            CoursePreset.CourseType courseType,
            boolean glowOnly,
            boolean bagOnly,
            int limit) {

        if (bag == null || bag.isEmpty()) return Collections.emptyList();

        double headMs = windResult == null ? 0.0 : windResult.headwindMs;
        double crossMs = windResult == null ? 0.0 : Math.abs(windResult.crossFromRightMs);
        WindAnalysis.ThrowStyle style = windResult == null ? WindAnalysis.ThrowStyle.RHBH : windResult.style;

        double effWindMs = weather == null ? Math.hypot(headMs, crossMs)
                : CoursePreset.toMs(CoursePreset.effectiveWindKmh(weather.wind, courseType));
        double effGustMs = weather == null ? effWindMs
                : CoursePreset.toMs(CoursePreset.effectiveGustKmh(weather.gust, courseType));
        boolean wet = weather != null && WeatherLogic.isWetConditions(weather);
        boolean cold = weather != null && weather.temperature < 5.0;
        double density = weather == null ? 1.225
                : WeatherLogic.airDensity(weather.temperature, weather.pressure, weather.humidity);

        double targetStab = (style == WindAnalysis.ThrowStyle.RHFH) ? 1.5 : 0.6;
        if (category == DiscModel.Category.PUTTER) {
            targetStab = (style == WindAnalysis.ThrowStyle.RHFH) ? 2.2 : 1.4;
        }

        if (headMs > 0) {
            targetStab += headMs * 0.42;
        } else {
            targetStab += headMs * 0.38;
        }
        if (effGustMs >= 9.0 && headMs >= -1.0) {
            targetStab += 0.6;
        }
        if (Double.isFinite(density) && density >= 1.27) {
            targetStab -= 0.3;
        }
        targetStab = Math.max(-3.0, Math.min(4.0, targetStab));

        Map<String, Recommendation> bestPerModel = new HashMap<>();

        for (DiscModel d : bag) {
            if (category != null && d.category != category) continue;
            if (bagOnly && !d.inBag) continue;
            if (glowOnly && !d.glow) continue;

            double score = 100.0;
            double diff = Math.abs(d.stabilityIndex() - targetStab);
            score -= diff * 16.0;

            if (headMs >= 3.0) {
                if (d.turn >= 0) score += 7.0;
                if (d.turn <= -2.0) score -= 18.0;
                if (d.glide <= 3.5) score += 6.0;
            }

            if (headMs <= -3.0) {
                score += (d.glide - 3.5) * 3.5;
                if (d.turn <= -1.0) score += 6.0;
                if (d.stabilityIndex() >= 3.0) score -= 12.0;
            }

            if (effWindMs >= 4.2 || effGustMs >= 7.5 || crossMs >= 3.5) {
                if (d.weight > 0 && d.weight < 163) {
                    score -= (165 - d.weight) * 1.9;
                }
                if (d.glide >= 6.0 && headMs > -2.5) {
                    score -= (d.glide - 4.5) * 6.0;
                }
            } else if (effWindMs < 2.5 && d.glide >= 5.0) {
                score += 4.0;
            }

            if (style == WindAnalysis.ThrowStyle.RHFH) {
                if (d.turn >= -1.0 && d.fade >= 2.0) score += 5.0;
                if (d.turn <= -3.0 && headMs > -4.0) score -= 12.0;
                if (d.glide >= 6.5) score -= 10.0;
            }

            if ((wet || cold) && d.grippy) {
                score += 7.5;
            }

            if (weather != null && weather.dark && d.glow) {
                score += 10.0;
            }

            String reason = buildReason(d, headMs, crossMs, effGustMs, style, wet, cold);
            String key = d.modelKey();
            Recommendation existing = bestPerModel.get(key);
            if (existing == null || score > existing.matchScore) {
                bestPerModel.put(key, new Recommendation(d, score, reason));
            }
        }

        List<Recommendation> ranked = new ArrayList<>(bestPerModel.values());
        Collections.sort(ranked, new Comparator<Recommendation>() {
            @Override
            public int compare(Recommendation a, Recommendation b) {
                return Double.compare(b.matchScore, a.matchScore);
            }
        });

        if (ranked.size() > limit) {
            return ranked.subList(0, limit);
        }
        return ranked;
    }

    private static String buildReason(DiscModel d, double headMs, double crossMs,
                                      double gustMs, WindAnalysis.ThrowStyle style,
                                      boolean wet, boolean cold) {
        List<String> tags = new ArrayList<>();
        if (headMs >= 5.5) {
            tags.add(d.glide <= 3.5 ? "Vindsikker profil i kraftig modvind" : "Høj stabilitet mod flip i modvind");
        } else if (headMs >= 2.5) {
            tags.add("Holder linjen i modvind");
        } else if (headMs <= -5.0) {
            tags.add("God glide og turn udnytter medvinden");
        } else if (headMs <= -2.5) {
            tags.add("Letkørende i medvind uden tidlig fade");
        } else if (crossMs >= 3.5) {
            tags.add(d.stabilityIndex() >= 2.0 ? "Skærer stabilt gennem sidevinden" : "Kontrolleret linje i sidevind");
        } else {
            tags.add(d.stabilityIndex() >= 2.0 ? "Pålideligt kontrolleret fade" : "Ren og forudsigelig linje");
        }

        if (style == WindAnalysis.ThrowStyle.RHFH && d.turn >= -1.0 && d.fade >= 2.0) {
            tags.add("tåler forhånd-torque");
        }
        if (gustMs >= 9.0 && d.weight >= 170) {
            tags.add("tung nok til stød");
        }
        if (wet && d.grippy) {
            tags.add("ekstra greb i vådt vejr");
        } else if (cold && d.grippy) {
            tags.add("godt greb i kulde");
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, tags.size()); i++) {
            if (i > 0) sb.append(" · ");
            sb.append(tags.get(i));
        }
        return sb.toString();
    }
}
