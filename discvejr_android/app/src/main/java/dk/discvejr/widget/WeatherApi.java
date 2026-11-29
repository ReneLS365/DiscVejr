package dk.discvejr.widget;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Open-Meteo forecasts including past 12h rain (wet ground) and 12h forward window. */
public final class WeatherApi {
    private WeatherApi() {}
    private static final ZoneId COPENHAGEN = ZoneId.of("Europe/Copenhagen");
    private static final int CIVIL_TWILIGHT_MINUTES = 32;

    public static WeatherData load(double lat, double lon, String label) throws Exception {
        String endpoint = ForecastRequest.url(lat, lon);
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("User-Agent", "DiscVejr-Android/3.0");
        connection.setConnectTimeout(9000);
        connection.setReadTimeout(9000);
        try {
            int status = connection.getResponseCode();
            if (status != 200) throw new IllegalStateException("Vejrserver HTTP " + status);
            ByteArrayOutputStream buf = new ByteArrayOutputStream(49152);
            try (InputStream in = connection.getInputStream()) {
                byte[] block = new byte[4096];
                int n;
                while ((n = in.read(block)) != -1) {
                    buf.write(block, 0, n);
                    if (buf.size() > 768000) throw new IllegalStateException("For stort vejrsvar");
                }
            }
            return parse(new JSONObject(buf.toString(StandardCharsets.UTF_8.name())), label,
                    ForecastRequest.sourceFor(lat, lon));
        } finally {
            connection.disconnect();
        }
    }

    static WeatherData parse(JSONObject root, String label, String source) throws Exception {
        requireWindUnits(root.getJSONObject("current_units"));
        requireWindUnits(root.getJSONObject("hourly_units"));
        JSONObject current = root.getJSONObject("current");
        JSONObject hourly = root.getJSONObject("hourly");
        JSONObject daily = root.getJSONObject("daily");
        WeatherData d = new WeatherData();
        d.temperature = current.getDouble("temperature_2m");
        d.apparent = current.getDouble("apparent_temperature");
        d.wind = ForecastRequest.toLegacyKmh(current.getDouble("wind_speed_10m"));
        d.gust = ForecastRequest.toLegacyKmh(current.getDouble("wind_gusts_10m"));
        d.windDirection = current.getDouble("wind_direction_10m");
        d.weatherCode = current.getInt("weather_code");
        d.fetchedAt = System.currentTimeMillis();
        d.locationLabel = label;
        d.modelSource = source;
        d.cacheVersion = ForecastRequest.CACHE_VERSION;
        d.humidity = current.optDouble("relative_humidity_2m", 0);
        d.pressure = current.optDouble("surface_pressure", 0);
        d.cloud = current.optDouble("cloud_cover", 0);
        d.precipitation = current.optDouble("precipitation", 0);

        LocalDateTime now = LocalDateTime.now(COPENHAGEN);
        LocalDateTime hour = now.withMinute(0).withSecond(0).withNano(0);
        JSONArray times = hourly.getJSONArray("time");
        int first = -1;
        for (int i = 0; i < times.length(); i++) {
            if (!LocalDateTime.parse(times.getString(i)).isBefore(hour)) {
                first = i;
                break;
            }
        }
        if (first < 0 || first + 2 >= times.length()) {
            throw new IllegalStateException("Ingen timeprognose");
        }

        JSONArray rain = hourly.getJSONArray("precipitation_probability");
        JSONArray amount = hourly.optJSONArray("precipitation");
        JSONArray dew = hourly.optJSONArray("dew_point_2m");
        JSONArray vis = hourly.optJSONArray("visibility");
        JSONArray uv = hourly.optJSONArray("uv_index");
        JSONArray wind = hourly.optJSONArray("wind_speed_10m");
        JSONArray gust = hourly.optJSONArray("wind_gusts_10m");
        JSONArray hourlyDirection = hourly.optJSONArray("wind_direction_10m");
        JSONArray temp = hourly.optJSONArray("temperature_2m");
        JSONArray code = hourly.optJSONArray("weather_code");

        double pastSum = 0;
        int pastStart = Math.max(0, first - 12);
        if (amount != null) {
            for (int i = pastStart; i < first; i++) {
                pastSum += Math.max(0, amount.optDouble(i, 0));
            }
        }
        d.pastRain12h = pastSum;

        int available = Math.min(WeatherData.HOURS, times.length() - first);
        d.hourCount = available;
        DateTimeFormatter hhFmt = DateTimeFormatter.ofPattern("HH", Locale.forLanguageTag("da-DK"));
        for (int i = 0; i < available; i++) {
            int index = first + i;
            d.hourLabels[i] = LocalDateTime.parse(times.getString(index)).format(hhFmt);
            d.hourRain[i] = Math.max(0, Math.min(100, rain.optInt(index, 0)));
            d.hourRainMm[i] = amount == null ? 0 : Math.max(0, amount.optDouble(index, 0));
            d.hourWind[i] = wind == null ? d.wind
                    : ForecastRequest.toLegacyKmh(wind.getDouble(index));
            d.hourGust[i] = gust == null ? d.gust
                    : ForecastRequest.toLegacyKmh(gust.getDouble(index));
            d.hourDirection[i] = hourlyDirection == null ? d.windDirection
                    : hourlyDirection.optDouble(index, d.windDirection);
            d.hourTemp[i] = temp == null ? d.temperature : temp.optDouble(index, d.temperature);
            d.hourCode[i] = code == null ? d.weatherCode : code.optInt(index, d.weatherCode);
            if (i < 3) {
                d.rainMax3h = Math.max(d.rainMax3h, d.hourRain[i]);
                d.rainfallNext3h += d.hourRainMm[i];
            }
        }

        d.dewPoint = dew == null ? 0 : dew.optDouble(first, 0);
        d.visibility = vis == null ? 0 : vis.optDouble(first, 0);
        d.uvIndex = uv == null ? 0 : uv.optDouble(first, 0);

        JSONArray dates = daily.getJSONArray("time");
        JSONArray rises = daily.getJSONArray("sunrise");
        JSONArray sets = daily.getJSONArray("sunset");
        int day = -1;
        for (int i = 0; i < dates.length(); i++) {
            if (LocalDate.parse(dates.getString(i)).equals(now.toLocalDate())) {
                day = i;
                break;
            }
        }
        if (day < 0) throw new IllegalStateException("Mangler dagens soldata");

        LocalDateTime sunrise = LocalDateTime.parse(rises.getString(day));
        LocalDateTime sunset = LocalDateTime.parse(sets.getString(day));
        LocalDateTime lastLight = sunset.plusMinutes(CIVIL_TWILIGHT_MINUTES);
        DateTimeFormatter hmFmt = DateTimeFormatter.ofPattern("HH:mm");
        d.sunrise = sunrise.format(hmFmt);
        d.sunset = sunset.format(hmFmt);
        d.lastLight = lastLight.format(hmFmt);
        d.sunriseEpochMs = sunrise.atZone(COPENHAGEN).toInstant().toEpochMilli();
        d.sunsetEpochMs = sunset.atZone(COPENHAGEN).toInstant().toEpochMilli();
        d.lastLightEpochMs = lastLight.atZone(COPENHAGEN).toInstant().toEpochMilli();
        d.dark = now.isBefore(sunrise) || !now.isBefore(lastLight);
        return d;
    }
    private static void requireWindUnits(JSONObject units) throws Exception {
        if (!"m/s".equals(units.optString("wind_speed_10m"))
                || !"m/s".equals(units.optString("wind_gusts_10m"))) {
            throw new IllegalStateException("Open-Meteo leverede ikke vind i m/s");
        }
    }

}
