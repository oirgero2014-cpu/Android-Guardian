package org.androidguardian.app;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A loss of API visibility is a hint, not proof that a service is disconnected.
 * Only alerts for selected, still enabled services previously observed during this session.
 * Multiple observations separated by at least 30 s avoid transient Android/OEM changes.
 */
final class ServicePresenceWatch {
    static final long CONFIRM_MS = 30_000L;
    private final Set<String> seen = new LinkedHashSet<>();
    private final Set<String> missing = new LinkedHashSet<>();
    private final Map<String, Long> firstMissing = new LinkedHashMap<>();

    Result accept(Set<String> selected, Set<String> configured, Set<String> reported, long now) {
        Set<String> before = new LinkedHashSet<>(missing);
        Set<String> watched = new LinkedHashSet<>(selected == null ? Collections.emptySet() : selected);
        if (configured != null) watched.retainAll(configured);
        seen.retainAll(watched);
        missing.retainAll(watched);
        firstMissing.keySet().retainAll(watched);
        Set<String> reappeared = new LinkedHashSet<>();
        if (configured == null || reported == null) {
            // An unreadable sample never creates a loss or falsely confirms recovery.
            firstMissing.clear();
        } else {
            for (String component : watched) {
                if (reported.contains(component)) {
                    seen.add(component);
                    firstMissing.remove(component);
                    if (missing.remove(component)) reappeared.add(component);
                } else if (seen.contains(component) && !missing.contains(component)) {
                    Long start = firstMissing.get(component);
                    if (start == null || now < start) firstMissing.put(component, now);
                    else if (now - start >= CONFIRM_MS) {
                        missing.add(component);
                        firstMissing.remove(component);
                    }
                }
            }
        }
        Set<String> newlyMissing = new LinkedHashSet<>(missing);
        newlyMissing.removeAll(before);
        return new Result(missing, newlyMissing, reappeared, !before.equals(missing));
    }

    static final class Result {
        final Set<String> missing, newlyMissing, reappeared;
        final boolean changed;
        Result(Set<String> missing, Set<String> newlyMissing, Set<String> reappeared, boolean changed) {
            this.missing = copy(missing);
            this.newlyMissing = copy(newlyMissing);
            this.reappeared = copy(reappeared);
            this.changed = changed;
        }
        private static Set<String> copy(Set<String> set) {
            return Collections.unmodifiableSet(new LinkedHashSet<>(set));
        }
    }
}
