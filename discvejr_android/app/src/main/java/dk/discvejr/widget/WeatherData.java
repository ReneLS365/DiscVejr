package dk.discvejr.widget;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Cached forecast model snapshot, backwards compatible with v1/v2 cache. */
public final class WeatherData {
    public static final int HOURS = 12;

    public double temperature, apparent, wind, gust, windDirection;
    public double humidity, pressure, dewPoint, cloud, visibility, precipitation, rainfallNext3h, uvIndex;
    public double pastRain12h;
    public int cacheVersion;
    public String modelSource = "Ukendt model";
    public int rainMax3h, weatherCode;
    public boolean dark;
    public String sunset = "--:--", sunrise = "--:--", lastLight = "--:--";
    public long sunriseEpochMs, sunsetEpochMs, lastLightEpochMs;
    public int hourCount = 3;
    public String[] hourLabels = new String[HOURS];
    public int[] hourRain = new int[HOURS];
    public double[] hourRainMm = new double[HOURS];
    public double[] hourWind = new double[HOURS];
    public double[] hourGust = new double[HOURS];
    public double[] hourDirection = new double[HOURS];
    public double[] hourTemp = new double[HOURS];
    public int[] hourCode = new int[HOURS];
    public long fetchedAt;
    public String locationLabel = "KVAGLUND";

    public WeatherData() {
        for (int i = 0; i < HOURS; i++) {
            hourLabels[i] = "--";
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("cacheVersion", cacheVersion).put("modelSource", modelSource);
        o.put("temperature", temperature).put("apparent", apparent).put("wind", wind)
                .put("gust", gust).put("windDirection", windDirection).put("rainMax3h", rainMax3h)
                .put("weatherCode", weatherCode).put("dark", dark).put("sunset", sunset)
                .put("sunrise", sunrise).put("lastLight", lastLight)
                .put("sunriseEpochMs", sunriseEpochMs).put("sunsetEpochMs", sunsetEpochMs)
                .put("lastLightEpochMs", lastLightEpochMs)
                .put("fetchedAt", fetchedAt).put("locationLabel", locationLabel)
                .put("humidity", humidity).put("pressure", pressure).put("dewPoint", dewPoint)
                .put("cloud", cloud).put("visibility", visibility).put("precipitation", precipitation)
                .put("rainfallNext3h", rainfallNext3h).put("pastRain12h", pastRain12h)
                .put("uvIndex", uvIndex).put("hourCount", hourCount);

        JSONArray labels = new JSONArray(), probability = new JSONArray(), amount = new JSONArray(),
                speed = new JSONArray(), gusts = new JSONArray(), directions = new JSONArray(),
                temps = new JSONArray(), codes = new JSONArray();
        int count = Math.max(3, Math.min(HOURS, hourCount));
        for (int i = 0; i < count; i++) {
            labels.put(hourLabels[i] == null ? "--" : hourLabels[i]);
            probability.put(hourRain[i]);
            amount.put(hourRainMm[i]);
            speed.put(hourWind[i]);
            gusts.put(hourGust[i]);
            directions.put(hourDirection[i]);
            temps.put(hourTemp[i]);
            codes.put(hourCode[i]);
        }
        o.put("hourLabels", labels).put("hourRain", probability).put("hourRainMm", amount)
                .put("hourWind", speed).put("hourGust", gusts).put("hourDirection", directions)
                .put("hourTemp", temps).put("hourCode", codes);
        return o;
    }

    public static WeatherData fromJson(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        WeatherData d = new WeatherData();
        d.cacheVersion = o.optInt("cacheVersion", 0);
        d.modelSource = o.optString("modelSource", "Ukendt model");
        d.temperature = o.getDouble("temperature");
        d.apparent = o.getDouble("apparent");
        d.wind = o.getDouble("wind");
        d.gust = o.getDouble("gust");
        d.windDirection = o.getDouble("windDirection");
        d.rainMax3h = o.getInt("rainMax3h");
        d.weatherCode = o.getInt("weatherCode");
        d.dark = o.getBoolean("dark");
        d.sunset = o.getString("sunset");
        d.sunrise = o.optString("sunrise", "--:--");
        d.lastLight = o.optString("lastLight", d.sunset);
        d.sunriseEpochMs = o.optLong("sunriseEpochMs", 0L);
        d.sunsetEpochMs = o.optLong("sunsetEpochMs", 0L);
        d.lastLightEpochMs = o.optLong("lastLightEpochMs", 0L);
        d.fetchedAt = o.getLong("fetchedAt");
        d.locationLabel = o.optString("locationLabel", "KVAGLUND");
        d.humidity = o.optDouble("humidity", 0);
        d.pressure = o.optDouble("pressure", 0);
        d.dewPoint = o.optDouble("dewPoint", 0);
        d.cloud = o.optDouble("cloud", 0);
        d.visibility = o.optDouble("visibility", 0);
        d.precipitation = o.optDouble("precipitation", 0);
        d.rainfallNext3h = o.optDouble("rainfallNext3h", 0);
        d.pastRain12h = o.optDouble("pastRain12h", 0);
        d.uvIndex = o.optDouble("uvIndex", 0);

        JSONArray labels = o.getJSONArray("hourLabels");
        JSONArray rain = o.getJSONArray("hourRain");
        JSONArray mm = o.optJSONArray("hourRainMm");
        JSONArray speed = o.optJSONArray("hourWind");
        JSONArray gusts = o.optJSONArray("hourGust");
        JSONArray directions = o.optJSONArray("hourDirection");
        JSONArray temps = o.optJSONArray("hourTemp");
        JSONArray codes = o.optJSONArray("hourCode");

        int count = Math.min(HOURS, Math.min(labels.length(), rain.length()));
        d.hourCount = Math.max(3, count);
        for (int i = 0; i < count; i++) {
            d.hourLabels[i] = labels.optString(i, "--");
            d.hourRain[i] = rain.optInt(i, 0);
            d.hourRainMm[i] = mm == null ? 0 : mm.optDouble(i, 0);
            d.hourWind[i] = speed == null ? d.wind : speed.optDouble(i, d.wind);
            d.hourGust[i] = gusts == null ? d.gust : gusts.optDouble(i, d.gust);
            d.hourDirection[i] = directions == null ? d.windDirection : directions.optDouble(i, d.windDirection);
            d.hourTemp[i] = temps == null ? d.temperature : temps.optDouble(i, d.temperature);
            d.hourCode[i] = codes == null ? d.weatherCode : codes.optInt(i, d.weatherCode);
        }
        return d;
    }
}
