package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

public class MyDictionary<K, V> implements IDictionary<K, V> {
    private final Map<K, V> map = new HashMap<>();

    @Override public synchronized boolean isDefined(K key) { return map.containsKey(key); }

    @Override public synchronized V lookup(K key) throws ADTException {
        if (!map.containsKey(key)) throw new ADTException("key " + key + " is not defined");
        return map.get(key);
    }

    @Override public synchronized void put(K key, V value) { map.put(key, value); }

    @Override public synchronized void update(K key, V value) throws ADTException {
        if (!map.containsKey(key)) throw new ADTException("key " + key + " is not defined");
        map.put(key, value);
    }

    @Override public synchronized void remove(K key) throws ADTException {
        if (!map.containsKey(key)) throw new ADTException("key " + key + " is not defined");
        map.remove(key);
    }

    @Override public synchronized Map<K, V> toMap() { return Map.copyOf(map); }

    // used by fork: the child thread gets its own SymTable (the values are immutable records)
    @Override public synchronized IDictionary<K, V> copy() {
        MyDictionary<K, V> copy = new MyDictionary<>();
        copy.map.putAll(map);
        return copy;
    }

    // {v -> 2, a -> false}
    @Override public synchronized String toString() {
        StringJoiner sj = new StringJoiner(", ", "{", "}");
        map.forEach((k, v) -> sj.add(k + " -> " + v));
        return sj.toString();
    }
}
