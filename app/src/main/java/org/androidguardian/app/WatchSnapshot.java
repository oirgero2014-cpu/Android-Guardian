package org.androidguardian.app;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only parser. Missing or ambiguous diagnostic sections remain unknown. */
public final class WatchSnapshot {
    private static final Pattern COMPONENT = Pattern.compile(
        "([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)");
    private final Set<String> enabled;
    private final Set<String> binding;
    private final Set<String> crashed;

    private WatchSnapshot(String dump) {
        enabled = section(dump, "Enabled services");
        binding = section(dump, "Binding services");
        crashed = section(dump, "Crashed services");
    }

    public static WatchSnapshot parse(String dump) {
        return new WatchSnapshot(dump == null ? "" : dump);
    }

    private static String normalize(String component) {
        int slash = component.indexOf('/');
        if (slash < 1) return component;
        String pkg = component.substring(0, slash);
        String cls = component.substring(slash + 1);
        return pkg + "/" + (cls.startsWith(".") ? pkg + cls : cls);
    }

    private static Set<String> section(String dump, String label) {
        Matcher m = Pattern.compile("(?m)^\\s*" + Pattern.quote(label)
            + ":\\s*(\\{[^\\r\\n]*\\})\\s*$").matcher(dump);
        if (!m.find()) return null;
        String raw = m.group(1);
        if (m.find()) return null; // multiple users or ambiguous output
        Set<String> result = new HashSet<>();
        Matcher c = COMPONENT.matcher(raw);
        while (c.find()) result.add(normalize(c.group()));
        if (result.isEmpty() && !raw.replaceAll("[{}\\s]", "").isEmpty())
            return null;
        return result;
    }

    private static Boolean contains(Set<String> set, String key) {
        return set == null ? null : set.contains(key);
    }

    public WatchStatus.State status(String component) {
        if (component == null || !COMPONENT.matcher(component).matches())
            return WatchStatus.State.UNKNOWN;
        String key = normalize(component);
        // Bound services may expose labels rather than component identifiers.
        // Never infer a connection or its absence from those labels.
        return WatchStatus.classify(contains(enabled, key), null,
            contains(binding, key), contains(crashed, key));
    }
}
