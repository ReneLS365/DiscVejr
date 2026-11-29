package dk.discvejr.widget;

import java.util.Locale;

/** Local course presets, shelter damping by course type, and wind unit formatting (m/s default). */
public final class CoursePreset {
    private static final Locale DA = Locale.forLanguageTag("da-DK");

    public enum CourseType {
        OPEN("Åben", 1.00, 1.00),
        MIXED("Blandet", 0.80, 0.92),
        WOODED("Skov", 0.58, 0.80);

        public final String label;
        public final double windFactor;
        public final double gustFactor;

        CourseType(String label, double windFactor, double gustFactor) {
            this.label = label;
            this.windFactor = windFactor;
            this.gustFactor = gustFactor;
        }

        public static CourseType fromName(String name) {
            if (name == null) return MIXED;
            for (CourseType t : values()) {
                if (t.name().equalsIgnoreCase(name)) return t;
            }
            return MIXED;
        }
    }

    public final String id;
    public final String shortLabel;
    public final String fullName;
    public final double lat;
    public final double lon;
    public final CourseType defaultType;

    public CoursePreset(String id, String shortLabel, String fullName,
                        double lat, double lon, CourseType defaultType) {
        this.id = id;
        this.shortLabel = shortLabel;
        this.fullName = fullName;
        this.lat = lat;
        this.lon = lon;
        this.defaultType = defaultType;
    }

    public static final CoursePreset KVAGLUND = new CoursePreset(
            "KVAGLUND", "KVAGLUND", "Kvaglund, Esbjerg", 55.49202, 8.49351, CourseType.OPEN);
    public static final CoursePreset NOERRESKOVEN = new CoursePreset(
            "NOERRESKOVEN", "NØRRESKOVEN", "Nørreskoven, Esbjerg", 55.49442, 8.43953, CourseType.WOODED);
    public static final CoursePreset BRAMMING = new CoursePreset(
            "BRAMMING", "BRAMMING", "Bramming Disc Golf", 55.47738, 8.69783, CourseType.MIXED);
    public static final CoursePreset NAESBJERG = new CoursePreset(
            "NAESBJERG", "NÆSBJERG", "Næsbjerg Discgolf", 55.62502, 8.59540, CourseType.OPEN);

    public static CoursePreset[] all() {
        return new CoursePreset[]{KVAGLUND, NOERRESKOVEN, BRAMMING, NAESBJERG};
    }

    public static String displayNameForLabel(String label) {
        if (label == null) return KVAGLUND.fullName;
        for (CoursePreset p : all()) {
            if (p.shortLabel.equalsIgnoreCase(label) || p.id.equalsIgnoreCase(label)) {
                return p.fullName;
            }
        }
        return "Telefonens position";
    }

    public static double toMs(double kmh) {
        return kmh / 3.6;
    }

    public static double effectiveWindKmh(double kmh, CourseType type) {
        return kmh * (type == null ? 1.0 : type.windFactor);
    }

    /** Heuristics only. Sheltered courses reduce mean wind more than gusts. */
    public static double effectiveGustKmh(double kmh, CourseType type) {
        return kmh * (type == null ? 1.0 : type.gustFactor);
    }

    public static String formatWind(double kmh, boolean useMs) {
        if (useMs) {
            return String.format(DA, "%.1f m/s", toMs(kmh));
        }
        return String.format(DA, "%.0f km/t", kmh);
    }

    public static String formatWindShort(double kmh, boolean useMs) {
        if (useMs) {
            return String.format(DA, "%.1f", toMs(kmh));
        }
        return String.format(DA, "%.0f", kmh);
    }

    public static String unitLabel(boolean useMs) {
        return useMs ? "m/s" : "km/t";
    }
}
