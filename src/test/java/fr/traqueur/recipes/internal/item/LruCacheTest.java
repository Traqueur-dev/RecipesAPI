package fr.traqueur.recipes.internal.item;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LruCacheTest {

    @Test
    void theOldestEntryIsForgottenWhenTheCacheIsFull() {
        LruCache<String, Integer> cache = full();
        cache.put("d", 4);
        assertEquals(List.of("b", "c", "d"), List.copyOf(cache.keySet()));
    }

    @Test
    void anEntryThatWasReadIsKept() {
        LruCache<String, Integer> cache = full();
        assertEquals(1, cache.get("a"));
        cache.put("d", 4);
        assertEquals(List.of("c", "a", "d"), List.copyOf(cache.keySet()));
    }

    private static LruCache<String, Integer> full() {
        LruCache<String, Integer> cache = new LruCache<>(3);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        return cache;
    }
}
