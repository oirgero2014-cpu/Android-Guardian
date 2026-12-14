package org.androidguardian.app;

import java.text.Normalizer;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Pure selection/filter model; changes apply only to the currently displayed matches. */
final class QuickAccessModel {
    private QuickAccessModel() {}
    static boolean matches(String name, String pkg, String query) {
        String needle = fold(query);
        return fold(name).contains(needle) || fold(pkg).contains(needle);
    }
    private static String fold(String value) {
        return Normalizer.normalize(value == null ? "" : value.trim(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }
    static Set<String> update(Collection<String> previous, Collection<String> displayed, boolean selected) {
        Set<String> next = new LinkedHashSet<>(previous);
        if (selected) next.addAll(displayed); else next.removeAll(displayed);
        return next;
    }
}
