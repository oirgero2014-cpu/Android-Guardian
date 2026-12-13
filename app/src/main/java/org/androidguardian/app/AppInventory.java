package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Local app inventory. Management remains in official Android settings. */
final class AppInventory {
    static final class Entry {
        final String name, pkg;
        final boolean system;
        Entry(String name, String pkg, boolean system) {
            this.name = name; this.pkg = pkg; this.system = system;
        }
        @Override public String toString() { return name + " · " + (system ? "Sistema" : "Usuário") + "\n" + pkg; }
    }
    static List<Entry> read(PackageManager pm) {
        List<Entry> result = new ArrayList<>();
        for (ApplicationInfo app : pm.getInstalledApplications(0)) {
            String label = app.packageName;
            try { label = app.loadLabel(pm).toString(); } catch (RuntimeException ignored) {}
            result.add(new Entry(label, app.packageName, (app.flags & ApplicationInfo.FLAG_SYSTEM) != 0));
        }
        result.sort(Comparator.comparing((Entry e) -> e.name.toLowerCase(Locale.ROOT)).thenComparing(e -> e.pkg));
        return result;
    }
    /** Only load icons for visible rows, retain a bounded cache, and release work with the dialog. */
    static final class IconLoader implements AutoCloseable {
        private final PackageManager pm;
        private final int pixels;
        private final Handler main = new Handler(Looper.getMainLooper());
        private final ExecutorService worker = Executors.newFixedThreadPool(2);
        private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
            @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getByteCount(); }
        };
        // Accessed only on the main thread. Weak references do not retain recycled rows.
        private final Map<String, List<WeakReference<ImageView>>> pending = new HashMap<>();
        private boolean closed;
        IconLoader(Activity activity, int iconDp) {
            pm = activity.getApplicationContext().getPackageManager();
            pixels = Math.max(1, Math.min(192, dp(activity, iconDp)));
        }
        void bind(ImageView view, String pkg) { bind(view, pkg, null); }
        void bind(ImageView view, String pkg, ApplicationInfo knownApp) {
            view.setTag(pkg);
            // Always reset recycled rows; system packages often have no custom icon.
            view.setImageResource(android.R.drawable.sym_def_app_icon);
            if (closed) return;
            Bitmap ready = cache.get(pkg);
            if (ready != null) { view.setImageBitmap(ready); return; }
            List<WeakReference<ImageView>> requests = pending.get(pkg);
            if (requests != null) { requests.add(new WeakReference<>(view)); return; }
            requests = new ArrayList<>();
            requests.add(new WeakReference<>(view));
            pending.put(pkg, requests);
            worker.execute(() -> {
                Bitmap result = null;
                try {
                    Drawable icon = knownApp != null && pkg.equals(knownApp.packageName)
                        ? knownApp.loadIcon(pm) : pm.getApplicationIcon(pkg);
                    if (icon != null) {
                        result = Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888);
                        icon.setBounds(0, 0, pixels, pixels);
                        icon.draw(new Canvas(result));
                    }
                } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                    result = null;
                }
                final Bitmap loaded = result;
                main.post(() -> {
                    if (closed) return;
                    if (loaded != null) cache.put(pkg, loaded);
                    List<WeakReference<ImageView>> views = pending.remove(pkg);
                    if (views != null && loaded != null) {
                        for (WeakReference<ImageView> ref : views) {
                            ImageView target = ref.get();
                            if (target != null && pkg.equals(target.getTag())) target.setImageBitmap(loaded);
                        }
                    }
                });
            });
        }
        @Override public void close() {
            closed = true;
            worker.shutdownNow();
            pending.clear();
            cache.evictAll();
        }
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static final class InventoryRow extends LinearLayout {
        final ImageView icon;
        final TextView name, pkg;
        InventoryRow(Activity activity) {
            super(activity);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setMinimumHeight(dp(activity, 64));
            setPadding(dp(activity, 8), dp(activity, 7), dp(activity, 8), dp(activity, 7));

            icon = new ImageView(activity);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(icon, new LayoutParams(dp(activity, 44), dp(activity, 44)));

            LinearLayout text = new LinearLayout(activity);
            text.setOrientation(VERTICAL);
            LayoutParams textParams = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            textParams.setMarginStart(dp(activity, 12));
            addView(text, textParams);
            name = new TextView(activity);
            name.setTextAppearance(android.R.style.TextAppearance_Material_Body1);
            name.setTextSize(16);
            text.addView(name, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            pkg = new TextView(activity);
            pkg.setTextAppearance(android.R.style.TextAppearance_Material_Body2);
            pkg.setTextSize(12);
            text.addView(pkg, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }
    }
    static void show(Activity activity, List<Entry> all) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int inset = Math.round(16 * activity.getResources().getDisplayMetrics().density);
        root.setPadding(inset,inset,inset,inset);
        EditText search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint("Nome ou pacote");
        root.addView(search, new LinearLayout.LayoutParams(-1,-2));
        TextView count = new TextView(activity);
        root.addView(count, new LinearLayout.LayoutParams(-1,-2));
        ListView list = new ListView(activity);
        root.addView(list, new LinearLayout.LayoutParams(-1,0,1));
        IconLoader icons = new IconLoader(activity, 44);
        ArrayAdapter<Entry> adapter = new ArrayAdapter<Entry>(activity, android.R.layout.simple_list_item_1) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                InventoryRow row = convertView instanceof InventoryRow
                    ? (InventoryRow) convertView : new InventoryRow(activity);
                Entry entry = getItem(position);
                if (entry != null) {
                    row.name.setText(entry.name + " · " + (entry.system ? "Sistema" : "Usuário"));
                    row.pkg.setText(entry.pkg);
                    icons.bind(row.icon, entry.pkg);
                }
                return row;
            }
        };
        list.setAdapter(adapter);
        Runnable refresh = () -> {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<Entry> matches = new ArrayList<>();
            for (Entry e : all) {
                if (e.name.toLowerCase(Locale.ROOT).contains(query) || e.pkg.toLowerCase(Locale.ROOT).contains(query)
                    || (e.system ? "sistema" : "usuário").contains(query)) matches.add(e);
            }
            adapter.clear(); adapter.addAll(matches);
            count.setText(matches.size() + " de " + all.size() + " aplicativos visíveis · toque para abrir configurações");
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        refresh.run();
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Guardian Manager")
            .setView(root).setPositiveButton("Fechar",null).create();
        dialog.setOnDismissListener(d -> icons.close());
        list.setOnItemClickListener((parent, view, position, id) -> {
            Entry e = adapter.getItem(position);
            if (e == null) return;
            try { activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", e.pkg, null))); }
            catch (RuntimeException ex) { Toast.makeText(activity,"Configurações indisponíveis.",Toast.LENGTH_LONG).show(); }
        });
        dialog.show();
        if (dialog.getWindow() != null)
            dialog.getWindow().setLayout(-1, (int)(activity.getResources().getDisplayMetrics().heightPixels * 0.82f));
    }
}
