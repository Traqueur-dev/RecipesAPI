package fr.traqueur.recipes.internal.item;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A map that forgets its least recently used entry when it is full. Reading an entry changes the order, so that even
 * {@code get} needs a lock when several threads use it.
 */
final class LruCache<K, V> extends LinkedHashMap<K, V> {

    private final int capacity;

    LruCache(int capacity) {
        super(16, 0.75f, true);
        this.capacity = capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }
}
