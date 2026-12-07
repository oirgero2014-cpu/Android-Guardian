package org.androidguardian.app;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Unknown samples never clear a previous observation or create new alerts. */
final class MonitorState {
    private Set<String> previous = null;
    private Set<String> previousEnabled = null;
    Result accept(WatchSnapshot sample) {
        if (sample == null || !sample.isComplete()) return new Result(false, false, Collections.emptySet(), Collections.emptySet());
        Set<String> current = new LinkedHashSet<>();
        for (String component : sample.enabledComponents())
            if (sample.status(component) == WatchStatus.State.INTERRUPTED) current.add(component);
        Set<String> added = new LinkedHashSet<>(current);
        if (previous != null) added.removeAll(previous);
        Set<String> enabled = sample.enabledComponents();
        boolean changed = previous == null || !previous.equals(current) || !enabled.equals(previousEnabled);
        previousEnabled = new LinkedHashSet<>(enabled);
        previous = new LinkedHashSet<>(current);
        return new Result(true, changed, current, added);
    }
    static final class Result {
        final boolean known, changed;
        final Set<String> failures, newlyFailed;
        Result(boolean known, boolean changed, Set<String> failures, Set<String> newlyFailed) {
            this.known = known; this.changed = changed;
            this.failures = Collections.unmodifiableSet(failures);
            this.newlyFailed = Collections.unmodifiableSet(newlyFailed);
        }
    }
}
