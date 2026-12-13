package org.androidguardian.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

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
        ArrayAdapter<Entry> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1);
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
