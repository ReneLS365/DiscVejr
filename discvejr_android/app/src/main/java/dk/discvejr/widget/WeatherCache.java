package dk.discvejr.widget;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persistent forecast cache keyed by coordinates, not by screen/tab.
 * In-memory serialization prevents simultaneous widget / activity calls.
 */
public final class WeatherCache {
    private WeatherCache() {}
    private static final Object LOCK = new Object();
    private static final String PREFS = "disc_weather";
    private static final long MAX_FALLBACK_AGE_MS = 24L * 60L * 60L * 1000L;

    static boolean isSelected(SharedPreferences prefs, double lat, double lon) {
        try {
            if (!Double.isFinite(lat) || !Double.isFinite(lon)) return false;
            double activeLat = Double.parseDouble(prefs.getString("lat", "55.49202"));
            double activeLon = Double.parseDouble(prefs.getString("lon", "8.49351"));
            return ForecastRequest.cacheKey(activeLat, activeLon)
                    .equals(ForecastRequest.cacheKey(lat, lon));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static WeatherData cached(SharedPreferences prefs, String key) {
        try {
            String raw = prefs.getString(key, null);
            if (raw == null) return null;
            WeatherData d = WeatherData.fromJson(raw);
            return d.cacheVersion == ForecastRequest.CACHE_VERSION ? d : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    static WeatherData getOrLoad(Context context, double lat, double lon, String label) throws Exception {
        synchronized (LOCK) {
            String key = ForecastRequest.cacheKey(lat, lon);
            SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            WeatherData d = cached(prefs, key);
            if (d != null && ForecastRequest.fresh(d.fetchedAt, now)) {
                publish(prefs, d, lat, lon, label, key);
                return d;
            }

            long attempt = prefs.getLong(key + "_last_attempt", 0);
            if (attempt > 0 && now - attempt >= 0
                    && now - attempt < ForecastRequest.RETRY_COOLDOWN_MS) {
                if (d != null && now - d.fetchedAt < MAX_FALLBACK_AGE_MS) {
                    publish(prefs, d, lat, lon, label, key);
                    return d;
                }
                throw new IllegalStateException("Afventer næste vejr-opdatering");
            }

            prefs.edit().putLong(key + "_last_attempt", now).apply();
            try {
                WeatherData fresh = WeatherApi.load(lat, lon, label);
                publish(prefs, fresh, lat, lon, label, key);
                return fresh;
            } catch (Exception error) {
                if (d != null && now >= d.fetchedAt
                        && now - d.fetchedAt < MAX_FALLBACK_AGE_MS) {
                    publish(prefs, d, lat, lon, label, key);
                    return d;
                }
                throw error;
            }
        }
    }

    private static void publish(SharedPreferences prefs, WeatherData data,
                                double lat, double lon, String label, String key) throws Exception {
        data.locationLabel = label;
        String json = data.toJson().toString();
        SharedPreferences.Editor edit = prefs.edit().putString(key, json);
        // A slow response from an earlier location must never overwrite the selected forecast.
        if (isSelected(prefs, lat, lon)) {
            edit.putString("weather", json).remove("error");
        }
        edit.apply();
    }
}
