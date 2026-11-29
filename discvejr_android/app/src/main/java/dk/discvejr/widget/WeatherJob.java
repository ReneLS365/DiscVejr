package dk.discvejr.widget;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.SharedPreferences;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** All entry points (app, widget, scheduled updates) share the same 20-minute cache. */
public final class WeatherJob extends JobService {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private volatile boolean stopped;

    @Override public boolean onStartJob(JobParameters params) {
        stopped = false;
        IO.execute(() -> {
            double lat = Double.NaN, lon = Double.NaN;
            try {
                SharedPreferences prefs = getSharedPreferences("disc_weather", MODE_PRIVATE);
                lat = Double.parseDouble(prefs.getString("lat", "55.49202"));
                lon = Double.parseDouble(prefs.getString("lon", "8.49351"));
                String label = prefs.getString("label", "KVAGLUND");
                WeatherCache.getOrLoad(this, lat, lon, label);
            } catch (Exception ex) {
                SharedPreferences prefs = getSharedPreferences("disc_weather", MODE_PRIVATE);
                if (WeatherCache.isSelected(prefs, lat, lon)) {
                    prefs.edit().putString("error",
                            ex.getMessage() == null ? "Netværksfejl" : ex.getMessage()).apply();
                }
            } finally {
                if (!stopped) {
                    WidgetRenderer.updateAll(this);
                    jobFinished(params, false);
                }
            }
        });
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        stopped = true;
        return true;
    }
}
