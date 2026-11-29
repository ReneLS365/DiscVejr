package dk.discvejr.widget;

/** Weather direction is where wind comes FROM; throw bearing is where the disc goes TO. */
public final class WindAnalysis {
    private WindAnalysis() {}

    public enum ThrowStyle {
        RHBH("Baghånd (RHBH)", "BH"),
        RHFH("Forhånd (RHFH)", "FH");

        public final String label;
        public final String shortCode;

        ThrowStyle(String label, String shortCode) {
            this.label = label;
            this.shortCode = shortCode;
        }

        public static ThrowStyle fromName(String name) {
            if ("RHFH".equalsIgnoreCase(name)) return RHFH;
            return RHBH;
        }
    }

    public static int normalize(int degrees) {
        return ((degrees % 360) + 360) % 360;
    }

    public static String direction(double degrees) {
        String[] labels = {"N", "NØ", "Ø", "SØ", "S", "SV", "V", "NV"};
        int index = ((int) Math.floor(((degrees % 360 + 360) % 360 + 22.5) / 45)) % 8;
        return labels[index];
    }

    public static final class Result {
        public final double headwind;
        public final double crossFromRight;
        public final double headwindMs;
        public final double crossFromRightMs;
        public final ThrowStyle style;
        public final boolean exposesBottomOnHyzer;
        public final String label;
        public final String guidance;
        public final String styleHint;
        public final String puttAdvice;

        Result(double head, double cross, ThrowStyle style, boolean exposesBottomOnHyzer,
               String label, String guidance, String styleHint, String puttAdvice) {
            this.headwind = head;
            this.crossFromRight = cross;
            this.headwindMs = head / 3.6;
            this.crossFromRightMs = cross / 3.6;
            this.style = style;
            this.exposesBottomOnHyzer = exposesBottomOnHyzer;
            this.label = label;
            this.guidance = guidance;
            this.styleHint = styleHint;
            this.puttAdvice = puttAdvice;
        }
    }

    public static Result analyze(double windFrom, double speedKmh, int throwTowards) {
        return analyze(windFrom, speedKmh, throwTowards, ThrowStyle.RHBH);
    }

    public static Result analyze(double windFrom, double speedKmh, int throwTowards, ThrowStyle style) {
        ThrowStyle s = style == null ? ThrowStyle.RHBH : style;
        double delta = Math.toRadians(windFrom - normalize(throwTowards));
        double head = speedKmh * Math.cos(delta);
        double cross = speedKmh * Math.sin(delta);
        double speedMs = speedKmh / 3.6;
        double headMs = head / 3.6;
        double crossMs = cross / 3.6;

        boolean exposesBottom = (s == ThrowStyle.RHBH && crossMs >= 2.0)
                || (s == ThrowStyle.RHFH && crossMs <= -2.0);

        if (speedMs < 1.2) {
            return new Result(head, cross, s, false,
                    "Næsten vindstille",
                    "Vinden påvirker kastet minimalt. Kast din normale linje.",
                    "Både baghånd og forhånd er upåvirket af sidevind.",
                    "Putt: Normal sigtehøjde i kæderne.");
        }

        boolean appreciableHead = Math.abs(headMs) >= Math.max(1.2, speedMs * 0.35);
        boolean appreciableCross = Math.abs(crossMs) >= Math.max(1.2, speedMs * 0.35);
        String label = appreciableHead ? (headMs > 0 ? "Modvind" : "Medvind") : "";
        if (appreciableCross) {
            if (!label.isEmpty()) label += " + ";
            label += crossMs > 0 ? "sidevind fra højre" : "sidevind fra venstre";
        }
        if (label.isEmpty()) label = "Skrå vind";

        StringBuilder guidance = new StringBuilder();
        if (headMs >= 6.0) {
            guidance.append("Kraftig modvind: discen vil turne langt mere. Vælg overstabil disc, hold næsen nede og kast lavt.");
        } else if (headMs >= 3.0) {
            guidance.append("Modvind: ekstra turn – gå et trin op i stabilitet og pas på næsevinklen.");
        } else if (headMs <= -6.0) {
            guidance.append("Kraftig medvind: discen føles mere overstabil og fader tidligt. Vælg understabil disc med god glide.");
        } else if (headMs <= -3.0) {
            guidance.append("Medvind: mindre turn og tidligere fade – vælg en mere understabil eller let-kørende disc.");
        } else {
            guidance.append("Svag langsgående vind – fokuser på sidevinden og ren release.");
        }

        if (Math.abs(crossMs) >= 2.5) {
            guidance.append(" ");
            if (s == ThrowStyle.RHBH) {
                if (crossMs > 0) {
                    guidance.append("RHBH: vind fra højre rammer undersiden på hyzer/fade → løfter og skubber hårdt mod venstre. Kast fladere/lavere.");
                } else {
                    guidance.append("RHBH: vind fra venstre rammer toppen på hyzer → presser discen ned (forudsigelig landing, lidt kortere). Undgå høj anhyzer.");
                }
            } else {
                if (crossMs < 0) {
                    guidance.append("RHFH: vind fra venstre rammer undersiden på forhånd-hyzer → løfter og skubber hårdt mod højre. Hold den flad og lav.");
                } else {
                    guidance.append("RHFH: vind fra højre rammer toppen på forhånd-hyzer → trykker discen stabilt ned. Giv en anelse ekstra højde.");
                }
            }
        }

        String styleHint;
        if (Math.abs(crossMs) >= 3.2) {
            if (crossMs > 0) {
                styleHint = "Sidevind H→V: Forhånd (RHFH) viser toppen mod vinden (mest kontrol). Baghånd (RHBH) løftes og sejler mod venstre.";
            } else {
                styleHint = "Sidevind V→H: Baghånd (RHBH) viser toppen mod vinden (mest kontrol). Forhånd (RHFH) løftes og sejler mod højre.";
            }
        } else if (headMs >= 4.5) {
            styleHint = "Modvind: Både RHBH og RHFH kræver ren release uden wobble – vælg en pålidelig overstabil disc.";
        } else if (headMs <= -4.5) {
            styleHint = "Medvind: God til langt baghånd-hyzerflip eller glidende forhånd med mindre stabil disc.";
        } else {
            styleHint = "Vælg frit mellem baghånd og forhånd efter hullets linje.";
        }

        String puttAdvice;
        if (headMs >= 3.5) {
            puttAdvice = "Putt i modvind: Sigt lavt i kæderne og hold næsen let ned – vinden løfter puttet. Overvej overstabil putter.";
        } else if (headMs <= -3.5) {
            puttAdvice = "Putt i medvind: Sigt mod toppen af kurven og giv ekstra fart – vinden trykker puttet hurtigt ned.";
        } else if (Math.abs(crossMs) >= 3.5) {
            puttAdvice = crossMs > 0
                    ? "Putt i sidevind (H→V): Hold puttet fladt – venstre-tilt (hyzer) løftes væk til venstre."
                    : "Putt i sidevind (V→H): Hold puttet fladt – højre-tilt (anhyzer) løftes væk til højre.";
        } else {
            puttAdvice = "Putt: Kun let vindpåvirkning – commit til din normale linje.";
        }

        return new Result(head, cross, s, exposesBottom, label, guidance.toString(), styleHint, puttAdvice);
    }
}
