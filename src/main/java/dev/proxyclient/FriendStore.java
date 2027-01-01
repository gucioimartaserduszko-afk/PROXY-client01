package dev.proxyclient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class FriendStore {
    private final List<String> names = new ArrayList<>();
    public boolean add(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || clean.length() > 16) return false;
        if (names.stream().anyMatch(n -> n.equalsIgnoreCase(clean))) return false;
        names.add(clean);
        return true;
    }
    public void remove(String name) { names.removeIf(n -> n.equalsIgnoreCase(name)); }
    public List<String> all() { return Collections.unmodifiableList(names); }
    public boolean contains(String name) {
        return name != null && names.stream().anyMatch(n -> n.equalsIgnoreCase(name));
    }
}
