package dev.frostbound.lab;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/** Gives things small numbers, in the order they turn up. */
final class Names<T> {
    private final ConcurrentHashMap<T, Integer> ids = new ConcurrentHashMap<>();
    private final List<T> all = new ArrayList<>();

    Names(T first) { id(first); }

    int id(T thing) {
        Integer known = ids.get(thing);
        if (known != null) return known;
        synchronized (all) {
            known = ids.get(thing);
            if (known != null) return known;
            ids.put(thing, all.size());
            all.add(thing);
            return all.size() - 1;
        }
    }

    List<T> all() { synchronized (all) { return List.copyOf(all); } }
}
