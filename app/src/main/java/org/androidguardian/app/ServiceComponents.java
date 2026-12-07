package org.androidguardian.app;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/** Component identifiers, never labels, are the identity of a service. */
final class ServiceComponents {
    private static final Pattern COMPONENT = Pattern.compile("[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+");
    static String normalize(String value) {
        if (value == null || !COMPONENT.matcher(value).matches()) return null;
        int slash = value.indexOf('/');
        String pkg = value.substring(0, slash);
        String cls = value.substring(slash + 1);
        return pkg + "/" + (cls.startsWith(".") ? pkg + cls : cls);
    }
    static Set<String> parseSetting(String raw) {
        if (raw == null || "null".equals(raw)) return null;
        Set<String> result = new LinkedHashSet<>();
        if (raw.isEmpty()) return result;
        for (String item : raw.split(":", -1)) {
            String component = normalize(item);
            if (component == null) return null;
            result.add(component);
        }
        return result;
    }
}
