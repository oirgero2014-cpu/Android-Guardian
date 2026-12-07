package org.androidguardian.app;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conservative read-only parser for a single user's accessibility dump. */
public final class WatchSnapshot {
    private static final Pattern ENTRY = Pattern.compile("\\{([A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+)\\}");
    private final Set<String> enabled, binding, crashed;

    private WatchSnapshot(String dump) {
        enabled = section(dump, "Enabled services");
        binding = section(dump, "Binding services");
        crashed = section(dump, "Crashed services");
    }
    public static WatchSnapshot parse(String dump) {
        return new WatchSnapshot(dump == null ? "" : dump);
    }
    public boolean isComplete() { return enabled != null && binding != null && crashed != null; }
    public Set<String> enabledComponents() {
        return enabled == null ? Collections.emptySet() : Collections.unmodifiableSet(enabled);
    }
    private static Set<String> section(String dump, String label) {
        Matcher m = Pattern.compile("(?m)^[ \\t]*" + Pattern.quote(label)
            + ":[ \\t]*(\\{[^\\r\\n]*\\})[ \\t]*$").matcher(dump);
        if (!m.find()) return null;
        String raw = m.group(1);
        if (m.find()) return null;
        Set<String> result = new LinkedHashSet<>();
        String inner = raw.substring(1, raw.length() - 1).trim();
        if (inner.isEmpty()) return result;
        for (String token : inner.split(",", -1)) {
            Matcher entry = ENTRY.matcher(token.trim());
            if (!entry.matches()) return null;
            result.add(ServiceComponents.normalize(entry.group(1)));
        }
        return result;
    }
    public WatchStatus.State status(String component) { return status(component, false); }
    public WatchStatus.State status(String component, boolean reportedByApi) {
        String key = ServiceComponents.normalize(component);
        if (key == null || !isComplete()) return WatchStatus.State.UNKNOWN;
        if (!enabled.contains(key)) return WatchStatus.State.DISABLED;
        // Explicit crash/binding evidence takes precedence over a separate API sample.
        if (crashed.contains(key)) return WatchStatus.State.INTERRUPTED;
        if (binding.contains(key)) return WatchStatus.State.BINDING;
        // OEM dumps often contain only labels for Bound services. Do not guess by label.
        return WatchStatus.classify(true, reportedByApi ? Boolean.TRUE : null, false, false);
    }
}
