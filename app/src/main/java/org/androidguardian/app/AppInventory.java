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
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.content.res.ColorStateList;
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
        final CheckBox selected;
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

            selected = new CheckBox(activity);
            selected.setButtonDrawable(R.drawable.guardian_selection_box);
            selected.setButtonTintList(null);
            selected.setGravity(Gravity.CENTER);
            selected.setPadding(dp(activity, 12), 0, 0, 0);
            addView(selected, new LayoutParams(dp(activity, 48), dp(activity, 48)));
        }
    }
    private static void openSettings(Activity activity, Entry e) {
        try { activity.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", e.pkg, null))); }
        catch (RuntimeException ex) { Toast.makeText(activity,"Configurações indisponíveis.",Toast.LENGTH_LONG).show(); }
    }

    static void show(Activity activity, List<Entry> all) {
        AppInventoryModel model = new AppInventoryModel();
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int inset = dp(activity, 16);
        root.setPadding(inset, inset, inset, inset);

        int systems = 0;
        for (Entry e : all) if (e.system) systems++;
        RadioGroup categories = new RadioGroup(activity);
        categories.setOrientation(RadioGroup.HORIZONTAL);
        int[] totals = {all.size(), all.size() - systems, systems};
        String[] titles = {"Todos", "Usuário", "Sistema"};
        int[] ids = new int[3];
        for (int i=0; i<titles.length; i++) {
            RadioButton option = new RadioButton(activity);
            option.setId(View.generateViewId());
            ids[i] = option.getId();
            option.setText(titles[i] + "\n" + totals[i]);
            option.setTextSize(13);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setButtonTintList(new ColorStateList(new int[][]{
                new int[]{android.R.attr.state_checked}, new int[]{}}, new int[]{0xff62f3a3, 0xffb8ccc2}));
            categories.addView(option, new RadioGroup.LayoutParams(0, -2, 1f));
        }
        categories.check(ids[0]);
        root.addView(categories, new LinearLayout.LayoutParams(-1,-2));
        EditText search = new EditText(activity);
        search.setSingleLine(true);
        search.setHint("Nome ou pacote");
        root.addView(search, new LinearLayout.LayoutParams(-1,-2));

        LinearLayout controls = new LinearLayout(activity);
        Button mark = new Button(activity);
        mark.setAllCaps(false);
        mark.setText("Marcar visíveis");
        Button clear = new Button(activity);
        clear.setAllCaps(false);
        clear.setText("Limpar marcações");
        controls.addView(mark, new LinearLayout.LayoutParams(0, -2, 1));
        controls.addView(clear, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(controls, new LinearLayout.LayoutParams(-1, -2));
        CheckBox markedOnly = new CheckBox(activity);
        markedOnly.setText("Somente marcados");
        root.addView(markedOnly, new LinearLayout.LayoutParams(-1,-2));
        TextView count = new TextView(activity);
        count.setTextSize(13);
        root.addView(count, new LinearLayout.LayoutParams(-1,-2));
        ListView list = new ListView(activity);
        list.setItemsCanFocus(true);
        root.addView(list, new LinearLayout.LayoutParams(-1,0,1));
        IconLoader icons = new IconLoader(activity, 44);
        List<Entry> visible = new ArrayList<>();
        Runnable updateCount = () -> {
            count.setText(visible.size() + " de " + all.size() + " visíveis · " + model.markedCount()
                + " marcados\nToque no nome para abrir configurações.");
            mark.setEnabled(!visible.isEmpty());
            clear.setEnabled(model.markedCount() > 0);
        };
        Runnable[] refresh = new Runnable[1];
        ArrayAdapter<Entry> adapter = new ArrayAdapter<Entry>(activity, android.R.layout.simple_list_item_1, visible) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                InventoryRow row = convertView instanceof InventoryRow
                    ? (InventoryRow) convertView : new InventoryRow(activity);
                Entry entry = getItem(position);
                if (entry != null) {
                    row.name.setText(entry.name + " · " + (entry.system ? "Sistema" : "Usuário"));
                    row.pkg.setText(entry.pkg);
                    icons.bind(row.icon, entry.pkg);
                    row.selected.setOnCheckedChangeListener(null);
                    row.selected.setChecked(model.isMarked(entry.pkg));
                    row.selected.setContentDescription("Marcar " + entry.name + " (" + entry.pkg + ")");
                    row.selected.setOnCheckedChangeListener((v, checked) -> {
                        model.mark(entry.pkg, checked);
                        if (markedOnly.isChecked()) refresh[0].run();
                        else updateCount.run();
                    });
                    row.setOnClickListener(v -> openSettings(activity, entry));
                }
                return row;
            }
        };
        list.setAdapter(adapter);
        refresh[0] = () -> {
            String query = search.getText().toString();
            visible.clear();
            for (Entry e : all) if (model.matches(e.name, e.pkg, e.system, query)) visible.add(e);
            adapter.notifyDataSetChanged();
            updateCount.run();
        };
        categories.setOnCheckedChangeListener((group, checkedId) -> {
            model.setCategory(checkedId == ids[1] ? AppInventoryModel.Category.USER
                : checkedId == ids[2] ? AppInventoryModel.Category.SYSTEM : AppInventoryModel.Category.ALL);
            refresh[0].run();
        });
        markedOnly.setOnCheckedChangeListener((v, checked) -> {
            model.setMarkedOnly(checked);
            refresh[0].run();
        });
        mark.setOnClickListener(v -> {
            List<String> packages = new ArrayList<>();
            for (Entry e : visible) packages.add(e.pkg);
            model.markAll(packages);
            refresh[0].run();
        });
        clear.setOnClickListener(v -> {
            model.clear();
            refresh[0].run();
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh[0].run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        refresh[0].run();
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Guardian Manager")
            .setView(root).setPositiveButton("Fechar",null).create();
        dialog.setOnDismissListener(d -> icons.close());
        list.setOnItemClickListener((parent, view, position, id) -> {
            Entry e = adapter.getItem(position);
            if (e != null) openSettings(activity, e);
        });
        dialog.show();
        if (dialog.getWindow() != null)
            dialog.getWindow().setLayout(-1, (int)(activity.getResources().getDisplayMetrics().heightPixels * 0.88f));
    }
}
