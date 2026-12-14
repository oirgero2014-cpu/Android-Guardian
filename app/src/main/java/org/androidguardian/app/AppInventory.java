package org.androidguardian.app;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;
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
        final boolean system,enabled;
        Entry(String name, String pkg, boolean system) {
            this(name,pkg,system,true);
        }
        Entry(String name,String pkg,boolean system,boolean enabled){
            this.name = name; this.pkg = pkg; this.system = system;this.enabled=enabled;
        }
        @Override public String toString() { return name + " · " + (system ? "Sistema" : "Usuário") + "\n" + pkg; }
    }
    static List<Entry> read(PackageManager pm) {
        List<Entry> result = new ArrayList<>();
        for (ApplicationInfo app : pm.getInstalledApplications(0)) {
            String label = app.packageName;
            try { label = app.loadLabel(pm).toString(); } catch (RuntimeException ignored) {}
            result.add(new Entry(label, app.packageName, (app.flags & (ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0,app.enabled));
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

}
