package dk.discvejr.widget;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java collection with all checked discs from the user's Discgolf-tjekliste,
 * plus smart "pack bag for today's weather" logic.
 */
public final class DiscBag {
    private DiscBag() {}

    public static List<DiscModel> defaultDiscs() {
        List<DiscModel> list = new ArrayList<>(50);

        // --- PUTTER OG APPROACH ---
        list.add(new DiscModel("berg_k3_blue", "Kastaplast", "Berg", DiscModel.Category.PUTTER,
                1, 1, 0, 2, "K3 blå", 171, false, true, true));
        list.add(new DiscModel("berg_k1_glow", "Kastaplast", "Berg", DiscModel.Category.PUTTER,
                1, 1, 0, 2, "K1 Glow", 171, true, false, true));
        list.add(new DiscModel("berg_k3_green", "Kastaplast", "Berg", DiscModel.Category.PUTTER,
                1, 1, 0, 2, "K3 grøn", 173, false, true, true));
        list.add(new DiscModel("fudge_hardy", "Clash Discs", "Fudge", DiscModel.Category.PUTTER,
                2, 3, 0, 1, "Hardy", 168, false, true, true));
        list.add(new DiscModel("envy_eclipse", "Axiom", "Envy", DiscModel.Category.PUTTER,
                3, 3, 0, 2, "Total Eclipse", 173, true, false, true));
        list.add(new DiscModel("rekox_k3_glow", "Kastaplast", "Reko X", DiscModel.Category.PUTTER,
                3, 3, 0, 2, "K3 Glow", 174, true, true, true));
        list.add(new DiscModel("zone_glo", "Discraft", "Zone", DiscModel.Category.PUTTER,
                4, 3, 0, 3, "Z-Line Mega Glo", 174, true, false, true));
        list.add(new DiscModel("maestro_active", "Discmania", "Maestro", DiscModel.Category.PUTTER,
                4, 3, 0, 2, "Active", 166, false, true, true));
        list.add(new DiscModel("parachute_eclipse", "Streamline", "Parachute", DiscModel.Category.PUTTER,
                1, 7, 0, 0, "Eclipse Gyropalooza", 151, true, false, true));
        list.add(new DiscModel("pitch_eclipse", "Axiom", "Pitch", DiscModel.Category.PUTTER,
                1, 7, -0.5, 0, "Total Solar Eclipse", 157, true, false, true));

        // --- MIDRANGE (inkl. Paradox & Hex) ---
        list.add(new DiscModel("gote_k1", "Kastaplast", "Göte", DiscModel.Category.MID,
                4, 5, 0, 1, "K1", 178, false, false, true));
        list.add(new DiscModel("m_model_us", "Prodigy", "M Model US", DiscModel.Category.MID,
                6, 5, -2, 1, "DuraFlex", 179, false, false, true));
        list.add(new DiscModel("justice_dd", "Dynamic Discs", "Justice", DiscModel.Category.MID,
                5, 1, 0.5, 4, "Lucid", 171, false, false, true));
        list.add(new DiscModel("nord_k1", "Kastaplast", "Nord", DiscModel.Category.MID,
                5, 4, 0, 3, "K1", 179, false, false, true));
        list.add(new DiscModel("warship_vip", "Westside Discs", "Warship", DiscModel.Category.MID,
                5, 6, 0, 1, "VIP", 178, false, false, true));
        list.add(new DiscModel("emac_truth", "Dynamic Discs", "EMAC Truth", DiscModel.Category.MID,
                5, 5, 0, 2, "FuzionX", 179, false, false, true));
        list.add(new DiscModel("tursas_origio", "Westside Discs", "Tursas", DiscModel.Category.MID,
                5, 5, -2, 1, "Origio Burst", 177, false, true, true));
        list.add(new DiscModel("buzzz_esp", "Discraft", "Buzzz", DiscModel.Category.MID,
                5, 4, -1, 1, "ESP 6x pink", 177, false, false, true));
        list.add(new DiscModel("paradox_glow", "Axiom", "Paradox", DiscModel.Category.MID,
                5, 4, -4, 0, "Eclipse Glow OTB", 176, true, false, true));
        list.add(new DiscModel("hex_glow", "Axiom", "Hex", DiscModel.Category.MID,
                5, 5, -1, 1, "Eclipse Glow", 176, true, false, true));

        // --- FAIRWAY OG KONTROL ---
        list.add(new DiscModel("crave_eclipse", "Axiom", "Crave", DiscModel.Category.FAIRWAY,
                6.5, 5, -1, 1, "Total Eclipse SE", 172, true, false, true));
        list.add(new DiscModel("anax_esp", "Discraft", "Anax", DiscModel.Category.FAIRWAY,
                10, 6, 0, 3, "ESP McBeth", 175, false, false, true));
        list.add(new DiscModel("fireball_ax", "Axiom", "Fireball", DiscModel.Category.FAIRWAY,
                9, 3.5, 0, 3.5, "Neutron (tjek stempel)", 171, false, false, true));
        list.add(new DiscModel("firebird_glow", "Innova", "Firebird", DiscModel.Category.FAIRWAY,
                9, 3, 0, 4, "Proto Glow Champion", 173, true, false, true));
        list.add(new DiscModel("roadrunner_halo", "Innova", "Roadrunner", DiscModel.Category.FAIRWAY,
                9, 5, -4, 1, "Halo Star", 174, false, false, true));
        list.add(new DiscModel("teebird_glow", "Innova", "TeeBird", DiscModel.Category.FAIRWAY,
                7, 5, 0, 2, "Proto Glow Champ JA", 173, true, false, true));
        list.add(new DiscModel("thunderbird_champ", "Innova", "Thunderbird", DiscModel.Category.FAIRWAY,
                9, 5, 0, 2, "Champion", 173, false, false, true));
        list.add(new DiscModel("valkyrie_halo", "Innova", "Valkyrie", DiscModel.Category.FAIRWAY,
                9, 4, -2, 2, "Halo Star", 173, false, false, true));
        list.add(new DiscModel("inertia_r2", "MVP", "Inertia", DiscModel.Category.FAIRWAY,
                9, 5, -2, 2, "R2 Neutron", 167, false, false, true));
        list.add(new DiscModel("resistor_glow", "MVP", "Resistor", DiscModel.Category.FAIRWAY,
                6.5, 4, 0, 3.5, "Eclipse Glow", 172, true, false, true));
        list.add(new DiscModel("f9_400", "Prodigy", "F9", DiscModel.Category.FAIRWAY,
                8, 6, -4, 0.5, "400 rød/pink", 173, false, false, true));
        list.add(new DiscModel("f_model_s", "Prodigy", "F Model S", DiscModel.Category.FAIRWAY,
                10, 5, -1, 3, "DuraFlex", 174, false, false, true));
        list.add(new DiscModel("fd_cline", "Discmania", "FD", DiscModel.Category.FAIRWAY,
                7, 6, 0, 1, "C-Line transparent", 173, false, false, false));

        // --- DISTANCE ---
        list.add(new DiscModel("panic_neutron", "Axiom", "Panic", DiscModel.Category.DISTANCE,
                13, 4, -0.5, 3, "Neutron", 174, false, false, true));
        list.add(new DiscModel("vanish_eclipse", "Axiom", "Vanish", DiscModel.Category.DISTANCE,
                11, 5, -3, 2, "Total Eclipse", 172, true, false, true));
        list.add(new DiscModel("astronaut_glow", "Discmania", "Astronaut", DiscModel.Category.DISTANCE,
                12, 6, -4, 1, "Active Prem Glow", 175, true, false, true));
        list.add(new DiscModel("force_bigz", "Discraft", "Force", DiscModel.Category.DISTANCE,
                12, 5, 0, 3, "Big Z", 174, false, false, true));
        list.add(new DiscModel("renegade_air", "Dynamic Discs", "Renegade", DiscModel.Category.DISTANCE,
                11, 5, -1.5, 2.5, "Lucid Air", 157, false, false, true));
        list.add(new DiscModel("beast_glow", "Innova", "Beast", DiscModel.Category.DISTANCE,
                10, 5, -2, 2, "Proto Glow Halo Star", 173, true, false, true));
        list.add(new DiscModel("destroyer_star", "Innova", "Destroyer", DiscModel.Category.DISTANCE,
                12, 5, -1, 3, "Star", 173, false, false, true));
        list.add(new DiscModel("tern_glow", "Innova", "Tern", DiscModel.Category.DISTANCE,
                12, 6, -2, 2, "Proto Glow Champion", 170, true, false, true));
        list.add(new DiscModel("guld_k1", "Kastaplast", "Guld", DiscModel.Category.DISTANCE,
                13, 5, -0.5, 3, "K1", 175, false, false, true));
        list.add(new DiscModel("trail_neutron", "MVP", "Trail", DiscModel.Category.DISTANCE,
                10, 5, -1, 1, "Neutron", 172, false, false, true));
        list.add(new DiscModel("d_model_s", "Prodigy", "D Model S", DiscModel.Category.DISTANCE,
                13, 5, 0, 2, "DuraFlex rød", 173, false, false, true));
        list.add(new DiscModel("d_model_us", "Prodigy", "D Model US", DiscModel.Category.DISTANCE,
                13, 5, -2, 1, "DuraFlex Glow gul", 174, true, false, true));
        list.add(new DiscModel("d_model_os", "Prodigy", "D Model OS", DiscModel.Category.DISTANCE,
                13, 5, 0, 3, "DuraFlex Glow blå", 173, true, false, true));
        list.add(new DiscModel("jet_proton", "Streamline", "Jet", DiscModel.Category.DISTANCE,
                11, 5, -3, 2, "Proton", 173, false, false, true));

        return list;
    }

    public static int packForWeather(List<DiscModel> discs, WeatherData weather,
                                     CoursePreset.CourseType courseType, long nowMs) {
        if (discs == null || discs.isEmpty()) return 0;
        boolean glowPreferred = weather != null && WeatherLogic.needsGlowSoon(weather, nowMs);
        boolean wet = weather != null && WeatherLogic.isWetConditions(weather);
        double effWindMs = weather == null ? 3.0
                : CoursePreset.toMs(CoursePreset.effectiveWindKmh(weather.wind, courseType));

        for (DiscModel d : discs) d.inBag = false;

        int picked = 0;
        for (DiscModel.Category cat : DiscModel.Category.values()) {
            double[] targets;
            if (cat == DiscModel.Category.PUTTER) {
                targets = effWindMs >= 5.5
                        ? new double[]{3.0, 2.0, 2.0, 1.0}
                        : new double[]{3.0, 2.0, 1.0, 0.0};
            } else if (effWindMs >= 6.0) {
                targets = new double[]{3.5, 2.0, 0.5, -1.5};
            } else {
                targets = new double[]{3.0, 1.5, 0.0, -2.0};
            }

            List<String> usedModels = new ArrayList<>();
            for (double target : targets) {
                DiscModel best = null;
                double bestScore = -1e9;
                for (DiscModel d : discs) {
                    if (d.category != cat || d.inBag) continue;
                    if (usedModels.contains(d.modelKey())) continue;
                    if (glowPreferred && !d.glow) continue;

                    double score = 100.0 - Math.abs(d.stabilityIndex() - target) * 18.0;
                    if (wet && d.grippy) score += 10.0;
                    if (effWindMs >= 5.5 && d.weight > 0 && d.weight < 163) score -= 28.0;
                    if (effWindMs >= 6.0 && d.glide <= 3.5) score += 6.0;
                    if (effWindMs < 3.5 && d.glide >= 5.0) score += 4.0;
                    if (score > bestScore) {
                        bestScore = score;
                        best = d;
                    }
                }
                if (best != null) {
                    best.inBag = true;
                    usedModels.add(best.modelKey());
                    picked++;
                }
            }
        }
        return picked;
    }

    public static int countInBag(List<DiscModel> discs) {
        int n = 0;
        for (DiscModel d : discs) if (d.inBag) n++;
        return n;
    }

    public static int countGlow(List<DiscModel> discs) {
        int n = 0;
        for (DiscModel d : discs) if (d.glow) n++;
        return n;
    }
}
