package app.matthew.chrome.extension;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.InputFilter;
import android.widget.EditText;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.WeakHashMap;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** UI-thread only. Native-to-renderer, one-way configuration; no page callable API. */
public final class DnsCleanup {
    private static final WeakHashMap<Object, WeakReference<Object>> contents = new WeakHashMap<>();
    private static SharedPreferences preferences;
    private static final String IDENT = "[a-zA-Z_][a-zA-Z0-9_-]*";
    private static final Pattern SELECTOR = Pattern.compile("^(?:" + IDENT
            + ")?(?:[.#]" + IDENT + "|\\[" + IDENT
            + "(?:[~|^$*]?=(?:" + IDENT + "|\"[a-zA-Z0-9_ .:/-]+\"|'[a-zA-Z0-9_ .:/-]+'))?\\])+$");
    private DnsCleanup() {}

    public static void initialize(Context context) {
        if (CleanupBridge.isPatched()) preferences = context.getSharedPreferences("morphe_dns_cleanup", Context.MODE_PRIVATE);
    }

    // Called after Chrome attaches any WebContents observer. Neither side is retained.
    public static void observe(Object observer) {
        if (preferences == null) return;
        Object webContents = CleanupBridge.observedContents(observer);
        if (webContents == null || preferences == null || CleanupBridge.isPrivate(webContents)) return;
        Object proxy = CleanupBridge.proxy(webContents);
        if (proxy != null) contents.put(proxy, new WeakReference<>(webContents));
    }

    public static void document(Object proxy) {
        WeakReference<Object> reference = contents.get(proxy);
        if (reference != null) apply(reference.get());
    }

    public static void destroyed(Object proxy) { contents.remove(proxy); }

    private static String origin(Object frame) {
        String spec = CleanupBridge.url(frame);
        if (spec == null) return null;
        Uri url = Uri.parse(spec);
        String scheme = url.getScheme(), host = url.getHost();
        if (!("http".equals(scheme) || "https".equals(scheme)) || host == null || host.isEmpty()) return null;
        host = host.toLowerCase(Locale.ROOT);
        if (host.indexOf(':') >= 0 && !host.startsWith("[")) host = "[" + host + "]";
        int port = url.getPort();
        return scheme + "://" + host + (port == -1 || (port == 80 && scheme.equals("http"))
                || (port == 443 && scheme.equals("https")) ? "" : ":" + port);
    }

    private static JSONObject state(String origin) {
        try { return new JSONObject(preferences.getString(origin, "{\"disabled\":false,\"selectors\":[]}")); }
        catch (JSONException ignored) { return new JSONObject(); }
    }

    private static void apply(Object webContents) {
        if (webContents == null || preferences == null || CleanupBridge.isPrivate(webContents)) return;
        Object frame = CleanupBridge.frame(webContents);
        if (frame == null) return;
        String site = origin(frame);
        if (site == null) return;
        try {
            JSONObject config = new JSONObject().put("origin", site).put("private", false).put("state", state(site));
            CleanupBridge.execute(frame, "((__morpheDnsConfig) => {\n" + CleanupBridge.source() + "\n})(" + config + ");");
        } catch (JSONException ignored) { /* Only serializable native values are supplied. */ }
    }

    public static void show(Activity activity) {
        try {
            if (preferences == null) return;
            if (!NativeBridge.tabsReady(activity) || NativeBridge.pickerLocked(activity)) return;
            Object model = NativeBridge.pickerModel(activity);
            int index = NativeBridge.pickerIndex(model);
            if (index < 0) return;
            Object tab = NativeBridge.pickerTab(model, index);
            Object webContents = tab == null ? null : CleanupBridge.contents(tab);
            if (webContents == null || CleanupBridge.isPrivate(webContents)) {
                message(activity, "DNS cleanup is unavailable in Incognito. No private site settings are saved.");
                return;
            }
            Object frame = CleanupBridge.frame(webContents);
            String site = frame == null ? null : origin(frame);
            if (site == null) { message(activity, "Open an HTTP or HTTPS page first."); return; }
            Object proxy = CleanupBridge.proxy(webContents);
            if (proxy != null) contents.put(proxy, new WeakReference<>(webContents));
            JSONObject saved = state(site);
            new AlertDialog.Builder(activity).setTitle("DNS cleanup: " + site)
                    .setItems(new String[]{saved.optBoolean("disabled") ? "Enable for this site" : "Disable for this site",
                            "Custom selectors", "Reset this site"}, (dialog, choice) -> {
                        try {
                            if (choice == 1) { edit(activity, site, saved); return; }
                            if (choice == 2) {
                                preferences.edit().remove(site).apply();
                                refresh();
                            } else {
                                saved.put("disabled", !saved.optBoolean("disabled"));
                                save(site, saved);
                            }
                        } catch (JSONException ignored) { message(activity, "Unable to update cleanup settings."); }
                    }).setNegativeButton("Cancel", null).show();
        } catch (RuntimeException ignored) { message(activity, "Cleanup controls are unavailable for this tab."); }
    }

    private static void edit(Activity activity, String site, JSONObject saved) {
        EditText input = new EditText(activity);
        input.setHint("One simple #id, .class or [attribute] selector per line");
        input.setMinLines(3);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(5120)});
        input.setSaveEnabled(false);
        JSONArray previous = saved.optJSONArray("selectors");
        ArrayList<String> lines = new ArrayList<>();
        if (previous != null) for (int i = 0; i < previous.length(); i++) lines.add(previous.optString(i));
        input.setText(String.join("\n", lines));
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Custom selectors: " + site)
                .setView(input).setPositiveButton("Save", null).setNegativeButton("Cancel", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            LinkedHashSet<String> selectors = new LinkedHashSet<>();
            for (String line : input.getText().toString().split("\r?\n")) {
                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.length() > 256 || !SELECTOR.matcher(line).matches()) {
                    input.setError("Use a simple #id, .class or [attribute] selector."); return;
                }
                selectors.add(line);
            }
            if (selectors.size() > 20) { input.setError("Use at most 20 selectors."); return; }
            try { saved.put("selectors", new JSONArray(selectors)); save(site, saved); dialog.dismiss(); }
            catch (JSONException ignoredError) { input.setError("Unable to save settings."); }
        }));
        dialog.show();
    }

    private static void save(String site, JSONObject state) {
        preferences.edit().putString(site, state.toString()).apply();
        refresh();
    }

    private static void refresh() {
        for (WeakReference<Object> reference : new ArrayList<>(contents.values())) apply(reference.get());
    }

    private static void message(Activity activity, String text) { Toast.makeText(activity, text, Toast.LENGTH_LONG).show(); }
}
