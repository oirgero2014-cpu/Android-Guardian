package org.androidguardian.app;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Tracks only user-selected accessibility components; missing does not imply malicious/system action. */
final class PermissionWatch {
    private final Set<String> previousMissing = new LinkedHashSet<>();

    Result accept(Set<String> selected, Set<String> enabled) {
        return accept(selected, enabled, null);
    }

    // The global accessibility switch can be off even while the configured list is retained.
    Result accept(Set<String> selected, Set<String> enabled, Boolean masterEnabled) {
        if (Boolean.FALSE.equals(masterEnabled)) enabled = Collections.emptySet();
        Set<String> watched = selected == null ? Collections.emptySet() : selected;
        previousMissing.retainAll(watched);
        if (enabled == null) return new Result(false, previousMissing, Collections.emptySet(), Collections.emptySet());

        Set<String> missing = new LinkedHashSet<>(watched);
        missing.removeAll(enabled);
        Set<String> newlyMissing = new LinkedHashSet<>(missing);
        newlyMissing.removeAll(previousMissing);
        Set<String> restored = new LinkedHashSet<>(previousMissing);
        restored.removeAll(missing);
        previousMissing.clear();
        previousMissing.addAll(missing);
        return new Result(true, missing, newlyMissing, restored);
    }

    static final class Result {
        final boolean known;
        final Set<String> missing, newlyMissing, restored;
        Result(boolean known, Set<String> missing, Set<String> newlyMissing, Set<String> restored) {
            this.known = known;
            this.missing = immutable(missing);
            this.newlyMissing = immutable(newlyMissing);
            this.restored = immutable(restored);
        }
        private static Set<String> immutable(Set<String> value) {
            return Collections.unmodifiableSet(new LinkedHashSet<>(value));
        }
    }
}
