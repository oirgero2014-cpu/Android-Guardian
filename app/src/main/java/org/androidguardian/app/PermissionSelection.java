package org.androidguardian.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** User selection is local to the Android profile; monitoring never grants a permission. */
final class PermissionSelection {
    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("guardian_watched_permissions", Context.MODE_PRIVATE);
    }

    static Set<String> read(Context context) {
        Set<String> components = new LinkedHashSet<>();
        for (String raw : prefs(context).getStringSet("components", Collections.emptySet())) {
            String component = ServiceComponents.normalize(raw);
            if (component != null) components.add(component);
        }
        return components;
    }

    static boolean set(Context context, String component, boolean selected) {
        String key = ServiceComponents.normalize(component);
        if (key == null) return false;
        Set<String> components = read(context);
        if (selected) components.add(key); else components.remove(key);
        return prefs(context).edit().putStringSet("components", components).commit();
    }
}
