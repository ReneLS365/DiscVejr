package dk.discvejr.widget;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity implements SensorEventListener {
    private static final int REQ_LOCATION = 88;
    private static final Locale DA = Locale.forLanguageTag("da-DK");
    private static final int COLOR_LIME = Color.parseColor("#B2F26A");
    private static final int COLOR_AMBER = Color.parseColor("#F8C673");
    private static final int COLOR_RED = Color.parseColor("#F08C8C");
    private static final int COLOR_DARK_TEXT = Color.parseColor("#101714");
    private static final int COLOR_LIGHT_TEXT = Color.parseColor("#DCE8E0");
    private static final int COLOR_MUTED = Color.parseColor("#93ACA0");

    private WindCompassView compass;
    private SeekBar throwSeek;
    private WeatherData currentData;
    private List<DiscModel> bag;

    private int activeTab = 0; // 0 = VEJR, 1 = PÅ BANEN, 2 = MIN TASKE
    private int heading;
    private boolean useMs = true;
    private CoursePreset.CourseType courseType = CoursePreset.CourseType.OPEN;
    private WindAnalysis.ThrowStyle throwStyle = WindAnalysis.ThrowStyle.RHBH;
    private DiscModel.Category activeDiscCategory = DiscModel.Category.FAIRWAY;
    private boolean glowFilterOnCourse = false;
    private String bagFilter = "ALL";

    private SensorManager sensorManager;
    private Sensor rotSensor;
    private Sensor accelSensor;
    private Sensor magSensor;
    private final float[] lastAccel = new float[3];
    private final float[] lastMag = new float[3];
    private boolean hasAccel, hasMag;
    private boolean liveCompassActive = false;
    private double smoothSin = 0, smoothCos = 1;
    private boolean smoothInit = false;

    private final SharedPreferences.OnSharedPreferenceChangeListener prefListener =
            (prefs, key) -> {
                if ("weather".equals(key) || "error".equals(key)) {
                    runOnUiThread(this::updateUi);
                }
            };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);

        SharedPreferences p = preferences();
        heading = p.getInt("throw_heading", 0);
        useMs = p.getBoolean("use_ms", true);
        courseType = CoursePreset.CourseType.fromName(
                p.getString("course_type", CoursePreset.CourseType.OPEN.name()));
        throwStyle = WindAnalysis.ThrowStyle.fromName(
                p.getString("throw_style", WindAnalysis.ThrowStyle.RHBH.name()));
        bag = DiscBagStore.load(this);

        compass = findViewById(R.id.compass);
        throwSeek = findViewById(R.id.throw_seek);
        throwSeek.setProgress(heading);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            rotSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }

        wireTabs();
        wireWeatherTab();
        wireCourseTab();
        wireBagTab();

        WeatherJobs.ensurePeriodic(this);
        selectTab(0);
        updateUi();
        boolean needsWeather = true;
        try {
            String stored = p.getString("weather", null);
            needsWeather = stored == null
                    || WeatherData.fromJson(stored).cacheVersion != ForecastRequest.CACHE_VERSION;
        } catch (Exception ignored) {}
        if (needsWeather) {
            p.edit().remove("weather").apply();
            WeatherJobs.refresh(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        preferences().registerOnSharedPreferenceChangeListener(prefListener);
        updateUi();
        if (liveCompassActive && activeTab == 1) {
            registerCompassSensors();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        preferences().unregisterOnSharedPreferenceChangeListener(prefListener);
        unregisterCompassSensors();
    }

    private SharedPreferences preferences() {
        return getSharedPreferences("disc_weather", Context.MODE_PRIVATE);
    }

    private void wireTabs() {
        findViewById(R.id.tab_vejr).setOnClickListener(v -> selectTab(0));
        findViewById(R.id.tab_bane).setOnClickListener(v -> selectTab(1));
        findViewById(R.id.tab_taske).setOnClickListener(v -> selectTab(2));
    }

    private void selectTab(int tab) {
        activeTab = tab;
        if (tab != 1 && liveCompassActive) {
            stopLiveCompass(true);
        }
        findViewById(R.id.panel_vejr).setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        findViewById(R.id.panel_bane).setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        findViewById(R.id.panel_taske).setVisibility(tab == 2 ? View.VISIBLE : View.GONE);

        styleTabButton(R.id.tab_vejr, tab == 0);
        styleTabButton(R.id.tab_bane, tab == 1);
        styleTabButton(R.id.tab_taske, tab == 2);

        if (tab == 1) updateThrowAndDiscs();
        if (tab == 2) renderBagList();
    }

    private void styleTabButton(int id, boolean active) {
        TextView tv = findViewById(id);
        tv.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip);
        tv.setTextColor(active ? COLOR_DARK_TEXT : COLOR_LIGHT_TEXT);
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void wireWeatherTab() {
        findViewById(R.id.preset_kvaglund).setOnClickListener(v -> selectPreset(CoursePreset.KVAGLUND));
        findViewById(R.id.preset_noerreskoven).setOnClickListener(v -> selectPreset(CoursePreset.NOERRESKOVEN));
        findViewById(R.id.preset_bramming).setOnClickListener(v -> selectPreset(CoursePreset.BRAMMING));
        findViewById(R.id.preset_naesbjerg).setOnClickListener(v -> selectPreset(CoursePreset.NAESBJERG));
        findViewById(R.id.preset_gps).setOnClickListener(v -> askForLocation());

        findViewById(R.id.type_open).setOnClickListener(v -> setCourseType(CoursePreset.CourseType.OPEN));
        findViewById(R.id.type_mixed).setOnClickListener(v -> setCourseType(CoursePreset.CourseType.MIXED));
        findViewById(R.id.type_wooded).setOnClickListener(v -> setCourseType(CoursePreset.CourseType.WOODED));

        findViewById(R.id.unit_ms).setOnClickListener(v -> setWindUnit(true));
        findViewById(R.id.unit_kmh).setOnClickListener(v -> setWindUnit(false));
        findViewById(R.id.refresh_button).setOnClickListener(v -> refreshNow());
        findViewById(R.id.go_course_button).setOnClickListener(v -> selectTab(1));
    }

    private void wireCourseTab() {
        findViewById(R.id.live_compass_button).setOnClickListener(v -> {
            if (liveCompassActive) {
                stopLiveCompass(true);
            } else {
                startLiveCompass();
            }
        });

        throwSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seek, int progress, boolean fromUser) {
                if (fromUser && liveCompassActive) stopLiveCompass(false);
                heading = WindAnalysis.normalize(progress);
                updateThrowAndDiscs();
            }

            @Override public void onStartTrackingTouch(SeekBar seek) {}

            @Override
            public void onStopTrackingTouch(SeekBar seek) {
                saveThrowHeading();
            }
        });

        findViewById(R.id.bearing_left).setOnClickListener(v -> {
            if (liveCompassActive) stopLiveCompass(false);
            changeHeading(heading - 45);
        });
        findViewById(R.id.bearing_right).setOnClickListener(v -> {
            if (liveCompassActive) stopLiveCompass(false);
            changeHeading(heading + 45);
        });

        findViewById(R.id.style_rhbh).setOnClickListener(v -> setThrowStyle(WindAnalysis.ThrowStyle.RHBH));
        findViewById(R.id.style_rhfh).setOnClickListener(v -> setThrowStyle(WindAnalysis.ThrowStyle.RHFH));

        findViewById(R.id.cat_distance).setOnClickListener(v -> setDiscCategory(DiscModel.Category.DISTANCE));
        findViewById(R.id.cat_fairway).setOnClickListener(v -> setDiscCategory(DiscModel.Category.FAIRWAY));
        findViewById(R.id.cat_mid).setOnClickListener(v -> setDiscCategory(DiscModel.Category.MID));
        findViewById(R.id.cat_putter).setOnClickListener(v -> setDiscCategory(DiscModel.Category.PUTTER));
        findViewById(R.id.cat_glow_toggle).setOnClickListener(v -> {
            glowFilterOnCourse = !glowFilterOnCourse;
            updateThrowAndDiscs();
        });
    }

    private void wireBagTab() {
        findViewById(R.id.btn_pack_weather).setOnClickListener(v -> {
            int packed = DiscBag.packForWeather(bag, currentData, courseType, System.currentTimeMillis());
            DiscBagStore.save(this, bag);
            renderBagList();
            updateThrowAndDiscs();
            Toast.makeText(this, "Pakkede " + packed + " discs til dagens vejr", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btn_all_in_bag).setOnClickListener(v -> {
            for (DiscModel d : bag) d.inBag = true;
            DiscBagStore.save(this, bag);
            renderBagList();
            updateThrowAndDiscs();
        });
        findViewById(R.id.btn_glow_in_bag).setOnClickListener(v -> {
            for (DiscModel d : bag) d.inBag = d.glow;
            DiscBagStore.save(this, bag);
            renderBagList();
            updateThrowAndDiscs();
            Toast.makeText(this, "Kun Glow-discs lagt i tasken", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btn_add_disc).setOnClickListener(v -> showDiscDialog(null));

        findViewById(R.id.filter_all).setOnClickListener(v -> setBagFilter("ALL"));
        findViewById(R.id.filter_bag).setOnClickListener(v -> setBagFilter("BAG"));
        findViewById(R.id.filter_glow).setOnClickListener(v -> setBagFilter("GLOW"));
        findViewById(R.id.filter_putter).setOnClickListener(v -> setBagFilter("PUTTER"));
        findViewById(R.id.filter_mid).setOnClickListener(v -> setBagFilter("MID"));
        findViewById(R.id.filter_fairway).setOnClickListener(v -> setBagFilter("FAIRWAY"));
        findViewById(R.id.filter_distance).setOnClickListener(v -> setBagFilter("DISTANCE"));
    }

    private void selectPreset(CoursePreset preset) {
        courseType = preset.defaultType;
        preferences().edit()
                .putString("lat", Double.toString(preset.lat))
                .putString("lon", Double.toString(preset.lon))
                .putString("label", preset.shortLabel)
                .putString("course_type", courseType.name())
                .remove("weather")
                .remove("error")
                .apply();
        currentData = null;
        updateUi();
        WidgetRenderer.updateAll(this);
        refreshNow();
    }

    private void setCourseType(CoursePreset.CourseType type) {
        courseType = type;
        preferences().edit().putString("course_type", type.name()).apply();
        updateUi();
        WidgetRenderer.updateAll(this);
    }

    private void setWindUnit(boolean ms) {
        useMs = ms;
        preferences().edit().putBoolean("use_ms", ms).apply();
        updateUi();
        WidgetRenderer.updateAll(this);
    }

    private void setThrowStyle(WindAnalysis.ThrowStyle style) {
        throwStyle = style;
        preferences().edit().putString("throw_style", style.name()).apply();
        updateThrowAndDiscs();
        WidgetRenderer.updateAll(this);
    }

    private void setDiscCategory(DiscModel.Category category) {
        activeDiscCategory = category;
        updateThrowAndDiscs();
    }

    private void setBagFilter(String filter) {
        bagFilter = filter;
        renderBagList();
    }

    private void changeHeading(int bearing) {
        heading = WindAnalysis.normalize(bearing);
        throwSeek.setProgress(heading);
        saveThrowHeading();
        updateThrowAndDiscs();
    }

    private void saveThrowHeading() {
        preferences().edit().putInt("throw_heading", heading).apply();
        WidgetRenderer.updateAll(this);
    }

    private void startLiveCompass() {
        if (sensorManager == null || (rotSensor == null && (accelSensor == null || magSensor == null))) {
            Toast.makeText(this, "Ingen kompassensor på telefonen – brug skyderen", Toast.LENGTH_LONG).show();
            return;
        }
        liveCompassActive = true;
        smoothInit = false;
        registerCompassSensors();
        updateCompassButtonUi();
        Toast.makeText(this, "Peg toppen af telefonen mod kurven – tryk LÅS", Toast.LENGTH_SHORT).show();
    }

    private void stopLiveCompass(boolean save) {
        liveCompassActive = false;
        unregisterCompassSensors();
        updateCompassButtonUi();
        if (save) saveThrowHeading();
    }

    private void registerCompassSensors() {
        if (sensorManager == null) return;
        if (rotSensor != null) {
            sensorManager.registerListener(this, rotSensor, SensorManager.SENSOR_DELAY_UI);
        } else {
            hasAccel = false;
            hasMag = false;
            if (accelSensor != null) {
                sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_UI);
            }
            if (magSensor != null) {
                sensorManager.registerListener(this, magSensor, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    private void unregisterCompassSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    private void updateCompassButtonUi() {
        Button btn = findViewById(R.id.live_compass_button);
        if (liveCompassActive) {
            btn.setText("LÅS RETNING  (LIVE KOMPAS AKTIVT)");
            btn.setBackgroundResource(R.drawable.bg_chip_active);
            btn.setTextColor(COLOR_DARK_TEXT);
        } else {
            btn.setText("PEG MOD KURVEN  (LIVE KOMPAS)");
            btn.setBackgroundResource(R.drawable.bg_chip);
            btn.setTextColor(COLOR_LIME);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!liveCompassActive) return;
        float[] rMat = new float[9];
        boolean ok = false;
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rMat, event.values);
            ok = true;
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, lastAccel, 0, 3);
            hasAccel = true;
            if (hasMag) ok = SensorManager.getRotationMatrix(rMat, null, lastAccel, lastMag);
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, lastMag, 0, 3);
            hasMag = true;
            if (hasAccel) ok = SensorManager.getRotationMatrix(rMat, null, lastAccel, lastMag);
        }
        if (!ok) return;

        float[] orient = new float[3];
        SensorManager.getOrientation(rMat, orient);
        if (Math.abs(Math.toDegrees(orient[1])) > 60.0) {
            float[] remapped = new float[9];
            SensorManager.remapCoordinateSystem(rMat, SensorManager.AXIS_X, SensorManager.AXIS_MINUS_Z, remapped);
            SensorManager.getOrientation(remapped, orient);
        }

        double azimuthRad = orient[0];
        if (!smoothInit) {
            smoothSin = Math.sin(azimuthRad);
            smoothCos = Math.cos(azimuthRad);
            smoothInit = true;
        } else {
            smoothSin = smoothSin * 0.78 + Math.sin(azimuthRad) * 0.22;
            smoothCos = smoothCos * 0.78 + Math.cos(azimuthRad) * 0.22;
        }
        int nextHeading = WindAnalysis.normalize(
                (int) Math.round(Math.toDegrees(Math.atan2(smoothSin, smoothCos))));
        if (nextHeading != heading) {
            heading = nextHeading;
            throwSeek.setProgress(heading);
            updateThrowAndDiscs();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void set(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    private void styleChip(int id, boolean active) {
        TextView tv = findViewById(id);
        if (tv == null) return;
        tv.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip);
        tv.setTextColor(active ? COLOR_DARK_TEXT : COLOR_LIGHT_TEXT);
        tv.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void updateUi() {
        SharedPreferences p = preferences();
        String label = p.getString("label", "KVAGLUND");
        set(R.id.current_place, CoursePreset.displayNameForLabel(label) + " · " + courseType.label);

        styleChip(R.id.preset_kvaglund, "KVAGLUND".equalsIgnoreCase(label));
        styleChip(R.id.preset_noerreskoven, "NØRRESKOVEN".equalsIgnoreCase(label) || "NOERRESKOVEN".equalsIgnoreCase(label));
        styleChip(R.id.preset_bramming, "BRAMMING".equalsIgnoreCase(label));
        styleChip(R.id.preset_naesbjerg, "NÆSBJERG".equalsIgnoreCase(label) || "NAESBJERG".equalsIgnoreCase(label));
        styleChip(R.id.preset_gps, "MIN POSITION".equalsIgnoreCase(label));

        styleChip(R.id.type_open, courseType == CoursePreset.CourseType.OPEN);
        styleChip(R.id.type_mixed, courseType == CoursePreset.CourseType.MIXED);
        styleChip(R.id.type_wooded, courseType == CoursePreset.CourseType.WOODED);

        styleChip(R.id.unit_ms, useMs);
        styleChip(R.id.unit_kmh, !useMs);

        String cached = p.getString("weather", null);
        if (cached == null) {
            currentData = null;
            set(R.id.hero_status, "HENTER VEJRET");
            set(R.id.hero_index, "-- / 100");
            String error = p.getString("error", null);
            set(R.id.hero_sub, error == null ? "Henter prognose fra Open-Meteo…"
                    : "Kunne ikke hente vejret: " + error + "\nTryk Opdater vejret nu.");
            set(R.id.updated_at, "Afventer data");
            set(R.id.best_window_text, "Beregner dagens bedste 2-timers vindue…");
            set(R.id.ground_advice, "Afventer nedbørsdata for sidste 12 timer…");
            set(R.id.light_advice, "Afventer dagslysdata…");
            updateThrowAndDiscs();
            return;
        }

        try {
            WeatherData d = WeatherData.fromJson(cached);
            if (d.cacheVersion != ForecastRequest.CACHE_VERSION) {
                throw new IllegalStateException("Gammel prognoseformat");
            }
            currentData = d;
            long nowMs = System.currentTimeMillis();
            WeatherLogic.Assessment a = WeatherLogic.assess(d, courseType);
            long minutes = Math.max(0, (nowMs - d.fetchedAt) / 60000L);
            boolean stale = minutes > 120;

            TextView heroStatus = findViewById(R.id.hero_status);
            heroStatus.setText(stale ? "ÆLDRE PROGNOSE" : a.label);
            heroStatus.setTextColor(stale ? COLOR_AMBER : a.score >= 78 ? COLOR_LIME : a.score >= 53 ? COLOR_AMBER : COLOR_RED);

            set(R.id.hero_index, a.score + " / 100");
            set(R.id.hero_sub, (a.safety.isEmpty() ? a.tip : a.safety)
                    + (stale ? "\nAdvarsel: data er over 2 timer gamle." : ""));
            set(R.id.drive_score, "DRIVE\n" + a.drive + " /100");
            set(R.id.approach_score, "APPROACH\n" + a.approach + " /100");
            set(R.id.putting_score, "PUTTING\n" + a.putting + " /100");
            set(R.id.updated_at, Instant.ofEpochMilli(d.fetchedAt)
                    .atZone(ZoneId.of("Europe/Copenhagen"))
                    .format(DateTimeFormatter.ofPattern("HH:mm", DA))
                    + " · " + d.modelSource + (stale ? " · gammel" : ""));

            WeatherLogic.PlayWindow best = WeatherLogic.findBestWindow(d, courseType);
            set(R.id.best_window_text, best.summary(useMs));
            set(R.id.ground_advice, WeatherLogic.groundAdvice(d));
            set(R.id.light_advice, WeatherLogic.lightAdvice(d, nowMs));

            double effWind = CoursePreset.effectiveWindKmh(d.wind, courseType);
            double effGust = CoursePreset.effectiveGustKmh(d.gust, courseType);
            String shelterNote = courseType == CoursePreset.CourseType.OPEN ? ""
                    : " (åben: " + CoursePreset.formatWind(d.wind, useMs) + ")";
            String gustShelter = courseType == CoursePreset.CourseType.OPEN ? ""
                    : " (åben: " + CoursePreset.formatWind(d.gust, useMs) + ")";

            set(R.id.wind_source, String.format(DA,
                    "MODEL 10 M · FRA %s (%.0f°)  →  mod %s  ·  %s (stød %s)",
                    WindAnalysis.direction(d.windDirection), d.windDirection,
                    WindAnalysis.direction(d.windDirection + 180),
                    CoursePreset.formatWind(effWind, useMs),
                    CoursePreset.formatWind(effGust, useMs)));

            set(R.id.data_wind, "Modelvind 10 m · baneskøn (" + courseType.label + "): "
                    + CoursePreset.formatWind(effWind, useMs) + shelterNote);
            set(R.id.data_gust, "Modelvindstød 10 m · baneskøn (" + courseType.label + "): "
                    + CoursePreset.formatWind(effGust, useMs) + gustShelter
                    + " · Varierende læ og vindstød måles ikke på banen.");
            set(R.id.data_temperature, String.format(DA,
                    "Temperatur: %.1f°C  ·  føles som %.1f°C", d.temperature, d.apparent));
            set(R.id.data_rain, String.format(DA,
                    "Regn næste 3t: op til %d%% (%.1f mm)  ·  sidste 12t: %.1f mm",
                    d.rainMax3h, d.rainfallNext3h, d.pastRain12h));
            set(R.id.data_humidity, String.format(DA,
                    "Luftfugtighed: %.0f%%  ·  Dugpunkt: %.1f°C", d.humidity, d.dewPoint));
            set(R.id.data_cloud, String.format(DA,
                    "Skydække: %.0f%%  ·  Sigtbarhed: %s  ·  UV: %.1f",
                    d.cloud,
                    d.visibility > 0 ? String.format(DA, "%.1f km", d.visibility / 1000d) : "--",
                    d.uvIndex));
            double density = WeatherLogic.airDensity(d.temperature, d.pressure, d.humidity);
            set(R.id.data_density, WeatherLogic.densityNote(density));
            set(R.id.data_sun, String.format(DA,
                    "Solopgang %s  ·  Solnedgang %s  ·  Sidste lys %s",
                    d.sunrise, d.sunset, d.lastLight));

            StringBuilder hours = new StringBuilder();
            int count = Math.min(WeatherData.HOURS, d.hourCount);
            for (int i = 0; i < count; i++) {
                if (i > 0) hours.append("\n");
                int hScore = WeatherLogic.scoreHour(d, i, courseType);
                double hw = CoursePreset.effectiveWindKmh(d.hourWind[i], courseType);
                double hg = CoursePreset.effectiveGustKmh(d.hourGust[i], courseType);
                String marker = (i == best.startIndex || i == best.startIndex + 1) ? "★ " : "   ";
                hours.append(String.format(DA,
                        "%sKl. %s   %2d/100   %s (stød %s)   Regn %d%%",
                        marker, d.hourLabels[i], hScore,
                        CoursePreset.formatWind(hw, useMs),
                        CoursePreset.formatWindShort(hg, useMs),
                        d.hourRain[i]));
                hours.append(" · fra " + WindAnalysis.direction(d.hourDirection[i]));
                if (d.hourRainMm[i] >= 0.1) {
                    hours.append(String.format(DA, " · %.1fmm", d.hourRainMm[i]));
                }
            }
            set(R.id.hourly_forecast, hours.toString());
        } catch (Exception error) {
            currentData = null;
            set(R.id.hero_status, "DATAFEJL");
            set(R.id.hero_sub, "Ugyldig gemt prognose. Tryk Opdater vejret nu.");
        }
        updateThrowAndDiscs();
    }

    private void updateThrowAndDiscs() {
        updateCompassButtonUi();
        styleChip(R.id.style_rhbh, throwStyle == WindAnalysis.ThrowStyle.RHBH);
        styleChip(R.id.style_rhfh, throwStyle == WindAnalysis.ThrowStyle.RHFH);

        styleChip(R.id.cat_distance, activeDiscCategory == DiscModel.Category.DISTANCE);
        styleChip(R.id.cat_fairway, activeDiscCategory == DiscModel.Category.FAIRWAY);
        styleChip(R.id.cat_mid, activeDiscCategory == DiscModel.Category.MID);
        styleChip(R.id.cat_putter, activeDiscCategory == DiscModel.Category.PUTTER);
        styleChip(R.id.cat_glow_toggle, glowFilterOnCourse);

        set(R.id.bearing_label, "KAST MOD " + WindAnalysis.direction(heading) + "  /  " + heading + "°");
        if (compass != null) {
            compass.setAngles(currentData == null ? 0 : currentData.windDirection, heading);
            compass.setVisibility(currentData == null ? View.INVISIBLE : View.VISIBLE);
        }

        WindAnalysis.Result r = null;
        if (currentData == null) {
            set(R.id.relative_wind, "Afventer vinddata");
            set(R.id.wind_components, "Modvind, medvind og sidevind vises her.");
            set(R.id.throw_tip, "Opdater vejret under fanen Vejr.");
            set(R.id.style_hint, "Baghånd vs. Forhånd-hint vises når vinddata er hentet.");
            set(R.id.putt_advice, "Putt-råd vises når vinddata er hentet.");
        } else {
            double effWind = CoursePreset.effectiveWindKmh(currentData.wind, courseType);
            r = WindAnalysis.analyze(currentData.windDirection, effWind, heading, throwStyle);
            set(R.id.relative_wind, r.label + "  (" + courseType.label + " · modelskøn)");
            String length = CoursePreset.formatWind(Math.abs(r.headwind), useMs);
            String cross = CoursePreset.formatWind(Math.abs(r.crossFromRight), useMs);
            set(R.id.wind_components,
                    (r.headwind >= 0 ? "Modvind: " : "Medvind: ") + length
                            + "   ·   Sidevind fra " + (r.crossFromRight >= 0 ? "højre: " : "venstre: ") + cross);
            set(R.id.throw_tip, r.guidance
                    + "\nBeregnet fra modelvind i 10 m højde. Vind mellem træer og læhegn kan afvige.");
            set(R.id.style_hint, r.styleHint);
            set(R.id.putt_advice, r.puttAdvice);
        }

        renderRecommendations(r);
    }

    private void renderRecommendations(WindAnalysis.Result windResult) {
        LinearLayout container = findViewById(R.id.disc_recommendations);
        if (container == null) return;
        container.removeAllViews();
        if (currentData != null) {
            TextView note = new TextView(this);
            note.setText("Discvalg er estimater fra 10 m modelvind, modelvindstød og banetype. Test vinden ved tee.");
            note.setTextColor(COLOR_MUTED);
            note.setTextSize(12);
            note.setPadding(0, 0, 0, dp(8));
            container.addView(note);
        }

        List<DiscAdvisor.Recommendation> recs = DiscAdvisor.recommend(
                bag, activeDiscCategory, windResult, currentData, courseType,
                glowFilterOnCourse, true, 3);

        if (recs.isEmpty()) {
            recs = DiscAdvisor.recommend(
                    bag, activeDiscCategory, windResult, currentData, courseType,
                    glowFilterOnCourse, false, 3);
            if (!recs.isEmpty()) {
                TextView note = new TextView(this);
                note.setText("Ingen matchende i din pakkede taske – viser fra hele din samling:");
                note.setTextColor(COLOR_AMBER);
                note.setTextSize(12);
                note.setPadding(0, 0, 0, dp(8));
                container.addView(note);
            }
        }

        if (recs.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Ingen discs matcher filteret. Tjek fanen Min taske.");
            empty.setTextColor(COLOR_MUTED);
            empty.setTextSize(13);
            container.addView(empty);
            return;
        }

        int rank = 1;
        for (DiscAdvisor.Recommendation rec : recs) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(rank == 1 ? R.drawable.bg_card_accent : R.drawable.bg_metric);
            card.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            card.setLayoutParams(lp);

            TextView title = new TextView(this);
            title.setText("#" + rank + "  " + rec.disc.fullTitle());
            title.setTextColor(rank == 1 ? COLOR_LIME : Color.WHITE);
            title.setTextSize(16);
            title.setTypeface(null, Typeface.BOLD);
            card.addView(title);

            TextView sub = new TextView(this);
            sub.setText(rec.disc.subtitle());
            sub.setTextColor(COLOR_LIGHT_TEXT);
            sub.setTextSize(12);
            sub.setPadding(0, dp(2), 0, dp(4));
            card.addView(sub);

            TextView reason = new TextView(this);
            reason.setText(rec.reason);
            reason.setTextColor(COLOR_MUTED);
            reason.setTextSize(12);
            card.addView(reason);

            container.addView(card);
            rank++;
        }
    }

    private void renderBagList() {
        styleChip(R.id.filter_all, "ALL".equals(bagFilter));
        styleChip(R.id.filter_bag, "BAG".equals(bagFilter));
        styleChip(R.id.filter_glow, "GLOW".equals(bagFilter));
        styleChip(R.id.filter_putter, "PUTTER".equals(bagFilter));
        styleChip(R.id.filter_mid, "MID".equals(bagFilter));
        styleChip(R.id.filter_fairway, "FAIRWAY".equals(bagFilter));
        styleChip(R.id.filter_distance, "DISTANCE".equals(bagFilter));

        set(R.id.bag_summary, String.format(DA,
                "I tasken: %d af %d discs  ·  %d Glow  ·  Tryk for at pakke/fjerne, hold nede for rediger",
                DiscBag.countInBag(bag), bag.size(), DiscBag.countGlow(bag)));

        LinearLayout list = findViewById(R.id.bag_list_container);
        if (list == null) return;
        list.removeAllViews();

        int shown = 0;
        for (DiscModel d : bag) {
            if (!matchesBagFilter(d)) continue;
            shown++;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(d.inBag ? R.drawable.bg_card_accent : R.drawable.bg_metric);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(7);
            row.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView title = new TextView(this);
            title.setText(d.fullTitle() + "  [" + d.category.label + "]");
            title.setTextColor(d.inBag ? Color.WHITE : COLOR_MUTED);
            title.setTextSize(14);
            title.setTypeface(null, Typeface.BOLD);
            left.addView(title);

            TextView sub = new TextView(this);
            sub.setText(d.subtitle());
            sub.setTextColor(d.inBag ? COLOR_LIGHT_TEXT : COLOR_MUTED);
            sub.setTextSize(11);
            left.addView(sub);

            TextView badge = new TextView(this);
            badge.setText(d.inBag ? "I TASKEN" : "HJEMME");
            badge.setTextSize(11);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(d.inBag ? COLOR_DARK_TEXT : COLOR_MUTED);
            badge.setBackgroundResource(d.inBag ? R.drawable.bg_chip_active : R.drawable.bg_chip);
            badge.setPadding(dp(10), dp(5), dp(10), dp(5));

            row.addView(left);
            row.addView(badge);

            row.setOnClickListener(v -> {
                d.inBag = !d.inBag;
                DiscBagStore.save(this, bag);
                renderBagList();
                updateThrowAndDiscs();
            });
            row.setOnLongClickListener(v -> {
                showDiscDialog(d);
                return true;
            });

            list.addView(row);
        }

        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("Ingen discs i dette filter.");
            empty.setTextColor(COLOR_MUTED);
            empty.setPadding(dp(4), dp(12), dp(4), dp(12));
            list.addView(empty);
        }
    }

    private boolean matchesBagFilter(DiscModel d) {
        switch (bagFilter) {
            case "BAG": return d.inBag;
            case "GLOW": return d.glow;
            case "PUTTER": return d.category == DiscModel.Category.PUTTER;
            case "MID": return d.category == DiscModel.Category.MID;
            case "FAIRWAY": return d.category == DiscModel.Category.FAIRWAY;
            case "DISTANCE": return d.category == DiscModel.Category.DISTANCE;
            default: return true;
        }
    }

    private void showDiscDialog(DiscModel existing) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(12));
        scroll.addView(form);

        EditText etBrand = addField(form, "Mærke (f.eks. Innova)", existing == null ? "" : existing.brand, InputType.TYPE_CLASS_TEXT);
        EditText etName = addField(form, "Model (f.eks. Wraith)", existing == null ? "" : existing.name, InputType.TYPE_CLASS_TEXT);

        Spinner spCat = new Spinner(this);
        String[] cats = {"Putter", "Midrange", "Fairway", "Distance"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats);
        spCat.setAdapter(adapter);
        if (existing != null) spCat.setSelection(existing.category.ordinal());
        form.addView(spCat);

        EditText etSpeed = addField(form, "Speed (1-14)", existing == null ? "7" : Double.toString(existing.speed),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etGlide = addField(form, "Glide (1-7)", existing == null ? "5" : Double.toString(existing.glide),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etTurn = addField(form, "Turn (-5 til 1)", existing == null ? "0" : Double.toString(existing.turn),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText etFade = addField(form, "Fade (0-5)", existing == null ? "2" : Double.toString(existing.fade),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText etPlastic = addField(form, "Plastik / farve", existing == null ? "" : existing.plastic, InputType.TYPE_CLASS_TEXT);
        EditText etWeight = addField(form, "Vægt i gram", existing == null ? "173" : Integer.toString(existing.weight), InputType.TYPE_CLASS_NUMBER);

        CheckBox cbGlow = new CheckBox(this);
        cbGlow.setText("Glow-disc");
        cbGlow.setChecked(existing != null && existing.glow);
        form.addView(cbGlow);

        CheckBox cbGrippy = new CheckBox(this);
        cbGrippy.setText("Ekstra grippy plast (vådt/koldt vejr)");
        cbGrippy.setChecked(existing != null && existing.grippy);
        form.addView(cbGrippy);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Tilføj ny disc" : "Rediger " + existing.fullTitle())
                .setView(scroll)
                .setPositiveButton("Gem", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Skriv et modelnavn", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String brand = etBrand.getText().toString().trim();
                    DiscModel.Category cat = DiscModel.Category.values()[spCat.getSelectedItemPosition()];
                    double speed = parseDouble(etSpeed.getText().toString(), 7);
                    double glide = parseDouble(etGlide.getText().toString(), 5);
                    double turn = parseDouble(etTurn.getText().toString(), 0);
                    double fade = parseDouble(etFade.getText().toString(), 2);
                    String plastic = etPlastic.getText().toString().trim();
                    int weight = (int) parseDouble(etWeight.getText().toString(), 173);

                    if (existing == null) {
                        bag.add(0, new DiscModel("custom_" + System.currentTimeMillis(), brand, name, cat,
                                speed, glide, turn, fade, plastic, weight, cbGlow.isChecked(), cbGrippy.isChecked(), true));
                    } else {
                        existing.brand = brand;
                        existing.name = name;
                        existing.category = cat;
                        existing.speed = speed;
                        existing.glide = glide;
                        existing.turn = turn;
                        existing.fade = fade;
                        existing.plastic = plastic;
                        existing.weight = weight;
                        existing.glow = cbGlow.isChecked();
                        existing.grippy = cbGrippy.isChecked();
                    }
                    DiscBagStore.save(this, bag);
                    renderBagList();
                    updateThrowAndDiscs();
                })
                .setNegativeButton("Annuller", null);

        if (existing != null) {
            builder.setNeutralButton("Slet", (dialog, which) -> {
                bag.remove(existing);
                DiscBagStore.save(this, bag);
                renderBagList();
                updateThrowAndDiscs();
            });
        }
        builder.show();
    }

    private EditText addField(LinearLayout parent, String hint, String value, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setText(value);
        et.setInputType(inputType);
        parent.addView(et);
        return et;
    }

    private static double parseDouble(String raw, double fallback) {
        try {
            return Double.parseDouble(raw.trim().replace(',', '.'));
        } catch (Exception e) {
            return fallback;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void refreshNow() {
        preferences().edit().remove("error").apply();
        WeatherJobs.refresh(this);
        Toast.makeText(this, "Opdaterer prognosen…", Toast.LENGTH_SHORT).show();
        updateUi();
    }

    private void askForLocation() {
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        useCurrentLocation();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQ_LOCATION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            useCurrentLocation();
        } else if (code == REQ_LOCATION) {
            Toast.makeText(this, "Placering afvist – brug bane-knapperne", Toast.LENGTH_LONG).show();
        }
    }

    @SuppressWarnings("MissingPermission")
    private void useCurrentLocation() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            Toast.makeText(this, "Ingen positionsservice", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String provider = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
            Location last = lm.getLastKnownLocation(provider);
            if (last != null && System.currentTimeMillis() - last.getTime() < 60 * 60_000L) {
                saveLocation(last);
                return;
            }
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, getMainExecutor(), loc -> {
                    if (loc != null) saveLocation(loc);
                    else Toast.makeText(this, "Ingen position fundet – vælg en bane.", Toast.LENGTH_LONG).show();
                });
                Toast.makeText(this, "Finder din position…", Toast.LENGTH_SHORT).show();
            } else if (last != null) {
                saveLocation(last);
            } else {
                Toast.makeText(this, "Ingen position fundet – vælg en bane.", Toast.LENGTH_LONG).show();
            }
        } catch (SecurityException | IllegalArgumentException e) {
            Toast.makeText(this, "Aktivér placering og prøv igen.", Toast.LENGTH_LONG).show();
        }
    }

    private void saveLocation(Location location) {
        if (isFinishing() || isDestroyed()) return;
        preferences().edit()
                .putString("lat", Double.toString(location.getLatitude()))
                .putString("lon", Double.toString(location.getLongitude()))
                .putString("label", "MIN POSITION")
                .remove("weather")
                .remove("error")
                .apply();
        currentData = null;
        updateUi();
        WidgetRenderer.updateAll(this);
        refreshNow();
    }
}
