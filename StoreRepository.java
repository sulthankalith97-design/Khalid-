package com.deendaily.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The store catalogue (affiliate links). It lives in assets/store/store.json, so you can edit it
 * without touching any code. Optionally set REMOTE_URL to a hosted copy of the same file and the app
 * will refresh it in the background, so links can change without releasing a new app version.
 */
final class StoreRepository {

    /**
     * Optional https link to a hosted copy of store.json (for example a GitHub Pages or Gist raw URL).
     * Leave empty to use only the bundled file.
     */
    static final String REMOTE_URL = "";

    private static final String ASSET = "store/store.json";
    private static final String CACHE_FILE = "store_cache.json";
    private static final int MAX_CHARS = 512 * 1024;

    static final class Category {
        final String id, name, nameTa;

        Category(String id, String name, String nameTa) {
            this.id = id;
            this.name = name;
            this.nameTa = nameTa;
        }
    }

    static final class Item {
        final String category, icon, title, titleTa, desc, descTa, store, url;

        Item(String category, String icon, String title, String titleTa, String desc, String descTa,
             String store, String url) {
            this.category = category;
            this.icon = icon;
            this.title = title;
            this.titleTa = titleTa;
            this.desc = desc;
            this.descTa = descTa;
            this.store = store;
            this.url = url;
        }
    }

    static final class Catalog {
        final List<Category> categories = new ArrayList<>();
        final List<Item> items = new ArrayList<>();
    }

    private StoreRepository() {
    }

    /** Only https links are opened. */
    static boolean isSafeUrl(String url) {
        return url != null && url.regionMatches(true, 0, "https://", 0, 8) && url.length() > 8;
    }

    /** The cached online copy if there is a valid one, otherwise the bundled file. Never null. */
    static Catalog load(Context c) {
        String cached = readCache(c);
        Catalog fromCache = cached == null ? null : parse(cached);
        if (fromCache != null) return fromCache;
        try (InputStream in = c.getAssets().open(ASSET)) {
            String body = readAll(in);
            Catalog bundled = body == null ? null : parse(body);
            if (bundled != null) return bundled;
        } catch (Exception ignored) {
        }
        return new Catalog();
    }

    /** Parses the JSON. Items without a title or without a safe link are skipped. Null if invalid. */
    static Catalog parse(String json) {
        try {
            JSONObject root = new JSONObject(json);
            Catalog catalog = new Catalog();

            JSONArray cats = root.optJSONArray("categories");
            if (cats != null) {
                for (int i = 0; i < cats.length(); i++) {
                    JSONObject o = cats.optJSONObject(i);
                    if (o == null) continue;
                    String id = o.optString("id", "").trim();
                    String name = o.optString("name", "").trim();
                    if (id.isEmpty() || name.isEmpty()) continue;
                    catalog.categories.add(new Category(id, name, o.optString("name_ta", "").trim()));
                }
            }

            JSONArray items = root.optJSONArray("items");
            if (items == null) return null;
            for (int i = 0; i < items.length(); i++) {
                JSONObject o = items.optJSONObject(i);
                if (o == null) continue;
                String title = o.optString("title", "").trim();
                String url = o.optString("url", "").trim();
                if (title.isEmpty() || !isSafeUrl(url)) continue;
                catalog.items.add(new Item(
                        o.optString("category", "").trim(),
                        o.optString("icon", "").trim(),
                        title,
                        o.optString("title_ta", "").trim(),
                        o.optString("desc", "").trim(),
                        o.optString("desc_ta", "").trim(),
                        o.optString("store", "").trim(),
                        url));
            }
            return catalog.items.isEmpty() ? null : catalog;
        } catch (Exception e) {
            return null;
        }
    }

    /** Downloads REMOTE_URL in the background; calls onUpdated on the main thread if it changed. */
    static void refresh(Context context, final Runnable onUpdated) {
        if (!isSafeUrl(REMOTE_URL)) return;
        final Context c = context.getApplicationContext();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(REMOTE_URL).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                if (conn.getResponseCode() != 200) return;
                String body = readAll(conn.getInputStream());
                if (body == null || parse(body) == null) return; // never cache a broken file
                if (body.equals(readCache(c))) return;
                try (FileOutputStream out = c.openFileOutput(CACHE_FILE, Context.MODE_PRIVATE)) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
                new Handler(Looper.getMainLooper()).post(onUpdated);
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }, "store-refresh").start();
    }

    private static String readCache(Context c) {
        try (FileInputStream in = c.openFileInput(CACHE_FILE)) {
            return readAll(in);
        } catch (Exception e) {
            return null;
        }
    }

    /** Reads UTF-8 text; null if it is longer than MAX_CHARS. */
    private static String readAll(InputStream in) throws java.io.IOException {
        StringBuilder sb = new StringBuilder();
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        char[] buf = new char[4096];
        int n;
        while ((n = r.read(buf)) != -1) {
            sb.append(buf, 0, n);
            if (sb.length() > MAX_CHARS) return null;
        }
        return sb.toString();
    }
}
