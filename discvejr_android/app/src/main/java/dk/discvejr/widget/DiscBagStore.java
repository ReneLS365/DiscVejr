package dk.discvejr.widget;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Persists the player's disc collection and in-bag toggles in SharedPreferences. */
public final class DiscBagStore {
    private static final String PREF_KEY = "disc_bag_v1";

    private DiscBagStore() {}

    public static List<DiscModel> load(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("disc_weather", Context.MODE_PRIVATE);
        String raw = prefs.getString(PREF_KEY, null);
        if (raw == null || raw.isEmpty()) {
            List<DiscModel> defaults = DiscBag.defaultDiscs();
            save(ctx, defaults);
            return defaults;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            List<DiscModel> list = new ArrayList<>(arr.length());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new DiscModel(
                        o.optString("id", "d_" + i),
                        o.optString("brand", ""),
                        o.optString("name", "Disc"),
                        DiscModel.Category.fromName(o.optString("category", "FAIRWAY")),
                        o.optDouble("speed", 7),
                        o.optDouble("glide", 5),
                        o.optDouble("turn", 0),
                        o.optDouble("fade", 2),
                        o.optString("plastic", ""),
                        o.optInt("weight", 173),
                        o.optBoolean("glow", false),
                        o.optBoolean("grippy", false),
                        o.optBoolean("inBag", true)
                ));
            }
            if (list.isEmpty()) {
                List<DiscModel> defaults = DiscBag.defaultDiscs();
                save(ctx, defaults);
                return defaults;
            }
            return list;
        } catch (Exception ignored) {
            return DiscBag.defaultDiscs();
        }
    }

    public static void save(Context ctx, List<DiscModel> discs) {
        try {
            JSONArray arr = new JSONArray();
            for (DiscModel d : discs) {
                JSONObject o = new JSONObject();
                o.put("id", d.id);
                o.put("brand", d.brand);
                o.put("name", d.name);
                o.put("category", d.category.name());
                o.put("speed", d.speed);
                o.put("glide", d.glide);
                o.put("turn", d.turn);
                o.put("fade", d.fade);
                o.put("plastic", d.plastic);
                o.put("weight", d.weight);
                o.put("glow", d.glow);
                o.put("grippy", d.grippy);
                o.put("inBag", d.inBag);
                arr.put(o);
            }
            ctx.getSharedPreferences("disc_weather", Context.MODE_PRIVATE)
                    .edit().putString(PREF_KEY, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }
}
