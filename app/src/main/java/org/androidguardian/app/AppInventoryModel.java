package org.androidguardian.app;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Category and package-keyed selection independent of list ordering or visible rows. */
final class AppInventoryModel {
    enum Category { ALL, USER, SYSTEM }

    private Category category = Category.ALL;
    private boolean markedOnly;
    private final Set<String> marked = new LinkedHashSet<>();

    void setCategory(Category value) { category = value; }
    void setMarkedOnly(boolean value) { markedOnly = value; }
    boolean isMarked(String pkg) { return marked.contains(pkg); }
    int markedCount() { return marked.size(); }
    Set<String> markedPackages() { return new LinkedHashSet<>(marked); }
    void mark(String pkg, boolean value) {
        if (value) marked.add(pkg);
        else marked.remove(pkg);
    }
    void markAll(Collection<String> packages) { marked.addAll(packages); }
    void unmarkAll(Collection<String> packages) { marked.removeAll(packages); }
    boolean allMarked(Collection<String> packages) { return !packages.isEmpty() && marked.containsAll(packages); }
    void retain(Collection<String> packages) { marked.retainAll(packages); }
    void clear() { marked.clear(); }
    boolean matches(String name, String pkg, boolean system, String query) {
        if (category == Category.USER && system || category == Category.SYSTEM && !system) return false;
        if (markedOnly && !isMarked(pkg)) return false;
        return QuickAccessModel.matches(name, pkg, query)
            || QuickAccessModel.matches(system ? "Sistema" : "Usuário", "", query);
    }
}
