package dk.discvejr.widget;

import java.util.Locale;

/**
 * Builds deterministic Open-Meteo forecast requests. API winds are explicitly in m/s.
 * Legacy scoring and wind analysis internally use km/h; convert ONCE at the API boundary.
 */
public final class ForecastRequest {
    private ForecastRequest() {}

    public static final long CACHE_MS = 20L * 60L * 1000L;
    public static final int CACHE_VERSION = 4;
    public static final long RETRY_COOLDOWN_MS = 2L * 60L * 1000L;

    public static boolean inDenmark(double lat, double lon) {
        return lat >= 54.0 && lat <= 58.0 && lon >= 7.0 && lon <= 16.0;
    }

    public static String modelFor(double lat, double lon) {
        return inDenmark(lat, lon) ? "dmi_seamless" : "best_match";
    }

    public static String sourceFor(double lat, double lon) {
        return inDenmark(lat, lon) ? "DMI HARMONIE AROME / ECMWF" : "Open-Meteo Best Match";
    }

    public static String cacheKey(double lat, double lon) {
        // Forecasts are spatial model grids; ~10m location precision prevents GPS cache churn.
        validateCoords(lat, lon);
        return String.format(Locale.US, "weather_v4_%.4f_%.4f", lat, lon);
    }

    public static boolean fresh(long fetchedAt, long now) {
        long age = now - fetchedAt;
        return fetchedAt > 0 && age >= 0 && age < CACHE_MS;
    }

    public static double toLegacyKmh(double speedMs) {
        if (!Double.isFinite(speedMs) || speedMs < 0 || speedMs > 150) {
            throw new IllegalArgumentException("Ugyldig vindværdi fra Open-Meteo");
        }
        return speedMs * 3.6;
    }

    private static void validateCoords(double lat, double lon) {
        if (!Double.isFinite(lat) || !Double.isFinite(lon)
                || lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new IllegalArgumentException("Ugyldige koordinater");
        }
    }

    public static String url(double lat, double lon) {
        validateCoords(lat, lon);
        return String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f"
                + "&models=%s&wind_speed_unit=ms"
                + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,surface_pressure,"
                + "cloud_cover,precipitation,wind_speed_10m,wind_direction_10m,wind_gusts_10m,weather_code"
                + "&hourly=precipitation_probability,precipitation,dew_point_2m,visibility,uv_index,"
                + "wind_speed_10m,wind_gusts_10m,wind_direction_10m,temperature_2m,weather_code"
                + "&daily=sunrise,sunset&past_hours=12&timezone=Europe%%2FCopenhagen&forecast_days=3",
                lat, lon, modelFor(lat, lon));
    }
}
