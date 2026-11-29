package dk.discvejr.widget;

import java.util.Locale;

/** Pure Java model representing one disc in the player's collection / bag. */
public final class DiscModel {
    private static final Locale DA = Locale.forLanguageTag("da-DK");

    public enum Category {
        PUTTER("Putter"),
        MID("Midrange"),
        FAIRWAY("Fairway"),
        DISTANCE("Distance");

        public final String label;

        Category(String label) {
            this.label = label;
        }

        public static Category fromName(String name) {
            if (name == null) return FAIRWAY;
            for (Category c : values()) {
                if (c.name().equalsIgnoreCase(name)) return c;
            }
            return FAIRWAY;
        }
    }

    public String id;
    public String brand;
    public String name;
    public Category category;
    public double speed;
    public double glide;
    public double turn;
    public double fade;
    public String plastic;
    public int weight;
    public boolean glow;
    public boolean grippy;
    public boolean inBag;

    public DiscModel(String id, String brand, String name, Category category,
                     double speed, double glide, double turn, double fade,
                     String plastic, int weight, boolean glow, boolean grippy, boolean inBag) {
        this.id = id;
        this.brand = brand;
        this.name = name;
        this.category = category;
        this.speed = speed;
        this.glide = glide;
        this.turn = turn;
        this.fade = fade;
        this.plastic = plastic;
        this.weight = weight;
        this.glow = glow;
        this.grippy = grippy;
        this.inBag = inBag;
    }

    public double stabilityIndex() {
        return turn + fade;
    }

    public String fullTitle() {
        if (brand == null || brand.trim().isEmpty()) return name;
        return brand + " " + name;
    }

    public String modelKey() {
        return ((brand == null ? "" : brand) + "|" + (name == null ? "" : name))
                .toLowerCase(Locale.ROOT).trim();
    }

    public String flightNumbers() {
        return fmtNum(speed) + " | " + fmtNum(glide) + " | " + fmtNum(turn) + " | " + fmtNum(fade);
    }

    public String subtitle() {
        StringBuilder sb = new StringBuilder();
        sb.append(flightNumbers());
        if (plastic != null && !plastic.isEmpty()) sb.append(" · ").append(plastic);
        if (weight > 0) sb.append(" · ").append(weight).append(" g");
        if (glow) sb.append(" · GLOW");
        return sb.toString();
    }

    private static String fmtNum(double v) {
        if (Math.abs(v - Math.rint(v)) < 0.05) {
            return String.format(DA, "%.0f", v);
        }
        return String.format(DA, "%.1f", v);
    }
}
