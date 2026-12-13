package org.androidguardian.app;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Filters diagnostic output before it crosses the Shizuku Binder.
 * Selects only a positively identified primary-user block when user headings are present.
 * Unknown or ambiguous layouts remain unavailable, never silently merged.
 */
final class AccessibilityDumpSelector {
    private static final Pattern USER_ID = Pattern.compile("^attributes:\\{id=(\\d+)(?:,|\\}).*");
    private final StringBuilder selected = new StringBuilder();
    private final Set<String> seen = new HashSet<>();
    private boolean primaryCurrent, sawCurrent, sawHeading, awaitingId, invalid, unscoped;
    private int user = -1, primaryBlocks;

    void accept(String line) {
        if (line == null || invalid) return;
        String s = line.trim();
        if (s.contains("DUMP TIMEOUT")) { invalid = true; return; }
        if (s.startsWith("currentUserId=")) {
            if (sawCurrent) { invalid = true; return; }
            sawCurrent = true;
            primaryCurrent = s.equals("currentUserId=0");
            return;
        }
        if (s.startsWith("User state[")) {
            if (awaitingId || unscoped) { invalid = true; return; }
            sawHeading = true;
            awaitingId = true;
            user = -1;
            s = s.substring("User state[".length()).trim();
            if (s.isEmpty()) return;
        }
        if (awaitingId) {
            Matcher id = USER_ID.matcher(s);
            if (id.matches()) {
                try { user = Integer.parseInt(id.group(1)); }
                catch (NumberFormatException e) { invalid = true; return; }
                awaitingId = false;
                if (user == 0 && ++primaryBlocks != 1) invalid = true;
                return;
            }
            if (label(s) != null) invalid = true;
            return;
        }
        String label = label(s);
        if (label == null) return;
        if (sawHeading && user != 0) return;
        if (!sawHeading) unscoped = true;
        if (!seen.add(label)) { invalid = true; return; }
        if ("Crashed services".equals(label) && s.endsWith("}]")) s = s.substring(0, s.length() - 1);
        selected.append(s).append('\n');
        if (selected.length() > 65536) invalid = true;
    }

    private static String label(String s) {
        for (String label : new String[]{"Enabled services","Binding services","Crashed services"})
            if (s.startsWith(label + ":")) return label;
        return null;
    }

    String result() {
        if (invalid || !primaryCurrent || awaitingId || seen.size() != 3 || (sawHeading && primaryBlocks != 1)) return "";
        return selected.toString();
    }
}
